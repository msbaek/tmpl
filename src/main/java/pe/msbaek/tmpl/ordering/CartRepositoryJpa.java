package pe.msbaek.tmpl.ordering;

import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

interface CartRepositoryJpa extends JpaRepository<Cart, Long> {

    @Override
    @EntityGraph(attributePaths = "lines")
    Optional<Cart> findById(Long id);
}
