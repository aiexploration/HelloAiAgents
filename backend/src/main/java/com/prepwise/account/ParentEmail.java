package com.prepwise.account;

import java.util.Locale;

/**
 * The canonical form of a parent's email address, so that sign-in ignores case.
 */
final class ParentEmail {

	private ParentEmail() {
	}

	static String normalise(String email) {
		return email.trim().toLowerCase(Locale.ROOT);
	}

}
