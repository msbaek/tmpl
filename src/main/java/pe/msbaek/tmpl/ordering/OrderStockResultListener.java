package pe.msbaek.tmpl.ordering;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import pe.msbaek.tmpl.stock.StockDeductionRejected;

/// Cancels the order when stock rejects the deduction. Runs in its own ordering transaction,
/// after the stock transaction has committed (rule 24).
@Component
public class OrderStockResultListener {

    private final OrderRepository orderRepository;

    public OrderStockResultListener(OrderRepository orderRepository) {
        this.orderRepository = orderRepository;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void onRejected(StockDeductionRejected event) {
        Order order = orderRepository.findById(event.orderId()).orElseThrow();
        order.cancel();
        orderRepository.save(order);
    }
}
