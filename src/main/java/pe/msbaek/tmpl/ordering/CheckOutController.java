package pe.msbaek.tmpl.ordering;

import org.springframework.web.bind.annotation.PathVariable;
import pe.msbaek.tmpl.stock.StockAvailability;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

/// Thin controller: no service layer.
/// The cartId path variable is a Long, so a non-numeric id is rejected with 400 by Spring
/// (type mismatch, see GlobalExceptionHandler).
@RestController
public class CheckOutController {

    private final CartRepository cartRepository;
    private final StockAvailability stockAvailability;

    public CheckOutController(CartRepository cartRepository, StockAvailability stockAvailability) {
        this.cartRepository = cartRepository;
        this.stockAvailability = stockAvailability;
    }

    @PostMapping("/carts/{cartId}/checkout")
    public void checkOut(@PathVariable Long cartId) {
        Cart cart = cartRepository.findById(cartId).orElseThrow(() -> new CartNotFoundException(cartId));
        cart.checkOut(stockAvailability);
    }
}
