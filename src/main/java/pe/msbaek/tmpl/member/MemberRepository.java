package pe.msbaek.tmpl.member;

import java.util.Optional;

/**
 * The port the application talks to. Kept free of Spring Data so that the
 * in-memory adapter can satisfy it without dragging JPA semantics along.
 */
public interface MemberRepository {

    Member save(Member member);

    Optional<Member> findById(Long id);
}
