package com.computienda.backend.controller;

import com.computienda.backend.dto.CuponResponse;
import com.computienda.backend.exception.RecursoNoEncontradoException;
import com.computienda.backend.service.CuponService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Locale;

@RestController
@RequestMapping("/api/v1/cupones")
@Tag(name = "Cupones", description = "Consulta pública de cupones de descuento")
public class CuponController {

    private final CuponService cuponService;

    public CuponController(CuponService cuponService) {
        this.cuponService = cuponService;
    }

    @GetMapping("/{codigo}")
    @Operation(summary = "Consultar un cupón", description = "Devuelve el porcentaje de descuento o 404 si el cupón no existe.")
    public ResponseEntity<CuponResponse> obtener(@PathVariable String codigo) {
        int porcentaje = cuponService.porcentaje(codigo)
                .orElseThrow(() -> new RecursoNoEncontradoException("El cupón ingresado no es válido."));
        return ResponseEntity.ok(new CuponResponse(codigo.trim().toUpperCase(Locale.ROOT), porcentaje));
    }
}
