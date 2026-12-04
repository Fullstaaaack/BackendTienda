package cl.duoc.toyworld.dto;

import cl.duoc.toyworld.entity.Categoria;
import cl.duoc.toyworld.entity.Producto;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;

/**
 * DTOs del catálogo. Los nombres de los campos son los mismos que usa el frontend React
 * (antes servidos por json-server), así la migración del front es solo cambiar la URL base.
 */
public final class CatalogoDtos {

    private CatalogoDtos() {
    }

    /** Imagen: ruta local del front (/img/...) o URL https. Bloquea "javascript:" o "data:". */
    public static final String IMG_REGEX = "^$|^/img/[\\w.\\-/]+$|^https://\\S+$";

    @Schema(description = "Datos para crear o editar una categoría")
    public record CategoriaRequest(
            @Schema(example = "Disfraces") @NotBlank @Size(max = 40) String nombre,
            @Schema(example = "Para jugar a ser otro.") @Size(max = 200) String descripcion,
            @Schema(example = "/img/disfraz.webp")
            @Size(max = 500) @Pattern(regexp = IMG_REGEX, message = "debe ser /img/... o una URL https") String img) {
    }

    @Schema(description = "Categoría de juguetes")
    public record CategoriaResponse(
            @Schema(example = "1") Long id,
            @Schema(example = "Peluches") String nombre,
            @Schema(example = "peluches") String slug,
            @Schema(example = "Amigos suaves para abrazar.") String descripcion,
            @Schema(example = "/img/oso-peluche.webp") String img) {
        public static CategoriaResponse from(Categoria c) {
            return new CategoriaResponse(c.getId(), c.getNombre(), c.getSlug(), c.getDescripcion(), c.getImg());
        }
    }

    @Schema(description = "Datos para crear o editar un producto")
    public record ProductoRequest(
            @Schema(example = "JW-013") @NotBlank @Size(max = 20)
            @Pattern(regexp = "^[A-Za-z0-9-]+$", message = "solo letras, números y guiones") String codigo,
            @Schema(example = "Peluche Unicornio") @NotBlank @Size(min = 3, max = 100) String nombre,
            @Schema(example = "Unicornio de peluche de 40 cm.") @Size(max = 500) String descripcion,
            @Schema(example = "1") @NotNull Long categoriaId,
            @Schema(description = "Precio en CLP", example = "15990") @NotNull @Min(0) @Max(10_000_000) Integer precio,
            @Schema(description = "% de descuento", example = "0") @Min(0) @Max(90) Integer descuento,
            @Schema(example = "10") @NotNull @Min(0) @Max(100_000) Integer stock,
            @Schema(example = "5") @Min(0) @Max(100_000) Integer stockCritico,
            @Schema(example = "true") Boolean activo,
            @Schema(example = "false") Boolean destacado,
            @Schema(example = "/img/oso-peluche.webp")
            @Size(max = 500) @Pattern(regexp = IMG_REGEX, message = "debe ser /img/... o una URL https") String img) {
    }

    @Schema(description = "Juguete a la venta")
    public record ProductoResponse(
            @Schema(example = "1") Long id,
            @Schema(example = "JW-001") String codigo,
            @Schema(example = "Oso de Peluche Gigante 1m") String nombre,
            String descripcion,
            @Schema(example = "1") Long categoriaId,
            @Schema(example = "Peluches") String categoriaNombre,
            @Schema(example = "24990") Integer precio,
            @Schema(example = "15") Integer descuento,
            @Schema(description = "Precio con descuento aplicado", example = "21242") Integer precioFinal,
            @Schema(example = "30") Integer stock,
            @Schema(example = "8") Integer stockCritico,
            boolean activo,
            boolean destacado,
            @Schema(example = "/img/auto-control-remoto.avif") String img) {
        public static ProductoResponse from(Producto p) {
            return new ProductoResponse(
                    p.getId(), p.getCodigo(), p.getNombre(), p.getDescripcion(),
                    p.getCategoria().getId(), p.getCategoria().getNombre(),
                    p.getPrecio(), p.getDescuento(), p.precioFinal(),
                    p.getStock(), p.getStockCritico(), p.isActivo(), p.isDestacado(), p.getImg());
        }
    }
}
