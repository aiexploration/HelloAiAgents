package com.prepwise.curriculum;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.Resource;

/**
 * Configuration for the curriculum topic taxonomy.
 */
@Configuration(proxyBeanMethods = false)
class CurriculumConfiguration {

	@Bean
	TopicCatalogue topicCatalogue(@Value("classpath:curriculum/topics.yaml") Resource topics) {
		return TopicCatalogue.load(topics);
	}

}
