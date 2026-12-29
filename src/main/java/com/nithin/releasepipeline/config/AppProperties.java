package com.nithin.releasepipeline.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Non-secret application settings, bound from {@code app.*} properties.
 *
 * <p>Values come from {@code application.yml} plus the active profile file
 * ({@code application-dev.yml}, {@code application-test.yml} or
 * {@code application-prod.yml}), and can be overridden with environment
 * variables such as {@code APP_VERSION}. Secrets must never be added here:
 * {@code GET /api/config} exposes a whitelist of these values.
 */
@ConfigurationProperties(prefix = "app")
public record AppProperties(
        String name,
        String version,
        String environment,
        boolean releaseCreationEnabled,
        int maxReleaseNotesLength) {
}
