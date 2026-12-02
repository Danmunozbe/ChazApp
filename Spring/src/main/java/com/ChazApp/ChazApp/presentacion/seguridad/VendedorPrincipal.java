package com.ChazApp.ChazApp.presentacion.seguridad;

import java.io.Serializable;

/** Identidad mínima del vendedor almacenada en la sesión HTTP. */
public record VendedorPrincipal(Long vendedorId, Long chazaId, String usuario, String chazaNombre)
        implements Serializable {
}
