package com.ChazApp.ChazApp.negocio.servicio;

import com.ChazApp.ChazApp.negocio.dto.ResultadoCompra;
import com.ChazApp.ChazApp.negocio.dto.SolicitudPedido;
import com.ChazApp.ChazApp.negocio.excepcion.PedidoInvalidoException;
import com.ChazApp.ChazApp.negocio.excepcion.ProductosAgotadosException;
import com.ChazApp.ChazApp.persistencia.entidad.Chaza;
import com.ChazApp.ChazApp.persistencia.entidad.Pedido;
import com.ChazApp.ChazApp.persistencia.entidad.Producto;
import com.ChazApp.ChazApp.persistencia.repositorio.PedidoRepository;
import com.ChazApp.ChazApp.persistencia.repositorio.ProductoRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyIterable;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PedidoServiceTest {

    @Mock private ProductoRepository productoRepository;
    @Mock private PedidoRepository pedidoRepository;
    private PedidoService service;

    @org.junit.jupiter.api.BeforeEach
    void setUp() {
        service = new PedidoService(productoRepository, pedidoRepository,
                Clock.fixed(Instant.parse("2026-12-01T12:00:00Z"), ZoneOffset.UTC));
    }

    @Test
    void confirmarCarritoAgrupaProductosRepetidosYGeneraUnPedidoPorChaza() {
        Chaza chazaBurritos = mock(Chaza.class);
        Chaza chazaBowls = mock(Chaza.class);
        Producto burrito = mock(Producto.class);
        Producto bowl = mock(Producto.class);
        when(chazaBurritos.getId()).thenReturn(1L);
        when(chazaBurritos.getNombre()).thenReturn("Burritos UNAL");
        when(chazaBurritos.isActiva()).thenReturn(true);
        when(chazaBowls.getId()).thenReturn(2L);
        when(chazaBowls.getNombre()).thenReturn("BOWLS UNAL");
        when(chazaBowls.isActiva()).thenReturn(true);
        prepararProducto(burrito, 10L, "Burrito de lomo", 11000, chazaBurritos);
        prepararProducto(bowl, 20L, "Bowl de pollo", 12000, chazaBowls);
        when(productoRepository.findAllById(anyIterable())).thenReturn(List.of(burrito, bowl));
        when(pedidoRepository.save(any(Pedido.class))).thenAnswer(invocation -> {
            Pedido pedido = invocation.getArgument(0);
            ReflectionTestUtils.setField(pedido, "id", pedido.getChaza().getId() + 100L);
            return pedido;
        });
        var solicitud = new SolicitudPedido(" Ana ", List.of(
                new SolicitudPedido.ItemSolicitud(10L, 1),
                new SolicitudPedido.ItemSolicitud(20L, 1),
                new SolicitudPedido.ItemSolicitud(10L, 2)));

        ResultadoCompra resultado = service.confirmarCarrito(solicitud);

        assertEquals(2, resultado.pedidos().size());
        assertEquals(45000, resultado.totalGeneral());
        assertEquals(3, resultado.pedidos().get(0).items().getFirst().cantidad());
        assertEquals("Ana", resultado.pedidos().get(0).nombreEstudiante());
        assertEquals(12000, resultado.pedidos().get(1).total());
        assertFalse(resultado.pedidos().get(0).tokenSeguimiento().isBlank());
        verify(pedidoRepository, times(2)).save(any(Pedido.class));
    }

    @Test
    void confirmarCarritoRechazaCarritoVacioSinPersistir() {
        var solicitud = new SolicitudPedido("Ana", List.of());

        assertThrows(PedidoInvalidoException.class, () -> service.confirmarCarrito(solicitud));

        verifyNoInteractions(productoRepository, pedidoRepository);
    }

    @Test
    void confirmarCarritoRechazaNombreNuloBlancoYLargoSinConsultarProductos() {
        var carrito = List.of(new SolicitudPedido.ItemSolicitud(10L, 1));

        assertThrows(PedidoInvalidoException.class,
                () -> service.confirmarCarrito(new SolicitudPedido(null, carrito)));
        assertThrows(PedidoInvalidoException.class,
                () -> service.confirmarCarrito(new SolicitudPedido("   ", carrito)));
        assertThrows(PedidoInvalidoException.class,
                () -> service.confirmarCarrito(new SolicitudPedido("A".repeat(81), carrito)));

        verifyNoInteractions(productoRepository, pedidoRepository);
    }

    @Test
    void confirmarCarritoRechazaIdentificadoresOCantidadesInvalidas() {
        assertThrows(PedidoInvalidoException.class, () -> service.confirmarCarrito(
                new SolicitudPedido("Ana", List.of(new SolicitudPedido.ItemSolicitud(null, 1)))));
        assertThrows(PedidoInvalidoException.class, () -> service.confirmarCarrito(
                new SolicitudPedido("Ana", List.of(new SolicitudPedido.ItemSolicitud(10L, null)))));
        assertThrows(PedidoInvalidoException.class, () -> service.confirmarCarrito(
                new SolicitudPedido("Ana", List.of(new SolicitudPedido.ItemSolicitud(10L, 0)))));

        verifyNoInteractions(productoRepository, pedidoRepository);
    }

    @Test
    void confirmarCarritoRechazaProductoInexistenteOEliminado() {
        when(productoRepository.findAllById(anyIterable())).thenReturn(List.of());
        assertThrows(PedidoInvalidoException.class, () -> service.confirmarCarrito(solicitudSimple(10L, 1)));

        Producto eliminado = mock(Producto.class);
        when(eliminado.getId()).thenReturn(10L);
        when(eliminado.isEliminado()).thenReturn(true);
        when(productoRepository.findAllById(anyIterable())).thenReturn(List.of(eliminado));
        assertThrows(PedidoInvalidoException.class, () -> service.confirmarCarrito(solicitudSimple(10L, 1)));

        verify(pedidoRepository, never()).save(any(Pedido.class));
    }

    @Test
    void confirmarCarritoRechazaProductoDeChazaCerrada() {
        Chaza cerrada = mock(Chaza.class);
        Producto producto = mock(Producto.class);
        when(cerrada.isActiva()).thenReturn(false);
        when(producto.getId()).thenReturn(10L);
        when(producto.isEliminado()).thenReturn(false);
        when(producto.getChaza()).thenReturn(cerrada);
        when(producto.getNombre()).thenReturn("Burrito");
        when(productoRepository.findAllById(anyIterable())).thenReturn(List.of(producto));

        assertThrows(PedidoInvalidoException.class, () -> service.confirmarCarrito(solicitudSimple(10L, 1)));

        verify(pedidoRepository, never()).save(any(Pedido.class));
    }

    @Test
    void confirmarCarritoDevuelveDetalleDeProductosAgotados() {
        Chaza abierta = mock(Chaza.class);
        Producto agotado = mock(Producto.class);
        when(abierta.isActiva()).thenReturn(true);
        when(agotado.getId()).thenReturn(10L);
        when(agotado.getNombre()).thenReturn("Burrito agotado");
        when(agotado.isEliminado()).thenReturn(false);
        when(agotado.getChaza()).thenReturn(abierta);
        when(agotado.isDisponible()).thenReturn(false);
        when(productoRepository.findAllById(anyIterable())).thenReturn(List.of(agotado));

        ProductosAgotadosException error = assertThrows(ProductosAgotadosException.class,
                () -> service.confirmarCarrito(solicitudSimple(10L, 1)));

        assertEquals(1, error.getProductosAgotados().size());
        assertEquals(10L, error.getProductosAgotados().getFirst().productoId());
        assertEquals("Burrito agotado", error.getProductosAgotados().getFirst().nombre());
        verify(pedidoRepository, never()).save(any(Pedido.class));
    }

    @Test
    void confirmarCarritoRechazaCantidadAcumuladaMayorQueVeinte() {
        Chaza abierta = mock(Chaza.class);
        Producto producto = mock(Producto.class);
        when(abierta.isActiva()).thenReturn(true);
        when(producto.getId()).thenReturn(10L);
        when(producto.getNombre()).thenReturn("Burrito");
        when(producto.isEliminado()).thenReturn(false);
        when(producto.getChaza()).thenReturn(abierta);
        when(productoRepository.findAllById(anyIterable())).thenReturn(List.of(producto));
        var carrito = new SolicitudPedido("Ana", List.of(
                new SolicitudPedido.ItemSolicitud(10L, 12),
                new SolicitudPedido.ItemSolicitud(10L, 9)));

        assertThrows(PedidoInvalidoException.class, () -> service.confirmarCarrito(carrito));

        verify(pedidoRepository, never()).save(any(Pedido.class));
    }

    private static SolicitudPedido solicitudSimple(Long productoId, Integer cantidad) {
        return new SolicitudPedido("Ana", List.of(new SolicitudPedido.ItemSolicitud(productoId, cantidad)));
    }

    private static void prepararProducto(Producto producto, Long id, String nombre, int precio, Chaza chaza) {
        when(producto.getId()).thenReturn(id);
        when(producto.getNombre()).thenReturn(nombre);
        when(producto.getPrecio()).thenReturn(precio);
        when(producto.getChaza()).thenReturn(chaza);
        when(producto.isDisponible()).thenReturn(true);
        when(producto.isEliminado()).thenReturn(false);
    }
}
