package pe.msbaek.tmpl.ordering;

import jakarta.persistence.Embeddable;

/// A line of a cart: unit price x quantity of one product. Owned by Cart; it has no repository.
@Embeddable
public record CartLine(long productId, long unitPrice, int quantity) {
}
