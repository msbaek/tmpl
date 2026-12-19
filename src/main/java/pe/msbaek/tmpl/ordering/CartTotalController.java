package pe.msbaek.tmpl.ordering;

import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

/// Skeleton-stage controller: procedural pass-through, no service layer.
/// The persistence boundary follows MemberController: OSIV is off, the transaction boundary is
/// this method (readOnly = true), and the DTO is built inside it so JSON serialization never
/// touches the entity. Cart lines, once mapped, stay LAZY and are loaded explicitly with
/// @EntityGraph on the repository query; mapping them to the DTO happens inside this boundary.
///
/// The cart is read from the database through the port. The calculation covers an empty cart and
/// a single line with the flat shipping fee. The remaining rules (line sum, coupon, mileage)
/// are added one test at a time in the RGB cycle.
/// A missing cart is not handled yet: the 404 arrives with its own scenario.
@RestController
public class CartTotalController {

    private static final long SHIPPING_FEE = 3000;

    private final CartRepository cartRepository;

    public CartTotalController(CartRepository cartRepository) {
        this.cartRepository = cartRepository;
    }

    @GetMapping("/carts/{cartId}/total")
    @Transactional(readOnly = true)
    public CartTotalResponse total(@PathVariable Long cartId) {
        Cart cart = cartRepository.findById(cartId).orElseThrow();
        if (cart.getLines().isEmpty()) {
            return new CartTotalResponse(0, 0, 0);
        }
        // Minimal for one line (example P2): summing several lines arrives with example P1.
        CartLine line = cart.getLines().get(0);
        long itemsTotal = line.unitPrice() * line.quantity();
        return new CartTotalResponse(itemsTotal, SHIPPING_FEE, itemsTotal + SHIPPING_FEE);
    }

    /// shippingFee is what the customer pays after mileage; paymentAmount is the final amount to pay.
    public record CartTotalResponse(long itemsTotal, long shippingFee, long paymentAmount) {
    }
}
