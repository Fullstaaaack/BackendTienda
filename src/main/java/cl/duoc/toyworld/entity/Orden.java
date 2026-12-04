package cl.duoc.toyworld.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * Orden de compra (boleta). Guarda una COPIA de los datos del cliente y de la dirección
 * al momento de comprar: si después el usuario cambia su dirección, la boleta no cambia.
 * Se llama "Orden" y su tabla "ordenes" porque ORDER es palabra reservada en SQL.
 */
@Entity
@Table(name = "ordenes")
@Getter
@Setter
@NoArgsConstructor
public class Orden {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Número visible para el cliente, formato TW-AAAA#### (ej: TW-20260005). */
    @Column(unique = true, length = 20)
    private String numero;

    @Column(nullable = false, updatable = false)
    private Instant fecha = Instant.now();

    /** Usuario que compró. Puede ser null si compró como visitante (el frontend lo permite). */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "usuario_id")
    private Usuario usuario;

    @Column(nullable = false, length = 50)
    private String clienteNombre;

    @Column(nullable = false, length = 100)
    private String clienteApellidos;

    @Column(nullable = false, length = 120)
    private String clienteCorreo;

    @Embedded
    private Direccion direccion;

    @Column(length = 200)
    private String indicaciones;

    /** estandar, express o retiro. */
    @Column(nullable = false, length = 20)
    private String tipoEnvio;

    @Column(nullable = false)
    private Integer costoEnvio;

    /** Calculados SIEMPRE en el servidor con los precios de la base de datos. */
    @Column(nullable = false)
    private Integer subtotal;

    @Column(nullable = false)
    private Integer total;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EstadoOrden estado = EstadoOrden.PENDIENTE;

    @OneToMany(mappedBy = "orden", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<OrdenItem> items = new ArrayList<>();

    public void agregarItem(OrdenItem item) {
        item.setOrden(this);
        items.add(item);
    }
}
