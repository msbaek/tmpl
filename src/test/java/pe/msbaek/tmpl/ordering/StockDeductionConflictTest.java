package pe.msbaek.tmpl.ordering;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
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
import pe.msbaek.tmpl.stock.Product;
import pe.msbaek.tmpl.stock.ProductRepository;
import pe.msbaek.tmpl.stock.ProductRepositoryImpl;

/// Deterministic concurrency test of the stock deduction of an order (no threads).
/// A decorator of the ProductRepository port runs a competing deduction at the exact point between
/// "the deduction of the order read the product" and "it writes", so the interleaving is fixed.
///
/// It needs the real database: the in-memory adapter has no optimistic lock.
///
/// Test list
/// - [x] 차감 처리 중 재고 충돌이 발생하면 그 주문은 CANCELLED이고 장바구니는 ORDER_CREATED를 유지한다
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("local")
class StockDeductionConflictTest {

    /// Fixed and unique to this test: stock is state of the database that outlives a run.
    private static final long PRODUCT = 350_001L;

    @Autowired
    AfterProductReadHook afterProductRead;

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

    @Test
    @DisplayName("차감 처리 중 재고 충돌이 발생하면 그 주문은 CANCELLED이고 장바구니는 ORDER_CREATED를 유지한다")
    void cancelsOrderWhenDeductionConflictsWithCompetingDeduction() {
        // Example 6b figures: quantity 2, stock 10. The competing deduction also takes 2.
        CheckOutApi api = new CheckOutApi(mockMvc, cartRepository, productRepository, jdbcTemplate,
                orderRepository, eventPublisher, new TransactionTemplate(transactionManager));
        long cartId = api.seedCart(List.of(new CheckOutApi.SeedLine(PRODUCT, 2)), "ORDER_CREATED");
        api.seedOrderFromCart(cartId, "CREATED");
        api.seedStock(PRODUCT, 10);
        afterProductRead.runOnce(competingDeductionOf(2));

        // The driver publishes the order-created event in a transaction; the production listener deducts.
        api.processStockDeduction(cartId);

        assertThat(afterProductRead.executed()).as("competing deduction must have run (else the test is vacuous)").isTrue();
        // The cancelled order tells whether the conflict was handled.
        // The stock (10 -> 8) is the result of the competing deduction only and is the same without the lock.
        assertThat(api.orderStatusOf(cartId)).isEqualTo("CANCELLED");
        assertThat(api.cartStatusOf(cartId)).isEqualTo("ORDER_CREATED");
        assertThat(api.stockOf(PRODUCT)).isEqualTo(8);
    }

    /// Reads, deducts and commits in its own transaction, through the real adapter (not through the hook).
    private Runnable competingDeductionOf(int quantity) {
        TransactionTemplate requiresNew = new TransactionTemplate(transactionManager);
        requiresNew.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        return () -> requiresNew.executeWithoutResult(status -> {
            Product product = afterProductRead.delegate().findById(PRODUCT).orElseThrow();
            product.deduct(quantity);
            afterProductRead.delegate().save(product);
        });
    }

    /// Registered only for this class (a nested @TestConfiguration is not component-scanned).
    @TestConfiguration
    static class AfterProductReadHookConfig {
        @Bean
        @Primary
        AfterProductReadHook afterProductReadHook(ProductRepositoryImpl delegate) {
            return new AfterProductReadHook(delegate);
        }
    }

    /// Decorator of the port: runs an action once, right after a product was read and before it is returned.
    static class AfterProductReadHook implements ProductRepository {

        private final ProductRepository delegate;
        private volatile Runnable action;
        private volatile boolean executed;

        AfterProductReadHook(ProductRepository delegate) {
            this.delegate = delegate;
        }

        ProductRepository delegate() {
            return delegate;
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
        public Product save(Product product) {
            return delegate.save(product);
        }

        @Override
        public Optional<Product> findById(Long id) {
            Optional<Product> found = delegate.findById(id);
            Runnable armed = action;
            if (armed != null) {
                // Disarm first, so the action runs once.
                action = null;
                armed.run();
                executed = true;
            }
            return found;
        }
    }
}
