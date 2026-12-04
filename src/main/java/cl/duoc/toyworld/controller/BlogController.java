package cl.duoc.toyworld.controller;

import cl.duoc.toyworld.dto.BlogDtos.BlogRequest;
import cl.duoc.toyworld.dto.BlogDtos.BlogResponse;
import cl.duoc.toyworld.service.BlogService;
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

@Tag(name = "Blogs")
@RestController
@RequestMapping("/api/blogs")
@RequiredArgsConstructor
public class BlogController {

    private final BlogService blogService;

    @Operation(summary = "Listar artículos", description = "Del más reciente al más antiguo.")
    @SecurityRequirements
    @GetMapping
    public List<BlogResponse> listar() {
        return blogService.listar();
    }

    @Operation(summary = "Obtener un artículo")
    @SecurityRequirements
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Encontrado"),
            @ApiResponse(responseCode = "404", description = "No existe")
    })
    @GetMapping("/{id}")
    public BlogResponse buscarPorId(@Parameter(example = "1") @PathVariable Long id) {
        return blogService.buscarPorId(id);
    }

    @Operation(summary = "Crear artículo [ADMIN]")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Creado"),
            @ApiResponse(responseCode = "400", description = "Datos inválidos"),
            @ApiResponse(responseCode = "403", description = "Requiere rol ADMIN")
    })
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public BlogResponse crear(@Valid @RequestBody BlogRequest req) {
        return blogService.crear(req);
    }

    @Operation(summary = "Editar artículo [ADMIN]")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Actualizado"),
            @ApiResponse(responseCode = "400", description = "Datos inválidos"),
            @ApiResponse(responseCode = "403", description = "Requiere rol ADMIN"),
            @ApiResponse(responseCode = "404", description = "No existe")
    })
    @PutMapping("/{id}")
    public BlogResponse actualizar(@Parameter(example = "1") @PathVariable Long id, @Valid @RequestBody BlogRequest req) {
        return blogService.actualizar(id, req);
    }

    @Operation(summary = "Eliminar artículo [ADMIN]")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Eliminado"),
            @ApiResponse(responseCode = "403", description = "Requiere rol ADMIN"),
            @ApiResponse(responseCode = "404", description = "No existe")
    })
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminar(@Parameter(example = "1") @PathVariable Long id) {
        blogService.eliminar(id);
    }
}
