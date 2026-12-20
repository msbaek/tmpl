package pe.msbaek.tmpl.ordering;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import pe.msbaek.tmpl.stock.ProductRepository;

/// A check-out request uses one database connection at a time.
///
/// The request runs three transactions in a row (ordering, stock, ordering). If a later one
/// started while an earlier one still held its connection, one request would hold two connections,
/// and as many concurrent requests as the pool has connections would all wait for a second one
/// until the timeout. The pool of this test has a single connection, so such a request cannot finish
/// its deduction: the order would stay CREATED.
///
/// Test list
/// - [x] connection이 하나인 pool에서 전환 요청이 차감까지 끝난다
@SpringBootTest(properties = {
        "spring.datasource.hikari.maximum-pool-size=1",
        "spring.datasource.hikari.connection-timeout=1000"})
@AutoConfigureMockMvc
@ActiveProfiles("local")
class CheckOutConnectionUsageTest {

    /// Fixed and unique to this test: stock is state of the database that outlives a run.
    private static final long PRODUCT = 380_001L;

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

    @Test
    @DisplayName("connection이 하나인 pool에서 전환 요청이 차감까지 끝난다")
    void finishesDeductionWithSingleConnection() throws Exception {
        // Example 6a -> 6b figures: quantity 2, stock 10 -> 8.
        CheckOutApi api = new CheckOutApi(mockMvc, cartRepository, productRepository, jdbcTemplate,
                orderRepository, eventPublisher);
        long cartId = api.seedCart(List.of(new CheckOutApi.SeedLine(PRODUCT, 2)), "ACTIVE");
        api.seedStock(PRODUCT, 10);

        CartTotalApi.ApiResponse response = api.checkOut(String.valueOf(cartId));

        assertThat(api.orderStatusIn(response)).isEqualTo("CONFIRMED");
        assertThat(api.stockOf(PRODUCT)).isEqualTo(8);
    }
}
