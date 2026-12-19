package pe.msbaek.tmpl.ordering;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import lombok.Getter;

/// Aggregate root of the ordering context. The store assigns the id.
/// The walking skeleton maps only the id: its slice is the empty cart, so nothing reads lines yet.
/// Lines arrive with the first test that needs them, as a LAZY collection loaded with @EntityGraph.
@Entity
@Getter
public class Cart {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    public Cart() {
    }

    /// For the in-memory adapter, which assigns ids itself and hands out copies.
    Cart(Long id) {
        this.id = id;
    }
}
