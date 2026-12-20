package pe.msbaek.tmpl.ordering;

import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/// Skeleton-stage controller: procedural pass-through, no service layer.
/// The persistence boundary follows MemberController: OSIV is off, the transaction boundary is
/// this method (readOnly = true), and the DTO is built inside it so JSON serialization never
/// touches the entity. Cart lines, once mapped, stay LAZY and are loaded explicitly with
/// @EntityGraph on the repository query; mapping them to the DTO happens inside this boundary.
///
/// The cart is read from the database through the port. The calculation covers an empty cart and
/// several lines summed as unit price x quantity, with the flat shipping fee, and a coupon deducted
/// from the items total (omitted coupon means 0; the items balance never goes below 0), and mileage
/// deducted from the items balance after the coupon (omitted mileage means 0), with any leftover
/// mileage deducted from the shipping fee (the fee never goes below 0). The remaining rules
/// are added one test at a time in the RGB cycle.
/// A cart that is not stored is rejected with CartNotFoundException (404, see GlobalExceptionHandler).
/// A negative coupon is rejected with NegativeCouponException (400) before the cart is looked up.
@RestController
public class CartTotalController {

    private static final long SHIPPING_FEE = 3000;

    private final CartRepository cartRepository;

    public CartTotalController(CartRepository cartRepository) {
        this.cartRepository = cartRepository;
    }

    @GetMapping("/carts/{cartId}/total")
    @Transactional(readOnly = true)
    public CartTotalResponse total(@PathVariable Long cartId, @RequestParam(defaultValue = "0") long coupon,
                                   @RequestParam(defaultValue = "0") long mileage) {
        // Validated before the cart lookup, so a negative coupon is rejected before any calculation.
        if (coupon < 0) {
            throw new NegativeCouponException(coupon);
        }
        Cart cart = cartRepository.findById(cartId).orElseThrow(() -> new CartNotFoundException(cartId));
        if (cart.getLines().isEmpty()) {
            return new CartTotalResponse(0, 0, 0);
        }

        long itemsTotal = sumOfLines(cart);

        // A coupon larger than the items total leaves 0 for items; the excess expires.
        long itemsBalanceAfterCoupon = deductWithFloor(itemsTotal, coupon);

        // Mileage is deducted from the items balance after the coupon, whether or not a coupon exists.
        long itemsBalance = deductWithFloor(itemsBalanceAfterCoupon, mileage);
        long leftoverMileage = Math.max(mileage - itemsBalanceAfterCoupon, 0);

        // Mileage left over once the items balance reaches 0 is deducted from the shipping fee;
        // mileage beyond the shipping fee is not used.
        long shippingFeeBalance = deductWithFloor(SHIPPING_FEE, leftoverMileage);

        return new CartTotalResponse(itemsTotal, shippingFeeBalance, itemsBalance + shippingFeeBalance);
    }

    private long deductWithFloor(long amount, long deduction) {
        return Math.max(amount - deduction, 0);
    }

    private long sumOfLines(Cart cart) {
        long sum = 0;
        for (CartLine line : cart.getLines()) {
            sum += line.unitPrice() * line.quantity();
        }
        return sum;
    }

    /// shippingFee is what the customer pays after mileage; paymentAmount is the final amount to pay.
    public record CartTotalResponse(long itemsTotal, long shippingFee, long paymentAmount) {
    }
}
