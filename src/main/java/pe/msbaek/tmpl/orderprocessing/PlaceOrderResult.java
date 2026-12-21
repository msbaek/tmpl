package pe.msbaek.tmpl.orderprocessing;

/// The result of placing an order. The message is the tracking number of a placed order
/// and the reason of a failed one.
public record PlaceOrderResult(boolean success, String message) {
}
