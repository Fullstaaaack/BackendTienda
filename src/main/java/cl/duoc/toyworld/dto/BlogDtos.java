package cl.duoc.toyworld.dto;

import cl.duoc.toyworld.entity.Blog;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;

import java.time.LocalDate;
import java.util.List;

public final class BlogDtos {

    private BlogDtos() {
    }

    @Schema(description = "Datos para crear o editar un artículo")
    public record BlogRequest(
            @Schema(example = "Juguetes para el verano") @NotBlank @Size(max = 150) String titulo,
            @Schema(example = "Equipo ToyWorld") @NotBlank @Size(max = 80) String autor,
            @Schema(description = "Vacía = hoy", example = "2026-12-01") LocalDate fecha,
            @Schema(example = "/img/pistola-agua.webp")
            @Size(max = 500) @Pattern(regexp = CatalogoDtos.IMG_REGEX, message = "debe ser /img/... o una URL https") String img,
            @Schema(example = "Ideas para jugar al aire libre.") @NotBlank @Size(max = 300) String resumen,
            @Schema(description = "Párrafos del artículo") @NotEmpty @Size(max = 30)
            List<@NotBlank @Size(max = 2000) String> contenido) {
    }

    @Schema(description = "Artículo del blog")
    public record BlogResponse(Long id, String titulo, String autor, LocalDate fecha, String img, String resumen,
                               List<String> contenido) {
        public static BlogResponse from(Blog b) {
            return new BlogResponse(b.getId(), b.getTitulo(), b.getAutor(), b.getFecha(), b.getImg(), b.getResumen(),
                    List.copyOf(b.getContenido()));
        }
    }
}
