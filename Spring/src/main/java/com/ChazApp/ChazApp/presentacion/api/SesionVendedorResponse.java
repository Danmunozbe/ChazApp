package com.ChazApp.ChazApp.presentacion.api;

public record SesionVendedorResponse(
        boolean autenticado,
        Long chazaId,
        String usuario,
        String chazaNombre) {

    public static SesionVendedorResponse anonima() {
        return new SesionVendedorResponse(false, null, null, null);
    }
}
