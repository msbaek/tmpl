package pe.msbaek.tmpl.member;

class InMemoryMemberRepositoryTest extends MemberRepositoryContractTest {

    private final InMemoryMemberRepository repository = new InMemoryMemberRepository();

    @Override
    MemberRepository repository() {
        return repository;
    }

    @Override
    void cleanUp() {
        repository.clear();
    }
}
