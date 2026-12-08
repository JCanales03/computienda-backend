package com.computienda.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Registro publico: siempre crea un usuario con rol Cliente (el rol NO se puede elegir). */
public record RegistroRequest(
        @NotBlank(message = "El nombre es obligatorio.")
        @Size(max = 100, message = "El nombre no puede superar los 100 caracteres.")
        String nombre,

        @Size(max = 100, message = "Los apellidos no pueden superar los 100 caracteres.")
        String apellidos,

        @NotBlank(message = "El correo es obligatorio.")
        @Size(max = 100, message = "El correo no puede superar los 100 caracteres.")
        @Pattern(regexp = "(?i)^[A-Za-z0-9._%+-]+@(duoc\\.cl|profesor\\.duoc\\.cl|gmail\\.com)$",
                message = "Solo se permiten correos @duoc.cl, @profesor.duoc.cl o @gmail.com.")
        String correo,

        @NotBlank(message = "La contraseña es obligatoria.")
        @Size(min = 4, max = 10, message = "La contraseña debe tener entre 4 y 10 caracteres.")
        String password,

        @Pattern(regexp = "^([0-9]{6,8}[0-9Kk])?$", message = "RUN inválido (sin puntos ni guion, ej: 19011022K).")
        String run,

        @Size(max = 20, message = "El teléfono no puede superar los 20 caracteres.")
        String telefono,

        @Size(max = 100) String region,
        @Size(max = 100) String comuna,
        @Size(max = 300) String direccion) {
}
