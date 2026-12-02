package com.ChazApp.ChazApp.negocio.dto;

import java.util.List;

/** Pedido listo identificado por el PIN, sin revelar el PIN al vendedor. */
public record PedidoEntregaValidado(
        Long pedidoId,
        String nombreEstudiante,
        List<ItemEntrega> items,
        int total) {

    public record ItemEntrega(String producto, int cantidad) {
    }
}
