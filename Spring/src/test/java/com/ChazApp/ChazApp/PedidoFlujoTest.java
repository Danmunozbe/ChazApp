package com.ChazApp.ChazApp;

import com.ChazApp.ChazApp.persistencia.entidad.EstadoPedido;
import com.ChazApp.ChazApp.persistencia.entidad.Pedido;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class PedidoFlujoTest {

    @Test
    void soloEntregaConPinCorrectoDespuesDeEstarListo() {
        LocalDateTime ahora = LocalDateTime.of(2026, 1, 1, 12, 0);
        Pedido pedido = new Pedido(null, "Ana", ahora, "token");

        pedido.iniciarPreparacion();
        pedido.marcarListo("0042", ahora.plusMinutes(5));

        assertEquals(EstadoPedido.LISTO, pedido.getEstado());
        assertThrows(IllegalArgumentException.class,
                () -> pedido.entregar("9999", ahora.plusMinutes(6)));
        assertEquals(EstadoPedido.LISTO, pedido.getEstado());

        pedido.entregar("0042", ahora.plusMinutes(7));
        assertEquals(EstadoPedido.ENTREGADO, pedido.getEstado());
        assertNull(pedido.getPin());
        assertNotNull(pedido.getFechaEntrega());
    }

    @Test
    void noPermiteSaltarEstados() {
        Pedido pedido = new Pedido(null, "Ana", LocalDateTime.now(), "token");
        assertThrows(IllegalStateException.class,
                () -> pedido.marcarListo("1234", LocalDateTime.now()));
    }
}
