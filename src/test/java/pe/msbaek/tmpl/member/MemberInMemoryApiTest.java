package pe.msbaek.tmpl.member;

import org.approvaltests.Approvals;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static pe.msbaek.tmpl.member.MemberBuilder.aMember;

/// Same endpoint as MemberApiTest, driven by the in-memory adapter. Switching
/// the profile value is the only difference between the two, which is what makes
/// the fast loop trustworthy: no code path is special-cased for tests.
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("inMemory")
class MemberInMemoryApiTest {

    @Autowired
    MockMvc mockMvc;

    @Autowired
    InMemoryMemberRepository repository;

    private MemberApi memberApi() {
        return new MemberApi(mockMvc);
    }

    @BeforeEach
    void setUp() {
        repository.clear();
        repository.save(aMember().withId(1L).withName("백명석").build());
    }

    @Test
    @DisplayName("in-memory 구현으로도 같은 엔드포인트가 동작한다")
    void servesSameEndpointBackedByInMemoryAdapter() throws Exception {
        Approvals.verify(memberApi().getMember(1L));
    }
}
