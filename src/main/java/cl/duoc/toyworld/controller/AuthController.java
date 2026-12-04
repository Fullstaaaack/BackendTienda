package cl.duoc.toyworld.controller;

import cl.duoc.toyworld.dto.AuthDtos.*;
import cl.duoc.toyworld.dto.UsuarioDtos.UsuarioResponse;
import cl.duoc.toyworld.exception.ApiException;
import cl.duoc.toyworld.security.UsuarioAutenticado;
import cl.duoc.toyworld.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@Tag(name = "Auth")
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @Operation(summary = "Iniciar sesión",
            description = "Devuelve un accessToken (JWT) y un refreshToken. El accessToken va en el header "
                    + "`Authorization: Bearer <token>` de las demás peticiones.")
    @SecurityRequirements
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Login correcto"),
            @ApiResponse(responseCode = "400", description = "Datos inválidos", content = @Content),
            @ApiResponse(responseCode = "401", description = "Correo o contraseña incorrectos", content = @Content),
            @ApiResponse(responseCode = "403", description = "Cuenta desactivada", content = @Content)
    })
    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest req) {
        return authService.login(req);
    }

    @Operation(summary = "Registrar cliente", description = "Crea una cuenta con rol CLIENTE y deja la sesión iniciada.")
    @SecurityRequirements
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Cuenta creada"),
            @ApiResponse(responseCode = "400", description = "Datos inválidos (ej: RUN con dígito verificador incorrecto)", content = @Content),
            @ApiResponse(responseCode = "409", description = "Correo o RUN ya registrado", content = @Content)
    })
    @PostMapping("/registro")
    @ResponseStatus(HttpStatus.CREATED)
    public AuthResponse registro(@Valid @RequestBody RegistroRequest req) {
        return authService.registrar(req);
    }

    @Operation(summary = "Renovar token",
            description = "Cambia un refreshToken vigente por un accessToken nuevo y un refreshToken nuevo "
                    + "(el anterior queda revocado). El frontend lo llama cuando una petición responde 401 \"Token expirado\".")
    @SecurityRequirements
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Tokens renovados"),
            @ApiResponse(responseCode = "401", description = "Refresh token inválido, expirado o ya utilizado", content = @Content)
    })
    @PostMapping("/refresh")
    public AuthResponse refresh(@Valid @RequestBody RefreshRequest req) {
        return authService.renovar(req);
    }

    @Operation(summary = "Cerrar sesión", description = "Revoca el refreshToken. El frontend además borra los tokens guardados.")
    @SecurityRequirements
    @ApiResponse(responseCode = "204", description = "Sesión cerrada")
    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logout(@Valid @RequestBody RefreshRequest req) {
        authService.logout(req);
    }

    @Operation(summary = "Usuario actual",
            description = "Datos del dueño del token. El frontend lo usa al recargar la página para restaurar la sesión.")
    @ApiResponse(responseCode = "200", description = "Usuario")
    @GetMapping("/me")
    public UsuarioResponse me(@Parameter(hidden = true) @AuthenticationPrincipal UsuarioAutenticado usuario) {
        return authService.yo(requerir(usuario).id());
    }

    @Operation(summary = "Actualizar mi perfil", description = "Nombre, teléfono, dirección y opcionalmente la contraseña.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Perfil actualizado"),
            @ApiResponse(responseCode = "400", description = "Datos inválidos o contraseña actual incorrecta", content = @Content)
    })
    @PutMapping("/me")
    public UsuarioResponse actualizarPerfil(@Parameter(hidden = true) @AuthenticationPrincipal UsuarioAutenticado usuario,
                                            @Valid @RequestBody PerfilRequest req) {
        return authService.actualizarPerfil(requerir(usuario).id(), req);
    }

    static UsuarioAutenticado requerir(UsuarioAutenticado u) {
        if (u == null) throw ApiException.unauthorized("No autenticado");
        return u;
    }
}
