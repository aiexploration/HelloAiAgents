package com.prepwise.account;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

import com.prepwise.MutableClock;
import org.junit.jupiter.api.Test;

import org.springframework.data.domain.Limit;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Tests for {@link SignInAttempts}.
 */
class SignInAttemptsTests {

	private static final String EMAIL = "sam@example.com";

	private static final Instant START = Instant.parse("2026-10-21T18:00:00Z");

	private final InMemorySignInFailures failures = new InMemorySignInFailures();

	private final MutableClock clock = new MutableClock(START);

	private final SignInAttempts attempts = new SignInAttempts(this.failures, this.clock);

	@Test
	void fourFailuresDoNotPauseSignIn() {
		recordFailures(EMAIL, 4);
		assertThat(this.attempts.isPaused(EMAIL)).isFalse();
	}

	@Test
	void fiveFailuresPauseSignIn() {
		recordFailures(EMAIL, 5);
		assertThat(this.attempts.isPaused(EMAIL)).isTrue();
	}

	@Test
	void failuresForAnotherEmailDoNotPauseSignIn() {
		recordFailures("someone@example.com", 5);
		assertThat(this.attempts.isPaused(EMAIL)).isFalse();
	}

	@Test
	void pauseLastsUntilJustBeforeFifteenMinutesHavePassed() {
		recordFailures(EMAIL, 5);
		this.clock.setInstant(START.plus(Duration.ofMinutes(15)).minusSeconds(1));
		assertThat(this.attempts.isPaused(EMAIL)).isTrue();
	}

	@Test
	void pauseEndsExactlyFifteenMinutesAfterTheFailures() {
		recordFailures(EMAIL, 5);
		this.clock.setInstant(START.plus(Duration.ofMinutes(15)));
		assertThat(this.attempts.isPaused(EMAIL)).isFalse();
	}

	@Test
	void pauseLastsFifteenMinutesFromTheFifthFailure() {
		recordFailuresAtMinutes(0, 1, 2, 3, 14);
		this.clock.setInstant(START.plus(Duration.ofMinutes(20)));
		assertThat(this.attempts.isPaused(EMAIL)).isTrue();
	}

	@Test
	void pauseEndsFifteenMinutesAfterTheFifthFailure() {
		recordFailuresAtMinutes(0, 1, 2, 3, 14);
		this.clock.setInstant(START.plus(Duration.ofMinutes(29)).plusSeconds(1));
		assertThat(this.attempts.isPaused(EMAIL)).isFalse();
	}

	@Test
	void failuresOlderThanFifteenMinutesDoNotCount() {
		recordFailures(EMAIL, 4);
		this.clock.setInstant(START.plus(Duration.ofMinutes(16)));
		this.attempts.recordFailure(EMAIL);
		assertThat(this.attempts.isPaused(EMAIL)).isFalse();
	}

	@Test
	void clearEndsThePause() {
		recordFailures(EMAIL, 5);
		this.attempts.clear(EMAIL);
		assertThat(this.attempts.isPaused(EMAIL)).isFalse();
	}

	@Test
	void recordFailureDeletesFailuresOlderThanThirtyMinutes() {
		recordFailures(EMAIL, 5);
		this.clock.setInstant(START.plus(Duration.ofMinutes(31)));
		this.attempts.recordFailure("someone@example.com");
		assertThat(this.failures.findByEmail(EMAIL)).isEmpty();
	}

	private void recordFailures(String email, int times) {
		for (int i = 0; i < times; i++) {
			this.attempts.recordFailure(email);
		}
	}

	private void recordFailuresAtMinutes(int... minutes) {
		for (int minute : minutes) {
			this.clock.setInstant(START.plus(Duration.ofMinutes(minute)));
			this.attempts.recordFailure(EMAIL);
		}
	}

	/**
	 * An in-memory {@link SignInFailureRepository}.
	 */
	static class InMemorySignInFailures implements SignInFailureRepository {

		private final List<SignInFailure> failures = new ArrayList<>();

		@Override
		public SignInFailure save(SignInFailure failure) {
			this.failures.add(failure);
			return failure;
		}

		@Override
		public List<SignInFailure> findByEmail(String email) {
			return this.failures.stream().filter((failure) -> failure.getEmail().equals(email)).toList();
		}

		@Override
		public List<SignInFailure> findByEmailOrderByFailedAtDesc(String email, Limit limit) {
			Comparator<SignInFailure> newestFirst = Comparator.comparing(SignInFailure::getFailedAt).reversed();
			Stream<SignInFailure> forEmail = findByEmail(email).stream().sorted(newestFirst);
			return forEmail.limit(limit.max()).toList();
		}

		@Override
		public void deleteByEmail(String email) {
			this.failures.removeIf((failure) -> failure.getEmail().equals(email));
		}

		@Override
		public void deleteByFailedAtBefore(Instant instant) {
			this.failures.removeIf((failure) -> failure.getFailedAt().isBefore(instant));
		}

	}

}
