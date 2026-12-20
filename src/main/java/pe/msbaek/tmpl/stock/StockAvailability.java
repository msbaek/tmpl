package pe.msbaek.tmpl.stock;

/// The contract between the ordering and stock contexts. It takes and returns primitives only,
/// so ordering never imports a stock entity.
public interface StockAvailability {

    /// Answers whether the stock of the product covers the quantity.
    boolean covers(long productId, int quantity);
}
