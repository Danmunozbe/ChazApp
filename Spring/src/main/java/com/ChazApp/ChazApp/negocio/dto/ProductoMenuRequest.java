package com.ChazApp.ChazApp.negocio.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ProductoMenuRequest(
        @NotBlank(message = "El nombre del producto es obligatorio.")
        @Size(max = 100, message = "El nombre no puede superar 100 caracteres.")
        String nombre,
        @Size(max = 500, message = "La descripción no puede superar 500 caracteres.")
        String descripcion,
        @NotNull(message = "El precio es obligatorio.")
        @Min(value = 0, message = "El precio no puede ser negativo.")
        @Max(value = 1_000_000, message = "El precio es demasiado alto.")
        Integer precio,
        @NotNull(message = "Selecciona una categoría.")
        Long categoriaId) {
}
