package pe.msbaek.tmpl.ordering;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import pe.msbaek.tmpl.stock.Product;
import pe.msbaek.tmpl.stock.ProductRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.support.TransactionTemplate;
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
    private final ProductRepository productRepository;
    private final JdbcTemplate jdbcTemplate;
    private final OrderRepository orderRepository;
    private final ApplicationEventPublisher eventPublisher;
    private final TransactionTemplate transactionTemplate;
    /// Orders seeded by this driver, keyed by cart id (the scenario never reads them back through the port).
    private final Map<Long, Order> seededOrders = new java.util.HashMap<>();

    public CheckOutApi(MockMvc mockMvc, CartRepository cartRepository, ProductRepository productRepository,
                       JdbcTemplate jdbcTemplate, OrderRepository orderRepository,
                       ApplicationEventPublisher eventPublisher, TransactionTemplate transactionTemplate) {
        this.orderRepository = orderRepository;
        this.eventPublisher = eventPublisher;
        this.transactionTemplate = transactionTemplate;
        this.mockMvc = mockMvc;
        this.cartRepository = cartRepository;
        this.productRepository = productRepository;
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
        CartBuilder builder = CartBuilder.aCart().withStatus(CartStatus.valueOf(status));
        for (SeedLine line : lines) {
            builder.withProductLine(line.productId(), line.quantity());
        }
        return cartRepository.save(builder.build()).getId();
    }

    /// Saves a cart with one line of the given unit price and quantity (scenario C6, a total calculation).
    public long seedPricedCart(long unitPrice, int quantity, String status) {
        Cart cart = CartBuilder.aCart()
                .withLine(unitPrice, quantity)
                .withStatus(CartStatus.valueOf(status))
                .build();
        return cartRepository.save(cart).getId();
    }

    /// Replaces the stock of a product: deletes the product row first, then saves the given stock.
    public void seedStock(long productId, int stock) {
        ensureNoStock(productId);
        productRepository.save(new Product(productId, stock));
    }

    /// Makes sure the stock context has no product with the given id.
    /// Deleted through JDBC, like CartTotalApi.ensureNoCart: no scenario deletes a product, so the
    /// production port gets no delete method only for seeding.
    public void ensureNoStock(long productId) {
        jdbcTemplate.update("delete from product where id = ?", productId);
    }

    /// Saves an order copied from the lines of the cart, with the given status.
    public void seedOrderFromCart(long cartId, String status) {
        Cart cart = cartRepository.findById(cartId).orElseThrow();
        seededOrders.put(cartId, orderRepository.save(Order.from(cart)));
    }

    /// Publishes the order-created event inside a transaction. After the commit the production
    /// deduction listener runs. The driver never calls the deduction method directly.
    public void processStockDeduction(long cartId) {
        OrderCreated event = seededOrders.get(cartId).created();
        transactionTemplate.executeWithoutResult(tx -> eventPublisher.publishEvent(event));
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
        return jdbcTemplate.queryForObject("select status from orders where cart_id = ?", String.class, cartId);
    }

    /// Reads the status of a cart from the repository port.
    public String cartStatusOf(long cartId) {
        return cartRepository.findById(cartId).orElseThrow().getStatus().name();
    }

    /// Reads the stock of a product from the repository port.
    public int stockOf(long productId) {
        return productRepository.findById(productId).orElseThrow().getStock();
    }
}
