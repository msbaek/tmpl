package pe.msbaek.tmpl.ordering;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/// Thin controller.
/// The cartId path variable is a Long, so a non-numeric id is rejected with 400 by Spring
/// (type mismatch, see GlobalExceptionHandler).
///
/// This method is not the transaction boundary: one request runs three transactions in a row,
/// each finished before the next starts, so the request holds one connection at a time.
/// 1. ordering (CartCheckOut): the order and the cart status change
/// 2. stock (StockDeduction): the deduction, started by the event published below
/// 3. ordering (OrderStockResultListener): the order status, started by the result event of stock
@RestController
public class CheckOutController {

    private final CartCheckOut cartCheckOut;
    private final OrderRepository orderRepository;
    private final ApplicationEventPublisher eventPublisher;

    public CheckOutController(CartCheckOut cartCheckOut, OrderRepository orderRepository,
                              ApplicationEventPublisher eventPublisher) {
        this.cartCheckOut = cartCheckOut;
        this.orderRepository = orderRepository;
        this.eventPublisher = eventPublisher;
    }

    @PostMapping("/carts/{cartId}/checkout")
    @ResponseStatus(HttpStatus.CREATED)
    public CheckOutResponse checkOut(@PathVariable Long cartId) {
        OrderCreated orderCreated = cartCheckOut.checkOut(cartId);

        // Published after the commit above. The listeners run here, in this thread, before the next line.
        eventPublisher.publishEvent(orderCreated);

        Order order = orderRepository.findById(orderCreated.orderId()).orElseThrow();
        return new CheckOutResponse(order.getId(), order.getStatus().name());
    }

    /// The status is the order status after the stock deduction: CONFIRMED or CANCELLED.
    /// An exception other than a rejection in the deduction fails the request; the order then stays CREATED.
    public record CheckOutResponse(long orderId, String status) {
    }
}
