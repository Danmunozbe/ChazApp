package com.ChazApp.ChazApp.negocio.dto;

import java.time.LocalDateTime;
import java.util.List;

/** Estado que puede consultar el comprador usando un token no predecible. */
public record SeguimientoPedido(
        Long id,
        String chazaNombre,
        String estado,
        String estadoCodigo,
        String pin,
        LocalDateTime fechaHora,
        LocalDateTime fechaEntrega,
        List<ItemSeguimiento> items) {

    public record ItemSeguimiento(String producto, int cantidad) {
    }
}
