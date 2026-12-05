package com.prepwise.account;

import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

/**
 * Loads a parent account, by email address, for Spring Security to check a password.
 */
@Service
class ParentUserDetailsService implements UserDetailsService {

	private final ParentAccountRepository accounts;

	ParentUserDetailsService(ParentAccountRepository accounts) {
		this.accounts = accounts;
	}

	@Override
	public UserDetails loadUserByUsername(String username) {
		return this.accounts.findByEmail(ParentEmail.normalise(username))
			.map(ParentUserDetailsService::toUserDetails)
			.orElseThrow(() -> new UsernameNotFoundException("No parent account has that email"));
	}

	private static UserDetails toUserDetails(ParentAccount account) {
		return User.withUsername(account.getEmail()).password(account.getPasswordHash()).roles("PARENT").build();
	}

}
