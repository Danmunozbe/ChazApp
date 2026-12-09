package com.ChazApp.ChazApp.presentacion.seguridad;

import java.io.Serializable;

/** Identidad mínima del comprador almacenada en la sesión HTTP. */
public record CompradorPrincipal(Long compradorId, String email, String nombreCompleto)
        implements Serializable {
}
