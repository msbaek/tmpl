package pe.msbaek.tmpl.stock;

class InMemoryProductRepositoryTest extends ProductRepositoryContractTest {

    private InMemoryProductRepository repository = new InMemoryProductRepository();

    @Override
    ProductRepository repository() {
        return repository;
    }

    /// A new store instead of a clear() on the adapter: nothing in production empties the product store.
    @Override
    void cleanUp() {
        repository = new InMemoryProductRepository();
    }
}
