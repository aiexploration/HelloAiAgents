package com.prepwise.curriculum;

import org.junit.jupiter.api.Test;

import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Tests for {@link CurriculumConfiguration}.
 */
class CurriculumConfigurationTests {

	private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
		.withUserConfiguration(CurriculumConfiguration.class);

	@Test
	void topicCatalogueIsLoadedFromTheClasspathTaxonomy() {
		this.contextRunner.run((context) -> {
			assertThat(context).hasSingleBean(TopicCatalogue.class);
			assertThat(context.getBean(TopicCatalogue.class).topics()).isNotEmpty();
		});
	}

}
