package pe.msbaek.tmpl.member;

import org.approvaltests.Approvals;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.context.ApplicationContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import javax.sql.DataSource;

import static org.assertj.core.api.Assertions.assertThat;
import static pe.msbaek.tmpl.member.MemberBuilder.aMember;

/// Same endpoint as MemberApiTest, driven by the in-memory adapter. The two tests differ
/// in the active profile and in how data is seeded (@Sql there, repository.save here).
/// The inMemory profile also loads application-inMemory.yaml, which excludes the DataSource,
/// JPA and p6spy auto-configurations; docker compose is off by default, so this test runs without docker.
/// The controller code is the same under both profiles. The contexts differ in more than the
/// repository adapter bean: under inMemory there is no DataSource, EntityManagerFactory,
/// TransactionManager, Spring Data repository or p6spy decorator. Without a TransactionManager
/// Spring Boot does not enable transaction management, so MemberController's
/// @Transactional(readOnly = true) is not applied here. This test therefore does not exercise
/// the transaction boundary; the real-DB tests under the local profile run through it, but no test asserts it.
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("inMemory")
class MemberInMemoryApiTest {

    @Autowired
    MockMvc mockMvc;

    @Autowired
    InMemoryMemberRepository repository;

    @Autowired
    ApplicationContext context;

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

    @Test
    @DisplayName("inMemory profile에는 DataSource가 없다")
    void inMemoryContextHasNoDataSource() {
        assertThat(context.getBeanNamesForType(DataSource.class)).isEmpty();
    }
}
