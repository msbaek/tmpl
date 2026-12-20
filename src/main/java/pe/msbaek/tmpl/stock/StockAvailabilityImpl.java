package pe.msbaek.tmpl.stock;

import org.springframework.stereotype.Component;

@Component
public class StockAvailabilityImpl implements StockAvailability {

    private final ProductRepository productRepository;

    public StockAvailabilityImpl(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    @Override
    public boolean covers(long productId, int quantity) {
        // A product unknown to stock has no stock, so it covers nothing.
        return productRepository.findById(productId)
                .map(product -> !product.isShortFor(quantity))
                .orElse(false);
    }
}
