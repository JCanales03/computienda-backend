package com.computienda.backend.service;

import com.computienda.backend.exception.ReglaNegocioException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CuponServiceTest {

    private final CuponService cuponService = new CuponService();

    @Test
    void cuponValidoDevuelveSuPorcentajeSinImportarMayusculas() {
        assertEquals(10, cuponService.validar("tech10"));
        assertEquals(20, cuponService.validar(" COMPU20 "));
        assertEquals(5, cuponService.validar("Bienvenido"));
    }

    @Test
    void cuponInexistenteLanzaReglaDeNegocio() {
        assertThrows(ReglaNegocioException.class, () -> cuponService.validar("NO-EXISTE"));
        assertTrue(cuponService.porcentaje(null).isEmpty());
        assertTrue(cuponService.porcentaje("  ").isEmpty());
    }

    @Test
    void calculaDescuentoRedondeado() {
        assertEquals(10000, cuponService.calcularDescuento(100000, 10));
        assertEquals(0, cuponService.calcularDescuento(100000, 0));
        assertEquals(5, cuponService.calcularDescuento(99, 5)); // 4,95 -> 5
    }
}
