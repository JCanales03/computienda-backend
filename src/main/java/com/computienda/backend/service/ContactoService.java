package com.computienda.backend.service;

import com.computienda.backend.dto.ContactoRequest;
import com.computienda.backend.dto.ContactoResponse;
import com.computienda.backend.model.Contacto;
import com.computienda.backend.repository.ContactoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Locale;

@Service
@Transactional(readOnly = true)
public class ContactoService {

    private final ContactoRepository contactoRepository;

    public ContactoService(ContactoRepository contactoRepository) {
        this.contactoRepository = contactoRepository;
    }

    @Transactional
    public ContactoResponse guardar(ContactoRequest request) {
        Contacto contacto = new Contacto();
        contacto.setNombre(request.nombre().trim());
        contacto.setCorreo(request.correo().trim().toLowerCase(Locale.ROOT));
        contacto.setMensaje(request.mensaje().trim());
        contacto.setFecha(Instant.now());
        return ContactoResponse.desde(contactoRepository.save(contacto));
    }

    public List<ContactoResponse> listar() {
        return contactoRepository.findAllByOrderByFechaDesc().stream()
                .map(ContactoResponse::desde)
                .toList();
    }
}
