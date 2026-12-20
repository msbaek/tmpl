package pe.msbaek.tmpl.stock;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import pe.msbaek.tmpl.ordering.OrderCreated;

/// Deducts the stock of a created order in its own stock transaction.
/// REQUIRES_NEW: right after the commit the finished transaction's resources are still bound,
/// so a REQUIRED call would not commit its changes.
@Component
public class OrderCreatedStockListener {

    private final ProductRepository productRepository;
    private final ApplicationEventPublisher eventPublisher;

    public OrderCreatedStockListener(ProductRepository productRepository, ApplicationEventPublisher eventPublisher) {
        this.productRepository = productRepository;
        this.eventPublisher = eventPublisher;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void onOrderCreated(OrderCreated event) {
        // Every line is checked before any line is deducted, so a rejection leaves every stock unchanged.
        if (anyLineIsShort(event)) {
            // Published inside this transaction; the ordering listener runs after it commits.
            eventPublisher.publishEvent(new StockDeductionRejected(event.orderId()));
            return;
        }
        for (OrderCreated.Line line : event.lines()) {
            Product product = productRepository.findById(line.productId()).orElseThrow();
            product.deduct(line.quantity());
            productRepository.save(product);
        }
        eventPublisher.publishEvent(new StockDeducted(event.orderId()));
    }

    private boolean anyLineIsShort(OrderCreated event) {
        for (OrderCreated.Line line : event.lines()) {
            Product product = productRepository.findById(line.productId()).orElseThrow();
            if (product.isShortFor(line.quantity())) {
                return true;
            }
        }
        return false;
    }
}
