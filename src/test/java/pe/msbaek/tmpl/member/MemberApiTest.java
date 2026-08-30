package pe.msbaek.tmpl.member;

import org.approvaltests.Approvals;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/// Walking skeleton: real HTTP -> real app -> real docker MySQL.
/// The approval locks the raw wire body (serialization, number format, field presence)
/// instead of picking fields with jsonPath, so an unasserted field cannot drift silently.
/// Ids here are seeded by @Sql, so no Scrubber is needed; add a RegExScrubber once ids
/// become generated.
@SpringBootTest
@AutoConfigureMockMvc
@Sql("/sql/members.sql")
class MemberApiTest {

    @Autowired
    MockMvc mockMvc;

    @Test
    @DisplayName("@Sql seed로 넣은 회원을 조회하면 응답 본문 전체가 승인된 와이어 포맷과 같다")
    void returnsMemberSeededBySqlScript() throws Exception {
        String body = mockMvc.perform(get("/members/1"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        Approvals.verify(body);
    }

    @Test
    @DisplayName("없는 id를 조회하면 404와 에러 본문을 돌려준다")
    void returnsNotFoundForUnknownId() throws Exception {
        String body = mockMvc.perform(get("/members/999"))
                .andExpect(status().isNotFound())
                .andReturn().getResponse().getContentAsString();

        Approvals.verify(body);
    }
}
