package com.ChazApp.ChazApp;

import com.ChazApp.ChazApp.negocio.servicio.PinService;
import com.ChazApp.ChazApp.persistencia.entidad.Chaza;
import com.ChazApp.ChazApp.persistencia.entidad.Pedido;
import com.ChazApp.ChazApp.persistencia.repositorio.ChazaRepository;
import com.ChazApp.ChazApp.persistencia.repositorio.PedidoRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class PinUnicidadIntegrationTest {

    @Autowired PinService pinService;
    @Autowired PedidoRepository pedidoRepository;
    @Autowired ChazaRepository chazaRepository;

    @Test
    void genera500PinsNumericosDiferentes() {
        Chaza chaza = chazaRepository.findByNombreIgnoreCase("Burritos UNAL").orElseThrow();
        Set<String> pins = new HashSet<>();
        for (int i = 0; i < 500; i++) {
            Pedido pedido = new Pedido(chaza, "Estudiante " + i, LocalDateTime.now(), UUID.randomUUID().toString());
            pedido.iniciarPreparacion();
            String pin = pinService.generarPinUnico();
            pedido.marcarListo(pin, LocalDateTime.now());
            pedidoRepository.saveAndFlush(pedido);
            assertTrue(pin.matches("\\d{4}"));
            assertTrue(pins.add(pin), "PIN repetido: " + pin);
        }
        assertEquals(500, pins.size());
    }
}
