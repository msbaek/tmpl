package pe.msbaek.tmpl.orderprocessing;

import java.util.List;

/// A customer. The order history holds the ids of the customer's past orders.
public record Customer(String name, String email, List<Long> orderHistory, Address address, String paymentMethod) {

    private static final int VIP_PAST_ORDERS_THRESHOLD = 10;
    private static final int VIP_DISCOUNT_RATE = 15;

    public boolean isVip() {
        return orderHistory.size() > VIP_PAST_ORDERS_THRESHOLD;
    }

    /// The discount rate (%) on the items amount of this customer's orders.
    public int discountRate() {
        return isVip() ? VIP_DISCOUNT_RATE : 0;
    }

    /// The cost of shipping items of the given amount to this customer.
    public long shippingCostFor(long itemsAmount) {
        return address.shippingCostFor(itemsAmount);
    }
}
