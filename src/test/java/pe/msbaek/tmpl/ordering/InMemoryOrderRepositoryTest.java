package pe.msbaek.tmpl.ordering;

class InMemoryOrderRepositoryTest extends OrderRepositoryContractTest {

    private InMemoryOrderRepository repository = new InMemoryOrderRepository();

    @Override
    OrderRepository repository() {
        return repository;
    }

    /// A new store instead of a clear() on the adapter: nothing in production empties the order store.
    @Override
    void cleanUp() {
        repository = new InMemoryOrderRepository();
    }
}
