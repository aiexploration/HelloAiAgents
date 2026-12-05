package com.prepwise.account;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.stream.Stream;

import org.springframework.stereotype.Service;

/**
 * Pauses sign-in for an email address after repeated wrong passwords.
 */
@Service
class SignInAttempts {

	private static final int FAILURES_BEFORE_PAUSE = 5;

	private static final Duration PAUSE = Duration.ofMinutes(15);

	private final SignInFailureRepository failures;

	private final Clock clock;

	SignInAttempts(SignInFailureRepository failures, Clock clock) {
		this.failures = failures;
		this.clock = clock;
	}

	boolean isPaused(String email) {
		Instant windowStart = windowStart();
		Stream<SignInFailure> forEmail = this.failures.findByEmail(email).stream();
		return forEmail.filter((failure) -> failure.failedAfter(windowStart)).count() >= FAILURES_BEFORE_PAUSE;
	}

	void recordFailure(String email) {
		this.failures.deleteByFailedAtBefore(windowStart());
		this.failures.save(new SignInFailure(email, this.clock.instant()));
	}

	void clear(String email) {
		this.failures.deleteByEmail(email);
	}

	private Instant windowStart() {
		return this.clock.instant().minus(PAUSE);
	}

}
