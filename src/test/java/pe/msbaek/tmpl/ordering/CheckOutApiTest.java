package pe.msbaek.tmpl.ordering;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.core.annotation.Order;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import pe.msbaek.tmpl.stock.ProductRepository;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/// API tests of the check-out: MockMvc request -> real app -> real docker MySQL.
/// The scenarios in check-out-cart.feature are the main verification. This class holds the inputs
/// and observations the scenarios do not have. The SUT is called through the same Protocol Driver.
///
/// Product ids are fixed per test and unique to it, because stock is state of the database
/// that outlives a run.
///
/// Test list (degenerate -> general)
/// - [x] stock에 없는 상품이 있는 장바구니는 재고 0으로 보고 409로 거부한다
/// - [x] 라인이 둘인 주문의 차감은 두 상품을 모두 라인 수량만큼 차감하고 주문을 CONFIRMED로 한다
/// - [x] 전환 직후의 중간 상태는 주문 CREATED, 장바구니 ORDER_CREATED, 재고 10이다 (예제 6a)
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("local")
class CheckOutApiTest {

    private static final long PRODUCT_NOT_IN_STOCK = 320_001L;
    private static final long TWO_LINES_PRODUCT_A = 320_011L;
    private static final long TWO_LINES_PRODUCT_B = 320_012L;
    private static final long INTERMEDIATE_PRODUCT_A = 320_021L;

    /// Test-only listener, registered only for this class (a nested @TestConfiguration is not component-scanned,
    /// so other tests and the Cucumber scenarios never see it; the cost is one more Spring context).
    /// It runs before the production deduction listener and only records what a separate transaction reads.
    @TestConfiguration
    static class IntermediateStateObserverConfig {
        @Bean
        IntermediateStateObserver intermediateStateObserver() {
            return new IntermediateStateObserver();
        }
    }

    static class IntermediateStateObserver {

        record Observation(String orderStatus, String cartStatus, int stock) {
        }

        private volatile CheckOutApi api;
        private volatile long cartId;
        private volatile long productId;
        private volatile Observation observation;

        void arm(CheckOutApi api, long cartId, long productId) {
            this.api = api;
            this.cartId = cartId;
            this.productId = productId;
            this.observation = null;
        }

        Observation observation() {
            return observation;
        }

        // Highest precedence: runs before the production listener, whose order is the lowest by default.
        @Order(org.springframework.core.Ordered.HIGHEST_PRECEDENCE)
        @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
        @Transactional(propagation = Propagation.REQUIRES_NEW)
        public void onOrderCreated(OrderCreated event) {
            CheckOutApi armed = api;
            if (armed == null) {
                return;
            }
            // Record only: an exception in an AFTER_COMMIT listener is just logged, so the test asserts.
            observation = new Observation(armed.orderStatusOf(cartId), armed.cartStatusOf(cartId), armed.stockOf(productId));
        }
    }

    @Autowired
    IntermediateStateObserver observer;

    @Autowired
    MockMvc mockMvc;

    @Autowired
    CartRepository cartRepository;

    @Autowired
    ProductRepository productRepository;

    @Autowired
    JdbcTemplate jdbcTemplate;

    @Autowired
    OrderRepository orderRepository;

    @Autowired
    ApplicationEventPublisher eventPublisher;

    @Autowired
    PlatformTransactionManager transactionManager;

    private CheckOutApi checkOutApi() {
        return new CheckOutApi(mockMvc, cartRepository, productRepository, jdbcTemplate,
                orderRepository, eventPublisher, new TransactionTemplate(transactionManager));
    }

    @Test
    @DisplayName("stock에 없는 상품이 있는 장바구니는 재고 0으로 보고 409로 거부한다")
    void rejectsCartWithProductUnknownToStock() throws Exception {
        CheckOutApi api = checkOutApi();
        api.ensureNoStock(PRODUCT_NOT_IN_STOCK);
        long cartId = api.seedCart(List.of(new CheckOutApi.SeedLine(PRODUCT_NOT_IN_STOCK, 1)), "ACTIVE");

        CartTotalApi.ApiResponse response = api.checkOut(String.valueOf(cartId));

        // Only what rule 23 derives is asserted; the body is not approved (the example is not confirmed).
        assertThat(response.status()).isEqualTo(409);
        assertThat(api.orderCountOf(cartId)).isZero();
        assertThat(api.cartStatusOf(cartId)).isEqualTo("ACTIVE");
    }

    @Test
    @DisplayName("라인이 둘인 주문의 차감은 두 상품을 모두 라인 수량만큼 차감하고 주문을 CONFIRMED로 한다")
    void deductsEveryLineOfOrder() {
        // Figures: A 2 of 10 -> 8 is example 6b, B 3 of 3 -> 0 is example C1.
        CheckOutApi api = checkOutApi();
        long cartId = api.seedCart(List.of(
                new CheckOutApi.SeedLine(TWO_LINES_PRODUCT_A, 2),
                new CheckOutApi.SeedLine(TWO_LINES_PRODUCT_B, 3)), "ORDER_CREATED");
        api.seedOrderFromCart(cartId, "CREATED");
        api.seedStock(TWO_LINES_PRODUCT_A, 10);
        api.seedStock(TWO_LINES_PRODUCT_B, 3);

        // The driver publishes the order-created event in a transaction; the production listener deducts.
        api.processStockDeduction(cartId);

        assertThat(api.stockOf(TWO_LINES_PRODUCT_A)).isEqualTo(8);
        assertThat(api.stockOf(TWO_LINES_PRODUCT_B)).isZero();
        assertThat(api.orderStatusOf(cartId)).isEqualTo("CONFIRMED");
    }

    @Test
    @DisplayName("전환 직후의 중간 상태는 주문 CREATED, 장바구니 ORDER_CREATED, 재고 10이다")
    void intermediateStateAfterConversionCommit() throws Exception {
        // Example 6a: quantity 2, stock 10.
        CheckOutApi api = checkOutApi();
        long cartId = api.seedCart(List.of(new CheckOutApi.SeedLine(INTERMEDIATE_PRODUCT_A, 2)), "ACTIVE");
        api.seedStock(INTERMEDIATE_PRODUCT_A, 10);
        observer.arm(api, cartId, INTERMEDIATE_PRODUCT_A);

        api.checkOut(String.valueOf(cartId));

        var observation = observer.observation();
        assertThat(observation).as("observation (listener must run after the conversion commit)").isNotNull();
        assertThat(observation.orderStatus()).isEqualTo("CREATED");
        assertThat(observation.cartStatus()).isEqualTo("ORDER_CREATED");
        assertThat(observation.stock()).isEqualTo(10);
    }
}
