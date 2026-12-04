package cl.duoc.toyworld.repository;

import cl.duoc.toyworld.entity.OrdenItem;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OrdenItemRepository extends JpaRepository<OrdenItem, Long> {
    boolean existsByProducto_Id(Long productoId);
}
