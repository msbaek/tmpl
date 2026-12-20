package pe.msbaek.tmpl.ordering;

import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/// Thin controller: no service layer.
/// The persistence boundary follows MemberController: OSIV is off, the transaction boundary is
/// this method (readOnly = true), and the DTO is built inside it so JSON serialization never
/// touches the entity. Cart lines stay LAZY and are loaded explicitly with @EntityGraph on the
/// repository query.
///
/// The controller validates the request values, reads the cart through the port, asks the cart
/// for its total and maps the result to the response. The calculation rules live in Cart.
/// A cart that is not stored is rejected with CartNotFoundException (404, see GlobalExceptionHandler).
/// A negative coupon or negative mileage is rejected with NegativeAmountException (400)
/// before the cart is looked up.
@RestController
public class CartTotalController {

    private final CartRepository cartRepository;

    public CartTotalController(CartRepository cartRepository) {
        this.cartRepository = cartRepository;
    }

    @GetMapping("/carts/{cartId}/total")
    @Transactional(readOnly = true)
    public CartTotalResponse total(@PathVariable Long cartId, @RequestParam(defaultValue = "0") long coupon,
                                   @RequestParam(defaultValue = "0") long mileage) {
        rejectNegative(coupon, mileage);
        Cart cart = cartRepository.findById(cartId).orElseThrow(() -> new CartNotFoundException(cartId));
        return CartTotalResponse.from(cart.total(coupon, mileage));
    }

    // Runs before the cart lookup, so a negative coupon or mileage is rejected before any calculation.
    private void rejectNegative(long coupon, long mileage) {
        if (coupon < 0) {
            throw NegativeAmountException.coupon(coupon);
        }
        if (mileage < 0) {
            throw NegativeAmountException.mileage(mileage);
        }
    }

    /// shippingFee is what the customer pays after mileage; paymentAmount is the final amount to pay.
    public record CartTotalResponse(long itemsTotal, long shippingFee, long paymentAmount) {

        static CartTotalResponse from(CartTotal total) {
            return new CartTotalResponse(total.itemsTotal(), total.shippingFee(), total.paymentAmount());
        }
    }
}
