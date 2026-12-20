package pe.msbaek.tmpl.stock;

import org.springframework.data.jpa.repository.JpaRepository;

interface ProductRepositoryJpa extends JpaRepository<Product, Long> {
}
