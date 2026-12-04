package cl.duoc.toyworld.repository;

import cl.duoc.toyworld.entity.Blog;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface BlogRepository extends JpaRepository<Blog, Long> {
    List<Blog> findAllByOrderByFechaDesc();
}
