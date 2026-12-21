package pe.msbaek.tmpl.orderprocessing;

public interface InventoryService {

    /// Answers whether the stock of the product covers the quantity.
    boolean hasStock(long productId, int quantity);
}
