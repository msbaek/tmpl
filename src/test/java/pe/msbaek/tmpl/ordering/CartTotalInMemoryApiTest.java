package pe.msbaek.tmpl.ordering;

import org.approvaltests.Approvals;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static pe.msbaek.tmpl.ordering.CartBuilder.aCart;

/// Same endpoint as CartTotalApiTest, driven by the in-memory adapter. The two tests differ
/// in the active profile and in how data is seeded (@Sql there, CartBuilder + repository.save here).
/// The inMemory profile has no DataSource (MemberInMemoryApiTest asserts it), so this test runs
/// without docker and the driver is created without a JdbcTemplate.
/// As in MemberInMemoryApiTest, the controller's @Transactional is not applied under this profile:
/// this test does not exercise the transaction boundary.
/// Input and expected values are example 1 of the anchor document (CalculateCartTotal.md).
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("inMemory")
class CartTotalInMemoryApiTest {

    @Autowired
    MockMvc mockMvc;

    @Autowired
    InMemoryCartRepository repository;

    private CartTotalApi cartTotalApi() {
        return new CartTotalApi(mockMvc, repository);
    }

    @BeforeEach
    void setUp() {
        repository.clear();
    }

    @Test
    @DisplayName("in-memory 구현으로도 같은 엔드포인트가 예제 1의 합계를 계산한다")
    void servesSameEndpointBackedByInMemoryAdapter() throws Exception {
        Long cartId = repository.save(aCart().withLine(10000, 2).withLine(5000, 1).build()).getId();

        CartTotalApi.ApiResponse response = cartTotalApi().calculateTotal(String.valueOf(cartId), "5000", "3000");

        assertThat(response.status()).isEqualTo(200);
        Approvals.verify(response.body());
    }
}
