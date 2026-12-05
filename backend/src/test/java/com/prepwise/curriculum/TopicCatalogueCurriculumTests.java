package com.prepwise.curriculum;

import java.util.List;
import java.util.Locale;
import java.util.Set;

import org.junit.jupiter.api.Test;

import org.springframework.core.io.ClassPathResource;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Tests for the real {@code curriculum/topics.yaml} topic taxonomy.
 */
class TopicCatalogueCurriculumTests {

	private static final int MINIMUM = 13;

	private final TopicCatalogue catalogue = TopicCatalogue.load(new ClassPathResource("curriculum/topics.yaml"));

	@Test
	void idsAreUnique() {
		assertThat(this.catalogue.topics()).extracting(Topic::id).doesNotHaveDuplicates();
	}

	@Test
	void idsStartWithTheirSubject() {
		assertThat(this.catalogue.topics()).allSatisfy((topic) -> {
			String prefix = topic.subject().name().toLowerCase(Locale.ROOT) + "-";
			assertThat(topic.id()).startsWith(prefix);
		});
	}

	@Test
	void namesAreUniqueWithinASubject() {
		List<Topic> topics = this.catalogue.topics();
		for (Subject subject : Subject.values()) {
			List<String> names = topics.stream().filter((t) -> t.subject() == subject).map(Topic::name).toList();
			assertThat(names).as("%s topic names", subject).doesNotHaveDuplicates();
		}
	}

	@Test
	void everyYearAndExamStyleHasEnoughTopicsInEachSubject() {
		for (int year = 4; year <= 7; year++) {
			for (ExamStyle style : ExamStyle.values()) {
				for (Subject subject : Subject.values()) {
					List<Topic> topics = this.catalogue.topicsFor(year, Set.of(style), subject);
					assertThat(topics).as("%s Year %d %s", subject, year, style).hasSizeGreaterThanOrEqualTo(MINIMUM);
				}
			}
		}
	}

}
