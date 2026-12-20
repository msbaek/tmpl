package pe.msbaek.tmpl.ordering;

import java.util.List;

/// Contract type: published when an order is created. Carries primitives only, so the stock
/// context does not depend on Order or OrderLine.
public record OrderCreated(long orderId, List<Line> lines) {

    public record Line(long productId, int quantity) {
    }
}
