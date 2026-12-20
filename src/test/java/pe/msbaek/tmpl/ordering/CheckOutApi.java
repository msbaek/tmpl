package pe.msbaek.tmpl.ordering;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

/// Protocol Driver (Four Layer): the only place the check-out scenarios touch the SUT.
/// The channel is in-process MockMvc. A different channel replaces this class and leaves the Steps unchanged.
///
/// Target Design: POST /carts/{cartId}/checkout without a body. Success is 201 with the order id and
/// the order status at response time.
///
/// Methods that need production types that do not exist yet (Order, Product, their repositories, the
/// cart status) are skeletons that throw UnsupportedOperationException. The RGB item named in each
/// message fills the body in its Red step.
public class CheckOutApi {

    private static final ObjectMapper JSON = new ObjectMapper();

    /// Fixed base id per scenario. Product A is base + 1 and product B is base + 2.
    /// Stock is global state of the database shared across runs, so ids are fixed per scenario and
    /// never generated per run. The seed deletes the product row before saving it.
    private static final Map<String, Long> PRODUCT_ID_BASE = Map.of(
            "예제_6a_6b", 310_100L,
            "예제_C1", 310_200L,
            "예제_6b", 310_300L,
            "예제_C2", 310_400L,
            "예제_C4a", 310_500L,
            "예제_7", 310_600L,
            "예제_C5", 310_700L,
            "예제_C3", 310_800L);

    private final MockMvc mockMvc;
    private final CartRepository cartRepository;
    private final JdbcTemplate jdbcTemplate;

    public CheckOutApi(MockMvc mockMvc, CartRepository cartRepository, JdbcTemplate jdbcTemplate) {
        this.mockMvc = mockMvc;
        this.cartRepository = cartRepository;
        this.jdbcTemplate = jdbcTemplate;
    }

    /// A line to seed: product id x quantity. The unit price is not observed by any scenario.
    public record SeedLine(long productId, int quantity) {
    }

    /// Maps a product name (A, B) to the id fixed for the scenario.
    public long productId(String scenarioKey, String productName) {
        Long base = PRODUCT_ID_BASE.get(scenarioKey);
        if (base == null) {
            throw new IllegalStateException("No fixed product id base for scenario " + scenarioKey);
        }
        return base + (productName.charAt(0) - 'A' + 1);
    }

    /// Saves a cart with the given lines and status through the repository port and returns its id.
    public long seedCart(List<SeedLine> lines, String status) {
        if (!lines.isEmpty() || !CartStatus.ACTIVE.name().equals(status)) {
            throw new UnsupportedOperationException(
                    "RGB item 5/6: CartBuilder line with a fixed product id, Cart status ORDER_CREATED seed");
        }
        // An empty ACTIVE cart: the status is the default of a new cart (the scenario asserts it afterwards).
        return cartRepository.save(CartBuilder.aCart().build()).getId();
    }

    /// Saves a cart with one line of the given unit price and quantity (scenario C6, a total calculation).
    public long seedPricedCart(long unitPrice, int quantity, String status) {
        throw new UnsupportedOperationException(
                "RGB item 7: Cart status seed for a priced line (CartBuilder.withLine plus status ORDER_CREATED)");
    }

    /// Replaces the stock of a product: deletes the product row first, then saves the given stock.
    public void seedStock(long productId, int stock) {
        throw new UnsupportedOperationException(
                "RGB item 5: Product and ProductRepository, delete the row and save the stock");
    }

    /// Saves an order copied from the lines of the cart, with the given status.
    public void seedOrderFromCart(long cartId, String status) {
        throw new UnsupportedOperationException(
                "RGB item 12/13: Order with lines, OrderRepository, seed an order from the cart lines");
    }

    /// Publishes the order-created event inside a transaction. After the commit the production
    /// deduction listener runs. The driver never calls the deduction method directly.
    public void processStockDeduction(long cartId) {
        throw new UnsupportedOperationException(
                "RGB item 13: order-created event published in a TransactionTemplate, AFTER_COMMIT listener runs");
    }

    /// Requests the check-out of a cart. The id is a raw path segment so that "abc" can be sent.
    public CartTotalApi.ApiResponse checkOut(String cartId) throws Exception {
        var response = mockMvc.perform(post("/carts/{cartId}/checkout", cartId)).andReturn().getResponse();
        return new CartTotalApi.ApiResponse(response.getStatus(), response.getContentType(), response.getContentAsString());
    }

    /// Reads the order status from a successful response. The JSON field name lives here and nowhere else.
    public String orderStatusIn(CartTotalApi.ApiResponse response) throws Exception {
        assertThat(response.status()).as("status of a successful check-out response").isEqualTo(201);
        JsonNode status = JSON.readTree(response.body()).get("status");
        assertThat(status).as("field status").isNotNull();
        return status.asText();
    }

    /// Counts the orders of a cart through JDBC (no query method on the production port).
    /// A missing orders table fails with BadSqlGrammarException instead of reading as 0.
    public int orderCountOf(long cartId) {
        Integer count = jdbcTemplate.queryForObject("select count(*) from orders where cart_id = ?", Integer.class, cartId);
        return count == null ? 0 : count;
    }

    /// Reads the status of the (single) order of a cart from the repository port.
    public String orderStatusOf(long cartId) {
        throw new UnsupportedOperationException(
                "RGB item 13: OrderRepository, read the order status of the cart");
    }

    /// Reads the status of a cart from the repository port.
    public String cartStatusOf(long cartId) {
        return cartRepository.findById(cartId).orElseThrow().getStatus().name();
    }

    /// Reads the stock of a product from the repository port.
    public int stockOf(long productId) {
        throw new UnsupportedOperationException(
                "RGB item 5: ProductRepository, read the stock of the product");
    }
}
