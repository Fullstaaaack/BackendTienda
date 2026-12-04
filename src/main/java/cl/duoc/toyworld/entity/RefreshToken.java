package cl.duoc.toyworld.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

/**
 * Token de renovación. Permite pedir un access token (JWT) nuevo sin volver a escribir la contraseña.
 * Se guarda SOLO el hash SHA-256 del token: si alguien roba la base de datos no puede usarlos.
 * Cada vez que se usa se revoca y se entrega uno nuevo (rotación).
 */
@Entity
@Table(name = "refresh_tokens")
@Getter
@Setter
@NoArgsConstructor
public class RefreshToken {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 64)
    private String tokenHash;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id")
    private Usuario usuario;

    @Column(nullable = false)
    private Instant expiraEn;

    @Column(nullable = false)
    private boolean revocado = false;

    @Column(nullable = false, updatable = false)
    private Instant creadoEn = Instant.now();

    public boolean vigente() {
        return !revocado && expiraEn.isAfter(Instant.now());
    }
}
