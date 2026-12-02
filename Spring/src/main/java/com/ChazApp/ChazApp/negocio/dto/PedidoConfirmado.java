package com.ChazApp.ChazApp.negocio.dto;

import java.time.LocalDateTime;
import java.util.List;

/** Pedido registrado en la cola de la chaza (CU-01) y token privado para seguirlo desde el navegador comprador. */
public record PedidoConfirmado(
        Long id,
        Long chazaId,
        String chazaNombre,
        String nombreEstudiante,
        LocalDateTime fechaHora,
        String estado,
        String tokenSeguimiento,
        List<ItemConfirmado> items,
        int total) {

    public record ItemConfirmado(String producto, int cantidad, int precioUnitario, int subtotal) {
    }
}