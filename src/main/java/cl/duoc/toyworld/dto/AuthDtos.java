package cl.duoc.toyworld.dto;

import cl.duoc.toyworld.dto.UsuarioDtos.DireccionDto;
import cl.duoc.toyworld.dto.UsuarioDtos.UsuarioResponse;
import cl.duoc.toyworld.validation.Run;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public final class AuthDtos {

    private AuthDtos() {
    }

    @Schema(description = "Credenciales")
    public record LoginRequest(
            @Schema(example = "admin@toyworld.cl") @NotBlank @Email String correo,
            @Schema(example = "Admin1234") @NotBlank @Size(max = 100) String clave) {
    }

    @Schema(description = "Datos de registro de un cliente nuevo")
    public record RegistroRequest(
            @Schema(example = "17654321-3") @NotBlank @Run String run,
            @Schema(example = "Camila") @NotBlank @Size(max = 50) String nombre,
            @Schema(example = "Rojas Pérez") @NotBlank @Size(max = 100) String apellidos,
            @Schema(example = "camila@example.com") @NotBlank @Email @Size(max = 120) String correo,
            @Schema(example = "Clave123") @NotBlank
            @Size(min = 4, max = 10, message = "debe tener entre 4 y 10 caracteres") String clave,
            @Schema(example = "+56912345678") @Size(max = 20) String telefono,
            @Valid DireccionDto direccion) {
    }

    @Schema(description = "Refresh token entregado en el login")
    public record RefreshRequest(
            @Schema(example = "q3Zr...") @NotBlank @Size(max = 200) String refreshToken) {
    }

    @Schema(description = "Tokens de sesión")
    public record AuthResponse(
            @Schema(description = "JWT para el header Authorization: Bearer ...") String accessToken,
            @Schema(description = "Token para renovar el accessToken en POST /api/auth/refresh") String refreshToken,
            @Schema(example = "Bearer") String tokenType,
            @Schema(description = "Segundos de vida del accessToken", example = "1800") long expiraEn,
            UsuarioResponse usuario) {
    }

    @Schema(description = "Cambios al perfil propio. Para cambiar la contraseña se exige la actual.")
    public record PerfilRequest(
            @Schema(example = "Alejandra") @NotBlank @Size(max = 50) String nombre,
            @Schema(example = "Lagos") @NotBlank @Size(max = 100) String apellidos,
            @Schema(example = "+56987654321") @Size(max = 20) String telefono,
            @Valid DireccionDto direccion,
            @Schema(description = "Solo si se quiere cambiar la contraseña") @Size(max = 100) String claveActual,
            @Schema(description = "Nueva contraseña (vacía = no se cambia)")
            @Size(min = 4, max = 10, message = "debe tener entre 4 y 10 caracteres") String claveNueva) {
    }
}
