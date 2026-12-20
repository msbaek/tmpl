package pe.msbaek.tmpl.ordering;

import io.cucumber.java.Before;
import io.cucumber.java.Scenario;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import org.approvaltests.Approvals;
import org.approvaltests.core.Options;
import org.approvaltests.namer.ApprovalNamer;
import org.approvaltests.namer.NamerWrapper;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/// Steps only parse the Gherkin text and delegate to the Protocol Driver (CartTotalApi).
public class CartTotalSteps {

    private static final String OMITTED = "없음";
    private static final String CHECK_OUT_FEATURE = "check-out-cart.feature";
    /// Relative to the Gradle project directory, the working directory of the test task.
    private static final String APPROVED_FILES_DIRECTORY = "src/test/java/pe/msbaek/tmpl/ordering";

    private final CartTotalApi api;

    private String approvalKey;
    private String approvedFilePrefix = "CartTotalSteps.bodyIsProblemDetail.";
    private String cartId;
    private String generatedCartId;
    private CartTotalApi.ApiResponse response;

    public CartTotalSteps(MockMvc mockMvc, CartRepository cartRepository, JdbcTemplate jdbcTemplate) {
        this.api = new CartTotalApi(mockMvc, cartRepository, jdbcTemplate);
    }

    /// Each Examples row has its own scenario name. The id before the first ". " (P1, B2, 거부-3 ...) keeps
    /// the approved file of one row from overwriting the approved file of another.
    @Before
    public void rememberScenario(Scenario scenario) {
        String name = scenario.getName();
        int dot = name.indexOf(". ");
        String key = dot > 0 ? name.substring(0, dot) : name;
        this.approvalKey = key.replaceAll("[^\\p{L}\\p{N}]+", "_");
        // Ids such as 거부-1 exist in more than one feature, so the approved file name carries the feature.
        this.approvedFilePrefix = scenario.getUri().toString().endsWith(CHECK_OUT_FEATURE)
                ? "CheckOutSteps.bodyIsProblemDetail."
                : "CartTotalSteps.bodyIsProblemDetail.";
    }

    /// Scenario-scoped state shared with CheckOutSteps (a glue class is one instance per scenario).
    /// Scenario C6 seeds a cart in CheckOutSteps and calculates its total here, and the shared
    /// Then steps (status, ProblemDetail, totals) read the response of whichever When ran.
    String scenarioKey() {
        return approvalKey;
    }

    String cartId() {
        return cartId;
    }

    /// Records the cart the next When acts on. `generated` is true for an id the database assigned.
    void useCart(String cartId, boolean generated) {
        this.cartId = cartId;
        this.generatedCartId = generated ? cartId : null;
    }

    CartTotalApi.ApiResponse response() {
        return response;
    }

    void useResponse(CartTotalApi.ApiResponse response) {
        this.response = response;
    }

    @Given("^라인이 (.+)인 장바구니가 저장되어 있다$")
    public void cartWithLines(String lines) {
        this.cartId = String.valueOf(api.seedCart(parseLines(lines)));
    }

    @Given("^라인이 없는 장바구니가 저장되어 있다$")
    public void cartWithoutLines() {
        this.cartId = String.valueOf(api.seedCart(List.of()));
    }

    @Given("^장바구니가 저장되어 있다$")
    public void anyCart() {
        this.cartId = String.valueOf(api.seedCart(List.of()));
        this.generatedCartId = cartId;
    }

    @Given("^식별자가 (\\d+)인 장바구니는 저장되어 있지 않다$")
    public void noCartWithId(long id) {
        api.ensureNoCart(id);
    }

    @When("^쿠폰·마일리지 없이 합계를 계산하면$")
    public void calculateWithoutDiscounts() throws Exception {
        this.response = api.calculateTotal(cartId, null, null);
    }

    @When("^쿠폰 (\\S+), 마일리지 (\\S+) 조건으로 합계를 계산하면$")
    public void calculateWithDiscounts(String coupon, String mileage) throws Exception {
        this.response = api.calculateTotal(cartId, amountOrNull(coupon), amountOrNull(mileage));
    }

    @When("^식별자 (\\S+)로 합계를 계산하면$")
    public void calculateForId(String rawId) throws Exception {
        this.cartId = rawId;
        this.response = api.calculateTotal(rawId, null, null);
    }

    @Then("^상품 합계는 (\\d+)원이다$")
    public void itemsTotalIs(long expected) throws Exception {
        assertThat(api.totalOf(response).itemsTotal()).isEqualTo(expected);
    }

    @Then("^배송비는 (\\d+)원이다$")
    public void shippingFeeIs(long expected) throws Exception {
        assertThat(api.totalOf(response).shippingFee()).isEqualTo(expected);
    }

    @Then("^최종 결제 금액은 (\\d+)원이다$")
    public void paymentAmountIs(long expected) throws Exception {
        assertThat(api.totalOf(response).paymentAmount()).isEqualTo(expected);
    }

    @Then("^요청은 상태 (\\d+)(?:으로|로) 거부된다$")
    public void rejectedWithStatus(int status) {
        assertThat(response.status()).isEqualTo(status);
    }

    /// The whole body is approved as raw text, so the ProblemDetail shape and the detail wording are fixed.
    @Then("^응답 본문은 ProblemDetail 형식이다$")
    public void bodyIsProblemDetail() {
        assertThat(MediaType.parseMediaType(response.contentType()).isCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .isTrue();
        Approvals.verify(scrubGeneratedCartId(response.body()), new Options().forFile().withNamer(approvalNamer()));
    }

    /// A cart seeded without a fixed id gets an IDENTITY value that differs per run, so its id in "instance"
    /// is replaced with a placeholder before approval. Fixed ids (999, non-numeric) stay as they are.
    private String scrubGeneratedCartId(String body) {
        return generatedCartId == null ? body : body.replace("/carts/" + generatedCartId + "/", "/carts/{cartId}/");
    }

    /// Names the approved file explicitly: <CartTotalSteps|CheckOutSteps>.bodyIsProblemDetail.<scenario id>.approved.txt next to this class.
    /// ApprovalTests' default namer walks the stack for a method annotated with @Test and fails inside a
    /// Cucumber step ("Could not find Junit/TestNg TestCase"); forFile().withAdditionalInformation() and
    /// withBaseName() both start from that default namer, so the namer is supplied directly instead.
    private ApprovalNamer approvalNamer() {
        return new NamerWrapper(
                () -> approvedFilePrefix + approvalKey,
                () -> APPROVED_FILES_DIRECTORY);
    }

    /// Parses "10000×2 + 5000×1" into lines (unit price x quantity).
    private static List<CartTotalApi.SeedLine> parseLines(String text) {
        List<CartTotalApi.SeedLine> lines = new ArrayList<>();
        for (String part : text.split("\\+")) {
            String[] priceAndQuantity = part.trim().split("×");
            lines.add(new CartTotalApi.SeedLine(
                    Long.parseLong(priceAndQuantity[0].trim()),
                    Integer.parseInt(priceAndQuantity[1].trim())));
        }
        return lines;
    }

    private static String amountOrNull(String text) {
        return OMITTED.equals(text) ? null : text;
    }
}
