package com.computienda.backend.security;

import com.computienda.backend.model.Rol;
import com.computienda.backend.model.Usuario;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;

/**
 * Genera los tokens JWT firmados (HS256) que recibe el frontend al iniciar sesion.
 * La validacion de los tokens entrantes la hace Spring Security (ver SecurityConfig).
 *
 * Claims del token: sub (correo), uid, nombre, roles (ej: ["ADMINISTRADOR"]), iss, iat, exp.
 */
@Service
public class JwtService {

    private final JwtEncoder jwtEncoder;
    private final String issuer;
    private final long expiracionSegundos;

    public JwtService(JwtEncoder jwtEncoder,
                      @Value("${app.jwt.issuer:computienda-backend}") String issuer,
                      @Value("${app.jwt.expiration-minutes:120}") long expiracionMinutos) {
        this.jwtEncoder = jwtEncoder;
        this.issuer = issuer;
        this.expiracionSegundos = expiracionMinutos * 60;
    }

    public String generarToken(Usuario usuario) {
        Instant ahora = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(issuer)
                .issuedAt(ahora)
                .expiresAt(ahora.plusSeconds(expiracionSegundos))
                .subject(usuario.getCorreo())
                .claim("uid", usuario.getId())
                .claim("nombre", usuario.getNombre())
                .claim("roles", List.of(Rol.autoridad(usuario.getRol())))
                .build();
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        return jwtEncoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
    }

    public long getExpiracionSegundos() {
        return expiracionSegundos;
    }
}
