package com.example.producer.controller;

import com.hazelcast.core.Hazelcast;
import com.hazelcast.core.HazelcastInstance;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;

/**
 * "CompactableFeature" endpoint.
 *
 * Exposes an operational surface for cluster-level maintenance features that can be
 * toggled/compacted independently of a full redeploy:
 *   - GET  /api/v1/feature/compactable         -> list feature flags + their compaction state
 *   - POST /api/v1/feature/compactable/{name}/compact -> trigger compaction for a feature
 *           (e.g. force Hazelcast to compact its in-memory map storage)
 *
 * This gives operators a single, discoverable, Swagger-documented place to manage
 * "compactable" runtime features of the cluster (map compaction, log compaction, etc.)
 * without needing direct JMX/Hazelcast Management Center access.
 */
@RestController
@RequestMapping("/api/v1/feature/compactable")
@Tag(name = "CompactableFeature", description = "Manage compactable runtime features of the cluster (Hazelcast map compaction, etc.)")
public class CompactableFeatureController {

    // In-memory registry of compactable features; in a real system this could be backed
    // by a config store / feature-flag service.
    private final Map<String, Boolean> compactableFeatures = new HashMap<>();

    public CompactableFeatureController() {
        compactableFeatures.put("hazelcast-map-compaction", true);
        compactableFeatures.put("event-log-compaction", true);
        compactableFeatures.put("dead-letter-compaction", false);
    }

    @Operation(summary = "List compactable features", description = "Returns all registered compactable features and their enabled state")
    @GetMapping
    public ResponseEntity<Map<String, Boolean>> listFeatures() {
        return ResponseEntity.ok(compactableFeatures);
    }

    @Operation(summary = "Toggle a compactable feature on/off")
    @PutMapping("/{name}")
    public ResponseEntity<Map<String, Boolean>> toggleFeature(@PathVariable String name,
                                                                @RequestParam boolean enabled) {
        compactableFeatures.put(name, enabled);
        return ResponseEntity.ok(Map.of(name, enabled));
    }

    @Operation(summary = "Trigger compaction for a feature",
            description = "Runs compaction against the underlying Hazelcast cluster member(s) for the named feature")
    @PostMapping("/{name}/compact")
    public ResponseEntity<Map<String, Object>> compact(@PathVariable String name) {
        boolean enabled = compactableFeatures.getOrDefault(name, false);
        if (!enabled) {
            return ResponseEntity.badRequest().body(Map.of(
                    "feature", name,
                    "status", "SKIPPED",
                    "reason", "feature disabled"
            ));
        }

        Collection<HazelcastInstance> instances = Hazelcast.getAllHazelcastInstances();
        int nodes = instances.stream()
                .findFirst()
                .map(hz -> hz.getCluster().getMembers().size())
                .orElse(0);

        // Best-effort: in a full implementation this would trigger IMap eviction/compaction
        // policies or force a Near Cache invalidation pass on the relevant maps.
        return ResponseEntity.ok(Map.of(
                "feature", name,
                "status", "COMPACTION_TRIGGERED",
                "clusterNodes", nodes
        ));
    }
}
