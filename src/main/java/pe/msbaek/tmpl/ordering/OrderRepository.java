package pe.msbaek.tmpl.ordering;

import java.util.Optional;

/// The port of the order side of the ordering context.
public interface OrderRepository {

    /// Assigns an id to a new order and returns the stored order.
    Order save(Order order);

    Optional<Order> findById(Long id);
}
