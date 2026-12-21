package pe.msbaek.tmpl.orderprocessing;

/// The stock an order item needs: a quantity of a product. PlaceOrder asks the inventory with it
/// and hands the covered ones back to the order, so the order never calls the inventory itself.
public record RequiredStock(long productId, int quantity) {
}
