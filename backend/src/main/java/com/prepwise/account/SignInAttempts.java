package com.prepwise.account;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;

import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Service;

/**
 * Pauses sign-in for an email address for 15 minutes after 5 wrong passwords entered
 * within 15 minutes of each other.
 */
@Service
class SignInAttempts {

	private static final int FAILURES_BEFORE_PAUSE = 5;

	private static final Limit LATEST_FAILURES = Limit.of(FAILURES_BEFORE_PAUSE);

	private static final Duration PAUSE = Duration.ofMinutes(15);

	// The oldest failure that can still be part of a pause is two pause lengths old.
	private static final Duration KEEP_FAILURES = PAUSE.multipliedBy(2);

	private final SignInFailureRepository failures;

	private final Clock clock;

	SignInAttempts(SignInFailureRepository failures, Clock clock) {
		this.failures = failures;
		this.clock = clock;
	}

	boolean isPaused(String email) {
		List<SignInFailure> latest = this.failures.findByEmailOrderByFailedAtDesc(email, LATEST_FAILURES);
		if (latest.size() < FAILURES_BEFORE_PAUSE) {
			return false;
		}
		Instant newest = latest.getFirst().getFailedAt();
		Instant oldest = latest.getLast().getFailedAt();
		boolean closeTogether = oldest.isAfter(newest.minus(PAUSE));
		return closeTogether && newest.isAfter(this.clock.instant().minus(PAUSE));
	}

	void recordFailure(String email) {
		Instant now = this.clock.instant();
		this.failures.deleteByFailedAtBefore(now.minus(KEEP_FAILURES));
		this.failures.save(new SignInFailure(email, now));
	}

	void clear(String email) {
		this.failures.deleteByEmail(email);
	}

}
