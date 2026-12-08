package com.computienda.backend.service;

import com.computienda.backend.dto.AuthResponse;
import com.computienda.backend.dto.LoginRequest;
import com.computienda.backend.dto.RegistroRequest;
import com.computienda.backend.dto.UsuarioResponse;
import com.computienda.backend.exception.ConflictoException;
import com.computienda.backend.exception.CredencialesInvalidasException;
import com.computienda.backend.exception.RecursoNoEncontradoException;
import com.computienda.backend.model.Rol;
import com.computienda.backend.model.Usuario;
import com.computienda.backend.repository.UsuarioRepository;
import com.computienda.backend.security.JwtService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Locale;

/** Autenticacion: login (genera JWT), registro publico de clientes y consulta del perfil. */
@Service
public class AuthService {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(UsuarioRepository usuarioRepository, PasswordEncoder passwordEncoder, JwtService jwtService) {
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    @Transactional
    public AuthResponse login(LoginRequest request) {
        String correo = request.correo().trim().toLowerCase(Locale.ROOT);
        Usuario usuario = usuarioRepository.findByCorreoIgnoreCase(correo)
                .orElseThrow(CredencialesInvalidasException::new);

        if (!passwordCoincide(usuario, request.password())) {
            throw new CredencialesInvalidasException();
        }

        String token = jwtService.generarToken(usuario);
        return new AuthResponse(token, "Bearer", jwtService.getExpiracionSegundos(), UsuarioResponse.desde(usuario));
    }

    @Transactional
    public UsuarioResponse registrar(RegistroRequest request) {
        String correo = request.correo().trim().toLowerCase(Locale.ROOT);
        if (usuarioRepository.existsByCorreoIgnoreCase(correo)) {
            throw new ConflictoException("Ya existe un usuario registrado con ese correo.");
        }
        String run = normalizarRun(request.run());
        if (run != null && usuarioRepository.existsByRun(run)) {
            throw new ConflictoException("Ya existe un usuario registrado con ese RUN.");
        }

        Usuario usuario = new Usuario();
        usuario.setNombre(request.nombre().trim());
        usuario.setApellidos(vacioANulo(request.apellidos()));
        usuario.setCorreo(correo);
        usuario.setPassword(passwordEncoder.encode(request.password()));
        usuario.setRun(run);
        usuario.setTelefono(vacioANulo(request.telefono()));
        usuario.setRegion(vacioANulo(request.region()));
        usuario.setComuna(vacioANulo(request.comuna()));
        usuario.setDireccion(vacioANulo(request.direccion()));
        usuario.setRol(Rol.CLIENTE); // el registro publico NUNCA puede crear administradores ni vendedores

        return UsuarioResponse.desde(usuarioRepository.save(usuario));
    }

    @Transactional(readOnly = true)
    public UsuarioResponse perfil(String correo) {
        return usuarioRepository.findByCorreoIgnoreCase(correo)
                .map(UsuarioResponse::desde)
                .orElseThrow(() -> new RecursoNoEncontradoException("Usuario no encontrado."));
    }

    /**
     * Compara la contrasena ingresada con la guardada.
     * - Si esta guardada como hash BCrypt, se compara con el encoder.
     * - Migracion: las cuentas creadas antes de este backend tienen la clave en texto plano.
     *   Si coincide, se re-guarda automaticamente como hash BCrypt.
     */
    private boolean passwordCoincide(Usuario usuario, String ingresada) {
        String guardada = usuario.getPassword();
        if (guardada == null || ingresada == null) {
            return false;
        }
        if (esHashBcrypt(guardada)) {
            return passwordEncoder.matches(ingresada, guardada);
        }
        boolean coincide = MessageDigest.isEqual(
                guardada.getBytes(StandardCharsets.UTF_8), ingresada.getBytes(StandardCharsets.UTF_8));
        if (coincide) {
            usuario.setPassword(passwordEncoder.encode(ingresada));
            usuarioRepository.save(usuario);
        }
        return coincide;
    }

    static boolean esHashBcrypt(String valor) {
        return valor.startsWith("$2a$") || valor.startsWith("$2b$") || valor.startsWith("$2y$");
    }

    private static String normalizarRun(String run) {
        if (run == null || run.isBlank()) {
            return null;
        }
        return run.trim().toUpperCase(Locale.ROOT);
    }

    private static String vacioANulo(String valor) {
        return (valor == null || valor.isBlank()) ? null : valor.trim();
    }
}
