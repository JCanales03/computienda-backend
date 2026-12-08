package com.computienda.backend.dto;

/** Respuesta del login: token JWT + datos del usuario autenticado. */
public record AuthResponse(
        String token,
        String tipo,
        long expiraEnSegundos,
        UsuarioResponse usuario) {
}
