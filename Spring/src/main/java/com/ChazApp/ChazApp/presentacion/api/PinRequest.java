package com.ChazApp.ChazApp.presentacion.api;

import jakarta.validation.constraints.Pattern;

public record PinRequest(
        @Pattern(regexp = "\\d{4}", message = "El PIN debe tener exactamente 4 dígitos.")
        String pin) {
}
