package pe.msbaek.tmpl.ordering;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;
import pe.msbaek.tmpl.stock.ProductRepository;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

/// Deterministic concurrency tests of the check-out conversion (no threads).
/// A decorator of the CartRepository port runs the competing conversion at the exact point
/// between "request A read the cart" and "request A writes", so the interleaving is fixed.
///
/// Product ids are fixed per test (330_xxx), unique to this class.
///
/// Test list
/// - [x] (item 22) request A reads the cart, a competing conversion commits first: A is rejected,
///       the cart has one order, the cart is ORDER_CREATED
/// - [x] (item 23) the same interleaving through HTTP: the response is 409, the cart has one order
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("local")
class CartCheckOutConcurrencyTest {

    private static final long COMPETING_CONVERSION_PRODUCT = 330_001L;
    private static final long COMPETING_CONVERSION_HTTP_PRODUCT = 330_011L;

    @Test
    @DisplayName("요청 A가 장바구니를 읽은 직후 경쟁 전환이 먼저 커밋되면 A는 거부되고 이 장바구니의 주문은 하나다")
    void rejectsRequestWhoseCartWasConvertedByCompetitorAfterRead() {
        // Example 6a figures: quantity 2, stock 10.
        CheckOutApi api = checkOutApi();
        long cartId = api.seedCart(List.of(new CheckOutApi.SeedLine(COMPETING_CONVERSION_PRODUCT, 2)), "ACTIVE");
        api.seedStock(COMPETING_CONVERSION_PRODUCT, 10);
        afterCartRead.runOnce(() -> new TransactionTemplate(transactionManager,
                new org.springframework.transaction.support.DefaultTransactionDefinition(
                        TransactionDefinition.PROPAGATION_REQUIRES_NEW))
                .executeWithoutResult(status -> cartCheckOut.checkOut(cartId)));

        Throwable thrown = catchThrowable(() -> cartCheckOut.checkOut(cartId));

        assertThat(afterCartRead.executed()).as("competing conversion must have run (else the test is vacuous)").isTrue();
        assertThat(thrown).as("request A must be rejected").isInstanceOf(OptimisticLockingFailureException.class);
        assertThat(api.orderCountOf(cartId)).isEqualTo(1);
        assertThat(api.cartStatusOf(cartId)).isEqualTo("ORDER_CREATED");
    }

    @Test
    @DisplayName("같은 경쟁 상황의 HTTP 요청은 409로 응답하고 이 장바구니의 주문은 하나다")
    void respondsConflictWhenCartWasConvertedByCompetitorAfterRead() throws Exception {
        CheckOutApi api = checkOutApi();
        long cartId = api.seedCart(List.of(new CheckOutApi.SeedLine(COMPETING_CONVERSION_HTTP_PRODUCT, 2)), "ACTIVE");
        api.seedStock(COMPETING_CONVERSION_HTTP_PRODUCT, 10);
        afterCartRead.runOnce(() -> new TransactionTemplate(transactionManager,
                new org.springframework.transaction.support.DefaultTransactionDefinition(
                        TransactionDefinition.PROPAGATION_REQUIRES_NEW))
                .executeWithoutResult(status -> cartCheckOut.checkOut(cartId)));

        // Only the status code and the number of orders are asserted; the body is not fixed (the example is not confirmed).
        CartTotalApi.ApiResponse response = api.checkOut(String.valueOf(cartId));

        assertThat(afterCartRead.executed()).as("competing conversion must have run (else the test is vacuous)").isTrue();
        assertThat(response.status()).isEqualTo(409);
        assertThat(api.orderCountOf(cartId)).isEqualTo(1);
    }

    /// Registered only for this class (a nested @TestConfiguration is not component-scanned).
    /// The @Primary decorator delegates to the real adapter; the hook is off unless armed.
    @TestConfiguration
    static class AfterCartReadHookConfig {
        @Bean
        @Primary
        AfterCartReadHook afterCartReadHook(CartRepositoryImpl delegate) {
            // No cycle with CartCheckOut: the action armed by the test calls that bean, not the decorator.
            return new AfterCartReadHook(delegate);
        }
    }

    static class AfterCartReadHook implements CartRepository {

        private final CartRepository delegate;
        private volatile Runnable action;
        private volatile boolean executed;

        AfterCartReadHook(CartRepository delegate) {
            this.delegate = delegate;
        }

        /// Arms the hook for the next findById only.
        void runOnce(Runnable action) {
            this.executed = false;
            this.action = action;
        }

        boolean executed() {
            return executed;
        }

        @Override
        public Cart save(Cart cart) {
            return delegate.save(cart);
        }

        @Override
        public Optional<Cart> findById(Long id) {
            Optional<Cart> found = delegate.findById(id);
            Runnable armed = action;
            if (armed != null) {
                // Disarm first: the competing conversion calls findById again and must not recurse.
                action = null;
                armed.run();
                executed = true;
            }
            return found;
        }
    }

    @Autowired
    AfterCartReadHook afterCartRead;

    @Autowired
    CartCheckOut cartCheckOut;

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
                orderRepository, eventPublisher);
    }
}
