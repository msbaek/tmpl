package pe.msbaek.tmpl.orderprocessing;

import java.util.List;
import java.util.Set;

/// The items of an order (First Class Collection). The behavior on the items as a whole lives here,
/// so no caller loops over the list.
public record OrderItems(List<OrderItem> items) {

    public OrderItems {
        items = List.copyOf(items);
    }

    public List<RequiredStock> requiredStocks() {
        return items.stream().map(OrderItem::requiredStock).toList();
    }

    public OrderItems coveredBy(Set<RequiredStock> coveredStocks) {
        return new OrderItems(items.stream().filter(item -> coveredStocks.contains(item.requiredStock())).toList());
    }

    /// The sum of the item prices after the item discounts, for a VIP or a non-VIP customer.
    public long amount(boolean vipCustomer) {
        return items.stream().mapToLong(item -> item.price(vipCustomer)).sum();
    }
}
