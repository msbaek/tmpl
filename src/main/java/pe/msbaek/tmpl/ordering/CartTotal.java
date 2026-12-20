package pe.msbaek.tmpl.ordering;

/// The result of the cart total calculation (rule 8).
/// itemsTotal is the sum of the lines before any discount, shippingFee is what the customer pays
/// for shipping after mileage, and paymentAmount is the final amount to pay.
public record CartTotal(long itemsTotal, long shippingFee, long paymentAmount) {
}
