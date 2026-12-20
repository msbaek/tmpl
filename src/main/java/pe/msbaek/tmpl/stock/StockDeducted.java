package pe.msbaek.tmpl.stock;

/// Contract type: published by stock when it has deducted every line of an order.
public record StockDeducted(long orderId) {
}
