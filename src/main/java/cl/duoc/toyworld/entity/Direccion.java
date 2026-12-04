package cl.duoc.toyworld.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Dirección de despacho. Se guarda dentro de la tabla del usuario y de la orden (no es una tabla aparte). */
@Embeddable
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Direccion {

    @Column(length = 120)
    private String calle;

    @Column(length = 30)
    private String depto;

    @Column(length = 60)
    private String region;

    @Column(length = 60)
    private String comuna;
}
