package pe.msbaek.tmpl.ordering;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;

/// Aggregate root of the ordering context. The store assigns the id.
/// Lines are owned by the cart and mapped as a LAZY collection loaded with @EntityGraph.
/// The cart calculates its own total; the calculation has no side effects.
@Entity
@Getter
public class Cart {

    private static final long SHIPPING_FEE = 3000;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /// LAZY by default; loaded explicitly by @EntityGraph on CartRepositoryJpa.findById.
    @ElementCollection
    @CollectionTable(name = "cart_line", joinColumns = @JoinColumn(name = "cart_id"))
    private List<CartLine> lines = new ArrayList<>();

    public Cart() {
    }

    public void addLine(long productId, long unitPrice, int quantity) {
        lines.add(new CartLine(productId, unitPrice, quantity));
    }

    /// Calculates the total for the given coupon and mileage amounts (0 when the request omits them).
    /// An empty cart costs nothing, shipping included.
    /// An amount that does not fit in a long fails with ArithmeticException instead of a wrong amount.
    /// The subtractions cannot overflow: every operand is 0 or more once the sums are exact and the
    /// controller has rejected negative request values.
    public CartTotal total(long coupon, long mileage) {
        if (lines.isEmpty()) {
            return new CartTotal(0, 0, 0);
        }

        long itemsTotal = sumOfLines();

        // A coupon larger than the items total leaves 0 for items; the excess expires.
        long itemsBalanceAfterCoupon = deductWithFloor(itemsTotal, coupon);

        // Mileage is deducted from the items balance after the coupon, whether or not a coupon exists.
        long itemsBalance = deductWithFloor(itemsBalanceAfterCoupon, mileage);
        long leftoverMileage = Math.max(mileage - itemsBalanceAfterCoupon, 0);

        // Mileage left over once the items balance reaches 0 is deducted from the shipping fee;
        // mileage beyond the shipping fee is not used.
        long shippingFeeBalance = deductWithFloor(SHIPPING_FEE, leftoverMileage);

        return new CartTotal(itemsTotal, shippingFeeBalance, Math.addExact(itemsBalance, shippingFeeBalance));
    }

    private long deductWithFloor(long amount, long deduction) {
        return Math.max(amount - deduction, 0);
    }

    private long sumOfLines() {
        long sum = 0;
        for (CartLine line : lines) {
            sum = Math.addExact(sum, Math.multiplyExact(line.unitPrice(), line.quantity()));
        }
        return sum;
    }

    /// For the in-memory adapter, which assigns ids itself and hands out copies.
    Cart(Long id) {
        this.id = id;
    }
}
