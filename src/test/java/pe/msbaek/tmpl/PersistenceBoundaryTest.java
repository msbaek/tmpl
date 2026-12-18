package pe.msbaek.tmpl;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.orm.jpa.HibernateProperties;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.orm.jpa.support.OpenEntityManagerInViewInterceptor;
import org.springframework.test.context.ActiveProfiles;

/// Pins the persistence boundary: the design assumes Open Session In View (OSIV) is off,
/// so lazy loading outside the @Transactional boundary must fail instead of silently querying.
/// This test exists because the key once sat under `spring.jpa.hibernate.open-in-view`,
/// where Spring ignores it (introduced in 85fc300, fixed in f34e145), and no test asserted the setting.
/// In a servlet web application context, Spring Boot registers OpenEntityManagerInViewInterceptor
/// only while OSIV is on, so in that context the absence of the bean proves
/// `spring.jpa.open-in-view: false` took effect.
/// The same defect class applies to `spring.jpa.hibernate.ddl-auto` in application-local.yaml:
/// the shared compose MySQL already holds the tables, so a mis-nested key would go unnoticed.
/// HibernateProperties is the bound value Spring Boot passes to Hibernate as hbm2ddl.auto.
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

    @Test
    @DisplayName("local profile에서는 Hibernate가 schema를 갱신한다 — ddl-auto가 update다")
    void localProfileLetsHibernateUpdateSchema() {
        assertThat(context.getBean(HibernateProperties.class).getDdlAuto()).isEqualTo("update");
    }
}
