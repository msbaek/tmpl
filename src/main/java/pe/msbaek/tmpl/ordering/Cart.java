package pe.msbaek.tmpl.ordering;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Version;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import pe.msbaek.tmpl.stock.StockAvailability;
import org.hibernate.annotations.ColumnDefault;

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

    /// Converted to a plain string column (see CartStatusConverter).
    /// The column default lets rows that existed before the column was added (ddl-auto: update) load as ACTIVE.
    @Convert(converter = CartStatusConverter.class)
    @Column(nullable = false)
    @ColumnDefault("'ACTIVE'")
    private CartStatus status = CartStatus.ACTIVE;

    /// Optimistic lock: of two check-outs that read the same ACTIVE cart, the later commit fails,
    /// so a cart is converted into one order only.
    /// The column default gives rows that existed before the column version 0.
    @Version
    @Column(nullable = false)
    @ColumnDefault("0")
    private long version;

    /// LAZY by default; loaded explicitly by @EntityGraph on CartRepositoryJpa.findById.
    @ElementCollection
    @CollectionTable(name = "cart_line", joinColumns = @JoinColumn(name = "cart_id"))
    private List<CartLine> lines = new ArrayList<>();

    public Cart() {
    }

    public void addLine(long productId, long unitPrice, int quantity) {
        lines.add(new CartLine(productId, unitPrice, quantity));
    }

    /// Converts this cart into an order: the cart becomes ORDER_CREATED and the order copies its lines.
    /// Rejects a cart that is not ACTIVE, a cart without lines, and a cart with a line the stock does not cover.
    public Order checkOut(StockAvailability stockAvailability) {
        if (status != CartStatus.ACTIVE) {
            throw new CheckOutRejectedException("이미 주문으로 전환된 장바구니는 다시 전환할 수 없습니다");
        }
        if (lines.isEmpty()) {
            throw new CheckOutRejectedException("라인이 없는 장바구니는 주문으로 전환할 수 없습니다");
        }
        for (CartLine line : lines) {
            if (!stockAvailability.covers(line.productId(), line.quantity())) {
                throw new CheckOutRejectedException("재고가 부족한 상품이 있어 주문으로 전환할 수 없습니다");
            }
        }
        status = CartStatus.ORDER_CREATED;
        return Order.from(this);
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
    Cart(Long id, CartStatus status) {
        this.id = id;
        this.status = status;
    }
}
