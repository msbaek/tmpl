package pe.msbaek.tmpl.stock;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.dao.CannotAcquireLockException;
import pe.msbaek.tmpl.ordering.OrderCreated;

/// Unit test of the listener that turns the outcome of a stock deduction into a result event.
/// No Spring context, no database: the deduction is replaced by one that fails the way the database does.
///
/// Test list
/// - [x] 차감이 잠금 실패(deadlock 등)로 실패하면 거절로 처리한다
class OrderCreatedStockListenerTest {

    @Test
    @DisplayName("차감이 잠금 실패(deadlock 등)로 실패하면 거절로 처리한다")
    void rejectsWhenDeductionLosesALock() {
        // Two deductions that lock the same products can deadlock; the database rolls one of them back.
        // That failure is a CannotAcquireLockException, not an optimistic lock failure. Like any conflict
        // with a competing deduction it is a rejection (rule 27): nothing was deducted.
        StockDeduction losesLock = new StockDeduction(null) {
            @Override
            public void deduct(OrderCreated event) {
                throw new CannotAcquireLockException("Deadlock found when trying to get lock");
            }
        };
        List<Object> published = new ArrayList<>();
        OrderCreatedStockListener listener = new OrderCreatedStockListener(losesLock, published::add);

        listener.onOrderCreated(new OrderCreated(1L, List.of(new OrderCreated.Line(1L, 2))));

        assertThat(published).containsExactly(new StockDeductionRejected(1L));
    }
}
