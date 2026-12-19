package pe.msbaek.tmpl.ordering;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Repository;

/// Fast loop for RGB cycles. The walking skeleton adds only what the inMemory profile needs
/// to start once CartTotalController depends on CartRepository.
/// The store assigns ids, as the JPA adapter does (IDENTITY), so neither adapter has its own id policy.
/// Stores and returns copies, as InMemoryMemberRepository does: JPA hands back a detached copy.
/// The contract test that runs against both adapters arrives with the JPA repository completion step.
@Repository
@Profile("inMemory")
public class InMemoryCartRepository implements CartRepository {

    private final Map<Long, Cart> carts = new ConcurrentHashMap<>();
    private final AtomicLong nextId = new AtomicLong(1);

    @Override
    public Cart save(Cart cart) {
        Long id = cart.getId() != null ? cart.getId() : nextId.getAndIncrement();
        carts.put(id, copyOf(id, cart));
        return copyOf(id, cart);
    }

    @Override
    public Optional<Cart> findById(Long id) {
        return Optional.ofNullable(carts.get(id)).map(stored -> copyOf(stored.getId(), stored));
    }

    private Cart copyOf(Long id, Cart source) {
        Cart copy = new Cart(id);
        for (CartLine line : source.getLines()) {
            copy.addLine(line.productId(), line.unitPrice(), line.quantity());
        }
        return copy;
    }
}
