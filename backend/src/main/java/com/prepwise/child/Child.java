package com.prepwise.child;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * A child practising for the 11+: only a nickname and year group, never a real name.
 */
@Entity
@Table(name = "child")
public class Child {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	private Long parentId;

	private String nickname;

	private short yearGroup;

	protected Child() {
	}

	public String getNickname() {
		return this.nickname;
	}

	public short getYearGroup() {
		return this.yearGroup;
	}

}
