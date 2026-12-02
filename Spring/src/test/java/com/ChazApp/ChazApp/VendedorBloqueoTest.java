package com.ChazApp.ChazApp;

import com.ChazApp.ChazApp.persistencia.entidad.Vendedor;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class VendedorBloqueoTest {

    @Test
    void bloqueaAlQuintoFalloDurante67Segundos() {
        LocalDateTime ahora = LocalDateTime.of(2026, 1, 1, 10, 0);
        Vendedor vendedor = new Vendedor(null, "usuario", "hash");

        for (int i = 0; i < 4; i++) vendedor.registrarFallo(ahora, 5, 67);
        assertFalse(vendedor.estaBloqueado(ahora));

        vendedor.registrarFallo(ahora, 5, 67);
        assertTrue(vendedor.estaBloqueado(ahora));
        assertEquals(67, vendedor.segundosRestantes(ahora));
        assertFalse(vendedor.estaBloqueado(ahora.plusSeconds(67)));
    }

    @Test
    void unAccesoCorrectoLimpiaLosFallos() {
        Vendedor vendedor = new Vendedor(null, "usuario", "hash");
        vendedor.registrarFallo(LocalDateTime.now(), 5, 67);
        vendedor.registrarExito();
        assertEquals(0, vendedor.getIntentosFallidos());
        assertNull(vendedor.getBloqueadoHasta());
    }
}
