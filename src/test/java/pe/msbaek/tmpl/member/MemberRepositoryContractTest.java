package pe.msbaek.tmpl.member;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.transaction.annotation.Propagation.NOT_SUPPORTED;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.transaction.TestTransaction;
import org.springframework.transaction.annotation.Transactional;

/// Test list (degenerate -> general). Lives with the code, not in a separate doc,
/// so it is updated in the same commit as the test that checks it off.
/// - [x] 계약 테스트는 트랜잭션 밖에서 실행된다 (guard)
/// - [x] 없는 id를 조회하면 빈 결과를 돌려준다
/// - [x] 저장한 회원을 id로 다시 찾는다
/// - [x] 같은 id로 다시 저장하면 덮어쓴다
/// - [x] 조회 결과는 저장소가 들고 있는 객체가 아니라 스냅샷이다
/**
 * The contract both MemberRepository implementations must satisfy.
 * Runs outside a transaction on purpose: inside one, the persistence context
 * would answer findById from its first-level cache and the round trip to the
 * database would never happen, making the JPA run vacuous.
 */
@Transactional(propagation = NOT_SUPPORTED)
abstract class MemberRepositoryContractTest {

    abstract MemberRepository repository();

    abstract void cleanUp();

    /**
     * Guards the annotation-location trap: Spring resolves the test transaction
     * attribute from the class declaring the test method. Measured on Boot 3.5.16
     * and 4.1.1 alike (not a Boot-version trap):
     * - @DataJpaTest's @Transactional sits on the subclass, so it never reaches the
     *   methods declared here — removing NOT_SUPPORTED above changes nothing (silent).
     * - A plain @Transactional put on this parent DOES apply: this guard and the
     *   snapshot test go red, the round-trip tests stay green (which is why the
     *   round-trips cannot serve as the guard).
     * NOT_SUPPORTED stays as the declared intent at the only location that would
     * take effect if someone later adds a transaction here.
     */
    @Test
    @DisplayName("계약 테스트는 트랜잭션 밖에서 실행된다")
    void runsOutsideTransaction() {
        assertThat(TestTransaction.isActive()).isFalse();
    }

    @Test
    @DisplayName("저장한 회원을 id로 다시 찾는다")
    void findsSavedMemberById() {
        repository().save(new Member(1L, "백명석"));

        Member found = repository().findById(1L).orElseThrow();

        assertThat(found.getId()).isEqualTo(1L);
        assertThat(found.getName()).isEqualTo("백명석");
    }

    @Test
    @DisplayName("같은 id로 다시 저장하면 덮어쓴다")
    void overwritesMemberSavedWithSameId() {
        repository().save(new Member(1L, "백명석"));

        repository().save(new Member(1L, "명석백"));

        assertThat(repository().findById(1L).orElseThrow().getName()).isEqualTo("명석백");
    }

    /**
     * Without this, an in-memory Map may alias its stored value into the caller's
     * hands while JPA returns a detached copy - a divergence the fast loop would
     * never notice. Failure injection: making InMemoryMemberRepository store and
     * return the caller's instance turns this test red for that subclass only.
     */
    @Test
    @DisplayName("조회 결과는 저장소가 들고 있는 객체가 아니라 스냅샷이다")
    void returnsSnapshotRatherThanStoredInstance() {
        Member saved = new Member(1L, "백명석");
        repository().save(saved);

        Member found = repository().findById(1L).orElseThrow();

        assertThat(found).isNotSameAs(saved);
        assertThat(repository().findById(1L).orElseThrow()).isNotSameAs(found);
    }

    @Test
    @DisplayName("없는 id를 조회하면 빈 결과를 돌려준다")
    void returnsEmptyForUnknownId() {
        assertThat(repository().findById(999L)).isEmpty();
    }

    @AfterEach
    void tearDown() {
        cleanUp();
    }
}
