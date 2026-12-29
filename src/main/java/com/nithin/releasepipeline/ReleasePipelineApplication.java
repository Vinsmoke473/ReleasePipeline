package com.nithin.releasepipeline;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

/**
 * ReleasePipeline — a small Spring Boot service that demonstrates
 * configuration management (Spring profiles, externalised non-secret
 * settings) and release management (versioned release records, CI/CD).
 */
@SpringBootApplication
@ConfigurationPropertiesScan
public class ReleasePipelineApplication {

    public static void main(String[] args) {
        SpringApplication.run(ReleasePipelineApplication.class, args);
    }
}
