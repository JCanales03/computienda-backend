package com.computienda.backend.controller;

import com.computienda.backend.dto.BoletaRequest;
import com.computienda.backend.dto.BoletaResponse;
import com.computienda.backend.service.BoletaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/boletas")
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "Boletas (órdenes)", description = "Compras de la tienda. Listado completo: Administrador y Vendedor.")
public class BoletaController {

    private final BoletaService boletaService;

    public BoletaController(BoletaService boletaService) {
        this.boletaService = boletaService;
    }

    @PostMapping
    @Operation(summary = "Emitir una compra (Cliente o Administrador)",
            description = "Descuenta el stock, aplica el cupón (si se envía) y calcula los totales en el servidor.")
    public ResponseEntity<BoletaResponse> crear(@Valid @RequestBody BoletaRequest request, Authentication authentication) {
        return ResponseEntity.status(HttpStatus.CREATED).body(boletaService.crear(authentication.getName(), request));
    }

    @GetMapping
    @Operation(summary = "Listar todas las boletas (Administrador y Vendedor)")
    public ResponseEntity<List<BoletaResponse>> listar() {
        return ResponseEntity.ok(boletaService.listar());
    }

    @GetMapping("/mis-compras")
    @Operation(summary = "Listar las boletas del usuario autenticado")
    public ResponseEntity<List<BoletaResponse>> misCompras(Authentication authentication) {
        return ResponseEntity.ok(boletaService.listarDeUsuario(authentication.getName()));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Detalle de una boleta", description = "El Cliente solo puede ver sus propias boletas.")
    public ResponseEntity<BoletaResponse> obtener(@PathVariable Long id, Authentication authentication) {
        return ResponseEntity.ok(boletaService.obtener(id, authentication.getName()));
    }

    @PutMapping("/{id}/anular")
    @Operation(summary = "Anular una boleta (Administrador)", description = "Cambia el estado a ANULADA y devuelve el stock.")
    public ResponseEntity<BoletaResponse> anular(@PathVariable Long id) {
        return ResponseEntity.ok(boletaService.anular(id));
    }
}
