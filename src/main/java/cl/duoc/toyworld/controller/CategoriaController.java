package cl.duoc.toyworld.controller;

import cl.duoc.toyworld.dto.CatalogoDtos.CategoriaRequest;
import cl.duoc.toyworld.dto.CatalogoDtos.CategoriaResponse;
import cl.duoc.toyworld.service.CategoriaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * CRUD de categorías.
 * GET es público; POST/PUT/DELETE solo ADMIN (regla en SecurityConfig).
 */
@Tag(name = "Categorías")
@RestController
@RequestMapping("/api/categorias")
@RequiredArgsConstructor
public class CategoriaController {

    private final CategoriaService categoriaService;

    @Operation(summary = "Listar categorías", description = "Ordenadas por nombre.")
    @SecurityRequirements // público
    @GetMapping
    public List<CategoriaResponse> listar() {
        return categoriaService.listar();
    }

    @Operation(summary = "Obtener una categoría por id")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Encontrada"),
            @ApiResponse(responseCode = "404", description = "No existe")
    })
    @SecurityRequirements // público
    @GetMapping("/{id}")
    public CategoriaResponse buscarPorId(@Parameter(example = "1") @PathVariable Long id) {
        return categoriaService.buscarPorId(id);
    }

    @Operation(summary = "Obtener una categoría por slug", description = "La usa la página /categorias/:slug del frontend.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Encontrada"),
            @ApiResponse(responseCode = "404", description = "No existe")
    })
    @SecurityRequirements // público
    @GetMapping("/slug/{slug}")
    public CategoriaResponse buscarPorSlug(@Parameter(example = "juegos-de-mesa") @PathVariable String slug) {
        return categoriaService.buscarPorSlug(slug);
    }

    @Operation(summary = "Crear categoría [ADMIN]", description = "El slug se genera solo a partir del nombre.")
    @ApiResponses({
            @ApiResponse(responseCode = "403", description = "Requiere rol ADMIN"),
            @ApiResponse(responseCode = "201", description = "Creada"),
            @ApiResponse(responseCode = "400", description = "Datos inválidos"),
            @ApiResponse(responseCode = "409", description = "Ya existe una categoría con ese nombre")
    })
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CategoriaResponse crear(@Valid @RequestBody CategoriaRequest req) {
        return categoriaService.crear(req);
    }

    @Operation(summary = "Editar categoría [ADMIN]")
    @ApiResponses({
            @ApiResponse(responseCode = "403", description = "Requiere rol ADMIN"),
            @ApiResponse(responseCode = "200", description = "Actualizada"),
            @ApiResponse(responseCode = "400", description = "Datos inválidos"),
            @ApiResponse(responseCode = "404", description = "No existe"),
            @ApiResponse(responseCode = "409", description = "Ya existe una categoría con ese nombre")
    })
    @PutMapping("/{id}")
    public CategoriaResponse actualizar(@Parameter(example = "1") @PathVariable Long id,
                                        @Valid @RequestBody CategoriaRequest req) {
        return categoriaService.actualizar(id, req);
    }

    @Operation(summary = "Eliminar categoría [ADMIN]", description = "No se puede si tiene productos asociados.")
    @ApiResponses({
            @ApiResponse(responseCode = "403", description = "Requiere rol ADMIN"),
            @ApiResponse(responseCode = "204", description = "Eliminada"),
            @ApiResponse(responseCode = "404", description = "No existe"),
            @ApiResponse(responseCode = "409", description = "Tiene productos asociados")
    })
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminar(@Parameter(example = "1") @PathVariable Long id) {
        categoriaService.eliminar(id);
    }
}
