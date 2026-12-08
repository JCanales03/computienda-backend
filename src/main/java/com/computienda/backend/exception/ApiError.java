package com.computienda.backend.exception;

import java.time.Instant;
import java.util.Map;

/** Cuerpo JSON uniforme para todos los errores de la API. */
public record ApiError(
        Instant timestamp,
        int status,
        String error,
        String message,
        Map<String, String> errores) {
}
