package pe.msbaek.tmpl.ordering;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static pe.msbaek.tmpl.ordering.CartBuilder.aCart;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/// Unit tests of Cart. No Spring context, no database.
/// The rules themselves are verified by the scenarios in calculate-cart-total.feature and
/// check-out-cart.feature; this class holds what the scenarios do not: amounts that do not fit
/// in a long (CalculateCartTotal rule 17) and the status of a new cart (CheckOutCart rule 25).
///
/// Test list (degenerate -> general)
/// - [x] 라인 금액(단가 × 수량)이 long 범위를 넘으면 틀린 금액 대신 예외가 발생한다
/// - [x] 라인 금액의 합이 long 범위를 넘으면 예외가 발생한다
/// - [x] 상품 잔액과 배송비의 합이 long 범위를 넘으면 예외가 발생한다
/// - [x] 새 장바구니의 상태는 ACTIVE다
class CartTest {

    @Test
    @DisplayName("라인 금액(단가 × 수량)이 long 범위를 넘으면 틀린 금액 대신 예외가 발생한다")
    void failsWhenLineAmountOverflows() {
        Cart cart = aCart().withLine(Long.MAX_VALUE, 2).build();

        assertThatThrownBy(() -> cart.total(0, 0)).isInstanceOf(ArithmeticException.class);
    }

    @Test
    @DisplayName("라인 금액의 합이 long 범위를 넘으면 예외가 발생한다")
    void failsWhenSumOfLinesOverflows() {
        Cart cart = aCart().withLine(Long.MAX_VALUE, 1).withLine(1, 1).build();

        assertThatThrownBy(() -> cart.total(0, 0)).isInstanceOf(ArithmeticException.class);
    }

    @Test
    @DisplayName("상품 잔액과 배송비의 합이 long 범위를 넘으면 예외가 발생한다")
    void failsWhenPaymentAmountOverflows() {
        Cart cart = aCart().withLine(Long.MAX_VALUE, 1).build();

        assertThatThrownBy(() -> cart.total(0, 0)).isInstanceOf(ArithmeticException.class);
    }

    @Test
    @DisplayName("새 장바구니의 상태는 ACTIVE다")
    void newCartIsActive() {
        // The scenarios seed carts with an explicit status, so they do not verify the default.
        Cart cart = new Cart();

        assertThat(cart.getStatus()).isEqualTo(CartStatus.ACTIVE);
    }
}
