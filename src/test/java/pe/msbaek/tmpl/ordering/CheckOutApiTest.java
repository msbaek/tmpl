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
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("local")
class CheckOutApiTest {

    private static final long PRODUCT_NOT_IN_STOCK = 320_001L;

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
}
