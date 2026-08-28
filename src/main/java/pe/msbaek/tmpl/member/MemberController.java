package pe.msbaek.tmpl.member;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class MemberController {

    private final MemberRepository memberRepository;

    public MemberController(MemberRepository memberRepository) {
        this.memberRepository = memberRepository;
    }

    @GetMapping("/members/{id}")
    public ResponseEntity<MemberResponse> get(@PathVariable Long id) {
        return memberRepository.findById(id)
                .map(member -> ResponseEntity.ok(new MemberResponse(member.getId(), member.getName())))
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    public record MemberResponse(Long id, String name) {
    }
}
