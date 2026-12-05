package com.prepwise.bdd;

import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.client.RestClient;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Steps for {@code features/platform/prepwise-is-up.feature}.
 */
public class PlatformSteps {

	private final RestClient client;

	private ResponseEntity<String> readiness;

	public PlatformSteps(@Value("${local.server.port}") int port) {
		this.client = RestClient.create("http://localhost:" + port);
	}

	@When("someone checks whether Prepwise is ready")
	public void someoneChecksWhetherPrepwiseIsReady() {
		this.readiness = this.client.get().uri("/actuator/health").retrieve().toEntity(String.class);
	}

	@Then("Prepwise says it is ready")
	public void prepwiseSaysItIsReady() {
		assertThat(this.readiness.getStatusCode()).isEqualTo(HttpStatus.OK);
		assertThat(this.readiness.getBody()).contains("\"status\":\"UP\"");
	}

}
