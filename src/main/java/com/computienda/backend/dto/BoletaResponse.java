package com.computienda.backend.dto;

import com.computienda.backend.model.Boleta;

import java.time.Instant;
import java.util.List;

public record BoletaResponse(
        Long id,
        Instant fecha,
        String estado,
        Long usuarioId,
        String clienteNombre,
        String clienteCorreo,
        Integer subtotal,
        Integer descuento,
        String cuponCodigo,
        Integer total,
        List<DetalleBoletaResponse> detalles) {

    public static BoletaResponse desde(Boleta b) {
        String nombre = null;
        if (b.getUsuario() != null) {
            nombre = b.getUsuario().getNombre();
            if (b.getUsuario().getApellidos() != null && !b.getUsuario().getApellidos().isBlank()) {
                nombre = nombre + " " + b.getUsuario().getApellidos();
            }
        }
        return new BoletaResponse(
                b.getId(),
                b.getFecha(),
                b.getEstado(),
                b.getUsuario() != null ? b.getUsuario().getId() : null,
                nombre,
                b.getUsuario() != null ? b.getUsuario().getCorreo() : null,
                b.getSubtotal(),
                b.getDescuento(),
                b.getCuponCodigo(),
                b.getTotal(),
                b.getDetalles().stream().map(DetalleBoletaResponse::desde).toList());
    }
}
