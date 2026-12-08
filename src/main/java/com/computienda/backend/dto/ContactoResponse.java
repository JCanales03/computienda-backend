package com.computienda.backend.dto;

import com.computienda.backend.model.Contacto;

import java.time.Instant;

public record ContactoResponse(Long id, String nombre, String correo, String mensaje, Instant fecha) {

    public static ContactoResponse desde(Contacto c) {
        return new ContactoResponse(c.getId(), c.getNombre(), c.getCorreo(), c.getMensaje(), c.getFecha());
    }
}
