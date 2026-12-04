package cl.duoc.toyworld.service;

import cl.duoc.toyworld.entity.RefreshToken;
import cl.duoc.toyworld.entity.Usuario;
import cl.duoc.toyworld.exception.ApiException;
import cl.duoc.toyworld.repository.RefreshTokenRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;

/**
 * Refresh tokens: valor aleatorio de 256 bits (no es un JWT). En la BD solo se guarda su hash SHA-256.
 * Rotación: cada uso entrega uno nuevo y revoca el anterior. Si alguien reutiliza uno ya revocado
 * (señal de robo), se cierran todas las sesiones de ese usuario.
 */
@Slf4j
@Service
public class RefreshTokenService {

    private static final SecureRandom RANDOM = new SecureRandom();

    private final RefreshTokenRepository repository;
    private final Duration duracion;

    public RefreshTokenService(RefreshTokenRepository repository,
                               @Value("${app.jwt.refresh-expiration-days:7}") long dias) {
        this.repository = repository;
        this.duracion = Duration.ofDays(dias);
    }

    /** Crea un refresh token y devuelve su valor en claro (es la única vez que existe en claro). */
    @Transactional
    public String crear(Usuario usuario) {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        String valor = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);

        RefreshToken rt = new RefreshToken();
        rt.setTokenHash(hash(valor));
        rt.setUsuario(usuario);
        rt.setExpiraEn(Instant.now().plus(duracion));
        repository.save(rt);
        return valor;
    }

    /**
     * Valida el token, lo revoca y devuelve su usuario. noRollbackFor: si se detecta reutilización,
     * la revocación de todas las sesiones debe guardarse aunque se responda 401.
     */
    @Transactional(noRollbackFor = ApiException.class)
    public Usuario consumir(String valor) {
        RefreshToken rt = repository.findByTokenHash(hash(valor))
                .orElseThrow(() -> ApiException.unauthorized("Refresh token inválido"));
        if (rt.isRevocado()) {
            log.warn("Reutilización de refresh token del usuario {}: se cierran todas sus sesiones", rt.getUsuario().getId());
            repository.revocarTodos(rt.getUsuario().getId());
            throw ApiException.unauthorized("Refresh token ya utilizado. Inicia sesión nuevamente");
        }
        if (!rt.vigente()) {
            throw ApiException.unauthorized("Refresh token expirado. Inicia sesión nuevamente");
        }
        rt.setRevocado(true);
        return rt.getUsuario();
    }

    /** Logout: revoca el token si existe. No informa si existía (no se filtra información). */
    @Transactional
    public void revocar(String valor) {
        repository.findByTokenHash(hash(valor)).ifPresent(rt -> rt.setRevocado(true));
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void revocarTodos(Long usuarioId) {
        repository.revocarTodos(usuarioId);
    }

    static String hash(String valor) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(md.digest(valor.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
