package com.example.observability.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

import java.util.List;

/**
 * @param enabled      turns the whole library on or off
 * @param basePackage  package to trace; defaults to the package of the main application class
 * @param excludePaths request paths, by prefix, that are not traced
 */
@ConfigurationProperties("observability")
public record ObservabilityProperties(
        @DefaultValue("true") boolean enabled,
        String basePackage,
        @DefaultValue("/actuator") List<String> excludePaths) {
}
