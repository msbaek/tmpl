package pe.msbaek.tmpl.ordering;

import io.cucumber.spring.CucumberContextConfiguration;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

/// Boots the Spring context once for the Cucumber glue. Same setup as the JUnit API tests (local profile, MockMvc).
@CucumberContextConfiguration
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("local")
public class CucumberSpringConfiguration {
}
