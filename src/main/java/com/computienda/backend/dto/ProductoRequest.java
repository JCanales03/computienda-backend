package com.computienda.backend.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ProductoRequest(
        @NotBlank(message = "El código es obligatorio.")
        @Size(min = 3, max = 30, message = "El código debe tener entre 3 y 30 caracteres.")
        String codigo,

        @NotBlank(message = "El nombre es obligatorio.")
        @Size(max = 100, message = "El nombre no puede superar los 100 caracteres.")
        String nombre,

        @Size(max = 500, message = "La descripción no puede superar los 500 caracteres.")
        String descripcion,

        @NotNull(message = "El precio es obligatorio.")
        @Min(value = 0, message = "El precio no puede ser negativo.")
        Integer precio,

        @NotNull(message = "El stock es obligatorio.")
        @Min(value = 0, message = "El stock no puede ser negativo.")
        Integer stock,

        @Min(value = 0, message = "El stock crítico no puede ser negativo.")
        Integer stockCritico,

        @Size(max = 500, message = "La URL de la imagen no puede superar los 500 caracteres.")
        String imagen,

        @NotNull(message = "La categoría es obligatoria.")
        Long categoriaId) {
}
