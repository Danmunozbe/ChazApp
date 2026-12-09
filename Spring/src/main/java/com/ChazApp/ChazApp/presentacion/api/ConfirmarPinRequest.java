package com.ChazApp.ChazApp.presentacion.api;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record ConfirmarPinRequest(
        @NotBlank(message = "Escribe tu correo.")
        @Email(message = "El correo no es válido.")
        @Pattern(regexp = "(?i).+@unal\\.edu\\.co",
                message = "Debes usar un correo institucional @unal.edu.co.")
        @Size(max = 120, message = "El correo es demasiado largo.")
        String correo,
        @NotBlank(message = "Escribe el código.")
        @Pattern(regexp = "\\d{6}", message = "El código tiene 6 dígitos.")
        String pin) {
}
