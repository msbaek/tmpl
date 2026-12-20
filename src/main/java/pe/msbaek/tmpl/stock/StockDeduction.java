package pe.msbaek.tmpl.stock;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import pe.msbaek.tmpl.ordering.OrderCreated;

/// The stock transaction of an order: every line is deducted, or none is.
///
/// REQUIRES_NEW: it is called right after the ordering transaction committed, while the resources
/// of that finished transaction are still bound, so a REQUIRED call would not commit its changes.
/// It is a separate bean, so the caller sees a failure of the commit (an optimistic lock conflict).
@Component
public class StockDeduction {

    private final ProductRepository productRepository;

    public StockDeduction(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    /// Every line is checked before any line is deducted, so a rejection leaves every stock unchanged
    /// even where no transaction rolls back (the in-memory adapter).
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void deduct(OrderCreated event) {
        for (OrderCreated.Line line : event.lines()) {
            Product product = productRepository.findById(line.productId()).orElseThrow();
            if (product.isShortFor(line.quantity())) {
                throw new InsufficientStockException(product.getId(), product.getStock(), line.quantity());
            }
        }
        for (OrderCreated.Line line : event.lines()) {
            Product product = productRepository.findById(line.productId()).orElseThrow();
            product.deduct(line.quantity());
            productRepository.save(product);
        }
    }
}
