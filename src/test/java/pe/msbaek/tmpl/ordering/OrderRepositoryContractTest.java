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
/// - [x] 저장소가 id를 부여한다 (새 주문 둘의 id가 다르다)
/// - [x] 저장한 주문을 다시 찾으면 장바구니 ID, 상태(CREATED), 라인(상품 ID, 단가, 수량)이 같다
/// - [x] 조회한 주문을 확정해 다시 저장하면 다시 찾았을 때 CONFIRMED이고 라인이 유지된다
/// - [x] 조회한 주문을 취소해 다시 저장하면 다시 찾았을 때 CANCELLED다
/// - [x] 조회 결과는 저장소가 가진 객체가 아니라 스냅샷이다
/// - [x] 저장할 때 넘긴 객체를 저장 후에 변경해도 저장된 주문은 변하지 않는다
///
/// The items are what the production callers depend on: CartCheckOut saves a new order and reads its id,
/// OrderStockResultListener does findById -> confirm()/cancel() -> save.
/// The unit price of a line is the reason for the round trip item: no scenario observes it, and
/// OrderTest checks the copy from the cart only, not the mapping.
/**
 * The contract both OrderRepository implementations must satisfy.
 * Runs outside a transaction for the reason given in CartRepositoryContractTest.
 */
@Transactional(propagation = NOT_SUPPORTED)
abstract class OrderRepositoryContractTest {

    /// An order refers to its cart by id only (a plain column, no foreign key), so no cart is stored here.
    private static final long CART_ID = 77L;

    abstract OrderRepository repository();

    abstract void cleanUp();

    /// Guards the annotation-location trap described in MemberRepositoryContractTest.
    /// Failure injection: a plain @Transactional on this class turns this guard and the two snapshot
    /// tests red for the JPA subclass.
    @Test
    @DisplayName("계약 테스트는 트랜잭션 밖에서 실행된다")
    void runsOutsideTransaction() {
        assertThat(TestTransaction.isActive()).isFalse();
    }

    /// Failure injection: an InMemoryOrderRepository.findById that answers an unknown id with an order
    /// turns this test red for that subclass. Not injected on the JPA side.
    @Test
    @DisplayName("없는 id를 조회하면 빈 결과를 돌려준다")
    void returnsEmptyForUnknownId() {
        assertThat(repository().findById(999L)).isEmpty();
    }

    /// The id is read from the order that save() returns, as CartCheckOut does.
    /// Failure injection: an id counter that does not advance in InMemoryOrderRepository turns this test
    /// red for that subclass. Not injected on the JPA side (the database assigns the id).
    @Test
    @DisplayName("저장소가 id를 부여한다")
    void assignsDistinctIdToEachNewOrder() {
        Long first = repository().save(anOrder()).getId();
        Long second = repository().save(anOrder()).getId();

        assertThat(first).isNotNull();
        assertThat(second).isNotNull().isNotEqualTo(first);
    }

    /// Lines are compared in any order: the mapping has no order column.
    /// Failure injection, in-memory subclass: a copy with unit price 0 turns this test and the confirm
    /// test red; a copy without the cart id turns this test red.
    /// Failure injection, JPA subclass: insertable = false on Order.cartId turns this test red; without
    /// @EntityGraph on OrderRepositoryJpa.findById this test and the confirm test fail with
    /// LazyInitializationException. @Transient on OrderLine.unitPrice turns six tests red because
    /// Hibernate cannot instantiate the record, so that run did not reach the unit price assertion.
    @Test
    @DisplayName("저장한 주문을 다시 찾으면 장바구니 ID, 상태, 라인이 같다")
    void findsSavedOrderWithCartIdStatusAndLines() {
        Long id = repository().save(anOrder()).getId();

        Order found = repository().findById(id).orElseThrow();

        assertThat(found.getId()).isEqualTo(id);
        assertThat(found.getCartId()).isEqualTo(CART_ID);
        assertThat(found.getStatus()).isEqualTo(OrderStatus.CREATED);
        assertThat(found.getLines()).containsExactlyInAnyOrder(
                new OrderLine(1L, 10000, 2),
                new OrderLine(2L, 5000, 1));
    }

    /// The sequence of OrderStockResultListener.onDeducted.
    /// Failure injection: updatable = false on Order.status turns this test and the cancel test red for
    /// the JPA subclass. For the in-memory subclass, putIfAbsent in save and a copy that leaves out the
    /// status each turn both red, and a second save that drops the lines turns this test red.
    @Test
    @DisplayName("조회한 주문을 확정해 다시 저장하면 다시 찾았을 때 CONFIRMED이고 라인이 유지된다")
    void storesConfirmedStatusWhenFoundOrderIsSavedAgain() {
        Long id = repository().save(anOrder()).getId();

        Order found = repository().findById(id).orElseThrow();
        found.confirm();
        repository().save(found);

        Order reloaded = repository().findById(id).orElseThrow();
        assertThat(reloaded.getStatus()).isEqualTo(OrderStatus.CONFIRMED);
        assertThat(reloaded.getLines()).containsExactlyInAnyOrder(
                new OrderLine(1L, 10000, 2),
                new OrderLine(2L, 5000, 1));
    }

    /// The sequence of OrderStockResultListener.onRejected.
    /// Failure injection: the injections listed at the confirm test, except the one that drops the lines.
    @Test
    @DisplayName("조회한 주문을 취소해 다시 저장하면 다시 찾았을 때 CANCELLED다")
    void storesCancelledStatusWhenFoundOrderIsSavedAgain() {
        Long id = repository().save(anOrder()).getId();

        Order found = repository().findById(id).orElseThrow();
        found.cancel();
        repository().save(found);

        assertThat(repository().findById(id).orElseThrow().getStatus()).isEqualTo(OrderStatus.CANCELLED);
    }

    /// confirm() is the observable change of an order; nothing in production adds a line to one.
    /// Failure injection: making InMemoryOrderRepository.findById return the stored instance
    /// turns this test red for that subclass only.
    @Test
    @DisplayName("조회 결과는 저장소가 가진 객체가 아니라 스냅샷이다")
    void returnsSnapshotRatherThanStoredInstance() {
        Long id = repository().save(anOrder()).getId();

        Order found = repository().findById(id).orElseThrow();
        found.confirm();

        assertThat(repository().findById(id).orElseThrow().getStatus()).isEqualTo(OrderStatus.CREATED);
    }

    /// The save side of the snapshot clause.
    /// Failure injection: making InMemoryOrderRepository.save keep the caller's instance
    /// turns this test red for that subclass only.
    @Test
    @DisplayName("저장할 때 넘긴 객체를 저장 후에 변경해도 저장된 주문은 변하지 않는다")
    void keepsStoredOrderWhenSavedInstanceChangesAfterwards() {
        Order order = anOrder();
        Long id = repository().save(order).getId();

        order.confirm();

        assertThat(repository().findById(id).orElseThrow().getStatus()).isEqualTo(OrderStatus.CREATED);
    }

    /// Order has no public constructor: an order is made from a cart, as in production.
    /// CartBuilder gives the lines product ids 1 and 2.
    private Order anOrder() {
        return Order.from(aCart().withId(CART_ID).withLine(10000, 2).withLine(5000, 1).build());
    }

    /// Ids are generated and the docker MySQL is shared with tests that leave orders behind,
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
