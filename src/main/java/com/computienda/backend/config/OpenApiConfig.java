package com.computienda.backend.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import org.springframework.context.annotation.Configuration;

/**
 * Documentacion Swagger/OpenAPI. Swagger UI: http://localhost:8080/swagger-ui.html
 * Para probar endpoints protegidos: POST /api/v1/auth/login -> copiar el token -> boton "Authorize".
 */
@Configuration
@OpenAPIDefinition(info = @Info(
        title = "API La CompuTienda",
        version = "v1",
        description = "API REST de la tienda online La CompuTienda: catálogo, usuarios con roles "
                + "(Administrador, Vendedor, Cliente), boletas y autenticación con JWT."))
@SecurityScheme(
        name = "bearerAuth",
        type = SecuritySchemeType.HTTP,
        scheme = "bearer",
        bearerFormat = "JWT",
        description = "Pega aquí el token que devuelve POST /api/v1/auth/login (sin la palabra Bearer).")
public class OpenApiConfig {
}
