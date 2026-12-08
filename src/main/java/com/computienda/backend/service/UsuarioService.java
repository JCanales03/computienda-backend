package com.computienda.backend.service;

import com.computienda.backend.dto.UsuarioRequest;
import com.computienda.backend.dto.UsuarioResponse;
import com.computienda.backend.exception.ConflictoException;
import com.computienda.backend.exception.RecursoNoEncontradoException;
import com.computienda.backend.exception.ReglaNegocioException;
import com.computienda.backend.model.Rol;
import com.computienda.backend.model.Usuario;
import com.computienda.backend.repository.BoletaRepository;
import com.computienda.backend.repository.UsuarioRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;

/** Mantenedor de usuarios (solo Administrador). */
@Service
@Transactional(readOnly = true)
public class UsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final BoletaRepository boletaRepository;
    private final PasswordEncoder passwordEncoder;

    public UsuarioService(UsuarioRepository usuarioRepository, BoletaRepository boletaRepository,
                          PasswordEncoder passwordEncoder) {
        this.usuarioRepository = usuarioRepository;
        this.boletaRepository = boletaRepository;
        this.passwordEncoder = passwordEncoder;
    }

    public List<UsuarioResponse> listar() {
        return usuarioRepository.findAll().stream()
                .sorted((a, b) -> Long.compare(b.getId(), a.getId()))
                .map(UsuarioResponse::desde)
                .toList();
    }

    public UsuarioResponse obtener(Long id) {
        return UsuarioResponse.desde(buscar(id));
    }

    @Transactional
    public UsuarioResponse crear(UsuarioRequest request) {
        if (request.password() == null || request.password().isBlank()) {
            throw new ReglaNegocioException("La contraseña es obligatoria al crear un usuario.");
        }
        String correo = request.correo().trim().toLowerCase(Locale.ROOT);
        String run = request.run().trim().toUpperCase(Locale.ROOT);
        if (usuarioRepository.existsByCorreoIgnoreCase(correo)) {
            throw new ConflictoException("Ya existe un usuario con ese correo.");
        }
        if (usuarioRepository.existsByRun(run)) {
            throw new ConflictoException("Ya existe un usuario con ese RUN.");
        }

        Usuario usuario = new Usuario();
        aplicarDatos(usuario, request, correo, run);
        usuario.setPassword(passwordEncoder.encode(request.password()));
        return UsuarioResponse.desde(usuarioRepository.save(usuario));
    }

    @Transactional
    public UsuarioResponse actualizar(Long id, UsuarioRequest request) {
        Usuario usuario = buscar(id);
        String correo = request.correo().trim().toLowerCase(Locale.ROOT);
        String run = request.run().trim().toUpperCase(Locale.ROOT);
        if (usuarioRepository.existsByCorreoIgnoreCaseAndIdNot(correo, id)) {
            throw new ConflictoException("Ya existe otro usuario con ese correo.");
        }
        if (usuarioRepository.existsByRunAndIdNot(run, id)) {
            throw new ConflictoException("Ya existe otro usuario con ese RUN.");
        }

        // No se puede dejar el sistema sin administradores
        boolean eraAdmin = Rol.ADMINISTRADOR.equals(Rol.normalizar(usuario.getRol()));
        boolean seguiraSiendoAdmin = Rol.ADMINISTRADOR.equals(Rol.normalizar(request.rol()));
        if (eraAdmin && !seguiraSiendoAdmin && usuarioRepository.countByRol(Rol.ADMINISTRADOR) <= 1) {
            throw new ReglaNegocioException("No puedes quitar el rol al único Administrador del sistema.");
        }

        aplicarDatos(usuario, request, correo, run);
        if (request.password() != null && !request.password().isBlank()) {
            usuario.setPassword(passwordEncoder.encode(request.password()));
        }
        return UsuarioResponse.desde(usuarioRepository.save(usuario));
    }

    /**
     * @param correoActual correo del administrador que realiza la accion (viene del token JWT)
     */
    @Transactional
    public void eliminar(Long id, String correoActual) {
        Usuario usuario = buscar(id);
        if (usuario.getCorreo().equalsIgnoreCase(correoActual)) {
            throw new ReglaNegocioException("No puedes eliminar tu propia cuenta de Administrador activa.");
        }
        if (boletaRepository.existsByUsuarioId(id)) {
            throw new ConflictoException("No se puede eliminar: el usuario tiene compras (boletas) asociadas.");
        }
        usuarioRepository.delete(usuario);
    }

    private Usuario buscar(Long id) {
        return usuarioRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("Usuario no encontrado."));
    }

    private void aplicarDatos(Usuario usuario, UsuarioRequest request, String correo, String run) {
        usuario.setRun(run);
        usuario.setNombre(request.nombre().trim());
        usuario.setApellidos(request.apellidos().trim());
        usuario.setCorreo(correo);
        usuario.setRol(Rol.normalizar(request.rol()));
        usuario.setRegion(vacioANulo(request.region()));
        usuario.setComuna(vacioANulo(request.comuna()));
        usuario.setTelefono(vacioANulo(request.telefono()));
        usuario.setDireccion(vacioANulo(request.direccion()));
    }

    private static String vacioANulo(String valor) {
        return (valor == null || valor.isBlank()) ? null : valor.trim();
    }
}
