package pe.msbaek.tmpl.orderprocessing;

/// A shipping address.
public record Address(String country, String city) {

    private static final String KOREA = "KOREA";
    private static final String SEOUL = "SEOUL";
    private static final long FREE_SHIPPING_AMOUNT_THRESHOLD = 100_000;
    private static final long SHIPPING_COST = 10_000;

    /// The cost of shipping items of the given amount to this address.
    public long shippingCostFor(long itemsAmount) {
        boolean isKorea = country.equals(KOREA);
        boolean isOutsideSeoul = !city.equals(SEOUL);
        boolean qualifiesForFreeShipping = itemsAmount > FREE_SHIPPING_AMOUNT_THRESHOLD
                && isKorea && isOutsideSeoul;
        return qualifiesForFreeShipping ? 0 : SHIPPING_COST;
    }
}
