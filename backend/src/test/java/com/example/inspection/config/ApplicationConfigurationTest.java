package com.example.inspection.config;

import org.junit.jupiter.api.Test;
import org.springframework.boot.env.YamlPropertySourceLoader;
import org.springframework.core.env.PropertySource;
import org.springframework.core.io.ClassPathResource;

import java.io.IOException;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ApplicationConfigurationTest {

    @Test
    void datasourceConfigurationBelongsToSpringNamespace() throws IOException {
        List<PropertySource<?>> sources = new YamlPropertySourceLoader()
                .load("application.yml", new ClassPathResource("application.yml"));
        PropertySource<?> application = sources.get(0);

        assertNotNull(application.getProperty("spring.datasource.url"));
        assertNotNull(application.getProperty("spring.datasource.username"));
        assertNull(application.getProperty("server.datasource.url"));
    }

    @Test
    void errorResponseDefaultsDoNotExposeStacktracesOrInternalMessages() throws IOException {
        List<PropertySource<?>> sources = new YamlPropertySourceLoader()
                .load("application.yml", new ClassPathResource("application.yml"));
        PropertySource<?> application = sources.get(0);

        String includeMessage = String.valueOf(application.getProperty("server.error.include-message"));
        String includeStacktrace = String.valueOf(application.getProperty("server.error.include-stacktrace"));

        assertTrue(includeMessage.contains("never"));
        assertFalse(includeMessage.contains("always"));
        assertTrue(includeStacktrace.contains("never"));
        assertFalse(includeStacktrace.contains("always"));
        assertEquals(Boolean.FALSE, application.getProperty("server.error.include-exception"));
    }
}
