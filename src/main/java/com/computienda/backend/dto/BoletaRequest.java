package com.computienda.backend.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.util.List;

/** Compra: lista de productos con cantidades y, opcionalmente, un codigo de cupon. */
public record BoletaRequest(
        @NotEmpty(message = "La compra debe incluir al menos un producto.")
        @Valid
        List<ItemBoletaRequest> items,

        @Size(max = 30, message = "El código de cupón es demasiado largo.")
        String cuponCodigo) {
}
