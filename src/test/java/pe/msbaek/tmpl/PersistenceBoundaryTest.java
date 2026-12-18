package pe.msbaek.tmpl;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.orm.jpa.support.OpenEntityManagerInViewInterceptor;
import org.springframework.test.context.ActiveProfiles;

/// Pins the persistence boundary: the design assumes Open Session In View (OSIV) is off,
/// so lazy loading outside the @Transactional boundary must fail instead of silently querying.
/// This test exists because the key once sat under `spring.jpa.hibernate.open-in-view`,
/// where Spring ignores it, and the whole suite still passed (commits 85fc300..f34e145).
/// Spring Boot registers OpenEntityManagerInViewInterceptor only while OSIV is on,
/// so the absence of that bean proves `spring.jpa.open-in-view: false` took effect.
@SpringBootTest
@ActiveProfiles("local")
class PersistenceBoundaryTest {

    @Autowired
    ApplicationContext context;

    @Test
    @DisplayName("OSIV가 꺼져 있다 — OpenEntityManagerInViewInterceptor bean이 없다")
    void openEntityManagerInViewIsDisabled() {
        assertThat(context.getBeanNamesForType(OpenEntityManagerInViewInterceptor.class)).isEmpty();
    }
}
