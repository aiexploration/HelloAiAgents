package com.prepwise.account;

import java.time.Instant;
import java.util.List;

import org.springframework.data.domain.Limit;
import org.springframework.data.repository.Repository;
import org.springframework.transaction.annotation.Transactional;

/**
 * Stores the wrong passwords entered for each email address.
 */
interface SignInFailureRepository extends Repository<SignInFailure, Long> {

	SignInFailure save(SignInFailure failure);

	List<SignInFailure> findByEmailOrderByFailedAtDesc(String email, Limit limit);

	@Transactional
	void deleteByEmail(String email);

	@Transactional
	void deleteByFailedAtBefore(Instant instant);

}
