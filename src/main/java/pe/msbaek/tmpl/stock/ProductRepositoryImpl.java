package pe.msbaek.tmpl.stock;

import java.util.Optional;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Repository;

/// Named after the port, not after ProductRepositoryJpa (see CartRepositoryImpl).
@Repository
@Profile("!inMemory")
public class ProductRepositoryImpl implements ProductRepository {

    private final ProductRepositoryJpa productRepositoryJpa;

    public ProductRepositoryImpl(ProductRepositoryJpa productRepositoryJpa) {
        this.productRepositoryJpa = productRepositoryJpa;
    }

    @Override
    public Product save(Product product) {
        return productRepositoryJpa.save(product);
    }

    @Override
    public Optional<Product> findById(Long id) {
        return productRepositoryJpa.findById(id);
    }
}
