package cl.duoc.toyworld.security;

import cl.duoc.toyworld.entity.Usuario;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

/**
 * Genera y verifica los access tokens (JWT firmados con HS256).
 * Contenido del token: sub = id del usuario, correo, rol, iat (emitido) y exp (expira).
 */
@Slf4j
@Service
public class JwtService {

    public static final String ISSUER = "toyworld-api";

    private final SecretKey key;
    private final long expirationMs;

    public JwtService(@Value("${app.jwt.secret:}") String secret,
                      @Value("${app.jwt.expiration-minutes:30}") long expirationMinutes) {
        if (secret == null || secret.isBlank()) {
            log.warn("JWT_SECRET no configurado: se generó una clave aleatoria. "
                    + "Los tokens se invalidan al reiniciar. Configúralo fuera de desarrollo.");
            this.key = Jwts.SIG.HS256.key().build();
        } else {
            byte[] bytes = secret.getBytes(StandardCharsets.UTF_8);
            if (bytes.length < 32) {
                throw new IllegalStateException("JWT_SECRET debe tener al menos 32 caracteres");
            }
            this.key = Keys.hmacShaKeyFor(bytes);
        }
        this.expirationMs = expirationMinutes * 60_000;
    }

    /** Segundos de vida del access token (se informa al frontend en "expiraEn"). */
    public long getExpiracionSegundos() {
        return expirationMs / 1000;
    }

    public String generar(Usuario usuario) {
        Date ahora = new Date();
        return Jwts.builder()
                .issuer(ISSUER)
                .subject(String.valueOf(usuario.getId()))
                .claim("correo", usuario.getCorreo())
                .claim("rol", usuario.getRol().getNombre())
                .issuedAt(ahora)
                .expiration(new Date(ahora.getTime() + expirationMs))
                .signWith(key)
                .compact();
    }

    /**
     * Verifica firma, emisor y expiración. Devuelve el id del usuario.
     * @throws TokenInvalidoException con expirado = true si solo venció (el front debe renovarlo).
     */
    public Long verificar(String token) {
        try {
            Claims claims = Jwts.parser()
                    .verifyWith(key)
                    .requireIssuer(ISSUER)
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();
            return Long.valueOf(claims.getSubject());
        } catch (ExpiredJwtException e) {
            throw new TokenInvalidoException(true);
        } catch (JwtException | IllegalArgumentException e) {
            throw new TokenInvalidoException(false);
        }
    }

    public static class TokenInvalidoException extends RuntimeException {
        private final boolean expirado;

        public TokenInvalidoException(boolean expirado) {
            super(expirado ? "Token expirado" : "Token inválido");
            this.expirado = expirado;
        }

        public boolean isExpirado() {
            return expirado;
        }
    }
}
