package com.example.receiver.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.vertx.pgclient.PgPool;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ExecutionException;

/**
 * "CompactableFeature" endpoint (receiver side).
 * Complements producer-service's cluster-level compaction endpoint by exposing
 * the storage-level compaction operation: PostgreSQL VACUUM on the events table,
 * gated behind a feature flag so it can be toggled without a redeploy.
 *
 * Runs via the non-blocking PgPool rather than a blocking JDBC/EntityManager call.
 * Note: VACUUM cannot run inside a transaction block in Postgres — the reactive
 * client issues it as a plain (non-transactional) statement, which is correct here.
 */
@RestController
@RequestMapping("/api/v1/feature/compactable")
@Tag(name = "CompactableFeature", description = "Manage compactable storage features (PostgreSQL table compaction/VACUUM)")
public class CompactableFeatureController {

    private final PgPool pgPool;
    private final Map<String, Boolean> compactableFeatures = new HashMap<>();

    public CompactableFeatureController(PgPool pgPool) {
        this.pgPool = pgPool;
        compactableFeatures.put("postgres-events-vacuum", true);
    }

    @Operation(summary = "List compactable storage features")
    @GetMapping
    public ResponseEntity<Map<String, Boolean>> listFeatures() {
        return ResponseEntity.ok(compactableFeatures);
    }

    @Operation(summary = "Toggle a compactable storage feature")
    @PutMapping("/{name}")
    public ResponseEntity<Map<String, Boolean>> toggleFeature(@PathVariable String name,
                                                                @RequestParam boolean enabled) {
        compactableFeatures.put(name, enabled);
        return ResponseEntity.ok(Map.of(name, enabled));
    }

    @Operation(summary = "Trigger VACUUM (compaction) on the events table")
    @PostMapping("/{name}/compact")
    public ResponseEntity<Map<String, Object>> compact(@PathVariable String name)
            throws ExecutionException, InterruptedException {
        boolean enabled = compactableFeatures.getOrDefault(name, false);
        if (!enabled) {
            return ResponseEntity.badRequest().body(Map.of(
                    "feature", name, "status", "SKIPPED", "reason", "feature disabled"));
        }

        if ("postgres-events-vacuum".equals(name)) {
            pgPool.query("VACUUM (VERBOSE, ANALYZE) events")
                    .execute()
                    .toCompletionStage()
                    .toCompletableFuture()
                    .get();
        }

        return ResponseEntity.ok(Map.of("feature", name, "status", "COMPACTION_TRIGGERED"));
    }
}
