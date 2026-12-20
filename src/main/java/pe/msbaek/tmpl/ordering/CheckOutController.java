package pe.msbaek.tmpl.ordering;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/// Thin controller.
/// The cartId path variable is a Long, so a non-numeric id is rejected with 400 by Spring
/// (type mismatch, see GlobalExceptionHandler).
///
/// This method is not the transaction boundary: one request runs several transactions
/// (ordering in CartCheckOut, then stock, then ordering again for the order status).
/// The response is built after all of them, from the order as it is then.
@RestController
public class CheckOutController {

    private final CartCheckOut cartCheckOut;
    private final OrderRepository orderRepository;

    public CheckOutController(CartCheckOut cartCheckOut, OrderRepository orderRepository) {
        this.cartCheckOut = cartCheckOut;
        this.orderRepository = orderRepository;
    }

    @PostMapping("/carts/{cartId}/checkout")
    @ResponseStatus(HttpStatus.CREATED)
    public CheckOutResponse checkOut(@PathVariable Long cartId) {
        long orderId = cartCheckOut.checkOut(cartId);

        Order order = orderRepository.findById(orderId).orElseThrow();
        return new CheckOutResponse(order.getId(), order.getStatus().name());
    }

    /// The status is the order status after the stock deduction: CONFIRMED or CANCELLED.
    public record CheckOutResponse(long orderId, String status) {
    }
}
