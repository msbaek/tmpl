package pe.msbaek.tmpl.ordering;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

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
import org.springframework.transaction.support.TransactionTemplate;
import pe.msbaek.tmpl.stock.ProductRepository;

/// The order and the cart status change of a check-out commit together or not at all (rule 3).
/// A decorator of the OrderRepository port makes the save of the order fail; the cart must stay ACTIVE.
/// It detects an implementation that commits the cart first and saves the order afterwards.
///
/// Test list
/// - [x] 주문 저장이 실패하면 전환은 실패하고 장바구니는 ACTIVE, 이 장바구니의 주문은 없다
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("local")
class CartCheckOutAtomicityTest {

    /// Fixed and unique to this test: stock is state of the database that outlives a run.
    private static final long PRODUCT = 360_001L;

    @Autowired
    FailingOrderSave failingOrderSave;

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

    @Test
    @DisplayName("주문 저장이 실패하면 전환은 실패하고 장바구니는 ACTIVE, 이 장바구니의 주문은 없다")
    void keepsCartActiveWhenOrderSaveFails() {
        // Example 6a figures: quantity 2, stock 10.
        CheckOutApi api = new CheckOutApi(mockMvc, cartRepository, productRepository, jdbcTemplate,
                orderRepository, eventPublisher, new TransactionTemplate(transactionManager));
        long cartId = api.seedCart(List.of(new CheckOutApi.SeedLine(PRODUCT, 2)), "ACTIVE");
        api.seedStock(PRODUCT, 10);
        failingOrderSave.failOnce();

        Throwable thrown = catchThrowable(() -> cartCheckOut.checkOut(cartId));

        assertThat(thrown).isInstanceOf(InjectedSaveFailure.class);
        assertThat(api.cartStatusOf(cartId)).isEqualTo("ACTIVE");
        assertThat(api.orderCountOf(cartId)).isZero();
        assertThat(api.stockOf(PRODUCT)).isEqualTo(10);
    }

    static class InjectedSaveFailure extends RuntimeException {
    }

    /// Registered only for this class (a nested @TestConfiguration is not component-scanned).
    @TestConfiguration
    static class FailingOrderSaveConfig {
        @Bean
        @Primary
        FailingOrderSave failingOrderSave(OrderRepositoryImpl delegate) {
            return new FailingOrderSave(delegate);
        }
    }

    /// Decorator of the port: the next save fails, once.
    static class FailingOrderSave implements OrderRepository {

        private final OrderRepository delegate;
        private volatile boolean armed;

        FailingOrderSave(OrderRepository delegate) {
            this.delegate = delegate;
        }

        void failOnce() {
            armed = true;
        }

        @Override
        public Order save(Order order) {
            if (armed) {
                armed = false;
                throw new InjectedSaveFailure();
            }
            return delegate.save(order);
        }

        @Override
        public Optional<Order> findById(Long id) {
            return delegate.findById(id);
        }
    }
}
