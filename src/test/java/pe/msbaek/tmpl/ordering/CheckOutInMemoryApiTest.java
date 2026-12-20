package pe.msbaek.tmpl.ordering;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static pe.msbaek.tmpl.ordering.CartBuilder.aCart;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.MockMvc;
import pe.msbaek.tmpl.stock.Product;
import pe.msbaek.tmpl.stock.ProductRepository;

/// The check-out endpoint driven by the in-memory adapters. Runs without docker.
///
/// What it adds to scenario C5: the database does not guarantee the order in which the lines of a
/// cart load, so an implementation that checks the first line only passes C5 whenever the short
/// line happens to load first. The in-memory adapter keeps the order of the lines (a List), so
/// this test puts the short line last and detects that implementation every time.
///
/// The inMemory profile has no transaction manager, so @Transactional is not applied. The request
/// still runs its three steps in order (order, deduction, order status), because the events are
/// published and handled as plain events. What the profile cannot show is a rollback or a lock.
///
/// Test list
/// - [x] 라인 순서가 A(충분), B(부족)인 장바구니의 전환은 409로 거부된다
/// - [x] in-memory 구현으로도 전환 요청이 재고를 차감하고 주문을 확정한다
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("inMemory")
class CheckOutInMemoryApiTest {

    private static final long PRODUCT_A = 1L;
    private static final long PRODUCT_B = 2L;
    private static final long PRODUCT_C = 3L;

    @Autowired
    MockMvc mockMvc;

    @Autowired
    CartRepository cartRepository;

    @Autowired
    ProductRepository productRepository;

    @Test
    @DisplayName("라인 순서가 A(충분), B(부족)인 장바구니의 전환은 409로 거부된다")
    void rejectsWhenLastLineIsShort() throws Exception {
        // Example C5 figures: A 2 of 10, B 5 of 3.
        productRepository.save(new Product(PRODUCT_A, 10));
        productRepository.save(new Product(PRODUCT_B, 3));
        Long cartId = cartRepository.save(
                aCart().withProductLine(PRODUCT_A, 2).withProductLine(PRODUCT_B, 5).build()).getId();

        int status = mockMvc.perform(post("/carts/{cartId}/checkout", cartId)).andReturn().getResponse().getStatus();

        assertThat(status).isEqualTo(409);
        assertThat(cartRepository.findById(cartId).orElseThrow().getStatus()).isEqualTo(CartStatus.ACTIVE);
    }

    @Test
    @DisplayName("in-memory 구현으로도 전환 요청이 재고를 차감하고 주문을 확정한다")
    void deductsAndConfirmsBackedByInMemoryAdapters() throws Exception {
        // Example 6a -> 6b figures: quantity 2, stock 10 -> 8.
        productRepository.save(new Product(PRODUCT_C, 10));
        Long cartId = cartRepository.save(aCart().withProductLine(PRODUCT_C, 2).build()).getId();

        MockHttpServletResponse response =
                mockMvc.perform(post("/carts/{cartId}/checkout", cartId)).andReturn().getResponse();

        assertThat(response.getStatus()).isEqualTo(201);
        assertThat(response.getContentAsString()).contains("\"status\":\"CONFIRMED\"");
        assertThat(productRepository.findById(PRODUCT_C).orElseThrow().getStock()).isEqualTo(8);
        assertThat(cartRepository.findById(cartId).orElseThrow().getStatus()).isEqualTo(CartStatus.ORDER_CREATED);
    }
}
