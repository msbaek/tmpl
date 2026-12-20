package pe.msbaek.tmpl.ordering;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static pe.msbaek.tmpl.ordering.CartBuilder.aCart;

/// Protocol Driver (Four Layer): the only place the cart-total scenarios touch the SUT.
/// Steps say what happens in domain terms; the HTTP shape (path, query parameters, JSON fields) lives here.
/// The channel is in-process MockMvc. A different channel replaces this class and leaves the Steps unchanged.
///
/// Target Design: GET /carts/{cartId}/total?coupon=5000&mileage=3000 (omitted amounts are not sent).
public class CartTotalApi {

    private static final ObjectMapper JSON = new ObjectMapper();

    private final MockMvc mockMvc;
    private final CartRepository cartRepository;
    private final JdbcTemplate jdbcTemplate;

    public CartTotalApi(MockMvc mockMvc, CartRepository cartRepository, JdbcTemplate jdbcTemplate) {
        this.mockMvc = mockMvc;
        this.cartRepository = cartRepository;
        this.jdbcTemplate = jdbcTemplate;
    }

    /// For a context without a database (inMemory profile), where no JdbcTemplate bean exists.
    /// HTTP calls and seedCart work as usual; ensureNoCart is not supported.
    public CartTotalApi(MockMvc mockMvc, CartRepository cartRepository) {
        this(mockMvc, cartRepository, null);
    }

    /// A line to seed: unit price x quantity. The product id is assigned by CartBuilder.
    /// Not named CartLine, which is the production record in this package.
    public record SeedLine(long unitPrice, int quantity) {
    }

    public record ApiResponse(int status, String contentType, String body) {
    }

    /// The three result values of rule 8, read from the response body.
    /// Not named CartTotal, which is the production record in this package.
    public record TotalInResponse(long itemsTotal, long shippingFee, long paymentAmount) {
    }

    /// Saves a cart with the given lines through the repository port and returns its id.
    /// The acceptance criteria have no cart-creation HTTP API, so the seed does not go over HTTP.
    /// Each scenario reads only the cart it saved here, under an id the database generated,
    /// so scenarios do not share data and need no rollback or cleanup.
    public long seedCart(List<SeedLine> lines) {
        CartBuilder cart = aCart();
        for (SeedLine line : lines) {
            cart.withLine(line.unitPrice(), line.quantity());
        }
        return cartRepository.save(cart.build()).getId();
    }

    /// Guarantees that no cart with the given id exists.
    /// Ids are generated and the database is shared across runs, so the id may exist: delete it
    /// (lines first, then the cart) instead of assuming it is absent. The deletion is test
    /// infrastructure like @Sql seeding, so the production port gets no delete method.
    public void ensureNoCart(long cartId) {
        if (jdbcTemplate == null) {
            throw new UnsupportedOperationException(
                    "ensureNoCart deletes rows through JDBC, and this driver was created without a JdbcTemplate");
        }
        jdbcTemplate.update("delete from cart_line where cart_id = ?", cartId);
        jdbcTemplate.update("delete from cart where id = ?", cartId);
    }

    /// Calculates the total of a cart. A null coupon or mileage is omitted from the request (rule 7).
    public ApiResponse calculateTotal(String cartId, String coupon, String mileage) throws Exception {
        MockHttpServletRequestBuilder request = get("/carts/{cartId}/total", cartId);
        if (coupon != null) {
            request.param("coupon", coupon);
        }
        if (mileage != null) {
            request.param("mileage", mileage);
        }
        var response = mockMvc.perform(request).andReturn().getResponse();
        return new ApiResponse(response.getStatus(), response.getContentType(), response.getContentAsString());
    }

    /// Reads the three result values from a successful response. The JSON field names live here and nowhere else.
    public TotalInResponse totalOf(ApiResponse response) throws Exception {
        assertThat(response.status()).as("status of a successful total response").isEqualTo(200);
        JsonNode json = JSON.readTree(response.body());
        return new TotalInResponse(
                amount(json, "itemsTotal"),
                amount(json, "shippingFee"),
                amount(json, "paymentAmount"));
    }

    /// asLong() alone reads null, "0" and false as 0, so a response that lost a field would still
    /// satisfy a scenario expecting 0. The field must be a JSON integer.
    private static long amount(JsonNode json, String field) {
        JsonNode value = json.get(field);
        assertThat(value).as("field %s", field).isNotNull();
        assertThat(value.isIntegralNumber()).as("field %s is a JSON integer: %s", field, value).isTrue();
        return value.asLong();
    }
}
