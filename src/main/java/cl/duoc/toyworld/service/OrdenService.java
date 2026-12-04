package cl.duoc.toyworld.service;

import cl.duoc.toyworld.dto.OrdenDtos.ItemRequest;
import cl.duoc.toyworld.dto.OrdenDtos.OrdenRequest;
import cl.duoc.toyworld.dto.OrdenDtos.OrdenResponse;
import cl.duoc.toyworld.entity.*;
import cl.duoc.toyworld.exception.ApiException;
import cl.duoc.toyworld.repository.OrdenRepository;
import cl.duoc.toyworld.repository.ProductoRepository;
import cl.duoc.toyworld.repository.UsuarioRepository;
import cl.duoc.toyworld.security.UsuarioAutenticado;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Year;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

@Service
@RequiredArgsConstructor
@Transactional
public class OrdenService {

    /** Costos de despacho (los mismos de OPCIONES_ENVIO del frontend). */
    public static final Map<String, Integer> COSTOS_ENVIO = Map.of("estandar", 3990, "express", 6990, "retiro", 0);

    private final OrdenRepository ordenRepository;
    private final ProductoRepository productoRepository;
    private final UsuarioRepository usuarioRepository;

    /**
     * Procesa una compra en UNA transacción:
     * 1. Bloquea cada producto (SELECT ... FOR UPDATE) para que dos compras simultáneas no vendan el mismo stock.
     * 2. Valida que esté activo y con stock suficiente.
     * 3. Calcula precios, subtotal y total con los datos de la BD (nunca con lo que mande el navegador).
     * 4. Simula el pago: si se aprueba descuenta stock y queda PAGADA; si se rechaza queda RECHAZADA sin tocar el stock.
     *
     * @param usuario usuario logueado o null si compra como visitante
     */
    public OrdenResponse crear(OrdenRequest req, UsuarioAutenticado usuario) {
        // Une líneas repetidas del mismo producto y las ordena por id (evita bloqueos cruzados entre compras)
        Map<Long, Integer> cantidades = new TreeMap<>();
        for (ItemRequest i : req.items()) {
            cantidades.merge(i.productoId(), i.cantidad(), Integer::sum);
        }

        Orden orden = new Orden();
        if (usuario != null) {
            orden.setUsuario(usuarioRepository.getReferenceById(usuario.id()));
        }
        orden.setClienteNombre(req.cliente().nombre().trim());
        orden.setClienteApellidos(req.cliente().apellidos().trim());
        orden.setClienteCorreo(Usuario.normalizarCorreo(req.cliente().correo()));
        var d = req.direccion();
        orden.setDireccion(new Direccion(d.calle().trim(), d.depto() == null ? null : d.depto().trim(),
                d.region().trim(), d.comuna().trim()));
        orden.setIndicaciones(d.indicaciones() == null ? null : d.indicaciones().trim());
        orden.setTipoEnvio(req.tipoEnvio());
        orden.setCostoEnvio(COSTOS_ENVIO.get(req.tipoEnvio()));

        int subtotal = 0;
        for (Map.Entry<Long, Integer> e : cantidades.entrySet()) {
            Producto p = productoRepository.findByIdForUpdate(e.getKey())
                    .orElseThrow(() -> ApiException.badRequest("El producto " + e.getKey() + " no existe"));
            int cantidad = e.getValue();
            if (!p.isActivo()) {
                throw ApiException.conflict(p.getNombre() + " ya no está disponible");
            }
            if (p.getStock() < cantidad) {
                throw ApiException.conflict("Stock insuficiente para " + p.getNombre() + " (quedan " + p.getStock() + ")");
            }
            OrdenItem item = new OrdenItem();
            item.setProducto(p);
            item.setNombreProducto(p.getNombre());
            item.setImg(p.getImg());
            item.setPrecioUnitario(p.precioFinal());
            item.setCantidad(cantidad);
            item.setSubtotal(p.precioFinal() * cantidad);
            orden.agregarItem(item);
            subtotal += item.getSubtotal();
        }
        orden.setSubtotal(subtotal);
        orden.setTotal(subtotal + orden.getCostoEnvio());

        boolean pagoAprobado = !Boolean.TRUE.equals(req.simularRechazo());
        if (pagoAprobado) {
            orden.getItems().forEach(i -> i.getProducto().setStock(i.getProducto().getStock() - i.getCantidad()));
            orden.setEstado(EstadoOrden.PAGADA);
        } else {
            orden.setEstado(EstadoOrden.RECHAZADA);
        }

        Orden guardada = ordenRepository.save(orden);
        // Número correlativo visible: TW-AAAA#### (igual que el frontend)
        int anio = Year.now(ZoneId.of("America/Santiago")).getValue();
        guardada.setNumero("TW-" + anio + String.format("%04d", guardada.getId()));
        return OrdenResponse.from(guardada);
    }

    /** Todas las órdenes, opcionalmente filtradas por estado y/o usuario [ADMIN]. */
    @Transactional(readOnly = true)
    public List<OrdenResponse> listar(String estado, Long usuarioId) {
        EstadoOrden e = null;
        if (estado != null && !estado.isBlank()) {
            e = EstadoOrden.desde(estado);
            if (e == null) throw ApiException.badRequest("Estado inválido: usa pendiente, pagada o rechazada");
        }
        List<Orden> ordenes = usuarioId != null
                ? ordenRepository.findByUsuario_IdOrderByFechaDesc(usuarioId)
                : e != null ? ordenRepository.findByEstadoOrderByFechaDesc(e) : ordenRepository.findAllByOrderByFechaDesc();
        final EstadoOrden filtro = e;
        return ordenes.stream()
                .filter(o -> filtro == null || o.getEstado() == filtro)
                .map(OrdenResponse::from)
                .toList();
    }

    /** Historial de compras del usuario logueado ("Mis compras"). */
    @Transactional(readOnly = true)
    public List<OrdenResponse> mias(Long usuarioId) {
        return ordenRepository.findByUsuario_IdOrderByFechaDesc(usuarioId).stream().map(OrdenResponse::from).toList();
    }

    /** Detalle de una orden: el ADMIN ve todas; el cliente solo las suyas (las ajenas responden 404). */
    @Transactional(readOnly = true)
    public OrdenResponse buscarPorId(Long id, UsuarioAutenticado usuario) {
        Orden o = obtener(id);
        boolean esDueno = o.getUsuario() != null && o.getUsuario().getId().equals(usuario.id());
        if (!usuario.esAdmin() && !esDueno) {
            throw ApiException.notFound("Orden no encontrada");
        }
        return OrdenResponse.from(o);
    }

    /**
     * Cambio manual de estado [ADMIN]. Mantiene el stock coherente:
     * - si deja de estar PAGADA (anulación), el stock vuelve a la bodega;
     * - si pasa a PAGADA, se descuenta el stock (validando que alcance).
     */
    public OrdenResponse cambiarEstado(Long id, String estadoTexto) {
        EstadoOrden nuevo = EstadoOrden.desde(estadoTexto);
        if (nuevo == null) throw ApiException.badRequest("Estado inválido: usa pendiente, pagada o rechazada");
        Orden o = obtener(id);
        EstadoOrden actual = o.getEstado();
        if (actual == nuevo) return OrdenResponse.from(o);

        if (actual == EstadoOrden.PAGADA) {
            for (OrdenItem i : o.getItems()) {
                Producto p = bloquear(i.getProducto().getId());
                p.setStock(p.getStock() + i.getCantidad());
            }
        } else if (nuevo == EstadoOrden.PAGADA) {
            for (OrdenItem i : o.getItems()) {
                Producto p = bloquear(i.getProducto().getId());
                if (p.getStock() < i.getCantidad()) {
                    throw ApiException.conflict("Stock insuficiente para " + p.getNombre() + " (quedan " + p.getStock() + ")");
                }
                p.setStock(p.getStock() - i.getCantidad());
            }
        }
        o.setEstado(nuevo);
        return OrdenResponse.from(o);
    }

    private Producto bloquear(Long productoId) {
        return productoRepository.findByIdForUpdate(productoId)
                .orElseThrow(() -> ApiException.conflict("Un producto de la orden ya no existe"));
    }

    private Orden obtener(Long id) {
        return ordenRepository.findById(id).orElseThrow(() -> ApiException.notFound("Orden no encontrada"));
    }
}
