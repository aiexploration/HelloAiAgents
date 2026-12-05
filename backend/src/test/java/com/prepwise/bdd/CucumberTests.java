package com.prepwise.bdd;

import org.junit.platform.suite.api.ConfigurationParameter;
import org.junit.platform.suite.api.IncludeEngines;
import org.junit.platform.suite.api.Suite;

import static io.cucumber.junit.platform.engine.Constants.FEATURES_PROPERTY_NAME;
import static io.cucumber.junit.platform.engine.Constants.GLUE_PROPERTY_NAME;

/**
 * Runs the {@code @api} scenarios in the shared {@code features/} directory. Tags and
 * report plugins come from {@code junit-platform.properties} so that CI can override them
 * with system properties, for example to report {@code @wip} scenarios separately.
 */
@Suite
@IncludeEngines("cucumber")
@ConfigurationParameter(key = FEATURES_PROPERTY_NAME, value = "../features")
@ConfigurationParameter(key = GLUE_PROPERTY_NAME, value = "com.prepwise.bdd")
class CucumberTests {

}
