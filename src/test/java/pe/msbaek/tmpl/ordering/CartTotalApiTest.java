package pe.msbaek.tmpl.ordering;

import org.approvaltests.Approvals;
import org.approvaltests.namer.NamerFactory;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;

/// Walking skeleton: MockMvc request -> real app -> real docker MySQL.
/// The Cucumber steps parse the body in the driver and compare numbers, so they do not check
/// the number format or extra fields. This test approves the raw response body instead,
/// so any change in the serialized body makes it fail.
/// The acceptance criteria have no cart-creation API, so the cart is seeded by @Sql.
/// The body carries no id, so no Scrubber is needed.
@SpringBootTest
@AutoConfigureMockMvc
@Sql("/sql/carts.sql")
@ActiveProfiles("local")
class CartTotalApiTest {

    @Autowired
    MockMvc mockMvc;

    @Autowired
    CartRepository cartRepository;

    @Autowired
    JdbcTemplate jdbcTemplate;

    private CartTotalApi cartTotalApi() {
        return new CartTotalApi(mockMvc, cartRepository, jdbcTemplate);
    }

    @Test
    @DisplayName("@Sql seed로 넣은 빈 장바구니의 합계를 계산하면 응답 본문 전체가 승인된 직렬화 포맷과 같다")
    void returnsTotalOfEmptyCartSeededBySqlScript() throws Exception {
        CartTotalApi.ApiResponse response = cartTotalApi().calculateTotal("1", null, null);

        assertThat(response.status()).isEqualTo(200);
        Approvals.verify(response.body());
    }

    @Test
    @Sql("/sql/cart-with-line.sql")
    @DisplayName("쿠폰 0·마일리지 0을 명시한 요청의 응답 본문은 승인된 직렬화 포맷과 같다")
    void returnsSameBodyWhenZeroCouponAndMileageAreExplicit() throws Exception {
        CartTotalApi.ApiResponse response = cartTotalApi().calculateTotal("900001", "0", "0");

        assertThat(response.status()).isEqualTo(200);
        Approvals.verify(response.body());
    }

    /// The body names the rejected parameter and echoes its value, so each case approves its own body.
    /// withParameters splits the approved file name per case.
    @ParameterizedTest(name = "{0}")
    @Sql("/sql/cart-with-line.sql")
    @DisplayName("정수가 아닌 쿠폰·마일리지는 400 ProblemDetail로 거부된다")
    @CsvSource(value = {
            "소수 쿠폰,1.5,",
            "소수 마일리지,,1.5",
            "숫자가 아닌 마일리지,,abc"
    })
    void rejectsNonIntegerCouponAndMileage(String label, String coupon, String mileage) throws Exception {
        CartTotalApi.ApiResponse response = cartTotalApi().calculateTotal("900001", coupon, mileage);

        assertThat(response.status()).isEqualTo(400);
        assertThat(response.contentType()).startsWith("application/problem+json");
        try (var ignored = NamerFactory.withParameters(label.replace(' ', '_'))) {
            Approvals.verify(response.body());
        }
    }
}
