package cl.duoc.toyworld.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** Artículo del blog de ToyWorld. El contenido es una lista de párrafos (igual que en el frontend). */
@Entity
@Table(name = "blogs")
@Getter
@Setter
@NoArgsConstructor
public class Blog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 150)
    private String titulo;

    @Column(nullable = false, length = 80)
    private String autor;

    @Column(nullable = false)
    private LocalDate fecha;

    @Column(length = 500)
    private String img;

    @Column(nullable = false, length = 300)
    private String resumen;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "blog_parrafos", joinColumns = @JoinColumn(name = "blog_id"))
    @OrderColumn(name = "orden")
    @Column(name = "texto", nullable = false, length = 2000)
    private List<String> contenido = new ArrayList<>();
}
