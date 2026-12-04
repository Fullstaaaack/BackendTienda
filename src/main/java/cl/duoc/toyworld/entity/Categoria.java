package cl.duoc.toyworld.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Categoría de juguetes (Peluches, Vehículos, Construcción...). */
@Entity
@Table(name = "categorias")
@Getter
@Setter
@NoArgsConstructor
public class Categoria {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 40)
    private String nombre;

    /** Versión del nombre apta para URL: "Juegos de Mesa" -> "juegos-de-mesa". La usa el frontend en /categorias/:slug. */
    @Column(nullable = false, unique = true, length = 60)
    private String slug;

    @Column(length = 200)
    private String descripcion;

    @Column(length = 500)
    private String img;

    public Categoria(String nombre, String slug, String descripcion, String img) {
        this.nombre = nombre;
        this.slug = slug;
        this.descripcion = descripcion;
        this.img = img;
    }
}
