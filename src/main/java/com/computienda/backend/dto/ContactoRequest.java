package com.computienda.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record ContactoRequest(
        @NotBlank(message = "El nombre es obligatorio.")
        @Size(max = 100, message = "El nombre no puede exceder los 100 caracteres.")
        String nombre,

        @NotBlank(message = "El correo es obligatorio.")
        @Size(max = 100, message = "El correo no puede exceder los 100 caracteres.")
        @Pattern(regexp = "(?i)^[A-Za-z0-9._%+-]+@(duoc\\.cl|profesor\\.duoc\\.cl|gmail\\.com)$",
                message = "Solo se permiten correos @duoc.cl, @profesor.duoc.cl o @gmail.com.")
        String correo,

        @NotBlank(message = "El mensaje o comentario es obligatorio.")
        @Size(max = 500, message = "El comentario no puede exceder los 500 caracteres.")
        String mensaje) {
}
