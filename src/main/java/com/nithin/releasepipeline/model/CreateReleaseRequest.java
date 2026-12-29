package com.nithin.releasepipeline.model;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Request body for {@code POST /api/releases}.
 *
 * <p>Validation rules mirror a real release process: versions must follow
 * Semantic Versioning (an optional leading {@code v} is accepted and
 * stripped), and the target environment must be one of dev, test or prod.
 */
public record CreateReleaseRequest(

        @NotBlank(message = "version is required")
        @Pattern(
                regexp = "^v?\\d+\\.\\d+\\.\\d+(-[0-9A-Za-z.-]+)?$",
                message = "version must be semantic versioning, e.g. 1.2.3 or v1.2.3")
        String version,

        @NotBlank(message = "environment is required")
        @Pattern(
                regexp = "^(dev|test|prod)$",
                message = "environment must be one of: dev, test, prod")
        String environment,

        @NotBlank(message = "notes are required so the release is documented")
        @Size(max = 500, message = "notes must be at most 500 characters")
        String notes) {
}
