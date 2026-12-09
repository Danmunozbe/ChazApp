package com.ChazApp.ChazApp.presentacion.api;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record LoginCompradorRequest(
        @NotBlank(message = "Escribe tu correo.")
        @Email(message = "El correo no es válido.")
        @Pattern(regexp = "(?i).+@unal\\.edu\\.co",
                message = "Debes usar un correo institucional @unal.edu.co.")
        @Size(max = 120, message = "El correo es demasiado largo.")
        String correo,
        @NotBlank(message = "Escribe tu contraseña.")
        @Size(max = 100, message = "La contraseña es demasiado larga.")
        String password) {
}
