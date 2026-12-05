package com.prepwise.curriculum;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;

import org.jspecify.annotations.Nullable;
import org.yaml.snakeyaml.LoaderOptions;
import org.yaml.snakeyaml.Yaml;
import org.yaml.snakeyaml.constructor.SafeConstructor;

import org.springframework.core.io.Resource;
import org.springframework.util.StringUtils;

/**
 * The immutable catalogue of topics that weekly tests are built from.
 */
public final class TopicCatalogue {

	private final List<Topic> topics;

	private TopicCatalogue(List<Topic> topics) {
		this.topics = List.copyOf(topics);
	}

	/**
	 * Return every topic in the order it was declared.
	 * @return an unmodifiable list of topics
	 */
	public List<Topic> topics() {
		return this.topics;
	}

	/**
	 * Find the topic with the given id.
	 * @param id the topic id
	 * @return the topic, or empty if there is no topic with that id
	 */
	public Optional<Topic> findById(String id) {
		return this.topics.stream().filter((topic) -> topic.id().equals(id)).findFirst();
	}

	/**
	 * Return the topics of a subject taught in a year that share an exam style.
	 * @param year the school year
	 * @param styles the exam styles to match
	 * @param subject the subject
	 * @return an unmodifiable list of matching topics
	 */
	public List<Topic> topicsFor(int year, Set<ExamStyle> styles, Subject subject) {
		Predicate<Topic> matches = (topic) -> topic.subject() == subject && topic.covers(year, styles);
		return this.topics.stream().filter(matches).toList();
	}

	/**
	 * Load and validate a catalogue from YAML with a {@code topics} list.
	 * @param resource the YAML resource
	 * @return the catalogue
	 * @throws IllegalStateException if the YAML is not a valid catalogue
	 */
	public static TopicCatalogue load(Resource resource) {
		try (InputStream input = resource.getInputStream()) {
			Object document = new Yaml(new SafeConstructor(new LoaderOptions())).load(input);
			if (!(document instanceof Map<?, ?> root) || !(root.get("topics") instanceof List<?> entries)) {
				throw new IllegalStateException("Curriculum " + resource + " must have a top-level 'topics' list");
			}
			return new TopicCatalogue(toTopics(entries));
		}
		catch (IOException ex) {
			throw new UncheckedIOException("Failed to read curriculum " + resource, ex);
		}
	}

	private static List<Topic> toTopics(List<?> entries) {
		List<Topic> loaded = new ArrayList<>();
		Set<String> ids = new HashSet<>();
		for (int index = 0; index < entries.size(); index++) {
			Topic topic = toTopic(index, entries.get(index));
			if (!ids.add(topic.id())) {
				throw new IllegalStateException("Duplicate topic id '" + topic.id() + "'");
			}
			loaded.add(topic);
		}
		return loaded;
	}

	private static Topic toTopic(int index, @Nullable Object entry) {
		Map<?, ?> fields = (entry instanceof Map<?, ?> map) ? map : Collections.emptyMap();
		try {
			String id = value(fields, "id", String.class);
			Subject subject = enumValue(Subject.class, fields.get("subject"), "subject");
			String name = value(fields, "name", String.class);
			Map<?, ?> years = value(fields, "years", Map.class);
			int from = value(years, "from", Integer.class);
			int to = value(years, "to", Integer.class);
			return new Topic(id, subject, name, from, to, examStyles(fields));
		}
		catch (IllegalArgumentException ex) {
			throw new IllegalStateException("Invalid topic " + describe(index, fields) + ": " + ex.getMessage(), ex);
		}
	}

	private static String describe(int index, Map<?, ?> fields) {
		Object id = fields.get("id");
		return (id instanceof String text && StringUtils.hasText(text)) ? "'" + text + "'" : "topics[" + index + "]";
	}

	private static Set<ExamStyle> examStyles(Map<?, ?> fields) {
		Set<ExamStyle> styles = EnumSet.noneOf(ExamStyle.class);
		for (Object style : value(fields, "examStyles", List.class)) {
			styles.add(enumValue(ExamStyle.class, style, "examStyles"));
		}
		return styles;
	}

	private static <T> T value(Map<?, ?> fields, String key, Class<T> type) {
		Object found = fields.get(key);
		if (found == null) {
			throw new IllegalArgumentException("'" + key + "' is missing");
		}
		if (!type.isInstance(found)) {
			throw new IllegalArgumentException("'" + key + "' must be of type " + type.getSimpleName());
		}
		return type.cast(found);
	}

	private static <E extends Enum<E>> E enumValue(Class<E> type, @Nullable Object value, String key) {
		E[] constants = type.getEnumConstants();
		for (E constant : constants) {
			if (constant.name().equals(value)) {
				return constant;
			}
		}
		String allowed = Arrays.toString(constants);
		throw new IllegalArgumentException("'" + key + "' must be one of " + allowed + " but was '" + value + "'");
	}

}
