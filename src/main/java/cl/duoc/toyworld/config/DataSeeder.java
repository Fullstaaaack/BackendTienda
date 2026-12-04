package cl.duoc.toyworld.config;

import cl.duoc.toyworld.entity.*;
import cl.duoc.toyworld.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import cl.duoc.toyworld.service.OrdenService;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Carga los datos iniciales de ToyWorld (los mismos del db.json de json-server),
 * SOLO si las tablas están vacías. Así no se duplican al reiniciar.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DataSeeder implements CommandLineRunner {

    private final RolRepository rolRepository;
    private final UsuarioRepository usuarioRepository;
    private final CategoriaRepository categoriaRepository;
    private final ProductoRepository productoRepository;
    private final BlogRepository blogRepository;
    private final OrdenRepository ordenRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.seed.admin-email}")
    private String adminEmail;
    @Value("${app.seed.admin-password}")
    private String adminPassword;
    @Value("${app.seed.user-email}")
    private String userEmail;
    @Value("${app.seed.user-password}")
    private String userPassword;

    @Override
    @Transactional
    public void run(String... args) {
        Rol admin = rolRepository.findByNombre(Rol.ADMIN).orElseGet(() -> rolRepository.save(new Rol(Rol.ADMIN)));
        Rol cliente = rolRepository.findByNombre(Rol.CLIENTE).orElseGet(() -> rolRepository.save(new Rol(Rol.CLIENTE)));

        if (usuarioRepository.count() == 0) {
            crearUsuario("11111111-1", "Fernando", "Campos", adminEmail, adminPassword, admin, "+56912344321",
                    new Direccion("Av. Providencia 1234", "Of. 501", "Región Metropolitana de Santiago", "Providencia"));
            crearUsuario("12345678-5", "Alejandra", "Lagos", userEmail, userPassword, cliente, "+56987654321",
                    new Direccion("Los Crisantemos 450", "Depto 603", "Región Metropolitana de Santiago", "Cerrillos"));
            crearUsuario("9876543-3", "Elizabeth", "Lagos", "el.lagos@example.com", userPassword, cliente, null,
                    new Direccion("Calle Valparaíso 77", null, "Región de Valparaíso", "Viña del Mar"));
            Usuario inactivo = crearUsuario("15555555-6", "Alfonso", "Fuentes", "alfus@example.com", userPassword, cliente, null,
                    new Direccion("O'Higgins 1020", null, "Región del Biobío", "Concepción"));
            inactivo.setActivo(false);
            log.warn("Usuarios de prueba creados ({} / {}). Cambia sus contraseñas fuera de desarrollo.", adminEmail, userEmail);
        }

        if (categoriaRepository.count() == 0) {
            crearCategoria("Peluches", "peluches", "Amigos suaves para abrazar.", "/img/oso-peluche.webp");
            crearCategoria("Vehículos", "vehiculos", "Autos, pistas y control remoto.", "/img/auto-control-remoto.avif");
            crearCategoria("Construcción", "construccion", "Bloques y sets para crear.", "/img/set-lego.jpg");
            crearCategoria("Muñecas", "munecas", "Muñecas y accesorios.", "/img/muneca-barbie.webp");
            crearCategoria("Juegos de Mesa", "juegos-de-mesa", "Diversión en familia.", "/img/monopoly.jpg");
            crearCategoria("Aire Libre", "aire-libre", "Para jugar al sol.", "/img/pistola-agua.webp");
            crearCategoria("Didácticos", "didacticos", "Aprender jugando.", "/img/kit-ciencia.svg");
        }

        if (productoRepository.count() == 0) {
            Map<String, Categoria> cat = categoriaRepository.findAll().stream()
                    .collect(Collectors.toMap(Categoria::getSlug, Function.identity()));
            //           código    nombre                          categoría         precio desc stock crít activo destacado img
            producto(cat, "JW-001", "Oso de Peluche Gigante 1m", "peluches", 19990, 0, 12, 5, true, true, "/img/oso-peluche.webp",
                    "Oso de peluche de un metro de alto, relleno hipoalergénico y tela ultra suave. Ideal para regalar.");
            producto(cat, "JW-002", "Auto Ferrari Control Remoto", "vehiculos", 24990, 15, 30, 8, true, true, "/img/auto-control-remoto.avif",
                    "Réplica a escala 1:18 con control remoto de 2.4 GHz, luces LED y batería recargable.");
            producto(cat, "JW-003", "Set Lego Star Wars X-Wing", "construccion", 45990, 10, 15, 5, true, true, "/img/set-lego.jpg",
                    "Set de construcción de 474 piezas con 3 minifiguras. Recomendado desde los 9 años.");
            producto(cat, "JW-004", "Muñeca Articulada Barbie", "munecas", 12990, 0, 45, 10, true, false, "/img/muneca-barbie.webp",
                    "Muñeca con 22 puntos de articulación, incluye ropa intercambiable y accesorios.");
            producto(cat, "JW-005", "Juego de Mesa Monopoly", "juegos-de-mesa", 18990, 20, 4, 5, true, false, "/img/monopoly.jpg",
                    "El clásico juego de compra y venta de propiedades. De 2 a 6 jugadores.");
            producto(cat, "JW-006", "Pistola de Agua Nerf Super", "aire-libre", 15990, 0, 0, 5, false, false, "/img/pistola-agua.webp",
                    "Lanzador de agua con depósito de 1 litro y alcance de hasta 10 metros.");
            producto(cat, "JW-007", "Pista de Autos Hot Wheels", "vehiculos", 29990, 0, 20, 5, true, true, "/img/pista-autos.jpg",
                    "Pista con loop, lanzador y 2 autos incluidos. Compatible con otras pistas Hot Wheels.");
            producto(cat, "JW-008", "Rompecabezas 1000 Piezas", "juegos-de-mesa", 9990, 0, 0, 3, true, false, "/img/rompecabezas.webp",
                    "Rompecabezas de paisaje de 1000 piezas, 70 x 50 cm terminado.");
            producto(cat, "JW-009", "Kit de Ciencia Volcán", "didacticos", 14990, 25, 18, 5, true, false, "/img/kit-ciencia.svg",
                    "Construye y haz erupcionar tu propio volcán. Incluye guía de 10 experimentos.");
            producto(cat, "JW-010", "Cubo Mágico 3x3", "didacticos", 6990, 0, 3, 5, true, false, "/img/cubo-magico.svg",
                    "Cubo de velocidad con giro suave y stickers de alta durabilidad.");
            producto(cat, "JW-011", "Dinosaurio T-Rex de Peluche", "peluches", 11990, 10, 22, 5, true, false, "/img/trex-peluche.svg",
                    "Tiranosaurio de peluche de 45 cm con detalles bordados.");
            producto(cat, "JW-012", "Bicicleta Infantil Aro 12", "aire-libre", 69990, 0, 6, 3, true, false, "/img/bicicleta.svg",
                    "Bicicleta con ruedas de apoyo, frenos V-brake y canasto delantero.");
        }

        if (blogRepository.count() == 0) {
            blog("5 juguetes que estimulan la creatividad", LocalDate.of(2026, 9, 15), "/img/set-lego.jpg",
                    "Los juguetes de construcción y los kits didácticos ayudan a los niños a resolver problemas mientras se divierten.",
                    "Jugar no es sólo pasar el rato: es la forma en que los niños exploran el mundo. Los juguetes abiertos, aquellos que no tienen una sola forma correcta de usarse, son los que más desarrollan la creatividad.",
                    "Los sets de construcción como los bloques encajables permiten planificar, equivocarse y volver a intentar. Los kits de ciencia, por su parte, despiertan la curiosidad con experimentos simples y seguros.",
                    "En ToyWorld seleccionamos productos que acompañan cada etapa del desarrollo. Revisa nuestra categoría Didácticos y encuentra el regalo ideal.");
            blog("Cómo elegir el juguete según la edad", LocalDate.of(2026, 10, 5), "/img/oso-peluche.webp",
                    "Una guía rápida para acertar con el regalo: seguridad, intereses y etapas del desarrollo.",
                    "Antes de comprar, revisa la edad recomendada en el empaque: no es una sugerencia de dificultad, sino una indicación de seguridad (por ejemplo, piezas pequeñas en menores de 3 años).",
                    "Entre 0 y 3 años, los peluches y juguetes sensoriales son los favoritos. De 4 a 7 años destacan los vehículos, muñecas y juegos de roles. Desde los 8 años, los juegos de mesa y sets complejos ganan protagonismo.",
                    "Si tienes dudas, escríbenos desde la página de Contacto y te ayudamos a elegir.");
        }

        // Historial de ejemplo para el dashboard y "Mis compras" (no descuenta stock: son compras pasadas)
        if (ordenRepository.count() == 0) {
            Map<String, Producto> prod = productoRepository.findAll().stream()
                    .collect(Collectors.toMap(Producto::getCodigo, Function.identity()));
            Usuario alejandra = usuarioRepository.findByCorreo(Usuario.normalizarCorreo(userEmail)).orElse(null);
            Usuario elizabeth = usuarioRepository.findByCorreo("el.lagos@example.com").orElse(null);

            orden("TW-20261001", "2026-10-01T14:22:00Z", alejandra, "Alejandra", "Lagos", "alagos@example.com",
                    new Direccion("Los Crisantemos 450", "Depto 603", "Región Metropolitana de Santiago", "Cerrillos"), null, "estandar", EstadoOrden.PAGADA,
                    List.of(item(prod.get("JW-001"), 1), item(prod.get("JW-004"), 2)));
            orden("TW-20261012", "2026-10-12T19:05:00Z", elizabeth, "Elizabeth", "Lagos", "el.lagos@example.com",
                    new Direccion("Calle Valparaíso 77", null, "Región de Valparaíso", "Viña del Mar"), "Dejar en conserjería",
                    "express", EstadoOrden.PAGADA, List.of(item(prod.get("JW-003"), 1)));
            orden("TW-20261020", "2026-10-20T11:40:00Z", null, "Pedro", "Soto", "pedro.soto@example.com",
                    new Direccion("Av. Alemania 300", null, "Región de la Araucanía", "Temuco"), null,
                    "estandar", EstadoOrden.RECHAZADA, List.of(item(prod.get("JW-007"), 1)));
            orden("TW-20261028", "2026-10-28T16:10:00Z", alejandra, "Alejandra", "Lagos", "alagos@example.com",
                    new Direccion("Los Crisantemos 450", "Depto 603", "Región Metropolitana de Santiago", "Cerrillos"), null, "retiro", EstadoOrden.PAGADA,
                    List.of(item(prod.get("JW-002"), 1), item(prod.get("JW-009"), 2)));
        }
    }

    private void blog(String titulo, LocalDate fecha, String img, String resumen, String... parrafos) {
        Blog b = new Blog();
        b.setTitulo(titulo);
        b.setAutor("Equipo ToyWorld");
        b.setFecha(fecha);
        b.setImg(img);
        b.setResumen(resumen);
        b.setContenido(new ArrayList<>(List.of(parrafos)));
        blogRepository.save(b);
    }

    private OrdenItem item(Producto p, int cantidad) {
        OrdenItem i = new OrdenItem();
        i.setProducto(p);
        i.setNombreProducto(p.getNombre());
        i.setImg(p.getImg());
        i.setPrecioUnitario(p.precioFinal());
        i.setCantidad(cantidad);
        i.setSubtotal(p.precioFinal() * cantidad);
        return i;
    }

    private void orden(String numero, String fecha, Usuario usuario, String nombre, String apellidos, String correo,
                       Direccion direccion, String indicaciones, String tipoEnvio, EstadoOrden estado, List<OrdenItem> items) {
        Orden o = new Orden();
        o.setNumero(numero);
        o.setFecha(Instant.parse(fecha));
        o.setUsuario(usuario);
        o.setClienteNombre(nombre);
        o.setClienteApellidos(apellidos);
        o.setClienteCorreo(correo);
        o.setDireccion(direccion);
        o.setIndicaciones(indicaciones);
        o.setTipoEnvio(tipoEnvio);
        o.setCostoEnvio(OrdenService.COSTOS_ENVIO.get(tipoEnvio));
        items.forEach(o::agregarItem);
        int subtotal = items.stream().mapToInt(OrdenItem::getSubtotal).sum();
        o.setSubtotal(subtotal);
        o.setTotal(subtotal + o.getCostoEnvio());
        o.setEstado(estado);
        ordenRepository.save(o);
    }

    private Usuario crearUsuario(String run, String nombre, String apellidos, String correo, String clave, Rol rol,
                              String telefono, Direccion direccion) {
        Usuario u = new Usuario();
        u.setRun(run);
        u.setNombre(nombre);
        u.setApellidos(apellidos);
        u.setCorreo(Usuario.normalizarCorreo(correo));
        u.setClave(passwordEncoder.encode(clave));
        u.setRol(rol);
        u.setTelefono(telefono);
        u.setDireccion(direccion);
        return usuarioRepository.save(u);
    }

    private void crearCategoria(String nombre, String slug, String descripcion, String img) {
        categoriaRepository.save(new Categoria(nombre, slug, descripcion, img));
    }

    private void producto(Map<String, Categoria> cat, String codigo, String nombre, String slugCategoria, int precio,
                          int descuento, int stock, int stockCritico, boolean activo, boolean destacado, String img,
                          String descripcion) {
        Producto p = new Producto();
        p.setCodigo(codigo);
        p.setNombre(nombre);
        p.setCategoria(cat.get(slugCategoria));
        p.setPrecio(precio);
        p.setDescuento(descuento);
        p.setStock(stock);
        p.setStockCritico(stockCritico);
        p.setActivo(activo);
        p.setDestacado(destacado);
        p.setImg(img);
        p.setDescripcion(descripcion);
        productoRepository.save(p);
    }
}
