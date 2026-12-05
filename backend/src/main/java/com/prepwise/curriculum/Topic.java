package com.prepwise.curriculum;

import java.util.Collections;
import java.util.EnumSet;
import java.util.Set;

import org.springframework.util.Assert;

/**
 * A curriculum topic that questions can be written for.
 *
 * @param id the unique id, prefixed with the subject, e.g. {@code maths-fractions}
 * @param subject the subject the topic belongs to
 * @param name the name shown to parents and children
 * @param fromYear the first school year the topic is taught in
 * @param toYear the last school year the topic is taught in
 * @param examStyles the exam styles the topic appears in
 */
public record Topic(String id, Subject subject, String name, int fromYear, int toYear, Set<ExamStyle> examStyles) {

	private static final int FIRST_YEAR = 4;

	private static final int LAST_YEAR = 7;

	public Topic {
		Assert.hasText(id, "'id' must not be empty");
		Assert.notNull(subject, "'subject' must not be null");
		Assert.hasText(name, "'name' must not be empty");
		Assert.isTrue(fromYear >= FIRST_YEAR && toYear <= LAST_YEAR, "'years' must be within Year 4 and Year 7");
		Assert.isTrue(fromYear <= toYear, "'years' must not end before they start");
		Assert.notEmpty(examStyles, "'examStyles' must not be empty");
		examStyles = Collections.unmodifiableSet(EnumSet.copyOf(examStyles));
	}

	/**
	 * Return whether this topic is taught in a year and shares an exam style.
	 * @param year the school year
	 * @param styles the exam styles to match
	 * @return {@code true} if the topic covers the year and shares a style
	 */
	public boolean covers(int year, Set<ExamStyle> styles) {
		return this.fromYear <= year && year <= this.toYear && !Collections.disjoint(this.examStyles, styles);
	}

}
