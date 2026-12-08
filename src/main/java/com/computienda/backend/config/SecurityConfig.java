package com.computienda.backend.config;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;

/**
 * Seguridad de la API: autenticacion stateless con JWT (HS256) y autorizacion por roles.
 *
 * Matriz de permisos (la primera regla que coincide gana):
 *
 *  PUBLICO      POST /auth/login, POST /auth/registro, GET /productos, GET /categorias, GET /cupones, POST /contactos, Swagger
 *  CLIENTE      POST /boletas (comprar), GET /boletas/mis-compras, GET /boletas/{id} (solo las suyas)
 *  VENDEDOR     GET /boletas, GET /boletas/{id}  (lista y detalle de ordenes; productos ya son de lectura publica)
 *  ADMINISTRADOR  todo: CRUD de productos, categorias y usuarios, anular boletas, leer contactos
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    private static final String BASE = "/api/v1";

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        JwtGrantedAuthoritiesConverter autoridades = new JwtGrantedAuthoritiesConverter();
        autoridades.setAuthoritiesClaimName("roles");   // claim "roles": ["ADMINISTRADOR"]
        autoridades.setAuthorityPrefix("ROLE_");        // -> ROLE_ADMINISTRADOR
        JwtAuthenticationConverter convertidor = new JwtAuthenticationConverter();
        convertidor.setJwtGrantedAuthoritiesConverter(autoridades);

        http
                .csrf(csrf -> csrf.disable())                       // API stateless con token: no usa cookies de sesion
                .cors(Customizer.withDefaults())                    // usa el bean corsConfigurationSource
                .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                        .requestMatchers("/error", "/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**").permitAll()

                        // ---- Publico ----
                        .requestMatchers(HttpMethod.POST, BASE + "/auth/login", BASE + "/auth/registro").permitAll()
                        .requestMatchers(HttpMethod.GET, BASE + "/productos/**", BASE + "/categorias/**", BASE + "/cupones/**").permitAll()
                        .requestMatchers(HttpMethod.POST, BASE + "/contactos").permitAll()

                        // ---- Boletas ----
                        .requestMatchers(HttpMethod.POST, BASE + "/boletas").hasAnyRole("CLIENTE", "ADMINISTRADOR")
                        .requestMatchers(HttpMethod.GET, BASE + "/boletas/mis-compras").authenticated()
                        .requestMatchers(HttpMethod.GET, BASE + "/boletas").hasAnyRole("ADMINISTRADOR", "VENDEDOR")
                        .requestMatchers(HttpMethod.GET, BASE + "/boletas/*").authenticated() // el servicio valida que un Cliente solo vea las suyas
                        .requestMatchers(BASE + "/boletas/**").hasRole("ADMINISTRADOR")

                        // ---- Solo Administrador ----
                        .requestMatchers(BASE + "/usuarios/**").hasRole("ADMINISTRADOR")
                        .requestMatchers(BASE + "/productos/**", BASE + "/categorias/**").hasRole("ADMINISTRADOR") // POST/PUT/DELETE
                        .requestMatchers(BASE + "/contactos/**").hasRole("ADMINISTRADOR")                          // GET

                        .anyRequest().authenticated())
                .oauth2ResourceServer(oauth -> oauth.jwt(jwt -> jwt.jwtAuthenticationConverter(convertidor)));

        return http.build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public JwtEncoder jwtEncoder(@Value("${app.jwt.secret}") String secreto) {
        return new NimbusJwtEncoder(new ImmutableSecret<>(claveJwt(secreto)));
    }

    @Bean
    public JwtDecoder jwtDecoder(@Value("${app.jwt.secret}") String secreto) {
        return NimbusJwtDecoder.withSecretKey(claveJwt(secreto)).macAlgorithm(MacAlgorithm.HS256).build();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource(
            @Value("${app.cors.allowed-origins:*}") String origenesPermitidos) {
        List<String> origenes = Arrays.stream(origenesPermitidos.split(","))
                .map(String::trim)
                .filter(o -> !o.isEmpty())
                .toList();

        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOriginPatterns(origenes);
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("Authorization", "Content-Type", "Accept"));
        config.setMaxAge(3600L);
        return request -> config;
    }

    private static SecretKey claveJwt(String secreto) {
        byte[] bytes = secreto.getBytes(StandardCharsets.UTF_8);
        if (bytes.length < 32) {
            throw new IllegalStateException(
                    "app.jwt.secret debe tener al menos 32 caracteres (256 bits) para firmar con HS256.");
        }
        return new SecretKeySpec(bytes, "HmacSHA256");
    }
}
