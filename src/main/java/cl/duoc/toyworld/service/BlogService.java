package cl.duoc.toyworld.service;

import cl.duoc.toyworld.dto.BlogDtos.BlogRequest;
import cl.duoc.toyworld.dto.BlogDtos.BlogResponse;
import cl.duoc.toyworld.entity.Blog;
import cl.duoc.toyworld.exception.ApiException;
import cl.duoc.toyworld.repository.BlogRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class BlogService {

    private final BlogRepository blogRepository;

    @Transactional(readOnly = true)
    public List<BlogResponse> listar() {
        return blogRepository.findAllByOrderByFechaDesc().stream().map(BlogResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public BlogResponse buscarPorId(Long id) {
        return BlogResponse.from(obtener(id));
    }

    public BlogResponse crear(BlogRequest req) {
        Blog b = new Blog();
        aplicar(b, req);
        return BlogResponse.from(blogRepository.save(b));
    }

    public BlogResponse actualizar(Long id, BlogRequest req) {
        Blog b = obtener(id);
        aplicar(b, req);
        return BlogResponse.from(b);
    }

    public void eliminar(Long id) {
        blogRepository.delete(obtener(id));
    }

    private void aplicar(Blog b, BlogRequest req) {
        b.setTitulo(req.titulo().trim());
        b.setAutor(req.autor().trim());
        b.setFecha(req.fecha() != null ? req.fecha() : LocalDate.now(ZoneId.of("America/Santiago")));
        b.setImg(req.img() == null || req.img().isBlank() ? null : req.img().trim());
        b.setResumen(req.resumen().trim());
        b.setContenido(new ArrayList<>(req.contenido().stream().map(String::trim).toList()));
    }

    private Blog obtener(Long id) {
        return blogRepository.findById(id).orElseThrow(() -> ApiException.notFound("Artículo no encontrado"));
    }
}
