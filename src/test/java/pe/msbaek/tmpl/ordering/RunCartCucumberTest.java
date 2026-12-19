package pe.msbaek.tmpl.ordering;

import org.junit.platform.suite.api.ConfigurationParameter;
import org.junit.platform.suite.api.IncludeEngines;
import org.junit.platform.suite.api.SelectClasspathResource;
import org.junit.platform.suite.api.Suite;

import static io.cucumber.junit.platform.engine.Constants.FILTER_TAGS_PROPERTY_NAME;
import static io.cucumber.junit.platform.engine.Constants.GLUE_PROPERTY_NAME;
import static io.cucumber.junit.platform.engine.Constants.PLUGIN_PROPERTY_NAME;

/// Runs the ordering features. Scenarios tagged @pending have no implementation yet and are excluded;
/// each Green step of the RGB cycle removes the tag from its own scenario (or Examples block).
@Suite(failIfNoTests = false)
@IncludeEngines("cucumber")
@SelectClasspathResource("pe/msbaek/tmpl/ordering")
@ConfigurationParameter(key = GLUE_PROPERTY_NAME, value = "pe.msbaek.tmpl.ordering")
@ConfigurationParameter(key = FILTER_TAGS_PROPERTY_NAME, value = "not @pending")
@ConfigurationParameter(key = PLUGIN_PROPERTY_NAME, value = "pretty")
public class RunCartCucumberTest {
}
