package com.nithin.releasepipeline;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * API tests run against the "test" profile, the same way CI runs them.
 * The store is in-memory and shared within this test class, so each test
 * that creates a release uses its own version number.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ReleasePipelineApiTests {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void healthReportsAppVersionAndEnvironment() throws Exception {
        mockMvc.perform(get("/api/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"))
                .andExpect(jsonPath("$.app").value("ReleasePipeline"))
                .andExpect(jsonPath("$.version").isNotEmpty())
                .andExpect(jsonPath("$.environment").value("test"))
                .andExpect(jsonPath("$.activeProfiles", hasItem("test")));
    }

    @Test
    void configExposesOnlyNonSecretSummary() throws Exception {
        mockMvc.perform(get("/api/config"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.environment").value("test"))
                .andExpect(jsonPath("$.settings.releaseCreationEnabled").value(true))
                .andExpect(content().string(not(containsString("password"))))
                .andExpect(content().string(not(containsString("token"))));
    }

    @Test
    void releasesAreSeededWithHistory() throws Exception {
        mockMvc.perform(get("/api/releases"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].version").value("0.1.0"))
                .andExpect(jsonPath("$[*].environment", hasItem("prod")));
    }

    @Test
    void createReleaseWithValidSemverSucceeds() throws Exception {
        mockMvc.perform(post("/api/releases")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"version": "v1.2.3", "environment": "dev",
                                 "notes": "Adds release notes validation."}
                                """))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.version").value("1.2.3"))
                .andExpect(jsonPath("$.environment").value("dev"))
                .andExpect(jsonPath("$.status").value("RECORDED"));
    }

    @Test
    void createReleaseRejectsInvalidSemver() throws Exception {
        mockMvc.perform(post("/api/releases")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"version": "version-one", "environment": "dev",
                                 "notes": "Bad version format."}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.version").isNotEmpty());
    }

    @Test
    void createReleaseRejectsUnknownEnvironment() throws Exception {
        mockMvc.perform(post("/api/releases")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"version": "2.0.0", "environment": "staging",
                                 "notes": "Environment is not in the allowed set."}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.environment").isNotEmpty());
    }

    @Test
    void createReleaseRejectsDuplicateVersionAndEnvironment() throws Exception {
        // 0.1.0 is already seeded for prod.
        mockMvc.perform(post("/api/releases")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"version": "0.1.0", "environment": "prod",
                                 "notes": "Duplicate of the seeded release."}
                                """))
                .andExpect(status().isConflict());
    }
}
