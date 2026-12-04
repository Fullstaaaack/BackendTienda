package cl.duoc.toyworld.service;

import cl.duoc.toyworld.dto.CatalogoDtos.ProductoRequest;
import cl.duoc.toyworld.dto.CatalogoDtos.ProductoResponse;
import cl.duoc.toyworld.entity.Categoria;
import cl.duoc.toyworld.entity.Producto;
import cl.duoc.toyworld.exception.ApiException;
import cl.duoc.toyworld.repository.CategoriaRepository;
import cl.duoc.toyworld.repository.OrdenItemRepository;
import cl.duoc.toyworld.repository.ProductoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;

@Service
@RequiredArgsConstructor
@Transactional
public class ProductoService {

    private final ProductoRepository productoRepository;
    private final CategoriaRepository categoriaRepository;
    private final OrdenItemRepository ordenItemRepository;

    /**
     * Lista productos con filtros opcionales (los mismos que usa el frontend):
     * categoriaId, activo, destacado, enOferta (descuento &gt; 0) y q (texto en nombre o código).
     */
    @Transactional(readOnly = true)
    public List<ProductoResponse> listar(Long categoriaId, Boolean activo, Boolean destacado, Boolean enOferta, String q) {
        Stream<Producto> s = productoRepository.findAllByOrderByIdAsc().stream();
        if (categoriaId != null) s = s.filter(p -> p.getCategoria().getId().equals(categoriaId));
        if (activo != null) s = s.filter(p -> p.isActivo() == activo);
        if (destacado != null) s = s.filter(p -> p.isDestacado() == destacado);
        if (enOferta != null) s = s.filter(p -> (p.getDescuento() > 0) == enOferta);
        if (q != null && !q.isBlank()) {
            String t = q.trim().toLowerCase(Locale.ROOT);
            s = s.filter(p -> p.getNombre().toLowerCase(Locale.ROOT).contains(t)
                    || p.getCodigo().toLowerCase(Locale.ROOT).contains(t));
        }
        return s.map(ProductoResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public List<ProductoResponse> criticos() {
        return productoRepository.findCriticos().stream().map(ProductoResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public ProductoResponse buscarPorId(Long id) {
        return ProductoResponse.from(obtener(id));
    }

    public ProductoResponse crear(ProductoRequest req) {
        String codigo = req.codigo().trim().toUpperCase(Locale.ROOT);
        if (productoRepository.existsByCodigoIgnoreCase(codigo)) {
            throw ApiException.conflict("Ya existe un producto con código " + codigo);
        }
        Producto p = new Producto();
        aplicar(p, req, codigo);
        return ProductoResponse.from(productoRepository.save(p));
    }

    public ProductoResponse actualizar(Long id, ProductoRequest req) {
        Producto p = obtener(id);
        String codigo = req.codigo().trim().toUpperCase(Locale.ROOT);
        if (productoRepository.existsByCodigoIgnoreCaseAndIdNot(codigo, id)) {
            throw ApiException.conflict("Ya existe un producto con código " + codigo);
        }
        aplicar(p, req, codigo);
        return ProductoResponse.from(p);
    }

    public void eliminar(Long id) {
        Producto p = obtener(id);
        if (ordenItemRepository.existsByProducto_Id(id)) {
            throw ApiException.conflict("El producto tiene ventas registradas; desactívalo en vez de eliminarlo");
        }
        productoRepository.delete(p);
    }

    private void aplicar(Producto p, ProductoRequest req, String codigo) {
        Categoria categoria = categoriaRepository.findById(req.categoriaId())
                .orElseThrow(() -> ApiException.badRequest("La categoría seleccionada no existe"));
        p.setCodigo(codigo);
        p.setNombre(req.nombre().trim());
        p.setDescripcion(req.descripcion() == null ? null : req.descripcion().trim());
        p.setCategoria(categoria);
        p.setPrecio(req.precio());
        p.setDescuento(req.descuento() == null ? 0 : req.descuento());
        p.setStock(req.stock());
        p.setStockCritico(req.stockCritico() == null ? 5 : req.stockCritico());
        p.setActivo(req.activo() == null || req.activo());
        p.setDestacado(req.destacado() != null && req.destacado());
        p.setImg(req.img() == null || req.img().isBlank() ? null : req.img().trim());
    }

    private Producto obtener(Long id) {
        return productoRepository.findById(id).orElseThrow(() -> ApiException.notFound("Producto no encontrado"));
    }
}
