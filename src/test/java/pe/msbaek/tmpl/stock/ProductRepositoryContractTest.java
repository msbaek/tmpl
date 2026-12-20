package pe.msbaek.tmpl.stock;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.transaction.annotation.Propagation.NOT_SUPPORTED;

import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.transaction.TestTransaction;
import org.springframework.transaction.annotation.Transactional;

/// Test list (degenerate -> general). It lives in the same file as the tests it lists,
/// not in a separate doc.
/// - [x] 계약 테스트는 트랜잭션 밖에서 실행된다 (guard)
/// - [x] 없는 id를 조회하면 빈 결과를 돌려준다
/// - [x] 지정한 id로 저장한 상품을 다시 찾으면 재고가 같다
/// - [x] 조회한 상품을 차감해 다시 저장하면 다시 찾았을 때 차감된 재고다
/// - [x] 조회 결과는 저장소가 가진 객체가 아니라 스냅샷이다
/// - [x] 저장할 때 넘긴 객체를 저장 후에 변경해도 저장된 상품은 변하지 않는다
///
/// The items are what the production callers depend on: StockAvailabilityImpl and StockDeduction read
/// the stock, and StockDeduction does findById -> deduct -> save.
///
/// Not in the contract: the optimistic lock. Only the JPA adapter rejects the save of a stale copy
/// (ProductOptimisticLockTest); the in-memory adapter overwrites.
/**
 * The contract both ProductRepository implementations must satisfy.
 * Runs outside a transaction on purpose: inside one, the persistence context
 * would answer findById from its first-level cache and the round trip to the
 * database would never happen, making the JPA run vacuous.
 */
@Transactional(propagation = NOT_SUPPORTED)
abstract class ProductRepositoryContractTest {

    /// The caller gives the id and stock is state of the database that outlives a run,
    /// so the contract uses ids of its own (370_001 and up) and removes only those.
    static final long PRODUCT = 370_001L;
    static final long UNKNOWN_PRODUCT = 370_002L;
    static final List<Long> CONTRACT_PRODUCTS = List.of(PRODUCT, UNKNOWN_PRODUCT);

    abstract ProductRepository repository();

    /// Removes the products of this contract, CONTRACT_PRODUCTS, and no other.
    abstract void cleanUp();

    /// Guards the annotation-location trap described in MemberRepositoryContractTest (member package).
    /// Failure injection: a plain @Transactional on this class turns this guard and the findById
    /// snapshot test red for the JPA subclass.
    @Test
    @DisplayName("계약 테스트는 트랜잭션 밖에서 실행된다")
    void runsOutsideTransaction() {
        assertThat(TestTransaction.isActive()).isFalse();
    }

    /// Failure injection: an InMemoryProductRepository.findById that answers an unknown id with a product
    /// turns this test red for that subclass. Not injected on the JPA side.
    @Test
    @DisplayName("없는 id를 조회하면 빈 결과를 돌려준다")
    void returnsEmptyForUnknownId() {
        assertThat(repository().findById(UNKNOWN_PRODUCT)).isEmpty();
    }

    /// Failure injection: a copy with stock 0 in InMemoryProductRepository turns the four tests that save
    /// red for that subclass. @Transient on Product.stock turns the same four red for the JPA subclass,
    /// at the insert (the stock column has no default), so that run did not reach the stock assertion.
    @Test
    @DisplayName("지정한 id로 저장한 상품을 다시 찾으면 재고가 같다")
    void findsSavedProductWithItsStock() {
        repository().save(new Product(PRODUCT, 10));

        Product found = repository().findById(PRODUCT).orElseThrow();

        assertThat(found.getId()).isEqualTo(PRODUCT);
        assertThat(found.getStock()).isEqualTo(10);
    }

    /// The sequence of StockDeduction.deduct.
    /// Failure injection: updatable = false on Product.stock turns this test red for the JPA subclass;
    /// putIfAbsent in InMemoryProductRepository.save turns it red for the in-memory subclass.
    @Test
    @DisplayName("조회한 상품을 차감해 다시 저장하면 다시 찾았을 때 차감된 재고다")
    void storesDeductedStockWhenFoundProductIsSavedAgain() {
        repository().save(new Product(PRODUCT, 10));

        Product found = repository().findById(PRODUCT).orElseThrow();
        found.deduct(2);
        repository().save(found);

        assertThat(repository().findById(PRODUCT).orElseThrow().getStock()).isEqualTo(8);
    }

    /// Failure injection: making InMemoryProductRepository.findById return the stored instance
    /// turns this test red for that subclass only.
    @Test
    @DisplayName("조회 결과는 저장소가 가진 객체가 아니라 스냅샷이다")
    void returnsSnapshotRatherThanStoredInstance() {
        repository().save(new Product(PRODUCT, 10));

        Product found = repository().findById(PRODUCT).orElseThrow();
        found.deduct(2);

        assertThat(repository().findById(PRODUCT).orElseThrow().getStock()).isEqualTo(10);
    }

    /// The save side of the snapshot clause.
    /// Failure injection: making InMemoryProductRepository.save keep the caller's instance
    /// turns this test red for that subclass only.
    @Test
    @DisplayName("저장할 때 넘긴 객체를 저장 후에 변경해도 저장된 상품은 변하지 않는다")
    void keepsStoredProductWhenSavedInstanceChangesAfterwards() {
        Product product = new Product(PRODUCT, 10);
        repository().save(product);

        product.deduct(2);

        assertThat(repository().findById(PRODUCT).orElseThrow().getStock()).isEqualTo(10);
    }

    /// Before each test as well as after it: Product has a @Version, so saving new Product(id, stock)
    /// over a row that an interrupted run left behind would fail as a stale update.
    @BeforeEach
    void setUp() {
        cleanUp();
    }

    @AfterEach
    void tearDown() {
        cleanUp();
    }
}
