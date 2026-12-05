package com.prepwise.curriculum;

import java.util.EnumSet;
import java.util.Set;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

/**
 * Tests for {@link Topic}.
 */
class TopicTests {

	@Test
	void examStylesAreCopiedDefensively() {
		Set<ExamStyle> styles = EnumSet.of(ExamStyle.GL);
		Topic topic = new Topic("maths-fractions", Subject.MATHS, "Fractions", 4, 7, styles);
		styles.add(ExamStyle.CEM);
		assertThat(topic.examStyles()).containsExactly(ExamStyle.GL);
		assertThat(topic.examStyles()).isUnmodifiable();
	}

	@Test
	void examStylesKeepExamStyleOrder() {
		Set<ExamStyle> styles = Set.of(ExamStyle.ISEB, ExamStyle.GL, ExamStyle.CEM);
		Topic topic = new Topic("maths-fractions", Subject.MATHS, "Fractions", 4, 7, styles);
		assertThat(topic.examStyles()).containsExactly(ExamStyle.GL, ExamStyle.CEM, ExamStyle.ISEB);
	}

	@Test
	void coversWhenYearIsInRangeAndStyleIsSharedReturnsTrue() {
		Topic topic = new Topic("maths-ratio", Subject.MATHS, "Ratio", 5, 6, Set.of(ExamStyle.GL, ExamStyle.CEM));
		assertThat(topic.covers(5, Set.of(ExamStyle.CEM, ExamStyle.ISEB))).isTrue();
		assertThat(topic.covers(6, Set.of(ExamStyle.GL))).isTrue();
	}

	@Test
	void coversWhenYearIsOutsideRangeReturnsFalse() {
		Topic topic = new Topic("maths-ratio", Subject.MATHS, "Ratio", 5, 6, Set.of(ExamStyle.GL));
		assertThat(topic.covers(4, Set.of(ExamStyle.GL))).isFalse();
		assertThat(topic.covers(7, Set.of(ExamStyle.GL))).isFalse();
	}

	@Test
	void coversWhenNoStyleIsSharedReturnsFalse() {
		Topic topic = new Topic("maths-ratio", Subject.MATHS, "Ratio", 5, 6, Set.of(ExamStyle.GL));
		assertThat(topic.covers(5, Set.of(ExamStyle.CEM, ExamStyle.ISEB))).isFalse();
	}

	@Test
	void createWhenFromYearIsAfterToYearThrowsException() {
		Set<ExamStyle> gl = Set.of(ExamStyle.GL);
		assertThatIllegalArgumentException().isThrownBy(() -> new Topic("maths-ratio", Subject.MATHS, "R", 6, 5, gl))
			.withMessageContaining("years");
	}

}
