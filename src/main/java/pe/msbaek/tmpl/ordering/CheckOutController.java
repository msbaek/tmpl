package pe.msbaek.tmpl.ordering;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import pe.msbaek.tmpl.stock.StockAvailability;

/// Thin controller: no service layer.
/// The cartId path variable is a Long, so a non-numeric id is rejected with 400 by Spring
/// (type mismatch, see GlobalExceptionHandler).
@RestController
public class CheckOutController {

    private final CartRepository cartRepository;
    private final OrderRepository orderRepository;
    private final StockAvailability stockAvailability;
    private final ApplicationEventPublisher eventPublisher;

    public CheckOutController(CartRepository cartRepository, OrderRepository orderRepository,
                              StockAvailability stockAvailability, ApplicationEventPublisher eventPublisher) {
        this.cartRepository = cartRepository;
        this.orderRepository = orderRepository;
        this.stockAvailability = stockAvailability;
        this.eventPublisher = eventPublisher;
    }

    /// The order and the cart status change commit in one ordering transaction.
    /// The event is published inside it; stock deducts after the commit, in its own transaction.
    @PostMapping("/carts/{cartId}/checkout")
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public void checkOut(@PathVariable Long cartId) {
        Cart cart = cartRepository.findById(cartId).orElseThrow(() -> new CartNotFoundException(cartId));

        Order order = orderRepository.save(cart.checkOut(stockAvailability));
        cartRepository.save(cart);

        eventPublisher.publishEvent(order.created());
    }
}
