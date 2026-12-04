package cl.duoc.toyworld.security;

import cl.duoc.toyworld.repository.UsuarioRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

/**
 * Lee "Authorization: Bearer &lt;token&gt;", verifica el JWT y autentica la petición.
 * No es @Component a propósito: se registra solo dentro de la cadena de Spring Security.
 */
public class JwtAuthFilter extends OncePerRequestFilter {

    /** Atributo que lee el SecurityConfig para responder "Token expirado" en vez de "No autenticado". */
    public static final String ATRIBUTO_ERROR = "toyworld.jwt.error";

    private final JwtService jwtService;
    private final UsuarioRepository usuarioRepository;

    public JwtAuthFilter(JwtService jwtService, UsuarioRepository usuarioRepository) {
        this.jwtService = jwtService;
        this.usuarioRepository = usuarioRepository;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String header = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (header != null && header.startsWith("Bearer ")) {
            try {
                Long id = jwtService.verificar(header.substring(7).trim());
                // Se lee el usuario de la BD en cada petición: si lo desactivan o le cambian el rol,
                // su token viejo deja de dar los permisos antiguos.
                usuarioRepository.findById(id)
                        .filter(u -> u.isActivo())
                        .ifPresent(u -> {
                            UsuarioAutenticado principal =
                                    new UsuarioAutenticado(u.getId(), u.getCorreo(), u.getRol().getNombre());
                            var auth = new UsernamePasswordAuthenticationToken(principal, null,
                                    List.of(new SimpleGrantedAuthority("ROLE_" + principal.rol())));
                            SecurityContextHolder.getContext().setAuthentication(auth);
                        });
            } catch (JwtService.TokenInvalidoException e) {
                request.setAttribute(ATRIBUTO_ERROR, e.getMessage());
            }
        }
        chain.doFilter(request, response);
    }
}
