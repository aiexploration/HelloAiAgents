package com.prepwise.account;

import java.util.Optional;

import org.springframework.data.repository.Repository;

/**
 * Finds parent accounts.
 */
public interface ParentAccountRepository extends Repository<ParentAccount, Long> {

	Optional<ParentAccount> findByEmail(String email);

}
