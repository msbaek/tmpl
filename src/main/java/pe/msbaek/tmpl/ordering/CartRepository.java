package pe.msbaek.tmpl.ordering;

import java.util.Optional;

/// The port the application talks to. Kept free of Spring Data so that the
/// in-memory adapter can satisfy it without dragging JPA semantics along.
public interface CartRepository {

    /// Assigns an id to a new cart and returns the stored cart.
    Cart save(Cart cart);

    Optional<Cart> findById(Long id);
}
