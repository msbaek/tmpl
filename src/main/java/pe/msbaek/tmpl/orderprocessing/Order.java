package pe.msbaek.tmpl.orderprocessing;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import lombok.Getter;

/// An order to place: the aggregate root of the order and its items. It starts PENDING without an amount.
/// The items are not exposed; whatever needs them is asked of the order.
public class Order {

    @Getter
    private final long id;
    private final OrderItems items;
    @Getter
    private long totalAmount;
    @Getter
    private OrderStatus status = OrderStatus.PENDING;
    @Getter
    private LocalDateTime orderDate;

    public Order(long id, List<OrderItem> items) {
        this.id = id;
        this.items = new OrderItems(items);
    }

    /// The stock each item of this order needs.
    public List<RequiredStock> requiredStocks() {
        return items.requiredStocks();
    }

    /// Confirms this order for the customer and calculates its amount.
    /// The caller asks the inventory and passes the required stocks it covers:
    /// the order decides with values only and calls nothing outside the process.
    public void confirm(Set<RequiredStock> coveredStocks, Customer customer, LocalDateTime orderDate) {
        // Only the items the stock covers are placed; the others are left out of the order amount.
        long itemsAmount = items.coveredBy(coveredStocks).amount(customer.isVip());
        // The shipping cost is decided by the items amount before the customer discount.
        long shippingCost = customer.shippingCostFor(itemsAmount);
        // The customer discount applies to the items amount only, not to the shipping cost.
        long discountedItemsAmount = itemsAmount * (100 - customer.discountRate()) / 100;

        this.totalAmount = discountedItemsAmount + shippingCost;
        this.status = OrderStatus.CONFIRMED;
        this.orderDate = orderDate;
    }
}
