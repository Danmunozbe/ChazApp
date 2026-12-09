package com.ChazApp.ChazApp.presentacion.api;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record RegistroCompradorRequest(
        @NotBlank(message = "Escribe tu correo.")
        @Email(message = "El correo no es válido.")
        @Pattern(regexp = "(?i).+@unal\\.edu\\.co",
                message = "Debes usar un correo institucional @unal.edu.co.")
        @Size(max = 120, message = "El correo es demasiado largo.")
        String correo,
        @NotBlank(message = "Crea una contraseña.")
        @Size(min = 6, max = 100, message = "La contraseña debe tener entre 6 y 100 caracteres.")
        String password,
        @NotBlank(message = "Escribe tu nombre completo.")
        @Size(max = 120, message = "El nombre es demasiado largo.")
        String nombre,
        @Size(max = 30, message = "El teléfono es demasiado largo.")
        String telefono,
        @Size(max = 120, message = "La carrera es demasiado larga.")
        String carrera) {
}
