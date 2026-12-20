package pe.msbaek.tmpl.ordering;

import java.util.ArrayList;
import java.util.List;

/// Test Data Builder: a test names only what it cares about, here the unit price and quantity of each line.
/// A cart built without withLine has no lines.
/// Each line gets the next unused product id (1, 2, ...), because products are unique within a cart (rule 3)
/// and no test cares which product a line holds.
/// Callers: CartTotalApi.seedCart (Cucumber Given), CartRepositoryContractTest and CartTotalInMemoryApiTest.
/// As Cart grows, a new attribute gets a default here, and callers that do not set it keep compiling.
class CartBuilder {

    private final List<CartLine> lines = new ArrayList<>();
    /// Null keeps the default status of a new cart.
    private CartStatus status;
    /// Null leaves the id to the store.
    private Long id;

    static CartBuilder aCart() {
        return new CartBuilder();
    }

    CartBuilder withLine(long unitPrice, int quantity) {
        lines.add(new CartLine(lines.size() + 1L, unitPrice, quantity));
        return this;
    }

    /// A line for a given product, for scenarios that tie the cart to the stock of that product.
    CartBuilder withProductLine(long productId, int quantity) {
        lines.add(new CartLine(productId, 1000L, quantity));
        return this;
    }

    CartBuilder withStatus(CartStatus status) {
        this.status = status;
        return this;
    }

    /// For a cart that is read but never saved, where the reader needs the id (Order.from copies it).
    /// A cart that goes to a repository is built without it: the store assigns the id.
    CartBuilder withId(long id) {
        this.id = id;
        return this;
    }

    Cart build() {
        // The package-private constructor sets the id and the status without a production setter.
        Cart cart = id == null && status == null
                ? new Cart()
                : new Cart(id, status == null ? CartStatus.ACTIVE : status);
        for (CartLine line : lines) {
            cart.addLine(line.productId(), line.unitPrice(), line.quantity());
        }
        return cart;
    }
}
