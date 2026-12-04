package cl.duoc.toyworld.service;

import cl.duoc.toyworld.dto.CatalogoDtos.CategoriaRequest;
import cl.duoc.toyworld.dto.CatalogoDtos.CategoriaResponse;
import cl.duoc.toyworld.entity.Categoria;
import cl.duoc.toyworld.exception.ApiException;
import cl.duoc.toyworld.repository.CategoriaRepository;
import cl.duoc.toyworld.repository.ProductoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.text.Normalizer;
import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
@Transactional
public class CategoriaService {

    private final CategoriaRepository categoriaRepository;
    private final ProductoRepository productoRepository;

    @Transactional(readOnly = true)
    public List<CategoriaResponse> listar() {
        return categoriaRepository.findAllByOrderByNombreAsc().stream().map(CategoriaResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public CategoriaResponse buscarPorId(Long id) {
        return CategoriaResponse.from(obtener(id));
    }

    @Transactional(readOnly = true)
    public CategoriaResponse buscarPorSlug(String slug) {
        return categoriaRepository.findBySlug(slug)
                .map(CategoriaResponse::from)
                .orElseThrow(() -> ApiException.notFound("Categoría no encontrada"));
    }

    public CategoriaResponse crear(CategoriaRequest req) {
        String nombre = req.nombre().trim();
        String slug = slugify(nombre);
        if (categoriaRepository.existsByNombreIgnoreCase(nombre) || categoriaRepository.existsBySlug(slug)) {
            throw ApiException.conflict("Ya existe la categoría " + nombre);
        }
        Categoria c = new Categoria(nombre, slug, limpiar(req.descripcion()), limpiar(req.img()));
        return CategoriaResponse.from(categoriaRepository.save(c));
    }

    public CategoriaResponse actualizar(Long id, CategoriaRequest req) {
        Categoria c = obtener(id);
        String nombre = req.nombre().trim();
        String slug = slugify(nombre);
        if (categoriaRepository.existsByNombreIgnoreCaseAndIdNot(nombre, id)
                || categoriaRepository.existsBySlugAndIdNot(slug, id)) {
            throw ApiException.conflict("Ya existe la categoría " + nombre);
        }
        c.setNombre(nombre);
        c.setSlug(slug);
        c.setDescripcion(limpiar(req.descripcion()));
        c.setImg(limpiar(req.img()));
        return CategoriaResponse.from(c);
    }

    public void eliminar(Long id) {
        Categoria c = obtener(id);
        if (productoRepository.existsByCategoria_Id(id)) {
            throw ApiException.conflict("La categoría tiene productos; muévelos a otra antes de eliminarla");
        }
        categoriaRepository.delete(c);
    }

    private Categoria obtener(Long id) {
        return categoriaRepository.findById(id).orElseThrow(() -> ApiException.notFound("Categoría no encontrada"));
    }

    /** "Juegos de Mesa" -> "juegos-de-mesa", "Muñecas" -> "munecas". */
    public static String slugify(String texto) {
        String sinTildes = Normalizer.normalize(texto, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        return sinTildes.toLowerCase(Locale.ROOT).trim()
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("(^-|-$)", "");
    }

    private static String limpiar(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }
}
