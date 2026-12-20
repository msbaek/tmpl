package pe.msbaek.tmpl.ordering;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

/**
 * Runs the contract against the docker MySQL from compose.yaml, with the same annotations
 * as MemberRepositoryImplTest (see there for why replace = NONE is stated).
 * cleanUp() deletes every order, including rows left by the Cucumber scenarios and the check-out tests.
 * Those tests create their own orders when they run, so none of them depends on a leftover row.
 */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(OrderRepositoryImpl.class)
@ActiveProfiles("local")
class OrderRepositoryImplTest extends OrderRepositoryContractTest {

    @Autowired
    OrderRepositoryImpl repository;

    @Autowired
    OrderRepositoryJpa orderRepositoryJpa;

    @Override
    OrderRepository repository() {
        return repository;
    }

    @Override
    void cleanUp() {
        orderRepositoryJpa.deleteAll();
    }
}
