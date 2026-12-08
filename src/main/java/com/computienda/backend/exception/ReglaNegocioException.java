package com.computienda.backend.exception;

/** Se incumple una regla de negocio (stock insuficiente, cupon invalido, etc.). HTTP 400. */
public class ReglaNegocioException extends RuntimeException {
    public ReglaNegocioException(String mensaje) {
        super(mensaje);
    }
}
