package pe.msbaek.tmpl.ordering;

import java.util.Optional;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Repository;

/// Named after the port, not after CartRepositoryJpa: Spring Data would treat a class
/// named CartRepositoryJpaImpl as a custom fragment of that interface, and the constructor
/// injection below would become a circular dependency.
@Repository
@Profile("!inMemory")
public class CartRepositoryImpl implements CartRepository {

    private final CartRepositoryJpa cartRepositoryJpa;

    public CartRepositoryImpl(CartRepositoryJpa cartRepositoryJpa) {
        this.cartRepositoryJpa = cartRepositoryJpa;
    }

    @Override
    public Cart save(Cart cart) {
        return cartRepositoryJpa.save(cart);
    }

    @Override
    public Optional<Cart> findById(Long id) {
        return cartRepositoryJpa.findById(id);
    }
}
