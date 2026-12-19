package pe.msbaek.tmpl.ordering;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.cucumber.java.PendingException;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.util.List;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

/// Protocol Driver (Four Layer): the only place the cart-total scenarios touch the SUT.
/// Steps say what happens in domain terms; the HTTP shape (path, query parameters, JSON fields) lives here.
/// The channel is in-process MockMvc. A different channel replaces this class and leaves the Steps unchanged.
///
/// Target Design: GET /carts/{cartId}/total?coupon=5000&mileage=3000 (omitted amounts are not sent).
public class CartTotalApi {

    private static final ObjectMapper JSON = new ObjectMapper();

    private final MockMvc mockMvc;

    public CartTotalApi(MockMvc mockMvc) {
        this.mockMvc = mockMvc;
    }

    /// A cart line: unit price x quantity of one product. Products are unique within a cart.
    public record CartLine(long unitPrice, int quantity) {
    }

    public record ApiResponse(int status, String contentType, String body) {
    }

    /// The three result values of rule 8, read from the response body.
    public record CartTotal(long itemsTotal, long shippingFee, long payable) {
    }

    /// Saves a cart with the given lines and returns its id.
    /// TODO(E-2 Walking Skeleton): fill in through the repository port (there is no cart-creation HTTP API in the
    /// acceptance criteria, so it must not be invented). Until the SUT exists, scenarios using this are @pending.
    public long seedCart(List<CartLine> lines) {
        throw new PendingException("Cart persistence does not exist yet (E-2)");
    }

    /// Guarantees that no cart with the given id exists.
    /// TODO(E-2 Walking Skeleton): fill in through the repository port.
    public void ensureNoCart(long cartId) {
        throw new PendingException("Cart persistence does not exist yet (E-2)");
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

    /// Reads the three result values from a successful response.
    /// TODO(E-2 Walking Skeleton): the JSON field names are not decided yet. Decide them here and nowhere else.
    public CartTotal totalOf(ApiResponse response) throws Exception {
        JsonNode json = JSON.readTree(response.body());
        return new CartTotal(
                json.get("itemsTotal").asLong(),
                json.get("shippingFee").asLong(),
                json.get("payable").asLong());
    }
}
