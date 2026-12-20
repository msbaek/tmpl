package pe.msbaek.tmpl.ordering;

import jakarta.persistence.Embeddable;

/// A line of an order: a copy of a cart line at check-out. Owned by Order; it has no repository.
@Embeddable
public record OrderLine(long productId, long unitPrice, int quantity) {
}
