package pe.msbaek.tmpl.stock;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.ConcurrencyFailureException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import pe.msbaek.tmpl.ordering.OrderCreated;

/// Deducts the stock of a created order after the ordering transaction committed, and tells
/// ordering the result. The deduction itself is the stock transaction in StockDeduction.
///
/// This method has no transaction of its own: a conflict with a competing deduction fails at
/// the commit of the stock transaction, and has to be caught outside of it.
@Component
public class OrderCreatedStockListener {

    private final StockDeduction stockDeduction;
    private final ApplicationEventPublisher eventPublisher;

    public OrderCreatedStockListener(StockDeduction stockDeduction, ApplicationEventPublisher eventPublisher) {
        this.stockDeduction = stockDeduction;
        this.eventPublisher = eventPublisher;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onOrderCreated(OrderCreated event) {
        try {
            stockDeduction.deduct(event);
        } catch (InsufficientStockException | ConcurrencyFailureException e) {
            // Short stock and a conflict with a competing deduction are both a rejection: nothing was deducted.
            // ConcurrencyFailureException covers an optimistic lock failure and a lost lock (a deadlock victim).
            eventPublisher.publishEvent(new StockDeductionRejected(event.orderId()));
            return;
        }
        eventPublisher.publishEvent(new StockDeducted(event.orderId()));
    }
}
