package pe.msbaek.tmpl.ordering;

import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import pe.msbaek.tmpl.stock.StockDeducted;
import pe.msbaek.tmpl.stock.StockDeductionRejected;

/// Confirms the order when stock has deducted its lines and cancels it when stock rejected the deduction.
/// Stock publishes the result after its transaction has ended, so each method runs in its own
/// ordering transaction (rule 24). REQUIRES_NEW: the resources of the check-out transaction,
/// which has already committed, are still bound to the thread.
@Component
public class OrderStockResultListener {

    private final OrderRepository orderRepository;

    public OrderStockResultListener(OrderRepository orderRepository) {
        this.orderRepository = orderRepository;
    }

    @EventListener
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void onDeducted(StockDeducted event) {
        Order order = orderRepository.findById(event.orderId()).orElseThrow();
        order.confirm();
        orderRepository.save(order);
    }

    @EventListener
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void onRejected(StockDeductionRejected event) {
        Order order = orderRepository.findById(event.orderId()).orElseThrow();
        order.cancel();
        orderRepository.save(order);
    }
}
