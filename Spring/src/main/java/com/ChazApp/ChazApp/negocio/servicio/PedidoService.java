package com.ChazApp.ChazApp.negocio.servicio;

import com.ChazApp.ChazApp.negocio.dto.PedidoConfirmado;
import com.ChazApp.ChazApp.negocio.dto.PedidoConfirmado.ItemConfirmado;
import com.ChazApp.ChazApp.negocio.dto.ResultadoCompra;
import com.ChazApp.ChazApp.negocio.dto.SolicitudPedido;
import com.ChazApp.ChazApp.negocio.excepcion.PedidoInvalidoException;
import com.ChazApp.ChazApp.negocio.excepcion.ProductosAgotadosException;
import com.ChazApp.ChazApp.negocio.excepcion.ProductosAgotadosException.ProductoAgotado;
import com.ChazApp.ChazApp.persistencia.entidad.Chaza;
import com.ChazApp.ChazApp.persistencia.entidad.Pedido;
import com.ChazApp.ChazApp.persistencia.entidad.Producto;
import com.ChazApp.ChazApp.persistencia.repositorio.PedidoRepository;
import com.ChazApp.ChazApp.persistencia.repositorio.ProductoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

/** CU-01: confirma un carrito y crea un pedido independiente por chaza. */
@Service
public class PedidoService {

    static final int CANTIDAD_MAXIMA_POR_PRODUCTO = 20;
    private final ProductoRepository productoRepository;
    private final PedidoRepository pedidoRepository;
    private final Clock clock;

    public PedidoService(ProductoRepository productoRepository,
                         PedidoRepository pedidoRepository,
                         Clock clock) {
        this.productoRepository = productoRepository;
        this.pedidoRepository = pedidoRepository;
        this.clock = clock;
    }

    @Transactional
    public ResultadoCompra confirmarCarrito(SolicitudPedido solicitud) {
        String nombre = solicitud.nombreEstudiante().trim();
        Map<Long, Integer> cantidades = new LinkedHashMap<>();
        for (SolicitudPedido.ItemSolicitud item : solicitud.items()) {
            cantidades.merge(item.productoId(), item.cantidad(), Integer::sum);
        }

        Map<Long, Producto> productos = productoRepository.findAllById(cantidades.keySet()).stream()
                .collect(Collectors.toMap(Producto::getId, Function.identity()));
        List<ProductoAgotado> agotados = new ArrayList<>();

        for (Map.Entry<Long, Integer> entrada : cantidades.entrySet()) {
            Producto producto = productos.get(entrada.getKey());
            if (producto == null || producto.isEliminado()) {
                throw new PedidoInvalidoException("El producto " + entrada.getKey() + " ya no está en el menú.");
            }
            if (!producto.getChaza().isActiva()) {
                throw new PedidoInvalidoException("La chaza de " + producto.getNombre() + " está cerrada.");
            }
            if (entrada.getValue() > CANTIDAD_MAXIMA_POR_PRODUCTO) {
                throw new PedidoInvalidoException("La cantidad máxima por producto es "
                        + CANTIDAD_MAXIMA_POR_PRODUCTO + " (" + producto.getNombre() + ").");
            }
            if (!producto.isDisponible()) {
                agotados.add(new ProductoAgotado(producto.getId(), producto.getNombre()));
            }
        }
        if (!agotados.isEmpty()) throw new ProductosAgotadosException(agotados);

        Map<Chaza, Map<Producto, Integer>> porChaza = new LinkedHashMap<>();
        cantidades.forEach((productoId, cantidad) -> {
            Producto producto = productos.get(productoId);
            porChaza.computeIfAbsent(producto.getChaza(), c -> new LinkedHashMap<>())
                    .put(producto, cantidad);
        });

        List<PedidoConfirmado> confirmados = new ArrayList<>();
        int totalGeneral = 0;
        for (Map.Entry<Chaza, Map<Producto, Integer>> entrada : porChaza.entrySet()) {
            Pedido pedido = new Pedido(entrada.getKey(), nombre, LocalDateTime.now(clock),
                    UUID.randomUUID().toString());
            entrada.getValue().forEach(pedido::agregarItem);
            PedidoConfirmado confirmado = aConfirmado(pedidoRepository.save(pedido));
            confirmados.add(confirmado);
            totalGeneral += confirmado.total();
        }
        return new ResultadoCompra(confirmados, totalGeneral);
    }

    private PedidoConfirmado aConfirmado(Pedido pedido) {
        List<ItemConfirmado> items = pedido.getItems().stream()
                .map(i -> new ItemConfirmado(i.getNombreProducto(), i.getCantidad(),
                        i.getPrecioUnitario(), i.getSubtotal()))
                .toList();
        return new PedidoConfirmado(pedido.getId(), pedido.getChaza().getId(), pedido.getChaza().getNombre(),
                pedido.getNombreEstudiante(), pedido.getFechaHora(), pedido.getEstado().getEtiqueta(),
                pedido.getTokenSeguimiento(), items, pedido.getTotal());
    }
}
