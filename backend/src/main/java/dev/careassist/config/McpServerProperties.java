package dev.careassist.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "careassist.mcp")
public record McpServerProperties(
    String patient,
    String lab,
    String appointment,
    String document) {}
