package pe.msbaek.tmpl.ordering;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import pe.msbaek.tmpl.stock.StockAvailability;

/// The ordering transaction of a check-out: the order and the cart status change commit together.
///
/// It is a separate bean, not the controller method, because the stock deduction and the response
/// come after this transaction: the controller publishes the returned event once this transaction
/// has committed and released its connection.
@Component
public class CartCheckOut {

    private final CartRepository cartRepository;
    private final OrderRepository orderRepository;
    private final StockAvailability stockAvailability;

    public CartCheckOut(CartRepository cartRepository, OrderRepository orderRepository,
                        StockAvailability stockAvailability) {
        this.cartRepository = cartRepository;
        this.orderRepository = orderRepository;
        this.stockAvailability = stockAvailability;
    }

    /// Returns the event of the created order. It is not published here: a listener called inside this
    /// transaction would deduct before the order is committed.
    @Transactional
    public OrderCreated checkOut(long cartId) {
        Cart cart = cartRepository.findById(cartId).orElseThrow(() -> new CartNotFoundException(cartId));

        Order order = orderRepository.save(cart.checkOut(stockAvailability));
        cartRepository.save(cart);

        return order.created();
    }
}
