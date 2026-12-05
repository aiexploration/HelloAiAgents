package com.prepwise.bdd;

import io.cucumber.junit.platform.engine.Constants;
import org.junit.platform.suite.api.ConfigurationParameter;
import org.junit.platform.suite.api.IncludeEngines;
import org.junit.platform.suite.api.SelectDirectories;
import org.junit.platform.suite.api.Suite;

/**
 * Runs the {@code @api} scenarios in the shared {@code features/} directory. Tags and
 * report plugins come from {@code junit-platform.properties} so that CI can override them
 * with system properties, for example to report {@code @wip} scenarios separately.
 */
@Suite
@IncludeEngines("cucumber")
@SelectDirectories("../features")
@ConfigurationParameter(key = Constants.GLUE_PROPERTY_NAME, value = "com.prepwise.bdd")
class CucumberTests {

}
