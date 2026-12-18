package pe.msbaek.tmpl.member;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

/**
 * replace = NONE keeps the docker MySQL from compose.yaml in play; without it
 * Boot silently swaps in an embedded database and the contract would be proven
 * against a engine we never ship.
 */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(MemberRepositoryImpl.class)
@ActiveProfiles("local")
class MemberRepositoryImplTest extends MemberRepositoryContractTest {

    @Autowired
    MemberRepositoryImpl repository;

    @Autowired
    MemberRepositoryJpa memberRepositoryJpa;

    @Override
    MemberRepository repository() {
        return repository;
    }

    @PersistenceContext
    EntityManager entityManager;

    @Override
    void cleanUp() {
        memberRepositoryJpa.deleteAll();
    }

    /**
     * The explicit alternative to the parent's NOT_SUPPORTED, kept here because it
     * answers a narrower question the shared contract cannot: does flush() actually
     * push the INSERT to MySQL, so that a cleared context reloads it by SQL?
     *
     * This method is declared in this class, so @Transactional here is on Spring's
     * lookup path and does apply - unlike the same annotation placed on a subclass
     * for methods declared in the parent.
     *
     * It does NOT replace the contract test: nothing here is ever committed, so
     * commit-time behaviour (constraint checks, @Version, after-commit events)
     * stays out of reach.
     */
    @Test
    @Transactional
    @DisplayName("flush 후 clear 하면 1차 캐시가 아니라 DB에서 다시 읽는다")
    void reloadsFromDatabaseAfterFlushAndClear() {
        Member saved = repository().save(new Member(2L, "명석백"));

        Member cached = repository().findById(2L).orElseThrow();
        assertThat(cached).isSameAs(saved);   // the vacuous case: answered from the first-level cache

        entityManager.flush();
        entityManager.clear();

        Member reloaded = repository().findById(2L).orElseThrow();
        assertThat(reloaded).isNotSameAs(saved);
        assertThat(reloaded.getName()).isEqualTo("명석백");
    }
}
