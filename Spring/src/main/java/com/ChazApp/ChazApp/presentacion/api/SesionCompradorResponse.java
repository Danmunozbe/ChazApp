package com.ChazApp.ChazApp.presentacion.api;

public record SesionCompradorResponse(
        boolean autenticado,
        String email,
        String nombreCompleto) {

    public static SesionCompradorResponse anonima() {
        return new SesionCompradorResponse(false, null, null);
    }
}
