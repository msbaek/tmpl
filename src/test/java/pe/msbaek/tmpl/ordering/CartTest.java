package pe.msbaek.tmpl.ordering;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static pe.msbaek.tmpl.ordering.CartBuilder.aCart;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/// Unit tests of the total calculation in Cart. No Spring context, no database.
/// The calculation rules themselves are verified by the scenarios in calculate-cart-total.feature;
/// this class holds what the scenarios do not: amounts that do not fit in a long (rule 17).
///
/// Test list (degenerate -> general)
/// - [x] 라인 금액(단가 × 수량)이 long 범위를 넘으면 틀린 금액 대신 예외가 발생한다
/// - [x] 라인 금액의 합이 long 범위를 넘으면 예외가 발생한다
/// - [x] 상품 잔액과 배송비의 합이 long 범위를 넘으면 예외가 발생한다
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
}
