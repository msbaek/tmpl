package pe.msbaek.tmpl.ordering;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.transaction.annotation.Propagation.NOT_SUPPORTED;
import static pe.msbaek.tmpl.ordering.CartBuilder.aCart;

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
/// - [x] 저장한 장바구니를 id로 다시 찾는다 (라인 없음)
/// - [x] 저장소가 id를 부여한다 (새 장바구니 둘의 id가 다르다)
/// - [x] 라인이 있는 장바구니를 저장하고 다시 찾으면 라인(상품 ID, 단가, 수량)이 같다
/// - [x] 조회 결과는 저장소가 가진 객체가 아니라 스냅샷이다
/// - [x] 저장할 때 넘긴 객체를 저장 후에 변경해도 저장된 장바구니는 변하지 않는다
/// - [x] 새 장바구니의 상태는 ACTIVE로 왕복한다
/// - [x] ORDER_CREATED 상태의 장바구니를 저장하고 다시 찾으면 ORDER_CREATED다
/// - [x] 조회한 장바구니를 주문으로 전환해 다시 저장하면 다시 찾았을 때 ORDER_CREATED이고 라인이 유지된다
///
/// Saving a cart that already has an id is in the contract since the check-out:
/// CartCheckOut does findById -> checkOut() -> save, and the last item pins that sequence.
/// CartTotalController only reads. Test seeding saves new carts only.
///
/// Not in the contract: the optimistic lock. Only the JPA adapter rejects the save of a stale copy
/// (CartCheckOutConcurrencyTest); the in-memory adapter overwrites.
/**
 * The contract both CartRepository implementations must satisfy.
 * Runs outside a transaction on purpose: inside one, the persistence context
 * would answer findById from its first-level cache and the round trip to the
 * database would never happen, making the JPA run vacuous.
 */
@Transactional(propagation = NOT_SUPPORTED)
abstract class CartRepositoryContractTest {

    abstract CartRepository repository();

    abstract void cleanUp();

    /// Guards the annotation-location trap described in MemberRepositoryContractTest:
    /// Spring resolves the test transaction attribute from the class declaring the test method.
    /// Failure injection: a plain @Transactional on this class turns this guard and the two snapshot
    /// tests red for the JPA subclass. The line round trip stays green there, answered by the
    /// first-level cache, so it cannot serve as the guard.
    @Test
    @DisplayName("계약 테스트는 트랜잭션 밖에서 실행된다")
    void runsOutsideTransaction() {
        assertThat(TestTransaction.isActive()).isFalse();
    }

    @Test
    @DisplayName("없는 id를 조회하면 빈 결과를 돌려준다")
    void returnsEmptyForUnknownId() {
        assertThat(repository().findById(999L)).isEmpty();
    }

    /// The id is read from the cart that save() returns. Whether the argument also receives the id
    /// differs by adapter (JPA sets it, the in-memory adapter does not) and is not part of the contract.
    @Test
    @DisplayName("저장한 장바구니를 id로 다시 찾는다")
    void findsSavedCartById() {
        Long id = repository().save(aCart().build()).getId();

        Cart found = repository().findById(id).orElseThrow();

        assertThat(found.getId()).isEqualTo(id);
        assertThat(found.getLines()).isEmpty();
    }

    @Test
    @DisplayName("저장소가 id를 부여한다")
    void assignsDistinctIdToEachNewCart() {
        Long first = repository().save(aCart().build()).getId();
        Long second = repository().save(aCart().build()).getId();

        assertThat(first).isNotNull();
        assertThat(second).isNotNull().isNotEqualTo(first);
    }

    /// Lines are compared in any order: the mapping has no order column and no rule depends on line order.
    /// Outside a transaction the JPA adapter must hand back lines that are already loaded.
    /// Failure injection: without @EntityGraph on CartRepositoryJpa.findById every test that reads lines
    /// fails for the JPA subclass with LazyInitializationException, while the API tests and scenarios
    /// stay green (they load lines inside the controller transaction). Without the line copy in
    /// InMemoryCartRepository this test fails for the in-memory subclass.
    @Test
    @DisplayName("라인이 있는 장바구니를 저장하고 다시 찾으면 라인이 같다")
    void findsSavedCartWithItsLines() {
        Long id = repository().save(aCart().withLine(10000, 2).withLine(5000, 1).build()).getId();

        Cart found = repository().findById(id).orElseThrow();

        assertThat(found.getLines()).containsExactlyInAnyOrder(
                new CartLine(1L, 10000, 2),
                new CartLine(2L, 5000, 1));
    }

    /// Without this, an in-memory Map may alias its stored value into the caller's hands
    /// while JPA returns a detached copy.
    /// Failure injection: making InMemoryCartRepository.findById return the stored instance
    /// turns this test red for that subclass only.
    @Test
    @DisplayName("조회 결과는 저장소가 가진 객체가 아니라 스냅샷이다")
    void returnsSnapshotRatherThanStoredInstance() {
        Long id = repository().save(aCart().withLine(10000, 2).withLine(5000, 1).build()).getId();

        Cart found = repository().findById(id).orElseThrow();
        found.addLine(3L, 8000, 1);

        assertThat(repository().findById(id).orElseThrow().getLines()).hasSize(2);
    }

    /// The save side of the snapshot clause.
    /// Failure injection: making InMemoryCartRepository.save keep the caller's instance
    /// turns this test red for that subclass only.
    @Test
    @DisplayName("저장할 때 넘긴 객체를 저장 후에 변경해도 저장된 장바구니는 변하지 않는다")
    void keepsStoredCartWhenSavedInstanceChangesAfterwards() {
        Cart cart = aCart().withLine(10000, 2).withLine(5000, 1).build();
        Long id = repository().save(cart).getId();

        cart.addLine(3L, 8000, 1);

        assertThat(repository().findById(id).orElseThrow().getLines()).hasSize(2);
    }

    /// Failure injection: an InMemoryCartRepository copy that always sets ORDER_CREATED turns this test red
    /// for that subclass; a CartStatusConverter that writes ORDER_CREATED for every status turns it red
    /// for the JPA subclass.
    @Test
    @DisplayName("새 장바구니의 상태는 ACTIVE로 왕복한다")
    void findsNewCartAsActive() {
        Long id = repository().save(aCart().build()).getId();

        assertThat(repository().findById(id).orElseThrow().getStatus()).isEqualTo(CartStatus.ACTIVE);
    }

    /// Failure injection: an InMemoryCartRepository copy that always sets ACTIVE turns this test red for
    /// that subclass; insertable = false on Cart.status turns it red for the JPA subclass (the column
    /// default ACTIVE is stored).
    @Test
    @DisplayName("ORDER_CREATED 상태의 장바구니를 저장하고 다시 찾으면 ORDER_CREATED다")
    void findsSavedCartWithOrderCreatedStatus() {
        Long id = repository().save(aCart().withStatus(CartStatus.ORDER_CREATED).build()).getId();

        assertThat(repository().findById(id).orElseThrow().getStatus()).isEqualTo(CartStatus.ORDER_CREATED);
    }

    /// The sequence of CartCheckOut. The stock answers that it covers every line:
    /// the stock rule belongs to Cart.checkOut, not to the repository.
    /// Failure injection: updatable = false on Cart.status turns this test red for the JPA subclass.
    /// For the in-memory subclass, putIfAbsent in save turns it red, and a second save that stores
    /// the status without the lines turns it red at the line assertion.
    @Test
    @DisplayName("조회한 장바구니를 주문으로 전환해 다시 저장하면 다시 찾았을 때 ORDER_CREATED이고 라인이 유지된다")
    void storesOrderCreatedStatusWhenFoundCartIsSavedAgain() {
        Long id = repository().save(aCart().withLine(10000, 2).withLine(5000, 1).build()).getId();

        Cart found = repository().findById(id).orElseThrow();
        found.checkOut((productId, quantity) -> true);
        repository().save(found);

        Cart reloaded = repository().findById(id).orElseThrow();
        assertThat(reloaded.getStatus()).isEqualTo(CartStatus.ORDER_CREATED);
        assertThat(reloaded.getLines()).containsExactlyInAnyOrder(
                new CartLine(1L, 10000, 2),
                new CartLine(2L, 5000, 1));
    }

    /// Ids are generated and the docker MySQL is shared with tests that leave carts behind,
    /// so the store is emptied before each test as well as after it.
    @BeforeEach
    void setUp() {
        cleanUp();
    }

    @AfterEach
    void tearDown() {
        cleanUp();
    }
}
