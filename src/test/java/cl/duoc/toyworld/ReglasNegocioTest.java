package cl.duoc.toyworld;

import cl.duoc.toyworld.entity.Producto;
import cl.duoc.toyworld.service.CategoriaService;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Pruebas unitarias simples (sin base de datos). Las de integración están en el paquete api. */
class ReglasNegocioTest {

    @Test
    void slugQuitaTildesYEspacios() {
        assertEquals("juegos-de-mesa", CategoriaService.slugify("Juegos de Mesa"));
        assertEquals("munecas", CategoriaService.slugify("Muñecas"));
        assertEquals("didacticos", CategoriaService.slugify("  Didácticos "));
    }

    @Test
    void precioFinalAplicaDescuento() {
        Producto p = new Producto();
        p.setPrecio(24990);
        p.setDescuento(15);
        assertEquals(21242, p.precioFinal());
        p.setDescuento(0);
        assertEquals(24990, p.precioFinal());
    }
}
