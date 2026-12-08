package com.computienda.backend.exception;

/** Correo o contrasena incorrectos. HTTP 401. No indica cual de los dos fallo (evita enumerar usuarios). */
public class CredencialesInvalidasException extends RuntimeException {
    public CredencialesInvalidasException() {
        super("Credenciales incorrectas.");
    }
}
