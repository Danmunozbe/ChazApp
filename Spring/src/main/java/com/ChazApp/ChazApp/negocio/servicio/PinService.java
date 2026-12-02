package com.ChazApp.ChazApp.negocio.servicio;

import com.ChazApp.ChazApp.negocio.excepcion.PedidoInvalidoException;
import com.ChazApp.ChazApp.persistencia.repositorio.PedidoRepository;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;

/** Genera PIN numéricos de cuatro dígitos que no estén en uso. */
@Service
public class PinService {

    private static final int ESPACIO_PIN = 10_000;
    private final PedidoRepository pedidoRepository;
    private final SecureRandom random = new SecureRandom();

    public PinService(PedidoRepository pedidoRepository) {
        this.pedidoRepository = pedidoRepository;
    }

    public String generarPinUnico() {
        for (int intento = 0; intento < ESPACIO_PIN; intento++) {
            String pin = String.format("%04d", random.nextInt(ESPACIO_PIN));
            if (!pedidoRepository.existsByPin(pin)) return pin;
        }
        throw new PedidoInvalidoException("No hay PIN disponibles en este momento.");
    }
}
