package pe.msbaek.tmpl.member;

import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

/// Skeleton-stage controller: procedural pass-through, no service layer.
/// The transaction boundary lives here (OSIV is off) and DTO mapping finishes inside it,
/// so any LAZY access is resolved before HttpMessageConverter runs outside the transaction.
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
