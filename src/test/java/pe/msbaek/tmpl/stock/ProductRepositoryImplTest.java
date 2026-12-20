package pe.msbaek.tmpl.stock;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

/**
 * Runs the contract against the docker MySQL from compose.yaml, with the same annotations
 * as MemberRepositoryImplTest (member package; see there for why replace = NONE is stated).
 * cleanUp() deletes the products of the contract only, not every product: the other tests
 * and the scenarios keep products under ids of their own.
 */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(ProductRepositoryImpl.class)
@ActiveProfiles("local")
class ProductRepositoryImplTest extends ProductRepositoryContractTest {

    @Autowired
    ProductRepositoryImpl repository;

    @Autowired
    ProductRepositoryJpa productRepositoryJpa;

    @Override
    ProductRepository repository() {
        return repository;
    }

    @Override
    void cleanUp() {
        productRepositoryJpa.deleteAllByIdInBatch(CONTRACT_PRODUCTS);
    }
}
