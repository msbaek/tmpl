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
/// The cart is read from the database through the port. The amounts are the result for an
/// empty cart, the only slice the skeleton covers. The calculation rules (line sum, shipping fee,
/// coupon, mileage) are added one test at a time in the RGB cycle.
/// A missing cart is not handled yet: the 404 arrives with its own scenario.
@RestController
public class CartTotalController {

    private final CartRepository cartRepository;

    public CartTotalController(CartRepository cartRepository) {
        this.cartRepository = cartRepository;
    }

    @GetMapping("/carts/{cartId}/total")
    @Transactional(readOnly = true)
    public CartTotalResponse total(@PathVariable Long cartId) {
        cartRepository.findById(cartId).orElseThrow();
        return new CartTotalResponse(0, 0, 0);
    }

    /// shippingFee is what the customer pays after mileage; paymentAmount is the final amount to pay.
    public record CartTotalResponse(long itemsTotal, long shippingFee, long paymentAmount) {
    }
}
