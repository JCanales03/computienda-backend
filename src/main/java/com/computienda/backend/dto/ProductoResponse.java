package com.computienda.backend.dto;

import com.computienda.backend.model.Producto;

/** "categoria" lleva el nombre (lo usa el catalogo del frontend) y "categoriaId" el identificador. */
public record ProductoResponse(
        Long id,
        String codigo,
        String nombre,
        String descripcion,
        Integer precio,
        Integer stock,
        Integer stockCritico,
        String imagen,
        Long categoriaId,
        String categoria) {

    public static ProductoResponse desde(Producto p) {
        return new ProductoResponse(
                p.getId(),
                p.getCodigo(),
                p.getNombre(),
                p.getDescripcion(),
                p.getPrecio(),
                p.getStock(),
                p.getStockCritico(),
                p.getImagen(),
                p.getCategoria() != null ? p.getCategoria().getId() : null,
                p.getCategoria() != null ? p.getCategoria().getNombre() : null);
    }
}
