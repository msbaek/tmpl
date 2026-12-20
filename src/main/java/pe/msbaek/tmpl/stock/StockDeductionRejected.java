package pe.msbaek.tmpl.stock;

/// Contract type: published by stock when it rejects the deduction of an order.
public record StockDeductionRejected(long orderId) {
}
