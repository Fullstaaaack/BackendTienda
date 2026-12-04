package cl.duoc.toyworld.repository;

import cl.duoc.toyworld.entity.Producto;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ProductoRepository extends JpaRepository<Producto, Long> {
    List<Producto> findAllByOrderByIdAsc();

    boolean existsByCodigoIgnoreCase(String codigo);

    boolean existsByCodigoIgnoreCaseAndIdNot(String codigo, Long id);

    boolean existsByCategoria_Id(Long categoriaId);

    /** Productos con stock bajo o igual al crítico (para el panel de administración). */
    @Query("select p from Producto p where p.stock <= p.stockCritico order by p.stock asc")
    List<Producto> findCriticos();

    /**
     * SELECT ... FOR UPDATE: bloquea la fila mientras se procesa una compra,
     * así dos compras simultáneas no dejan el stock negativo. Lo usa OrdenService.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Producto p where p.id = :id")
    Optional<Producto> findByIdForUpdate(@Param("id") Long id);
}
