package cl.duoc.toyworld.controller;

import cl.duoc.toyworld.dto.OrdenDtos.EstadoRequest;
import cl.duoc.toyworld.dto.OrdenDtos.OrdenRequest;
import cl.duoc.toyworld.dto.OrdenDtos.OrdenResponse;
import cl.duoc.toyworld.security.UsuarioAutenticado;
import cl.duoc.toyworld.service.OrdenService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "Órdenes")
@RestController
@RequestMapping("/api/ordenes")
@RequiredArgsConstructor
public class OrdenController {

    private final OrdenService ordenService;

    @Operation(summary = "Comprar",
            description = "Crea la orden y simula el pago. Con token queda asociada al usuario (aparece en \"Mis compras\"); "
                    + "sin token (token opcional) es una compra de visitante. Responde 201 con estado \"pagada\" o \"rechazada\".")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Orden creada (pagada o rechazada)"),
            @ApiResponse(responseCode = "400", description = "Datos inválidos o producto inexistente", content = @Content),
            @ApiResponse(responseCode = "409", description = "Producto inactivo o sin stock suficiente", content = @Content)
    })
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public OrdenResponse crear(@Valid @RequestBody OrdenRequest req,
                               @Parameter(hidden = true) @AuthenticationPrincipal UsuarioAutenticado usuario) {
        return ordenService.crear(req, usuario);
    }

    @Operation(summary = "Mis compras", description = "Historial del usuario logueado, de la más reciente a la más antigua.")
    @GetMapping("/mias")
    public List<OrdenResponse> mias(@Parameter(hidden = true) @AuthenticationPrincipal UsuarioAutenticado usuario) {
        return ordenService.mias(AuthController.requerir(usuario).id());
    }

    @Operation(summary = "Listar todas las órdenes [ADMIN]")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Listado"),
            @ApiResponse(responseCode = "400", description = "Estado inválido", content = @Content),
            @ApiResponse(responseCode = "403", description = "Requiere rol ADMIN", content = @Content)
    })
    @GetMapping
    public List<OrdenResponse> listar(
            @Parameter(description = "pendiente, pagada o rechazada", example = "pagada")
            @RequestParam(required = false) String estado,
            @Parameter(description = "Solo las de este usuario (historial de compras)", example = "2")
            @RequestParam(required = false) Long usuarioId) {
        return ordenService.listar(estado, usuarioId);
    }

    @Operation(summary = "Detalle de una orden", description = "El ADMIN ve cualquiera; el cliente solo las suyas.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Encontrada"),
            @ApiResponse(responseCode = "404", description = "No existe o no es tuya", content = @Content)
    })
    @GetMapping("/{id}")
    public OrdenResponse buscarPorId(@Parameter(example = "1") @PathVariable Long id,
                                     @Parameter(hidden = true) @AuthenticationPrincipal UsuarioAutenticado usuario) {
        return ordenService.buscarPorId(id, AuthController.requerir(usuario));
    }

    @Operation(summary = "Cambiar estado [ADMIN]",
            description = "Anular una orden pagada devuelve el stock; marcar como pagada lo descuenta.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Estado actualizado"),
            @ApiResponse(responseCode = "400", description = "Estado inválido", content = @Content),
            @ApiResponse(responseCode = "403", description = "Requiere rol ADMIN", content = @Content),
            @ApiResponse(responseCode = "404", description = "No existe", content = @Content),
            @ApiResponse(responseCode = "409", description = "Stock insuficiente para marcarla como pagada", content = @Content)
    })
    @PatchMapping("/{id}/estado")
    public OrdenResponse cambiarEstado(@Parameter(example = "1") @PathVariable Long id,
                                       @Valid @RequestBody EstadoRequest req) {
        return ordenService.cambiarEstado(id, req.estado());
    }
}