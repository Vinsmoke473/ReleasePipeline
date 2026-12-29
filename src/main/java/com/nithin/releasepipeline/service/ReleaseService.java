package com.nithin.releasepipeline.service;

import com.nithin.releasepipeline.config.AppProperties;
import com.nithin.releasepipeline.model.CreateReleaseRequest;
import com.nithin.releasepipeline.model.ReleaseRecord;
import com.nithin.releasepipeline.repository.ReleaseRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

/**
 * Release business rules: normalise the version, reject duplicate
 * version+environment pairs (the same build should not be "released"
 * twice to the same place), and honour the per-environment
 * {@code releaseCreationEnabled} configuration flag.
 */
@Service
public class ReleaseService {

    private final ReleaseRepository repository;
    private final AppProperties properties;

    public ReleaseService(ReleaseRepository repository, AppProperties properties) {
        this.repository = repository;
        this.properties = properties;
    }

    public List<ReleaseRecord> listReleases() {
        return repository.findAll();
    }

    public ReleaseRecord getRelease(long id) {
        return repository.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "No release with id " + id));
    }

    public ReleaseRecord createRelease(CreateReleaseRequest request) {
        if (!properties.releaseCreationEnabled()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Release creation is disabled in the " + properties.environment() + " environment");
        }
        String version = request.version().startsWith("v")
                ? request.version().substring(1)
                : request.version();
        if (repository.existsByVersionAndEnvironment(version, request.environment())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Version " + version + " is already recorded for environment "
                            + request.environment());
        }
        return repository.create(version, request.environment(), request.notes().trim());
    }
}
