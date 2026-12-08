package com.computienda.backend.service;

import com.computienda.backend.exception.ReglaNegocioException;
import org.springframework.stereotype.Service;

import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/**
 * Cupones de descuento vigentes. Es la unica fuente de verdad: el frontend consulta
 * GET /api/v1/cupones/{codigo} y el backend vuelve a validar al emitir la boleta.
 */
@Service
public class CuponService {

    private static final Map<String, Integer> CUPONES = Map.of(
            "TECH10", 10,
            "COMPU20", 20,
            "BIENVENIDO", 5);

    /** Porcentaje de descuento del cupon, o vacio si el codigo no existe. */
    public Optional<Integer> porcentaje(String codigo) {
        if (codigo == null || codigo.isBlank()) {
            return Optional.empty();
        }
        return Optional.ofNullable(CUPONES.get(codigo.trim().toUpperCase(Locale.ROOT)));
    }

    /** Igual que porcentaje() pero lanza una regla de negocio si el cupon no es valido. */
    public int validar(String codigo) {
        return porcentaje(codigo).orElseThrow(() -> new ReglaNegocioException("El cupón ingresado no es válido."));
    }

    /** Descuento en pesos (redondeado al peso mas cercano). */
    public int calcularDescuento(int subtotal, int porcentaje) {
        return (int) Math.round(subtotal * porcentaje / 100.0);
    }
}
