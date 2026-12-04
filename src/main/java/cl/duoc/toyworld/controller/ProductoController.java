package cl.duoc.toyworld.controller;

import cl.duoc.toyworld.dto.CatalogoDtos.ProductoRequest;
import cl.duoc.toyworld.dto.CatalogoDtos.ProductoResponse;
import cl.duoc.toyworld.service.ProductoService;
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
 * CRUD de productos (juguetes).
 * GET es público (salvo /criticos); POST/PUT/DELETE solo ADMIN (regla en SecurityConfig).
 */
@Tag(name = "Productos")
@RestController
@RequestMapping("/api/productos")
@RequiredArgsConstructor
public class ProductoController {

    private final ProductoService productoService;

    @Operation(summary = "Listar productos", description = "Todos los filtros son opcionales y se pueden combinar.")
    @SecurityRequirements // público
    @GetMapping
    public List<ProductoResponse> listar(
            @Parameter(description = "Filtrar por categoría", example = "1") @RequestParam(required = false) Long categoriaId,
            @Parameter(description = "Solo activos (true) o inactivos (false)") @RequestParam(required = false) Boolean activo,
            @Parameter(description = "Solo destacados (Home)") @RequestParam(required = false) Boolean destacado,
            @Parameter(description = "Solo con descuento (página Ofertas)") @RequestParam(required = false) Boolean enOferta,
            @Parameter(description = "Texto a buscar en nombre o código", example = "lego") @RequestParam(required = false) String q) {
        return productoService.listar(categoriaId, activo, destacado, enOferta, q);
    }

    @Operation(summary = "Productos con stock crítico [ADMIN]", description = "stock <= stockCritico, de menor a mayor stock.")
    @GetMapping("/criticos")
    public List<ProductoResponse> criticos() {
        return productoService.criticos();
    }

    @Operation(summary = "Obtener un producto")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Encontrado"),
            @ApiResponse(responseCode = "404", description = "No existe")
    })
    @SecurityRequirements // público
    @GetMapping("/{id}")
    public ProductoResponse buscarPorId(@Parameter(example = "1") @PathVariable Long id) {
        return productoService.buscarPorId(id);
    }

    @Operation(summary = "Crear producto [ADMIN]")
    @ApiResponses({
            @ApiResponse(responseCode = "403", description = "Requiere rol ADMIN"),
            @ApiResponse(responseCode = "201", description = "Creado"),
            @ApiResponse(responseCode = "400", description = "Datos inválidos o categoría inexistente"),
            @ApiResponse(responseCode = "409", description = "Código duplicado")
    })
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ProductoResponse crear(@Valid @RequestBody ProductoRequest req) {
        return productoService.crear(req);
    }

    @Operation(summary = "Editar producto [ADMIN]")
    @ApiResponses({
            @ApiResponse(responseCode = "403", description = "Requiere rol ADMIN"),
            @ApiResponse(responseCode = "200", description = "Actualizado"),
            @ApiResponse(responseCode = "400", description = "Datos inválidos o categoría inexistente"),
            @ApiResponse(responseCode = "404", description = "No existe"),
            @ApiResponse(responseCode = "409", description = "Código duplicado")
    })
    @PutMapping("/{id}")
    public ProductoResponse actualizar(@Parameter(example = "1") @PathVariable Long id,
                                       @Valid @RequestBody ProductoRequest req) {
        return productoService.actualizar(id, req);
    }

    @Operation(summary = "Eliminar producto [ADMIN]",
            description = "No se puede si tiene ventas: en ese caso desactivarlo (activo = false).")
    @ApiResponses({
            @ApiResponse(responseCode = "403", description = "Requiere rol ADMIN"),
            @ApiResponse(responseCode = "204", description = "Eliminado"),
            @ApiResponse(responseCode = "404", description = "No existe"),
            @ApiResponse(responseCode = "409", description = "Tiene ventas registradas")
    })
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminar(@Parameter(example = "1") @PathVariable Long id) {
        productoService.eliminar(id);
    }
}
