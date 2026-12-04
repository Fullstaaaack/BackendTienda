package cl.duoc.toyworld.security;

import cl.duoc.toyworld.repository.UsuarioRepository;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.io.IOException;
import java.util.Arrays;
import java.util.List;

/**
 * Reglas de acceso por rol. El orden importa: gana la PRIMERA regla que coincide.
 *
 * Público ......... catálogo (GET), blogs (GET), login, registro, refresh, logout, crear orden (compra como visitante)
 * CLIENTE/ADMIN ... /api/auth/me, mis órdenes, ver una orden propia
 * Solo ADMIN ...... escribir catálogo y blogs, stock crítico, usuarios, roles, listar todas las órdenes y cambiar su estado
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http, JwtService jwtService, UsuarioRepository usuarioRepository)
            throws Exception {
        http
                // API stateless con JWT en header (no cookies) => CSRF no aplica
                .csrf(csrf -> csrf.disable())
                .cors(Customizer.withDefaults())
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/error").permitAll()
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                        // Swagger (con SWAGGER_ENABLED=false estas rutas dan 404)
                        .requestMatchers("/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html").permitAll()

                        // Autenticación
                        .requestMatchers(HttpMethod.POST, "/api/auth/login", "/api/auth/registro",
                                "/api/auth/refresh", "/api/auth/logout").permitAll()

                        // Catálogo y blog: leer es público, escribir es ADMIN
                        .requestMatchers(HttpMethod.GET, "/api/productos/criticos").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.GET, "/api/productos/**", "/api/categorias/**", "/api/blogs/**").permitAll()
                        .requestMatchers("/api/productos/**", "/api/categorias/**", "/api/blogs/**").hasRole("ADMIN")

                        // Mantenedor de usuarios
                        .requestMatchers("/api/usuarios/**", "/api/roles/**").hasRole("ADMIN")

                        // Órdenes
                        .requestMatchers(HttpMethod.POST, "/api/ordenes").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/ordenes").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.PATCH, "/api/ordenes/*/estado").hasRole("ADMIN")

                        // Todo lo demás requiere login (/api/auth/me, /api/ordenes/mias, /api/ordenes/{id})
                        .anyRequest().authenticated())
                .exceptionHandling(e -> e
                        .authenticationEntryPoint((req, res, ex) -> {
                            Object error = req.getAttribute(JwtAuthFilter.ATRIBUTO_ERROR);
                            escribirJson(res, 401, error != null ? error.toString() : "No autenticado");
                        })
                        .accessDeniedHandler((req, res, ex) -> escribirJson(res, 403, "No tienes permisos para esta acción")))
                .addFilterBefore(new JwtAuthFilter(jwtService, usuarioRepository),
                        UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }

    /** BCrypt: las contraseñas se guardan con hash y sal, nunca en texto plano. */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    /** CORS con lista blanca: solo el frontend configurado en CORS_ORIGINS puede llamar a la API. */
    @Bean
    public CorsConfigurationSource corsConfigurationSource(@Value("${app.cors.allowed-origins}") String origenes) {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOrigins(Arrays.stream(origenes.split(",")).map(String::trim).filter(s -> !s.isEmpty()).toList());
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("Authorization", "Content-Type"));
        config.setMaxAge(3600L);
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/api/**", config);
        return source;
    }

    private static void escribirJson(HttpServletResponse res, int status, String mensaje) throws IOException {
        res.setStatus(status);
        res.setContentType(MediaType.APPLICATION_JSON_VALUE);
        res.setCharacterEncoding("UTF-8");
        res.getWriter().write("{\"status\":" + status + ",\"message\":\"" + mensaje + "\"}");
    }
}
