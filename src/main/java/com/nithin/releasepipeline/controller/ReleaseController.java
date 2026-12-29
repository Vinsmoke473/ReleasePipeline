package com.nithin.releasepipeline.controller;

import com.nithin.releasepipeline.config.AppProperties;
import com.nithin.releasepipeline.model.CreateReleaseRequest;
import com.nithin.releasepipeline.model.ReleaseRecord;
import com.nithin.releasepipeline.service.ReleaseService;
import jakarta.validation.Valid;
import org.springframework.core.env.Environment;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.time.Instant;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * REST API for health, configuration summary and release records.
 *
 * <p>{@code /api/config} returns an explicit whitelist of non-secret
 * settings only. It never reflects environment variables, credentials or
 * arbitrary properties back to the caller.
 */
@RestController
@RequestMapping("/api")
public class ReleaseController {

    private final ReleaseService service;
    private final AppProperties properties;
    private final Environment environment;

    public ReleaseController(ReleaseService service, AppProperties properties,
                             Environment environment) {
        this.service = service;
        this.properties = properties;
        this.environment = environment;
    }

    @GetMapping("/health")
    public Map<String, Object> health() {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("status", "UP");
        body.put("app", properties.name());
        body.put("version", properties.version());
        body.put("environment", properties.environment());
        body.put("activeProfiles", activeProfiles());
        body.put("timestamp", Instant.now().toString());
        return body;
    }

    @GetMapping("/config")
    public Map<String, Object> config() {
        Map<String, Object> settings = new LinkedHashMap<>();
        settings.put("releaseCreationEnabled", properties.releaseCreationEnabled());
        settings.put("maxReleaseNotesLength", properties.maxReleaseNotesLength());

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("app", properties.name());
        body.put("version", properties.version());
        body.put("environment", properties.environment());
        body.put("activeProfiles", activeProfiles());
        body.put("settings", settings);
        body.put("note", "Non-secret configuration summary only; secrets are never exposed.");
        return body;
    }

    @GetMapping("/releases")
    public List<ReleaseRecord> releases() {
        return service.listReleases();
    }

    @GetMapping("/releases/{id}")
    public ReleaseRecord release(@PathVariable long id) {
        return service.getRelease(id);
    }

    @PostMapping("/releases")
    public ResponseEntity<ReleaseRecord> createRelease(
            @Valid @RequestBody CreateReleaseRequest request) {
        ReleaseRecord created = service.createRelease(request);
        return ResponseEntity
                .created(URI.create("/api/releases/" + created.id()))
                .body(created);
    }

    private List<String> activeProfiles() {
        String[] profiles = environment.getActiveProfiles();
        return profiles.length == 0 ? List.of("default") : Arrays.asList(profiles);
    }
}
