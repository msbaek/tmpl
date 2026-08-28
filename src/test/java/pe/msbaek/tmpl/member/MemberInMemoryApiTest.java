package pe.msbaek.tmpl.member;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Same endpoint as MemberApiTest, driven by the in-memory adapter. Switching
 * the profile value is the only difference between the two, which is what makes
 * the fast loop trustworthy: no code path is special-cased for tests.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("inMemory")
class MemberInMemoryApiTest {

    @Autowired
    MockMvc mockMvc;

    @Autowired
    InMemoryMemberRepository repository;

    @BeforeEach
    void setUp() {
        repository.clear();
        repository.save(new Member(1L, "백명석"));
    }

    @Test
    @DisplayName("in-memory 구현으로도 같은 엔드포인트가 동작한다")
    void servesSameEndpointBackedByInMemoryAdapter() throws Exception {
        mockMvc.perform(get("/members/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.name").value("백명석"));
    }
}
