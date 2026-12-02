package com.ChazApp.ChazApp.persistencia.entidad;

import com.ChazApp.ChazApp.TestDataFactory;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Pruebas Unitarias - Máquina de estados EstadoPedido y Pedido")
class EstadoPedidoTest {

    @Test
    @DisplayName("Transiciones válidas avanzan sin saltos: RECIBIDO -> EN_PREPARACION -> LISTO")
    void transicionesValidas_Exito() {
        assertEquals(EstadoPedido.EN_PREPARACION, EstadoPedido.RECIBIDO.siguiente());
        assertEquals(EstadoPedido.LISTO, EstadoPedido.EN_PREPARACION.siguiente());
        assertNull(EstadoPedido.LISTO.siguiente());

        assertTrue(EstadoPedido.RECIBIDO.esPendiente());
        assertTrue(EstadoPedido.EN_PREPARACION.esPendiente());
        assertFalse(EstadoPedido.LISTO.esPendiente());
    }

    @Test
    @DisplayName("puedeAvanzarA() rechaza saltos inválidos y valores null incluso en estado LISTO")
    void puedeAvanzarA_RechazaSaltosYNull() {
        assertFalse(EstadoPedido.RECIBIDO.puedeAvanzarA(EstadoPedido.LISTO));
        assertFalse(EstadoPedido.RECIBIDO.puedeAvanzarA(EstadoPedido.RECIBIDO));
        assertFalse(EstadoPedido.RECIBIDO.puedeAvanzarA(null));
        assertFalse(EstadoPedido.LISTO.puedeAvanzarA(null));
    }

    @Test
    @DisplayName("Pedido.cambiarEstado() aplica transiciones válidas y rechaza saltos o null")
    void pedidoCambiarEstado() {
        Chaza chaza = TestDataFactory.chaza(1L, "Burritos UNAL", true);
        Pedido pedido = new Pedido(chaza, "Ana", LocalDateTime.now());

        assertEquals(EstadoPedido.RECIBIDO, pedido.getEstado());
        pedido.cambiarEstado(EstadoPedido.EN_PREPARACION);
        assertEquals(EstadoPedido.EN_PREPARACION, pedido.getEstado());

        assertThrows(IllegalStateException.class, () -> pedido.cambiarEstado(EstadoPedido.RECIBIDO));
        pedido.cambiarEstado(EstadoPedido.LISTO);
        assertEquals(EstadoPedido.LISTO, pedido.getEstado());

        assertThrows(IllegalStateException.class, () -> pedido.cambiarEstado(null));
    }
}
