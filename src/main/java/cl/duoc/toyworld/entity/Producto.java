package cl.duoc.toyworld.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Juguete a la venta. Los nombres de los campos coinciden con los que usa el frontend React. */
@Entity
@Table(name = "productos")
@Getter
@Setter
@NoArgsConstructor
public class Producto {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Código interno único, por ejemplo JW-001. */
    @Column(nullable = false, unique = true, length = 20)
    private String codigo;

    @Column(nullable = false, length = 100)
    private String nombre;

    @Column(length = 500)
    private String descripcion;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "categoria_id")
    private Categoria categoria;

    /** Precio en CLP, sin decimales. */
    @Column(nullable = false)
    private Integer precio;

    /** Porcentaje de descuento (0 a 90). Mayor que 0 = producto en oferta. */
    @Column(nullable = false)
    private Integer descuento = 0;

    @Column(nullable = false)
    private Integer stock;

    /** Bajo o igual a este valor el producto aparece en "productos críticos". */
    @Column(nullable = false)
    private Integer stockCritico = 5;

    @Column(nullable = false)
    private boolean activo = true;

    @Column(nullable = false)
    private boolean destacado = false;

    @Column(length = 500)
    private String img;

    /** Precio aplicando el descuento, redondeado al peso (misma regla que el frontend). */
    public int precioFinal() {
        int d = Math.max(0, Math.min(descuento == null ? 0 : descuento, 90));
        return (int) Math.round(precio * (1 - d / 100.0));
    }
}
