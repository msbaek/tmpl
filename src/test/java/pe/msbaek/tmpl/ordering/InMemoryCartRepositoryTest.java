package pe.msbaek.tmpl.ordering;

class InMemoryCartRepositoryTest extends CartRepositoryContractTest {

    private final InMemoryCartRepository repository = new InMemoryCartRepository();

    @Override
    CartRepository repository() {
        return repository;
    }

    @Override
    void cleanUp() {
        repository.clear();
    }
}
