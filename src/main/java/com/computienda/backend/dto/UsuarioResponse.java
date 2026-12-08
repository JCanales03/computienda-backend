package com.computienda.backend.dto;

import com.computienda.backend.model.Rol;
import com.computienda.backend.model.Usuario;

/** Datos publicos de un usuario. Jamas incluye la contrasena. */
public record UsuarioResponse(
        Long id,
        String run,
        String nombre,
        String apellidos,
        String correo,
        String rol,
        String telefono,
        String region,
        String comuna,
        String direccion) {

    public static UsuarioResponse desde(Usuario u) {
        return new UsuarioResponse(
                u.getId(),
                u.getRun(),
                u.getNombre(),
                u.getApellidos(),
                u.getCorreo(),
                Rol.normalizar(u.getRol()),
                u.getTelefono(),
                u.getRegion(),
                u.getComuna(),
                u.getDireccion());
    }
}
