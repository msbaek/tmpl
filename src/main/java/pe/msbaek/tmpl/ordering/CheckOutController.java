package pe.msbaek.tmpl.ordering;

import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

/// Thin controller: no service layer.
/// The cartId path variable is a Long, so a non-numeric id is rejected with 400 by Spring
/// (type mismatch, see GlobalExceptionHandler).
@RestController
public class CheckOutController {

    private final CartRepository cartRepository;

    public CheckOutController(CartRepository cartRepository) {
        this.cartRepository = cartRepository;
    }

    @PostMapping("/carts/{cartId}/checkout")
    public void checkOut(@PathVariable Long cartId) {
        Cart cart = cartRepository.findById(cartId).orElseThrow(() -> new CartNotFoundException(cartId));
        cart.checkOut();
    }
}
