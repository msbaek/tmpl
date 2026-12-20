package pe.msbaek.tmpl.ordering;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import pe.msbaek.tmpl.stock.StockAvailability;

/// The ordering transaction of a check-out: the order and the cart status change commit together.
///
/// It is a separate bean, not the controller method, because the response carries the order status
/// after the stock deduction. The deduction runs after this transaction commits, so the transaction
/// has to end before the controller builds the response.
@Component
public class CartCheckOut {

    private final CartRepository cartRepository;
    private final OrderRepository orderRepository;
    private final StockAvailability stockAvailability;
    private final ApplicationEventPublisher eventPublisher;

    public CartCheckOut(CartRepository cartRepository, OrderRepository orderRepository,
                        StockAvailability stockAvailability, ApplicationEventPublisher eventPublisher) {
        this.cartRepository = cartRepository;
        this.orderRepository = orderRepository;
        this.stockAvailability = stockAvailability;
        this.eventPublisher = eventPublisher;
    }

    /// Returns the id of the created order.
    /// The event is published inside the transaction; stock deducts after the commit, in its own transaction.
    @Transactional
    public long checkOut(long cartId) {
        Cart cart = cartRepository.findById(cartId).orElseThrow(() -> new CartNotFoundException(cartId));

        Order order = orderRepository.save(cart.checkOut(stockAvailability));
        cartRepository.save(cart);

        eventPublisher.publishEvent(order.created());
        return order.getId();
    }
}
