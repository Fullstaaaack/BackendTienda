package cl.duoc.toyworld.repository;

import cl.duoc.toyworld.entity.EstadoOrden;
import cl.duoc.toyworld.entity.Orden;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface OrdenRepository extends JpaRepository<Orden, Long> {
    List<Orden> findByUsuario_IdOrderByFechaDesc(Long usuarioId);

    List<Orden> findAllByOrderByFechaDesc();

    List<Orden> findByEstadoOrderByFechaDesc(EstadoOrden estado);

    boolean existsByUsuario_Id(Long usuarioId);
}
