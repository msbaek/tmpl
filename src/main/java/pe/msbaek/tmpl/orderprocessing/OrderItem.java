package pe.msbaek.tmpl.orderprocessing;

/// A product and the quantity ordered.
public record OrderItem(Product product, int quantity) {

    private static final String ELECTRONICS = "ELECTRONICS";
    private static final int BULK_ELECTRONICS_QUANTITY_THRESHOLD = 2;
    private static final int BULK_ELECTRONICS_DISCOUNT_RATE = 10;
    private static final int SALE_DISCOUNT_RATE = 5;

    public RequiredStock requiredStock() {
        return new RequiredStock(product.id(), quantity);
    }

    /// The price of this item after the item discounts, for a VIP or a non-VIP customer.
    public long price(boolean vipCustomer) {
        long basePrice = product.price() * quantity;

        boolean isBulkElectronics = product.category().equals(ELECTRONICS)
                && quantity > BULK_ELECTRONICS_QUANTITY_THRESHOLD;
        long priceAfterBulkDiscount = isBulkElectronics
                ? basePrice * (100 - BULK_ELECTRONICS_DISCOUNT_RATE) / 100
                : basePrice;

        // A VIP already gets the customer discount, so the sale discount is not added.
        boolean getsSaleDiscount = product.onSale() && !vipCustomer;
        return getsSaleDiscount
                ? priceAfterBulkDiscount * (100 - SALE_DISCOUNT_RATE) / 100
                : priceAfterBulkDiscount;
    }
}
