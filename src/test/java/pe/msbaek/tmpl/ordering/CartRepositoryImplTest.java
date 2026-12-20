package pe.msbaek.tmpl.ordering;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

/**
 * Runs the contract against the docker MySQL from compose.yaml, with the same annotations
 * as MemberRepositoryImplTest (see there for why replace = NONE is stated).
 * cleanUp() deletes every cart, including rows left by the Cucumber scenarios and the @Sql seeds.
 * Those tests seed their own carts when they run, so none of them depends on a leftover row.
 */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(CartRepositoryImpl.class)
@ActiveProfiles("local")
class CartRepositoryImplTest extends CartRepositoryContractTest {

    @Autowired
    CartRepositoryImpl repository;

    @Autowired
    CartRepositoryJpa cartRepositoryJpa;

    @Override
    CartRepository repository() {
        return repository;
    }

    @Override
    void cleanUp() {
        cartRepositoryJpa.deleteAll();
    }
}
