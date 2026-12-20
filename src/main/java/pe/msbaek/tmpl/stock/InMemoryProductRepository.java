package pe.msbaek.tmpl.stock;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Repository;

/// Stores and returns copies, as the other in-memory adapters do.
@Repository
@Profile("inMemory")
public class InMemoryProductRepository implements ProductRepository {

    private final Map<Long, Product> products = new ConcurrentHashMap<>();

    @Override
    public Product save(Product product) {
        products.put(product.getId(), copyOf(product));
        return copyOf(product);
    }

    @Override
    public Optional<Product> findById(Long id) {
        return Optional.ofNullable(products.get(id)).map(this::copyOf);
    }

    private Product copyOf(Product source) {
        return new Product(source.getId(), source.getStock());
    }
}
