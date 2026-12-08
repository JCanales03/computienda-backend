package com.computienda.backend.exception;

/** El usuario autenticado no tiene permiso sobre el recurso (ej: un cliente intenta ver la boleta de otro). HTTP 403. */
public class AccesoDenegadoException extends RuntimeException {
    public AccesoDenegadoException(String mensaje) {
        super(mensaje);
    }
}
