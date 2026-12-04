package cl.duoc.toyworld.repository;

import cl.duoc.toyworld.entity.RefreshToken;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface RefreshTokenRepository extends JpaRepository<RefreshToken, Long> {
    Optional<RefreshToken> findByTokenHash(String tokenHash);

    /**
     * Cierra todas las sesiones de un usuario (cambio de clave, cuenta desactivada o token robado).
     * flush/clear: guarda los cambios pendientes antes y limpia la caché de JPA después,
     * para que las siguientes lecturas vean los tokens ya revocados.
     */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update RefreshToken r set r.revocado = true where r.usuario.id = :usuarioId and r.revocado = false")
    int revocarTodos(@Param("usuarioId") Long usuarioId);

    @Modifying(flushAutomatically = true)
    @Query("delete from RefreshToken r where r.usuario.id = :usuarioId")
    void borrarDeUsuario(@Param("usuarioId") Long usuarioId);
}
