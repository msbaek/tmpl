package pe.msbaek.tmpl.ordering;

import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

interface OrderRepositoryJpa extends JpaRepository<Order, Long> {

    @Override
    @EntityGraph(attributePaths = "lines")
    Optional<Order> findById(Long id);
}
