package pe.msbaek.tmpl.ordering;

import static org.assertj.core.api.Assertions.assertThat;
import static pe.msbaek.tmpl.ordering.CartBuilder.aCart;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/// Unit tests of Order. No Spring context, no database.
/// The scenarios in check-out-cart.feature observe that an order exists and what the deduction did;
/// no scenario observes the lines of the order, the unit price in particular.
///
/// Test list (degenerate -> general)
/// - [x] 주문의 라인은 전환 시점 장바구니 라인의 (상품, 단가, 수량)과 같다
class OrderTest {

    @Test
    @DisplayName("주문의 라인은 전환 시점 장바구니 라인의 (상품, 단가, 수량)과 같다")
    void copiesLinesOfCart() {
        // CartBuilder gives the first line product id 1.
        Cart cart = aCart().withLine(8000, 2).build();

        Order order = Order.from(cart);

        assertThat(order.getLines()).containsExactly(new OrderLine(1L, 8000L, 2));
    }
}
