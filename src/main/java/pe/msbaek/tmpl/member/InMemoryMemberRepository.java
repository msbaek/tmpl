package pe.msbaek.tmpl.member;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Repository;

/**
 * Fast loop for RGB cycles. Ids are assigned by the caller, exactly as the JPA
 * adapter requires, so neither implementation can drift into its own id policy.
 * Stores and returns snapshots rather than the caller's instance: JPA hands back
 * a detached copy, and a Map that aliased its values would let a caller mutate
 * the store by accident, which is a difference the port must not expose.
 */
@Repository
@Profile("inMemory")
public class InMemoryMemberRepository implements MemberRepository {

    private final Map<Long, Member> members = new ConcurrentHashMap<>();

    @Override
    public Member save(Member member) {
        Member stored = snapshotOf(member);
        members.put(stored.getId(), stored);
        return snapshotOf(stored);
    }

    @Override
    public Optional<Member> findById(Long id) {
        return Optional.ofNullable(members.get(id)).map(this::snapshotOf);
    }

    public void clear() {
        members.clear();
    }

    private Member snapshotOf(Member member) {
        return new Member(member.getId(), member.getName());
    }
}
