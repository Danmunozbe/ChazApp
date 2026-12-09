package com.ChazApp.ChazApp.negocio.dto;

/** Datos mínimos que se guardan en la sesión autenticada del comprador. */
public record CompradorAutenticado(Long compradorId, String email, String nombreCompleto) {
}
