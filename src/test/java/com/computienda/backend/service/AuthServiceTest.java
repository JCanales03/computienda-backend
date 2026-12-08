package com.computienda.backend.service;

import com.computienda.backend.dto.AuthResponse;
import com.computienda.backend.dto.LoginRequest;
import com.computienda.backend.dto.RegistroRequest;
import com.computienda.backend.dto.UsuarioResponse;
import com.computienda.backend.exception.ConflictoException;
import com.computienda.backend.exception.CredencialesInvalidasException;
import com.computienda.backend.model.Rol;
import com.computienda.backend.model.Usuario;
import com.computienda.backend.repository.UsuarioRepository;
import com.computienda.backend.security.JwtService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class AuthServiceTest {

    @Mock
    private UsuarioRepository usuarioRepository;
    @Mock
    private JwtService jwtService;

    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();
    private AuthService authService;

    @BeforeEach
    void setUp() {
        authService = new AuthService(usuarioRepository, passwordEncoder, jwtService);
        when(jwtService.generarToken(any(Usuario.class))).thenReturn("token-de-prueba");
        when(jwtService.getExpiracionSegundos()).thenReturn(7200L);
        when(usuarioRepository.save(any(Usuario.class))).thenAnswer(inv -> inv.getArgument(0));
    }

    private Usuario usuario(String correo, String passwordGuardada, String rol) {
        Usuario u = new Usuario();
        u.setId(1L);
        u.setNombre("Ana");
        u.setCorreo(correo);
        u.setPassword(passwordGuardada);
        u.setRol(rol);
        return u;
    }

    @Test
    void loginConHashBcryptDevuelveTokenYUsuarioSinPassword() {
        Usuario u = usuario("ana@gmail.com", passwordEncoder.encode("clave1"), Rol.VENDEDOR);
        when(usuarioRepository.findByCorreoIgnoreCase("ana@gmail.com")).thenReturn(Optional.of(u));

        AuthResponse respuesta = authService.login(new LoginRequest("  ANA@gmail.com ", "clave1"));

        assertEquals("token-de-prueba", respuesta.token());
        assertEquals("Bearer", respuesta.tipo());
        assertEquals(Rol.VENDEDOR, respuesta.usuario().rol());
        assertEquals("ana@gmail.com", respuesta.usuario().correo());
    }

    @Test
    void loginConPasswordIncorrectaLanzaCredencialesInvalidas() {
        Usuario u = usuario("ana@gmail.com", passwordEncoder.encode("clave1"), Rol.CLIENTE);
        when(usuarioRepository.findByCorreoIgnoreCase("ana@gmail.com")).thenReturn(Optional.of(u));

        assertThrows(CredencialesInvalidasException.class,
                () -> authService.login(new LoginRequest("ana@gmail.com", "otra")));
        verify(jwtService, never()).generarToken(any(Usuario.class));
    }

    @Test
    void loginConUsuarioInexistenteLanzaMismaExcepcion() {
        when(usuarioRepository.findByCorreoIgnoreCase("nadie@gmail.com")).thenReturn(Optional.empty());

        assertThrows(CredencialesInvalidasException.class,
                () -> authService.login(new LoginRequest("nadie@gmail.com", "clave1")));
    }

    @Test
    void passwordAntiguaEnTextoPlanoFuncionaYSeMigraAHash() {
        Usuario u = usuario("viejo@gmail.com", "plana123", Rol.CLIENTE);
        when(usuarioRepository.findByCorreoIgnoreCase("viejo@gmail.com")).thenReturn(Optional.of(u));

        AuthResponse respuesta = authService.login(new LoginRequest("viejo@gmail.com", "plana123"));

        assertEquals("token-de-prueba", respuesta.token());
        assertNotEquals("plana123", u.getPassword());
        assertTrue(u.getPassword().startsWith("$2"));
        assertTrue(passwordEncoder.matches("plana123", u.getPassword()));
        verify(usuarioRepository).save(u);
    }

    @Test
    void passwordAntiguaIncorrectaNoSeMigra() {
        Usuario u = usuario("viejo@gmail.com", "plana123", Rol.CLIENTE);
        when(usuarioRepository.findByCorreoIgnoreCase("viejo@gmail.com")).thenReturn(Optional.of(u));

        assertThrows(CredencialesInvalidasException.class,
                () -> authService.login(new LoginRequest("viejo@gmail.com", "mala")));
        assertEquals("plana123", u.getPassword());
    }

    @Test
    void usuarioConRolNuloOInvalidoSeTrataComoCliente() {
        Usuario u = usuario("sinrol@gmail.com", passwordEncoder.encode("clave1"), null);
        when(usuarioRepository.findByCorreoIgnoreCase("sinrol@gmail.com")).thenReturn(Optional.of(u));

        AuthResponse respuesta = authService.login(new LoginRequest("sinrol@gmail.com", "clave1"));

        assertEquals(Rol.CLIENTE, respuesta.usuario().rol());
    }

    @Test
    void registroCreaSiempreClienteConPasswordEncriptada() {
        when(usuarioRepository.existsByCorreoIgnoreCase("nuevo@gmail.com")).thenReturn(false);

        UsuarioResponse respuesta = authService.registrar(new RegistroRequest(
                "Nuevo Usuario", null, "Nuevo@Gmail.com", "abcd", "", "912345678", "metropolitana", "laflorida", null));

        ArgumentCaptor<Usuario> captor = ArgumentCaptor.forClass(Usuario.class);
        verify(usuarioRepository).save(captor.capture());
        Usuario guardado = captor.getValue();

        assertEquals(Rol.CLIENTE, guardado.getRol());
        assertEquals("nuevo@gmail.com", guardado.getCorreo());
        assertNotEquals("abcd", guardado.getPassword());
        assertTrue(passwordEncoder.matches("abcd", guardado.getPassword()));
        assertNull(guardado.getRun()); // RUN vacio se guarda como nulo
        assertEquals(Rol.CLIENTE, respuesta.rol());
    }

    @Test
    void registroConCorreoExistenteLanzaConflicto() {
        when(usuarioRepository.existsByCorreoIgnoreCase("repetido@gmail.com")).thenReturn(true);

        assertThrows(ConflictoException.class, () -> authService.registrar(new RegistroRequest(
                "Repetido", null, "repetido@gmail.com", "abcd", null, null, null, null, null)));
        verify(usuarioRepository, never()).save(any(Usuario.class));
    }
}
