package pe.msbaek.tmpl.orderprocessing;

import java.time.LocalDateTime;
import java.util.List;
import lombok.Getter;
import lombok.Setter;

/// An order to place. It starts PENDING without an amount.
@Getter
public class Order {

    private final long id;
    private final OrderItems items;

    @Setter
    private long totalAmount;

    @Setter
    private OrderStatus status = OrderStatus.PENDING;

    @Setter
    private LocalDateTime orderDate;

    public Order(long id, List<OrderItem> items) {
        this.id = id;
        this.items = new OrderItems(items);
    }
}
