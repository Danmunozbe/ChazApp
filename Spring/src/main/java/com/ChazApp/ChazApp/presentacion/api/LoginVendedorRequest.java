package com.ChazApp.ChazApp.presentacion.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record LoginVendedorRequest(
        @NotBlank(message = "Escribe el usuario.")
        @Size(max = 80, message = "El usuario es demasiado largo.")
        String usuario,
        @NotBlank(message = "Escribe la contraseña.")
        @Size(max = 100, message = "La contraseña es demasiado larga.")
        String password) {
}
