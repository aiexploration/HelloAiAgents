package com.prepwise.curriculum;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

import org.springframework.core.io.ByteArrayResource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

/**
 * Tests for {@link TopicCatalogue}.
 */
class TopicCatalogueTests {

	private static final String CATALOGUE = """
			topics:
			  - id: maths-fractions
			    subject: MATHS
			    name: Fractions
			    years: { from: 4, to: 7 }
			    examStyles: [GL, CEM, ISEB]
			  - id: maths-ratio
			    subject: MATHS
			    name: Ratio and proportion
			    years: { from: 5, to: 6 }
			    examStyles: [CEM]
			  - id: english-synonyms
			    subject: ENGLISH
			    name: Synonyms
			    years: { from: 4, to: 7 }
			    examStyles: [GL, CEM]
			""";

	private static final String VALID_TOPIC = "id: maths-fractions, subject: MATHS, name: Fractions, "
			+ "years: { from: 4, to: 7 }, examStyles: [GL]";

	@Test
	void loadReadsEveryTopic() {
		TopicCatalogue catalogue = load(CATALOGUE);
		Topic ratio = new Topic("maths-ratio", Subject.MATHS, "Ratio and proportion", 5, 6, Set.of(ExamStyle.CEM));
		assertThat(catalogue.topics()).extracting(Topic::id)
			.containsExactly("maths-fractions", "maths-ratio", "english-synonyms");
		assertThat(catalogue.topics().get(1)).isEqualTo(ratio);
	}

	@Test
	void topicsIsUnmodifiable() {
		TopicCatalogue catalogue = load(CATALOGUE);
		assertThat(catalogue.topics()).isUnmodifiable();
	}

	@Test
	void findByIdWhenKnownReturnsTopic() {
		TopicCatalogue catalogue = load(CATALOGUE);
		assertThat(catalogue.findById("english-synonyms")).map(Topic::name).hasValue("Synonyms");
	}

	@Test
	void findByIdWhenUnknownReturnsEmpty() {
		TopicCatalogue catalogue = load(CATALOGUE);
		assertThat(catalogue.findById("maths-algebra")).isEmpty();
	}

	@Test
	void topicsForIncludesTopicOnlyWithinItsYearRange() {
		TopicCatalogue catalogue = load(CATALOGUE);
		Set<ExamStyle> cem = Set.of(ExamStyle.CEM);
		assertThat(ids(catalogue.topicsFor(4, cem, Subject.MATHS))).containsExactly("maths-fractions");
		assertThat(ids(catalogue.topicsFor(5, cem, Subject.MATHS))).containsExactly("maths-fractions", "maths-ratio");
		assertThat(ids(catalogue.topicsFor(6, cem, Subject.MATHS))).containsExactly("maths-fractions", "maths-ratio");
		assertThat(ids(catalogue.topicsFor(7, cem, Subject.MATHS))).containsExactly("maths-fractions");
	}

	@Test
	void topicsForRequiresAtLeastOneSharedExamStyle() {
		TopicCatalogue catalogue = load(CATALOGUE);
		Set<ExamStyle> iseb = Set.of(ExamStyle.ISEB);
		Set<ExamStyle> isebOrGl = Set.of(ExamStyle.ISEB, ExamStyle.GL);
		assertThat(ids(catalogue.topicsFor(5, iseb, Subject.MATHS))).containsExactly("maths-fractions");
		assertThat(ids(catalogue.topicsFor(5, iseb, Subject.ENGLISH))).isEmpty();
		assertThat(ids(catalogue.topicsFor(5, isebOrGl, Subject.ENGLISH))).containsExactly("english-synonyms");
	}

	@Test
	void topicsForReturnsOnlyTheRequestedSubject() {
		TopicCatalogue catalogue = load(CATALOGUE);
		Set<ExamStyle> gl = Set.of(ExamStyle.GL);
		assertThat(ids(catalogue.topicsFor(4, gl, Subject.ENGLISH))).containsExactly("english-synonyms");
		assertThat(ids(catalogue.topicsFor(4, gl, Subject.MATHS))).containsExactly("maths-fractions");
	}

	@Test
	void loadWhenTopicsListIsMissingThrowsException() {
		assertThatIllegalStateException().isThrownBy(() -> load("subjects: [MATHS]\n"))
			.withMessageContaining("'topics'");
	}

	@Test
	void loadWhenDocumentIsEmptyThrowsException() {
		assertThatIllegalStateException().isThrownBy(() -> load("")).withMessageContaining("'topics'");
	}

	@Test
	void loadWhenIdIsMissingThrowsExceptionNamingThePosition() {
		String topic = VALID_TOPIC.replace("id: maths-fractions, ", "");
		assertThatIllegalStateException().isThrownBy(() -> loadTopic(topic)).withMessageContaining("topics[0]");
	}

	@Test
	void loadWhenIdIsBlankThrowsExceptionNamingThePosition() {
		String topic = VALID_TOPIC.replace("id: maths-fractions", "id: '  '");
		assertThatIllegalStateException().isThrownBy(() -> loadTopic(topic)).withMessageContaining("topics[0]");
	}

	@Test
	void loadWhenNameIsMissingThrowsException() {
		assertInvalid(VALID_TOPIC.replace("name: Fractions, ", ""), "'name'");
	}

	@Test
	void loadWhenNameIsBlankThrowsException() {
		assertInvalid(VALID_TOPIC.replace("name: Fractions", "name: ''"), "'name'");
	}

	@Test
	void loadWhenSubjectIsMissingThrowsException() {
		assertInvalid(VALID_TOPIC.replace("subject: MATHS, ", ""), "'subject'");
	}

	@Test
	void loadWhenSubjectIsUnknownThrowsException() {
		assertInvalid(VALID_TOPIC.replace("subject: MATHS", "subject: SCIENCE"), "SCIENCE");
	}

	@Test
	void loadWhenExamStyleIsUnknownThrowsException() {
		assertInvalid(VALID_TOPIC.replace("examStyles: [GL]", "examStyles: [GL, SATS]"), "SATS");
	}

	@Test
	void loadWhenExamStylesIsEmptyThrowsException() {
		assertInvalid(VALID_TOPIC.replace("examStyles: [GL]", "examStyles: []"), "'examStyles'");
	}

	@Test
	void loadWhenExamStylesIsMissingThrowsException() {
		assertInvalid(VALID_TOPIC.replace(", examStyles: [GL]", ""), "'examStyles'");
	}

	@Test
	void loadWhenYearsAreMissingThrowsException() {
		assertInvalid(VALID_TOPIC.replace("years: { from: 4, to: 7 }, ", ""), "'years'");
	}

	@Test
	void loadWhenFromYearIsMissingThrowsException() {
		assertInvalid(VALID_TOPIC.replace("from: 4, ", ""), "'from'");
	}

	@Test
	void loadWhenFromYearIsBelowFourThrowsException() {
		assertInvalid(VALID_TOPIC.replace("from: 4", "from: 3"), "years");
	}

	@Test
	void loadWhenToYearIsAboveSevenThrowsException() {
		assertInvalid(VALID_TOPIC.replace("to: 7", "to: 8"), "years");
	}

	@Test
	void loadWhenFromYearIsAfterToYearThrowsException() {
		assertInvalid(VALID_TOPIC.replace("from: 4, to: 7", "from: 6, to: 5"), "years");
	}

	@Test
	void loadWhenIdIsDuplicatedThrowsException() {
		String yaml = "topics:\n  - { " + VALID_TOPIC + " }\n  - { " + VALID_TOPIC + " }\n";
		assertThatIllegalStateException().isThrownBy(() -> load(yaml))
			.withMessageContaining("Duplicate topic id 'maths-fractions'");
	}

	private void assertInvalid(String topic, String expectedMessagePart) {
		assertThatIllegalStateException().isThrownBy(() -> loadTopic(topic))
			.withMessageContaining("'maths-fractions'")
			.withMessageContaining(expectedMessagePart);
	}

	private static TopicCatalogue loadTopic(String topic) {
		return load("topics:\n  - { " + topic + " }\n");
	}

	private static TopicCatalogue load(String yaml) {
		return TopicCatalogue.load(new ByteArrayResource(yaml.getBytes(StandardCharsets.UTF_8)));
	}

	private static List<String> ids(List<Topic> topics) {
		return topics.stream().map(Topic::id).toList();
	}

}
