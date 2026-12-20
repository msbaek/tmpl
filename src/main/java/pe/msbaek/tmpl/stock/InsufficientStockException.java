package pe.msbaek.tmpl.stock;

/// A deduction of more than the stock of a product. The deduction is rejected and the stock is unchanged.
public class InsufficientStockException extends RuntimeException {

    public InsufficientStockException(Long productId, int stock, int quantity) {
        super("Insufficient stock: productId=" + productId + ", stock=" + stock + ", quantity=" + quantity);
    }
}
