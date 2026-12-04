package cl.duoc.toyworld.dto;

import cl.duoc.toyworld.entity.Direccion;
import cl.duoc.toyworld.entity.Rol;
import cl.duoc.toyworld.entity.Usuario;
import cl.duoc.toyworld.validation.Run;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.time.Instant;

/** DTOs de usuarios. "rol" viaja en minúscula ("admin" / "cliente") como lo usa el frontend. */
public final class UsuarioDtos {

    private UsuarioDtos() {
    }

    @Schema(description = "Dirección de despacho")
    public record DireccionDto(
            @Schema(example = "Los Crisantemos 450") @Size(max = 120) String calle,
            @Schema(example = "Depto 603") @Size(max = 30) String depto,
            @Schema(example = "Región Metropolitana de Santiago") @Size(max = 60) String region,
            @Schema(example = "Cerrillos") @Size(max = 60) String comuna) {

        public static DireccionDto from(Direccion d) {
            return d == null ? new DireccionDto("", "", "", "")
                    : new DireccionDto(nn(d.getCalle()), nn(d.getDepto()), nn(d.getRegion()), nn(d.getComuna()));
        }

        public Direccion toEntity() {
            return new Direccion(trim(calle), trim(depto), trim(region), trim(comuna));
        }

        private static String nn(String s) {
            return s == null ? "" : s;
        }

        private static String trim(String s) {
            return s == null ? null : s.trim();
        }
    }

    @Schema(description = "Usuario (sin contraseña)")
    public record UsuarioResponse(
            @Schema(example = "2") Long id,
            @Schema(example = "12345678-5") String run,
            @Schema(example = "Alejandra") String nombre,
            @Schema(example = "Lagos") String apellidos,
            @Schema(example = "alagos@example.com") String correo,
            @Schema(example = "cliente", allowableValues = {"admin", "cliente"}) String rol,
            boolean activo,
            @Schema(example = "+56987654321") String telefono,
            DireccionDto direccion,
            Instant creadoEn) {

        public static UsuarioResponse from(Usuario u) {
            return new UsuarioResponse(u.getId(), u.getRun(), u.getNombre(), u.getApellidos(), u.getCorreo(),
                    u.getRol().getNombre().toLowerCase(), u.isActivo(), u.getTelefono() == null ? "" : u.getTelefono(),
                    DireccionDto.from(u.getDireccion()), u.getCreadoEn());
        }
    }

    @Schema(description = "Datos para que un ADMIN cree o edite un usuario")
    public record UsuarioRequest(
            @Schema(example = "9876543-3") @NotBlank @Run String run,
            @Schema(example = "Elizabeth") @NotBlank @Size(max = 50) String nombre,
            @Schema(example = "Lagos") @NotBlank @Size(max = 100) String apellidos,
            @Schema(example = "el.lagos@example.com") @NotBlank @Email @Size(max = 120) String correo,
            @Schema(description = "Obligatoria al crear. Al editar, vacía = no se cambia", example = "Clave123")
            @Size(min = 4, max = 10, message = "debe tener entre 4 y 10 caracteres") String clave,
            @Schema(example = "cliente", allowableValues = {"admin", "cliente"})
            @NotBlank @Pattern(regexp = "(?i)admin|cliente", message = "debe ser admin o cliente") String rol,
            @Schema(example = "true") Boolean activo,
            @Schema(example = "+56911112222") @Size(max = 20) String telefono,
            @Valid DireccionDto direccion) {

        public String rolNormalizado() {
            return "admin".equalsIgnoreCase(rol.trim()) ? Rol.ADMIN : Rol.CLIENTE;
        }
    }

    @Schema(description = "Rol del sistema")
    public record RolResponse(@Schema(example = "1") Long id, @Schema(example = "ADMIN") String nombre) {
        public static RolResponse from(Rol r) {
            return new RolResponse(r.getId(), r.getNombre());
        }
    }
}
