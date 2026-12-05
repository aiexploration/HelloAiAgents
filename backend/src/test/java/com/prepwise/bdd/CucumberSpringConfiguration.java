package com.prepwise.bdd;

import com.prepwise.TestClockConfiguration;
import com.prepwise.TestcontainersConfiguration;
import io.cucumber.spring.CucumberContextConfiguration;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.context.annotation.Import;

/**
 * Starts the application once for all scenarios, on a random port and against a real
 * PostgreSQL and with a clock the steps control, so that step definitions exercise it
 * over HTTP.
 */
@CucumberContextConfiguration
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
@Import({ TestcontainersConfiguration.class, TestClockConfiguration.class })
public class CucumberSpringConfiguration {

}
