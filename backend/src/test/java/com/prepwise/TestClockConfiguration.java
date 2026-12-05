package com.prepwise;

import java.time.Instant;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

/**
 * Replaces the application's {@link java.time.Clock} with a {@link MutableClock} so that
 * tests decide what time it is.
 */
@TestConfiguration(proxyBeanMethods = false)
public class TestClockConfiguration {

	/**
	 * The instant the test clock starts at, and is reset to before each scenario: Tuesday
	 * 21 October 2026, 19:00 in London.
	 */
	public static final Instant DEFAULT_INSTANT = Instant.parse("2026-10-21T18:00:00Z");

	// Named so it never clashes with the production "clock" bean (overriding is off).
	@Bean
	@Primary
	MutableClock testClock() {
		return new MutableClock(DEFAULT_INSTANT);
	}

}
