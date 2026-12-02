package com.ChazApp.ChazApp.negocio.dto;

/** Datos mínimos que se guardan en la sesión autenticada del vendedor. */
public record VendedorAutenticado(Long vendedorId, Long chazaId, String usuario, String chazaNombre) {
}
