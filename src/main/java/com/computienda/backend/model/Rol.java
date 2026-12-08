package com.computienda.backend.model;

import java.util.Locale;

/**
 * Roles del sistema. Se guardan como texto en la columna "rol" de la tabla usuarios
 * con los mismos valores que ya usaba el frontend ("Administrador", "Vendedor", "Cliente").
 */
public final class Rol {

    public static final String ADMINISTRADOR = "Administrador";
    public static final String VENDEDOR = "Vendedor";
    public static final String CLIENTE = "Cliente";

    private Rol() {
    }

    /** Devuelve el nombre canonico del rol. Cualquier valor nulo o desconocido se trata como Cliente (minimo privilegio). */
    public static String normalizar(String rol) {
        if (rol == null) {
            return CLIENTE;
        }
        String valor = rol.trim();
        if (valor.equalsIgnoreCase(ADMINISTRADOR)) {
            return ADMINISTRADOR;
        }
        if (valor.equalsIgnoreCase(VENDEDOR)) {
            return VENDEDOR;
        }
        return CLIENTE;
    }

    /** Nombre usado por Spring Security: "ADMINISTRADOR" se convierte en la autoridad ROLE_ADMINISTRADOR. */
    public static String autoridad(String rol) {
        return normalizar(rol).toUpperCase(Locale.ROOT);
    }
}
