package com.computienda.backend.exception;

/** La operacion choca con datos existentes (codigo/correo duplicado, registro con dependencias). HTTP 409. */
public class ConflictoException extends RuntimeException {
    public ConflictoException(String mensaje) {
        super(mensaje);
    }
}
