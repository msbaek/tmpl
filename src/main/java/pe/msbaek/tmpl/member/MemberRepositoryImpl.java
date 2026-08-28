package pe.msbaek.tmpl.member;

import java.util.Optional;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Repository;

/**
 * Named after the port, not after MemberRepositoryJpa: Spring Data would treat a
 * class named MemberRepositoryJpaImpl as a custom fragment of that interface and
 * the constructor injection below would become a circular dependency.
 */
@Repository
@Profile("!inMemory")
public class MemberRepositoryImpl implements MemberRepository {

    private final MemberRepositoryJpa memberRepositoryJpa;

    public MemberRepositoryImpl(MemberRepositoryJpa memberRepositoryJpa) {
        this.memberRepositoryJpa = memberRepositoryJpa;
    }

    @Override
    public Member save(Member member) {
        return memberRepositoryJpa.save(member);
    }

    @Override
    public Optional<Member> findById(Long id) {
        return memberRepositoryJpa.findById(id);
    }
}
