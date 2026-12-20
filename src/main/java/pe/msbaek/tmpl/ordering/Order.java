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
import jakarta.persistence.Table;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import org.hibernate.annotations.ColumnDefault;

/// Aggregate root of the ordering context. It refers to the cart by id and holds copies of the
/// cart lines at check-out. It records no amount.
@Entity
@Table(name = "orders")
@Getter
public class Order {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "cart_id")
    private Long cartId;

    /// Converted to a plain string column (see OrderStatusConverter).
    /// The column default lets rows that existed before the column was added (ddl-auto: update) load as CREATED.
    @Convert(converter = OrderStatusConverter.class)
    @Column(nullable = false)
    @ColumnDefault("'CREATED'")
    private OrderStatus status = OrderStatus.CREATED;

    @ElementCollection
    @CollectionTable(name = "order_line", joinColumns = @JoinColumn(name = "order_id"))
    private List<OrderLine> lines = new ArrayList<>();

    protected Order() {
    }

    /// Creates the order of a cart: the lines are copied, so the order does not follow later changes of the cart.
    public static Order from(Cart cart) {
        Order order = new Order();
        order.cartId = cart.getId();
        for (CartLine line : cart.getLines()) {
            order.lines.add(new OrderLine(line.productId(), line.unitPrice(), line.quantity()));
        }
        return order;
    }

    /// The event that tells stock to deduct the lines of this order.
    public OrderCreated created() {
        return new OrderCreated(id, lines.stream()
                .map(line -> new OrderCreated.Line(line.productId(), line.quantity()))
                .toList());
    }

    public void confirm() {
        status = OrderStatus.CONFIRMED;
    }

    public void cancel() {
        status = OrderStatus.CANCELLED;
    }

    /// Copy for the in-memory adapter.
    Order copyWithId(Long newId) {
        Order copy = new Order();
        copy.id = newId;
        copy.cartId = cartId;
        copy.status = status;
        copy.lines.addAll(lines);
        return copy;
    }
}
