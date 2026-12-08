package com.computienda.backend.controller;

import com.computienda.backend.dto.ContactoRequest;
import com.computienda.backend.dto.ContactoResponse;
import com.computienda.backend.service.ContactoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/contactos")
@Tag(name = "Contacto", description = "Formulario de contacto (envío público, lectura solo Administrador)")
public class ContactoController {

    private final ContactoService contactoService;

    public ContactoController(ContactoService contactoService) {
        this.contactoService = contactoService;
    }

    @PostMapping
    @Operation(summary = "Enviar mensaje de contacto (público)")
    public ResponseEntity<ContactoResponse> enviar(@Valid @RequestBody ContactoRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(contactoService.guardar(request));
    }

    @GetMapping
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Listar mensajes recibidos (Administrador)")
    public ResponseEntity<List<ContactoResponse>> listar() {
        return ResponseEntity.ok(contactoService.listar());
    }
}
