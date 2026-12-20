package pe.msbaek.tmpl.stock;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

/// Deterministic concurrency test of the stock deduction (no threads): one test thread interleaves
/// two transactions. Transaction A reads the product, transaction B (REQUIRES_NEW, inside A) reads,
/// deducts and commits, then A deducts the value it read earlier and tries to commit.
///
/// It needs the real database: the in-memory adapter has no optimistic lock.
/// The test method has no @Transactional; the two transactions are opened explicitly.
///
/// Test list
/// - [x] 같은 상품을 읽은 트랜잭션 둘 중 나중에 커밋하는 차감은 충돌로 실패한다
@SpringBootTest
@ActiveProfiles("local")
class ProductOptimisticLockTest {

    /// Fixed and unique to this test: stock is state of the database that outlives a run.
    private static final long PRODUCT = 340_001L;

    @Autowired
    ProductRepository productRepository;

    @Autowired
    PlatformTransactionManager transactionManager;

    @Autowired
    JdbcTemplate jdbcTemplate;

    @Test
    @DisplayName("같은 상품을 읽은 트랜잭션 둘 중 나중에 커밋하는 차감은 충돌로 실패한다")
    void laterCommitOfTwoDeductionsFails() {
        jdbcTemplate.update("delete from product where id = ?", PRODUCT);
        productRepository.save(new Product(PRODUCT, 10));
        TransactionTemplate transactionA = new TransactionTemplate(transactionManager);
        TransactionTemplate transactionB = new TransactionTemplate(transactionManager);
        transactionB.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);

        Throwable thrown = catchThrowable(() -> transactionA.executeWithoutResult(a -> {
            Product readByA = productRepository.findById(PRODUCT).orElseThrow();
            transactionB.executeWithoutResult(b -> {
                Product readByB = productRepository.findById(PRODUCT).orElseThrow();
                readByB.deduct(2);
                productRepository.save(readByB);
            });
            readByA.deduct(2);
            productRepository.save(readByA);
        }));

        // The failure of the later commit tells whether the lock exists.
        // The stock (10 -> 8) is the same without the lock, where A overwrites B with the same value.
        assertThat(thrown).isInstanceOf(OptimisticLockingFailureException.class);
        assertThat(productRepository.findById(PRODUCT).orElseThrow().getStock()).isEqualTo(8);
    }
}
