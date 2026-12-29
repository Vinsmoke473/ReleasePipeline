package com.nithin.releasepipeline.model;

import java.time.Instant;

/**
 * One recorded software release: which version went to which environment,
 * with human-readable notes and when it was recorded.
 */
public record ReleaseRecord(
        long id,
        String version,
        String environment,
        String notes,
        String status,
        Instant createdAt) {
}
