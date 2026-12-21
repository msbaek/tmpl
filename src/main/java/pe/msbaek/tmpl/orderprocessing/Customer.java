package pe.msbaek.tmpl.orderprocessing;

import java.util.List;

/// A customer. The order history holds the ids of the customer's past orders.
public record Customer(String name, String email, List<Long> orderHistory, Address address, String paymentMethod) {
}
