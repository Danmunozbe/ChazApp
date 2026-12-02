package com.ChazApp.ChazApp.negocio.servicio;

import com.ChazApp.ChazApp.negocio.dto.PedidoEntregaValidado;
import com.ChazApp.ChazApp.negocio.dto.PedidoEntregaValidado.ItemEntrega;
import com.ChazApp.ChazApp.negocio.excepcion.PedidoInvalidoException;
import com.ChazApp.ChazApp.negocio.excepcion.RecursoNoEncontradoException;
import com.ChazApp.ChazApp.persistencia.entidad.EstadoPedido;
import com.ChazApp.ChazApp.persistencia.entidad.Pedido;
import com.ChazApp.ChazApp.persistencia.repositorio.PedidoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;

/** CU-03: identifica un pedido por PIN y confirma su entrega. */
@Service
public class EntregaService {

    private final PedidoRepository pedidoRepository;
    private final Clock clock;

    public EntregaService(PedidoRepository pedidoRepository, Clock clock) {
        this.pedidoRepository = pedidoRepository;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public PedidoEntregaValidado validarPin(Long chazaId, String pin) {
        Pedido pedido = pedidoRepository.findByChaza_IdAndPinAndEstado(chazaId, pin, EstadoPedido.LISTO)
                .orElseThrow(() -> new PedidoInvalidoException("El PIN no corresponde a un pedido listo de esta chaza."));
        return aValidado(pedido);
    }

    @Transactional
    public void entregar(Long chazaId, Long pedidoId, String pin) {
        Pedido pedido = pedidoRepository.findById(pedidoId)
                .orElseThrow(() -> new RecursoNoEncontradoException("El pedido no existe."));
        if (!pedido.getChaza().getId().equals(chazaId)) {
            throw new RecursoNoEncontradoException("El pedido no pertenece a esta chaza.");
        }
        try {
            pedido.entregar(pin, LocalDateTime.now(clock));
        } catch (IllegalStateException | IllegalArgumentException ex) {
            throw new PedidoInvalidoException(ex.getMessage());
        }
        pedidoRepository.save(pedido);
    }

    private PedidoEntregaValidado aValidado(Pedido pedido) {
        return new PedidoEntregaValidado(
                pedido.getId(), pedido.getNombreEstudiante(),
                pedido.getItems().stream()
                        .map(i -> new ItemEntrega(i.getNombreProducto(), i.getCantidad()))
                        .toList(),
                pedido.getTotal());
    }
}
