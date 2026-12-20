package pe.msbaek.tmpl.ordering;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Repository;

/// Stores and returns copies, as InMemoryCartRepository does.
@Repository
@Profile("inMemory")
public class InMemoryOrderRepository implements OrderRepository {

    private final Map<Long, Order> orders = new ConcurrentHashMap<>();
    private final AtomicLong nextId = new AtomicLong(1);

    @Override
    public Order save(Order order) {
        Long id = order.getId() != null ? order.getId() : nextId.getAndIncrement();
        orders.put(id, order.copyWithId(id));
        return order.copyWithId(id);
    }

    @Override
    public Optional<Order> findById(Long id) {
        return Optional.ofNullable(orders.get(id)).map(stored -> stored.copyWithId(id));
    }
}
