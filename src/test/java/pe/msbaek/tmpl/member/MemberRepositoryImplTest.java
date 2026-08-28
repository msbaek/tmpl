package pe.msbaek.tmpl.member;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;

/**
 * replace = NONE keeps the docker MySQL from compose.yaml in play; without it
 * Boot silently swaps in an embedded database and the contract would be proven
 * against a engine we never ship.
 */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(MemberRepositoryImpl.class)
class MemberRepositoryImplTest extends MemberRepositoryContractTest {

    @Autowired
    MemberRepositoryImpl repository;

    @Autowired
    MemberRepositoryJpa memberRepositoryJpa;

    @Override
    MemberRepository repository() {
        return repository;
    }

    @Override
    void cleanUp() {
        memberRepositoryJpa.deleteAll();
    }
}
