package com.prepwise.account;

import java.time.Instant;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.jspecify.annotations.Nullable;

/**
 * A wrong password entered for an email address, kept while it counts towards a pause.
 */
@Entity
@Table(name = "parent_sign_in_failure")
class SignInFailure {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private @Nullable Long id;

	private String email;

	private Instant failedAt;

	protected SignInFailure() {
	}

	SignInFailure(String email, Instant failedAt) {
		this.email = email;
		this.failedAt = failedAt;
	}

	String getEmail() {
		return this.email;
	}

	Instant getFailedAt() {
		return this.failedAt;
	}

	boolean failedAfter(Instant instant) {
		return this.failedAt.isAfter(instant);
	}

}
