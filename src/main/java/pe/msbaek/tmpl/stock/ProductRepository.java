package pe.msbaek.tmpl.stock;

import java.util.Optional;

/// The port of the stock context.
public interface ProductRepository {

    Product save(Product product);

    Optional<Product> findById(Long id);
}
