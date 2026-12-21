package pe.msbaek.tmpl.orderprocessing;

import java.util.List;
import java.util.Set;

/// The items of an order (First Class Collection). Internal to the Order aggregate:
/// only Order uses it, so it is not public.
record OrderItems(List<OrderItem> items) {

    OrderItems {
        items = List.copyOf(items);
    }

    List<RequiredStock> requiredStocks() {
        return items.stream().map(OrderItem::requiredStock).toList();
    }

    OrderItems coveredBy(Set<RequiredStock> coveredStocks) {
        return new OrderItems(items.stream().filter(item -> coveredStocks.contains(item.requiredStock())).toList());
    }

    /// The sum of the item prices after the item discounts, for a VIP or a non-VIP customer.
    long amount(boolean vipCustomer) {
        return items.stream().mapToLong(item -> item.price(vipCustomer)).sum();
    }
}
