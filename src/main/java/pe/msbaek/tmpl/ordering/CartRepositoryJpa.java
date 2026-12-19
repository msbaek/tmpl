package pe.msbaek.tmpl.ordering;

import org.springframework.data.jpa.repository.JpaRepository;

interface CartRepositoryJpa extends JpaRepository<Cart, Long> {
}
