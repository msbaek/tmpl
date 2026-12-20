package pe.msbaek.tmpl.stock;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/// Unit tests of Product. No Spring context, no database.
/// The scenarios in check-out-cart.feature verify the check through a check-out request;
/// this class holds the boundaries the scenarios do not have.
///
/// Test list (degenerate -> general)
/// - [x] 재고 3에 수량 4는 재고 확인을 통과하지 못한다
class ProductTest {

    @Test
    @DisplayName("재고 3에 수량 4는 재고 확인을 통과하지 못한다")
    void isShortWhenQuantityIsOneMoreThanStock() {
        // Upper boundary of check-out condition 2: quantity = stock + 1.
        // Quantity = stock (not short) is scenario C1.
        Product product = new Product(1L, 3);

        assertThat(product.isShortFor(4)).isTrue();
    }
}
