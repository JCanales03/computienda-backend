package com.computienda.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Alta / edicion de usuarios por el Administrador (puede asignar rol).
 * La contrasena es obligatoria al crear y opcional al editar (si viene vacia se conserva la actual).
 */
public record UsuarioRequest(
        @NotBlank(message = "El RUN es obligatorio.")
        @Pattern(regexp = "^[0-9]{6,8}[0-9Kk]$", message = "RUN inválido (sin puntos ni guion, ej: 19011022K).")
        String run,

        @NotBlank(message = "El nombre es obligatorio.")
        @Size(max = 100, message = "El nombre no puede superar los 100 caracteres.")
        String nombre,

        @NotBlank(message = "Los apellidos son obligatorios.")
        @Size(max = 100, message = "Los apellidos no pueden superar los 100 caracteres.")
        String apellidos,

        @NotBlank(message = "El correo es obligatorio.")
        @Size(max = 100, message = "El correo no puede superar los 100 caracteres.")
        @Pattern(regexp = "(?i)^[A-Za-z0-9._%+-]+@(duoc\\.cl|profesor\\.duoc\\.cl|gmail\\.com|computienda\\.cl)$",
                message = "Solo se permiten correos @duoc.cl, @profesor.duoc.cl, @gmail.com o @computienda.cl.")
        String correo,

        @Size(min = 4, max = 10, message = "La contraseña debe tener entre 4 y 10 caracteres.")
        String password,

        @NotBlank(message = "El rol es obligatorio.")
        @Pattern(regexp = "^(Administrador|Vendedor|Cliente)$", message = "Rol inválido (Administrador, Vendedor o Cliente).")
        String rol,

        @Size(max = 100) String region,
        @Size(max = 100) String comuna,
        @Size(max = 20, message = "El teléfono no puede superar los 20 caracteres.") String telefono,
        @Size(max = 300, message = "La dirección no puede superar los 300 caracteres.") String direccion) {
}
