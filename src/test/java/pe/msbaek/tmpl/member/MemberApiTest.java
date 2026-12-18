package pe.msbaek.tmpl.member;

import org.approvaltests.Approvals;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.MockMvc;

/// Walking skeleton: MockMvc request -> real app -> real docker MySQL.
/// MockMvc calls the DispatcherServlet without a servlet container or network: there is no
/// container /error dispatch, so an error body is exactly what the exception handlers write.
/// The approval locks the raw response body (serialization, number format, field presence)
/// instead of picking fields with jsonPath, so an unasserted field cannot drift silently.
/// Ids here are seeded by @Sql, so no Scrubber is needed; add a RegExScrubber once ids
/// become generated.
@SpringBootTest
@AutoConfigureMockMvc
@Sql("/sql/members.sql")
@ActiveProfiles("local")
class MemberApiTest {

    @Autowired
    MockMvc mockMvc;

    private MemberApi memberApi() {
        return new MemberApi(mockMvc);
    }

    @Test
    @DisplayName("@Sql seed로 넣은 회원을 조회하면 응답 본문 전체가 승인된 와이어 포맷과 같다")
    void returnsMemberSeededBySqlScript() throws Exception {
        Approvals.verify(memberApi().getMember(1L));
    }

    @Test
    @DisplayName("없는 id를 조회하면 404와 에러 본문을 돌려준다")
    void returnsNotFoundForUnknownId() throws Exception {
        Approvals.verify(memberApi().getMemberExpectingNotFound(999L));
    }

    @Test
    @DisplayName("숫자가 아닌 id를 조회하면 400과 ProblemDetail 본문을 돌려준다")
    void returnsBadRequestForNonNumericId() throws Exception {
        Approvals.verify(memberApi().getMemberExpectingBadRequest("abc"));
    }
}
