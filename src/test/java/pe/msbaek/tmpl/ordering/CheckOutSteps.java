package pe.msbaek.tmpl.ordering;

import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import pe.msbaek.tmpl.stock.ProductRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;

/// Steps only parse the Gherkin text and delegate to the Protocol Driver (CheckOutApi).
/// Scenario state (cart id, last response) is shared with CartTotalSteps. The shared sentences
/// (status, ProblemDetail, totals, "no cart with id") are defined there only.
public class CheckOutSteps {

    private static final Pattern PRODUCT_AND_QUANTITY = Pattern.compile("상품 ([A-Z])를 (\\d+)개");

    private final CheckOutApi api;
    private final CartTotalSteps shared;

    public CheckOutSteps(CartTotalSteps shared, MockMvc mockMvc, CartRepository cartRepository,
                         ProductRepository productRepository, JdbcTemplate jdbcTemplate,
                         OrderRepository orderRepository, ApplicationEventPublisher eventPublisher,
                         PlatformTransactionManager transactionManager) {
        this.shared = shared;
        this.api = new CheckOutApi(mockMvc, cartRepository, productRepository, jdbcTemplate,
                orderRepository, eventPublisher, new TransactionTemplate(transactionManager));
    }

    @Given("^((?:상품 [A-Z]를 \\d+개)(?:, 상품 [A-Z]를 \\d+개)*) 담은 장바구니가 (ACTIVE|ORDER_CREATED) 상태로 저장되어 있다$")
    public void cartWithProducts(String products, String status) {
        seed(parseProducts(products), status);
    }

    @Given("^라인이 없는 장바구니가 (ACTIVE|ORDER_CREATED) 상태로 저장되어 있다$")
    public void emptyCart(String status) {
        seed(List.of(), status);
    }

    @Given("^라인이 (\\d+)×(\\d+)인 장바구니가 (ACTIVE|ORDER_CREATED) 상태로 저장되어 있다$")
    public void cartWithPricedLine(long unitPrice, int quantity, String status) {
        shared.useCart(String.valueOf(api.seedPricedCart(unitPrice, quantity, status)), true);
    }

    @Given("^상품 ([A-Z])의 재고 (\\d+)개가 저장되어 있다$")
    public void stockOf(String product, int stock) {
        api.seedStock(api.productId(shared.scenarioKey(), product), stock);
    }

    @Given("^이 장바구니의 라인으로 만든 주문이 (CREATED) 상태로 저장되어 있다$")
    public void orderFromCart(String status) {
        api.seedOrderFromCart(cartIdAsLong(), status);
    }

    @When("^주문 전환을 요청하면$")
    public void checkOut() throws Exception {
        shared.useResponse(api.checkOut(shared.cartId()));
    }

    @When("^식별자 (\\S+)로 주문 전환을 요청하면$")
    public void checkOutById(String rawId) throws Exception {
        shared.useCart(rawId, false);
        shared.useResponse(api.checkOut(rawId));
    }

    @When("^주문의 재고 차감이 처리되면$")
    public void deductionProcessed() {
        api.processStockDeduction(cartIdAsLong());
    }

    @Then("^이 장바구니의 주문이 하나 생성된다$")
    public void oneOrderCreated() {
        assertThat(api.orderCountOf(cartIdAsLong())).isEqualTo(1);
    }

    @Then("^주문은 생성되지 않는다$")
    public void noOrderCreated() {
        assertThat(api.orderCountOf(cartIdAsLong())).isZero();
    }

    @Then("^응답의 주문 상태는 ([A-Z_]+)다$")
    public void responseOrderStatusIs(String expected) throws Exception {
        assertThat(api.orderStatusIn(shared.response())).isEqualTo(expected);
    }

    @Then("^주문은 ([A-Z_]+) 상태다$")
    public void orderStatusIs(String expected) {
        assertThat(api.orderStatusOf(cartIdAsLong())).isEqualTo(expected);
    }

    @Then("^장바구니는 ([A-Z_]+) 상태다$")
    public void cartStatusIs(String expected) {
        assertThat(api.cartStatusOf(cartIdAsLong())).isEqualTo(expected);
    }

    @Then("^상품 ([A-Z])의 재고는 (\\d+)개다$")
    public void stockIs(String product, int expected) {
        assertThat(api.stockOf(api.productId(shared.scenarioKey(), product))).isEqualTo(expected);
    }

    private void seed(List<CheckOutApi.SeedLine> lines, String status) {
        shared.useCart(String.valueOf(api.seedCart(lines, status)), true);
    }

    private long cartIdAsLong() {
        return Long.parseLong(shared.cartId());
    }

    /// Parses "상품 A를 2개, 상품 B를 5개" into lines (product id x quantity).
    private List<CheckOutApi.SeedLine> parseProducts(String text) {
        List<CheckOutApi.SeedLine> lines = new ArrayList<>();
        Matcher matcher = PRODUCT_AND_QUANTITY.matcher(text);
        while (matcher.find()) {
            lines.add(new CheckOutApi.SeedLine(
                    api.productId(shared.scenarioKey(), matcher.group(1)),
                    Integer.parseInt(matcher.group(2))));
        }
        return lines;
    }
}
