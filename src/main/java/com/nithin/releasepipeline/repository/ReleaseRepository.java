package com.nithin.releasepipeline.repository;

import com.nithin.releasepipeline.model.ReleaseRecord;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/**
 * In-memory release store.
 *
 * <p>Deliberately simple: this project demonstrates configuration and
 * release process, not persistence. Records reset on restart. In a real
 * system this would be a database table behind the same interface.
 */
@Repository
public class ReleaseRepository {

    private final Map<Long, ReleaseRecord> store = new ConcurrentHashMap<>();
    private final AtomicLong idSequence = new AtomicLong(0);

    public ReleaseRepository() {
        // Seeded release history for v0.1.0 promoted through environments.
        save("0.1.0", "dev", "Initial release: health, config and release endpoints.",
                "DEPLOYED", Instant.parse("2026-12-29T09:00:00Z"));
        save("0.1.0", "test", "Promoted after CI build and tests passed.",
                "DEPLOYED", Instant.parse("2026-12-29T11:00:00Z"));
        save("0.1.0", "prod", "First production release of ReleasePipeline.",
                "DEPLOYED", Instant.parse("2026-12-29T13:00:00Z"));
    }

    public List<ReleaseRecord> findAll() {
        return store.values().stream()
                .sorted(Comparator.comparing(ReleaseRecord::createdAt).reversed()
                        .thenComparing(Comparator.comparing(ReleaseRecord::id).reversed()))
                .toList();
    }

    public Optional<ReleaseRecord> findById(long id) {
        return Optional.ofNullable(store.get(id));
    }

    public boolean existsByVersionAndEnvironment(String version, String environment) {
        return store.values().stream().anyMatch(r ->
                r.version().equals(version) && r.environment().equals(environment));
    }

    public ReleaseRecord create(String version, String environment, String notes) {
        return save(version, environment, notes, "RECORDED", Instant.now());
    }

    private ReleaseRecord save(String version, String environment, String notes,
                               String status, Instant createdAt) {
        long id = idSequence.incrementAndGet();
        ReleaseRecord record = new ReleaseRecord(id, version, environment, notes, status, createdAt);
        store.put(id, record);
        return record;
    }
}
