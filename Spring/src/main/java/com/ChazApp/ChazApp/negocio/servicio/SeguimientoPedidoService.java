package com.ChazApp.ChazApp.negocio.servicio;

import com.ChazApp.ChazApp.negocio.dto.SeguimientoPedido;
import com.ChazApp.ChazApp.negocio.dto.SeguimientoPedido.ItemSeguimiento;
import com.ChazApp.ChazApp.negocio.excepcion.RecursoNoEncontradoException;
import com.ChazApp.ChazApp.persistencia.entidad.EstadoPedido;
import com.ChazApp.ChazApp.persistencia.entidad.Pedido;
import com.ChazApp.ChazApp.persistencia.repositorio.PedidoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SeguimientoPedidoService {

    private final PedidoRepository pedidoRepository;

    public SeguimientoPedidoService(PedidoRepository pedidoRepository) {
        this.pedidoRepository = pedidoRepository;
    }

    @Transactional(readOnly = true)
    public SeguimientoPedido consultar(String token) {
        Pedido pedido = pedidoRepository.findByTokenSeguimiento(token)
                .orElseThrow(() -> new RecursoNoEncontradoException("No se encontró el pedido solicitado."));
        String pinVisible = pedido.getEstado() == EstadoPedido.LISTO ? pedido.getPin() : null;
        return new SeguimientoPedido(
                pedido.getId(),
                pedido.getChaza().getNombre(),
                pedido.getEstado().getEtiqueta(),
                pedido.getEstado().name(),
                pinVisible,
                pedido.getFechaHora(),
                pedido.getFechaEntrega(),
                pedido.getItems().stream()
                        .map(i -> new ItemSeguimiento(i.getNombreProducto(), i.getCantidad()))
                        .toList());
    }
}
