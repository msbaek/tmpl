package pe.msbaek.tmpl.stock;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import pe.msbaek.tmpl.ordering.OrderCreated;

/// Unit test of StockDeduction with the in-memory adapter. No Spring context, no database, no transaction.
///
/// What it adds to scenario C3: the database does not guarantee the order in which the lines of an
/// order load, so an implementation that stops at the first short line and keeps the deductions made
/// before it passes C3 whenever the short line happens to load first. Here the order of the lines is
/// fixed and the short line is last. Without a transaction nothing rolls back, so the stock of A is
/// unchanged only if every line is checked before any line is deducted.
///
/// Test list
/// - [x] 라인 순서가 A(충분), B(부족)인 주문의 차감은 거절되고 상품 A의 재고는 10, 상품 B의 재고는 1이다
/// - [x] 라인 순서와 무관하게 상품 ID 순서로 차감한다
class StockDeductionTest {

    private static final long PRODUCT_A = 1L;
    private static final long PRODUCT_B = 2L;

    @Test
    @DisplayName("라인 순서가 A(충분), B(부족)인 주문의 차감은 거절되고 상품 A의 재고는 10, 상품 B의 재고는 1이다")
    void deductsNothingWhenLastLineIsShort() {
        // Example C3 figures: A 2 of 10, B 2 of 1.
        ProductRepository productRepository = new InMemoryProductRepository();
        productRepository.save(new Product(PRODUCT_A, 10));
        productRepository.save(new Product(PRODUCT_B, 1));
        StockDeduction stockDeduction = new StockDeduction(productRepository);
        OrderCreated event = new OrderCreated(1L, List.of(
                new OrderCreated.Line(PRODUCT_A, 2),
                new OrderCreated.Line(PRODUCT_B, 2)));

        assertThatThrownBy(() -> stockDeduction.deduct(event)).isInstanceOf(InsufficientStockException.class);

        assertThat(productRepository.findById(PRODUCT_A).orElseThrow().getStock()).isEqualTo(10);
        assertThat(productRepository.findById(PRODUCT_B).orElseThrow().getStock()).isEqualTo(1);
    }

    @Test
    @DisplayName("라인 순서와 무관하게 상품 ID 순서로 차감한다")
    void deductsInProductIdOrder() {
        // Two orders with the lines [A, B] and [B, A] would lock the product rows in opposite orders
        // and can deadlock. Deducting in one fixed order keeps the lock order the same for every order.
        List<Long> savedIds = new ArrayList<>();
        ProductRepository recording = recordingSaves(new InMemoryProductRepository(), savedIds);
        recording.save(new Product(PRODUCT_A, 10));
        recording.save(new Product(PRODUCT_B, 10));
        savedIds.clear();
        OrderCreated linesInReverseOrder = new OrderCreated(1L, List.of(
                new OrderCreated.Line(PRODUCT_B, 2),
                new OrderCreated.Line(PRODUCT_A, 2)));

        new StockDeduction(recording).deduct(linesInReverseOrder);

        assertThat(savedIds).containsExactly(PRODUCT_A, PRODUCT_B);
    }

    private static ProductRepository recordingSaves(ProductRepository delegate, List<Long> savedIds) {
        return new ProductRepository() {
            @Override
            public Product save(Product product) {
                savedIds.add(product.getId());
                return delegate.save(product);
            }

            @Override
            public Optional<Product> findById(Long id) {
                return delegate.findById(id);
            }
        };
    }
}
