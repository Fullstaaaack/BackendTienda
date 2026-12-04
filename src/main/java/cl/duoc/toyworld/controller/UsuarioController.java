package cl.duoc.toyworld.controller;

import cl.duoc.toyworld.dto.UsuarioDtos.UsuarioRequest;
import cl.duoc.toyworld.dto.UsuarioDtos.UsuarioResponse;
import cl.duoc.toyworld.security.UsuarioAutenticado;
import cl.duoc.toyworld.service.UsuarioService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Mantenedor de usuarios. Todo el controlador es solo ADMIN (regla en SecurityConfig). */
@Tag(name = "Usuarios")
@RestController
@RequestMapping("/api/usuarios")
@RequiredArgsConstructor
public class UsuarioController {

    private final UsuarioService usuarioService;

    @Operation(summary = "Listar usuarios [ADMIN]")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Listado"),
            @ApiResponse(responseCode = "403", description = "Requiere rol ADMIN")
    })
    @GetMapping
    public List<UsuarioResponse> listar() {
        return usuarioService.listar();
    }

    @Operation(summary = "Obtener usuario [ADMIN]")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Encontrado"),
            @ApiResponse(responseCode = "403", description = "Requiere rol ADMIN"),
            @ApiResponse(responseCode = "404", description = "No existe")
    })
    @GetMapping("/{id}")
    public UsuarioResponse buscarPorId(@Parameter(example = "2") @PathVariable Long id) {
        return usuarioService.buscarPorId(id);
    }

    @Operation(summary = "Crear usuario [ADMIN]", description = "Puede crear administradores o clientes.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Creado"),
            @ApiResponse(responseCode = "400", description = "Datos inválidos"),
            @ApiResponse(responseCode = "403", description = "Requiere rol ADMIN"),
            @ApiResponse(responseCode = "409", description = "Correo o RUN duplicado")
    })
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public UsuarioResponse crear(@Valid @RequestBody UsuarioRequest req) {
        return usuarioService.crear(req);
    }

    @Operation(summary = "Editar usuario [ADMIN]",
            description = "Clave vacía = no se cambia. Desactivar un usuario cierra todas sus sesiones.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Actualizado"),
            @ApiResponse(responseCode = "400", description = "Datos inválidos o intento de quitarse el propio rol"),
            @ApiResponse(responseCode = "403", description = "Requiere rol ADMIN"),
            @ApiResponse(responseCode = "404", description = "No existe"),
            @ApiResponse(responseCode = "409", description = "Correo/RUN duplicado o se quedaría sin administradores")
    })
    @PutMapping("/{id}")
    public UsuarioResponse actualizar(@Parameter(example = "2") @PathVariable Long id,
                                      @Valid @RequestBody UsuarioRequest req,
                                      @Parameter(hidden = true) @AuthenticationPrincipal UsuarioAutenticado admin) {
        return usuarioService.actualizar(id, req, admin.id());
    }

    @Operation(summary = "Eliminar usuario [ADMIN]", description = "No se puede si tiene compras: en ese caso desactivarlo.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Eliminado"),
            @ApiResponse(responseCode = "400", description = "Intento de eliminar la propia cuenta"),
            @ApiResponse(responseCode = "403", description = "Requiere rol ADMIN"),
            @ApiResponse(responseCode = "404", description = "No existe"),
            @ApiResponse(responseCode = "409", description = "Tiene compras o es el último administrador")
    })
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminar(@Parameter(example = "4") @PathVariable Long id,
                         @Parameter(hidden = true) @AuthenticationPrincipal UsuarioAutenticado admin) {
        usuarioService.eliminar(id, admin.id());
    }
}
