package pe.msbaek.tmpl.ordering;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;

/// Aggregate root of the ordering context. The store assigns the id.
/// Lines are owned by the cart and mapped as a LAZY collection loaded with @EntityGraph.
@Entity
@Getter
public class Cart {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /// LAZY by default; loaded explicitly by @EntityGraph on CartRepositoryJpa.findById.
    @ElementCollection
    @CollectionTable(name = "cart_line", joinColumns = @JoinColumn(name = "cart_id"))
    private List<CartLine> lines = new ArrayList<>();

    public Cart() {
    }

    public void addLine(long productId, long unitPrice, int quantity) {
        lines.add(new CartLine(productId, unitPrice, quantity));
    }

    /// For the in-memory adapter, which assigns ids itself and hands out copies.
    Cart(Long id) {
        this.id = id;
    }
}
