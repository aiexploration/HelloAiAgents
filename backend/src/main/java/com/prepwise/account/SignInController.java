package com.prepwise.account;

import java.util.Optional;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.jspecify.annotations.Nullable;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/**
 * Signs a parent in with their email address and password and starts a parent session.
 */
@RestController
class SignInController {

	private static final String INCORRECT = "Email or password is incorrect";

	private static final String PAUSED = "Too many attempts. Try again in 15 minutes.";

	private final AuthenticationManager authenticationManager;

	private final SignInAttempts attempts;

	private final SecurityContextRepository securityContextRepository;

	SignInController(AuthenticationManager manager, SignInAttempts attempts, SecurityContextRepository contexts) {
		this.authenticationManager = manager;
		this.attempts = attempts;
		this.securityContextRepository = contexts;
	}

	@PostMapping("/api/parent/sign-in")
	ResponseEntity<?> signIn(@RequestBody Credentials body, HttpServletRequest request, HttpServletResponse response) {
		if (!body.isPlausible()) {
			return problem(HttpStatus.UNAUTHORIZED, INCORRECT);
		}
		String email = ParentEmail.normalise(body.email());
		if (this.attempts.isPaused(email)) {
			return problem(HttpStatus.TOO_MANY_REQUESTS, PAUSED);
		}
		Optional<Authentication> parent = authenticate(email, body.password());
		if (parent.isEmpty()) {
			this.attempts.recordFailure(email);
			return problem(HttpStatus.UNAUTHORIZED, INCORRECT);
		}
		this.attempts.clear(email);
		startSession(parent.get(), request, response);
		return ResponseEntity.noContent().build();
	}

	private Optional<Authentication> authenticate(String email, String password) {
		Authentication attempt = UsernamePasswordAuthenticationToken.unauthenticated(email, password);
		try {
			return Optional.of(this.authenticationManager.authenticate(attempt));
		}
		catch (BadCredentialsException ex) {
			return Optional.empty();
		}
	}

	private void startSession(Authentication parent, HttpServletRequest request, HttpServletResponse response) {
		if (request.getSession(false) != null) {
			// Never carry an existing session id over into a signed-in session (fixation).
			request.changeSessionId();
		}
		SecurityContext context = SecurityContextHolder.createEmptyContext();
		context.setAuthentication(parent);
		SecurityContextHolder.setContext(context);
		this.securityContextRepository.saveContext(context, request, response);
	}

	private static ResponseEntity<ProblemDetail> problem(HttpStatus status, String detail) {
		ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
		return ResponseEntity.status(status).contentType(MediaType.APPLICATION_PROBLEM_JSON).body(problem);
	}

	/**
	 * What a parent types to sign in. Either field may be missing, blank or too long.
	 */
	record Credentials(@Nullable String email, @Nullable String password) {

		private static final int MAX_EMAIL_LENGTH = 254;

		private static final int MAX_PASSWORD_LENGTH = 1000;

		boolean isPlausible() {
			return hasText(this.email, MAX_EMAIL_LENGTH) && hasText(this.password, MAX_PASSWORD_LENGTH);
		}

		private static boolean hasText(@Nullable String value, int maxLength) {
			return StringUtils.hasText(value) && value.length() <= maxLength;
		}

	}

}
