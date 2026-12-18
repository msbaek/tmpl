package pe.msbaek.tmpl;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.env.YamlPropertySourceLoader;
import org.springframework.core.env.PropertySource;
import org.springframework.core.io.ClassPathResource;

/// Pins what a project copied from this sample ships with no profile active:
/// no docker compose, no schema management, no SQL logging, OSIV off,
/// and ProblemDetail bodies for errors produced by Spring MVC's exception handling.
/// Application @ExceptionHandlers (GlobalExceptionHandler) return ProblemDetail themselves.
/// An exception that neither handles (an uncaught RuntimeException) is not covered.
/// Development-only settings live in application-local.yaml,
/// which real-DB tests activate with @ActiveProfiles("local").
/// This test reads application.yaml directly instead of starting a Spring context:
/// a context without a profile has no DataSource connection details,
/// because docker compose is off by default (spring.docker.compose.enabled: false).
/// The p6spy starter defaults decorator.datasource.p6spy.enable-logging to true,
/// so the default file must set it to false explicitly; an absent key would still log SQL.
class DefaultProfileSettingsTest {

    PropertySource<?> defaults;

    @BeforeEach
    void loadDefaultSettings() throws IOException {
        defaults = new YamlPropertySourceLoader()
                .load("application.yaml", new ClassPathResource("application.yaml"))
                .getFirst();
    }

    @Test
    @DisplayName("기본 설정에는 schema 관리(ddl-auto)가 없다")
    void defaultSettingsDoNotManageSchema() {
        assertThat(defaults.containsProperty("spring.jpa.hibernate.ddl-auto")).isFalse();
    }

    @Test
    @DisplayName("기본 설정은 p6spy SQL 로깅을 끈다")
    void defaultSettingsDoNotLogSql() {
        assertThat(String.valueOf(defaults.getProperty("decorator.datasource.p6spy.enable-logging")))
                .isEqualTo("false");
    }

    @Test
    @DisplayName("기본 설정은 OSIV를 끈다")
    void defaultSettingsKeepOsivOff() {
        assertThat(String.valueOf(defaults.getProperty("spring.jpa.open-in-view")))
                .isEqualTo("false");
    }

    @Test
    @DisplayName("기본 설정은 docker compose를 기동하지 않는다")
    void defaultSettingsDoNotStartDockerCompose() {
        assertThat(String.valueOf(defaults.getProperty("spring.docker.compose.enabled")))
                .isEqualTo("false");
    }

    @Test
    @DisplayName("기본 설정은 Spring MVC 예외 처리가 만드는 오류 응답을 ProblemDetail 형식으로 만든다")
    void defaultSettingsEnableProblemDetails() {
        assertThat(String.valueOf(defaults.getProperty("spring.mvc.problemdetails.enabled")))
                .isEqualTo("true");
    }
}
