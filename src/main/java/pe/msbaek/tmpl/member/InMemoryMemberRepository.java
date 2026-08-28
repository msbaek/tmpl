package pe.msbaek.tmpl.member;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Repository;

/**
 * Fast loop for RGB cycles. Ids are assigned by the caller, exactly as the JPA
 * adapter requires, so neither implementation can drift into its own id policy.
 */
@Repository
@Profile("inMemory")
public class InMemoryMemberRepository implements MemberRepository {

    private final Map<Long, Member> members = new ConcurrentHashMap<>();

    @Override
    public Member save(Member member) {
        members.put(member.getId(), member);
        return member;
    }

    @Override
    public Optional<Member> findById(Long id) {
        return Optional.ofNullable(members.get(id));
    }

    public void clear() {
        members.clear();
    }
}
