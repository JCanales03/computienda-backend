package com.computienda.backend.dto;

import com.computienda.backend.model.DetalleBoleta;

public record DetalleBoletaResponse(
        Long id,
        Long productoId,
        String codigo,
        String nombre,
        Integer cantidad,
        Integer precioUnitario,
        Integer subtotal) {

    public static DetalleBoletaResponse desde(DetalleBoleta d) {
        return new DetalleBoletaResponse(
                d.getId(),
                d.getProducto().getId(),
                d.getProducto().getCodigo(),
                d.getProducto().getNombre(),
                d.getCantidad(),
                d.getPrecioUnitario(),
                d.getSubtotal());
    }
}
