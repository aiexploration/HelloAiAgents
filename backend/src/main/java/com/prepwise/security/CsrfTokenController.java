package com.prepwise.security;

import org.springframework.http.ResponseEntity;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Hands the PWA a CSRF token in the {@code XSRF-TOKEN} cookie before it sends a change.
 */
@RestController
class CsrfTokenController {

	@GetMapping("/api/csrf")
	ResponseEntity<Void> csrfToken(CsrfToken csrfToken) {
		// The token is deferred: reading it is what writes the cookie.
		csrfToken.getToken();
		return ResponseEntity.noContent().build();
	}

}
