package pe.msbaek.tmpl.orderprocessing;

/// A product as the order sees it: the unit price in won, the category and whether it is on sale.
public record Product(long id, long price, String category, boolean onSale) {
}
