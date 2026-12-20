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
        return !productRepository.findById(productId).orElseThrow().isShortFor(quantity);
    }
}
