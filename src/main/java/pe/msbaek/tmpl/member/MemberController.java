package pe.msbaek.tmpl.member;

import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

/// Skeleton-stage controller: procedural pass-through, no service layer.
///
/// Why the transaction boundary is here (OSIV is off), and what each part does:
/// - Returning a DTO, not the entity, is what keeps JSON serialization safe: the converter
///   runs after this method, outside any transaction, and a DTO holds plain values only.
/// - @Transactional matters only once DTO mapping touches a LAZY association
///   (e.g. member.getOrders()). Without a boundary the entity is already detached when
///   findById returns, so that access throws LazyInitializationException. Member has no
///   association yet, so removing the annotation today breaks nothing — it fixes the
///   location of the boundary before EAGER workarounds can pile up.
/// - readOnly = true does not affect LAZY loading (it works with true or false). It sets
///   Hibernate FlushMode to MANUAL, so a value changed by mistake during a read is not
///   flushed at commit. Member has no setter today; this matters once a write path makes
///   the entity mutable (e.g. member.setName(...)). That is the leak guard for read paths;
///   write paths get an explicit save() rule plus a regression test in the same commit.
@RestController
public class MemberController {

    private final MemberRepository memberRepository;

    public MemberController(MemberRepository memberRepository) {
        this.memberRepository = memberRepository;
    }

    @GetMapping("/members/{id}")
    @Transactional(readOnly = true)
    public MemberResponse get(@PathVariable Long id) {
        Member member = memberRepository.findById(id)
                .orElseThrow(() -> new MemberNotFoundException(id));
        return new MemberResponse(member.getId(), member.getName());
    }

    public record MemberResponse(Long id, String name) {
    }
}
