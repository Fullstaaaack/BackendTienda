package cl.duoc.toyworld.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.Locale;

@Entity
@Table(name = "usuarios")
@Getter
@Setter
@NoArgsConstructor
public class Usuario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** RUN chileno con dígito verificador, por ejemplo 12345678-5. */
    @Column(nullable = false, unique = true, length = 12)
    private String run;

    @Column(nullable = false, length = 50)
    private String nombre;

    @Column(nullable = false, length = 100)
    private String apellidos;

    @Column(nullable = false, unique = true, length = 120)
    private String correo;

    /** Hash BCrypt: nunca la contraseña en texto plano. */
    @Column(nullable = false, length = 100)
    private String clave;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "rol_id")
    private Rol rol;

    @Column(nullable = false)
    private boolean activo = true;

    @Column(length = 20)
    private String telefono;

    @Embedded
    private Direccion direccion;

    @Column(nullable = false, updatable = false)
    private Instant creadoEn = Instant.now();

    public boolean esAdmin() {
        return rol != null && Rol.ADMIN.equals(rol.getNombre());
    }

    public static String normalizarCorreo(String correo) {
        return correo == null ? null : correo.trim().toLowerCase(Locale.ROOT);
    }
}
