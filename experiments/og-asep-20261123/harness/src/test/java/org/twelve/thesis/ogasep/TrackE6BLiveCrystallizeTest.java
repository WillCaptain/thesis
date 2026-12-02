package org.twelve.thesis.ogasep;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;
import org.twelve.entitir.ontology.compile.PublishedMetaSource;
import org.twelve.entitir.ontology.db.SQLiteRepository;
import org.twelve.entitir.ontology.event.InMemoryEventBus;
import org.twelve.entitir.ontology.routine.ParameterizedRoutine;
import org.twelve.entitir.ontology.routine.RoutineCrystallizer;
import org.twelve.entitir.ontology.routine.RoutineExecutor;
import org.twelve.entitir.ontology.routine.TraceStep;
import org.twelve.entitir.ontology.world.OntologyWorld;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.*;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Strengthening Suite S3 (Track E6-B — Live Multi-Turn Exploratory Sessions -> RoutineCrystallizer
 *                         -> Zero-LLM Replay on Unseen Batch, Strictly Separated from RQ3):
 *  - Replaces purely synthetic TraceStep lists with 10 REAL multi-turn LLM exploratory sessions
 *    (claude-sonnet-5-5, temperature=0.0) over the 50-entity battery-forecast world (seed 42):
 *      * Turn 1 (Coarse Discovery): Agent sees only the 50 entity collection names (no scalar field names yet)
 *        and emits exploratory count/member probe expressions — naturally producing real dead-end probes
 *        and genuine GCP pre-I/O MissingMember / receiver diagnostics.
 *      * Turn 2 (Schema-Grounded Synthesis + HITL Parameter Lock): Agent receives Turn-1 execution/diagnostic
 *        observations + targeted domain schema + HITL disambiguated parameter grain, emitting the contributing
 *        VirtualSet step(s) (with up to 1 compiler-diagnostic repair turn if needed).
 *  - Feeds the EXACT live-recorded List<TraceStep> into RoutineCrystallizer.crystallize(...) and evaluates:
 *      1. Trace step pruning compression (raw live steps -> pruned deterministic DAG steps)
 *      2. Batch-1 (seed 42) deterministic equivalence
 *      3. Unseen Batch-2 (seed 99) zero-LLM parameter-rebound replay accuracy vs. direct ground-truth eval
 *      4. Empty-world (0-row) AnalysisProfile precondition guard accuracy
 *      5. Live multi-turn LLM exploration latency vs. zero-LLM crystallized SQLite replay latency.
 */
class TrackE6BLiveCrystallizeTest {

    private static final Path OUT_DIR = ExperimentSupport.RESULTS_ROOT.resolve("s3-live-crystallize-c5");

    record LiveC5Topic(
            String id,
            String domain,
            String exploratoryGoal,
            String hitlClarification,
            List<RoutineCrystallizer.HitlBinding> hitlBindings,
            Map<String, Object> batch2Bindings,
            String batch2GroundTruthExpr,
            String compareMode
    ) {}

    @Test
    void runSuiteS3LiveExploratoryCrystallization() throws Exception {
        Files.createDirectories(OUT_DIR);
        Path batch1Db = ExperimentSupport.ensureBatterySqliteFixture(12, 42L);
        Path batch2Db = ExperimentSupport.ensureBatterySqliteFixture(12, 99L);
        List<String> defs = ExperimentSupport.loadBatteryDefinitions();
        LiveLlmClient llm = new LiveLlmClient();

        List<LiveC5Topic> topics = build10LiveC5Topics();
        assertThat(topics).hasSize(10);

        try (SQLiteRepository repo1 = new SQLiteRepository("jdbc:sqlite:" + batch1Db.toAbsolutePath());
             SQLiteRepository repo2 = new SQLiteRepository("jdbc:sqlite:" + batch2Db.toAbsolutePath());
             SQLiteRepository emptyRepo = SQLiteRepository.inMemory()) {

            OntologyWorld w1 = OntologyWorld.builder()
                    .definitions(defs).repository(repo1).eventBus(new InMemoryEventBus()).withStandardActions().build();
            OntologyWorld w2 = OntologyWorld.builder()
                    .definitions(defs).repository(repo2).eventBus(new InMemoryEventBus()).withStandardActions().build();
            OntologyWorld wEmpty = OntologyWorld.builder()
                    .definitions(defs).repository(emptyRepo).eventBus(new InMemoryEventBus()).withStandardActions().build();

            PublishedMetaSource pubMeta = new PublishedMetaSource(w1.entityOutlineCode(), "");
            var pubBuilt = w1.compileService().buildPublished(pubMeta);
            assertThat(pubBuilt.success()).isTrue();

            String collectionNamesOnly = buildCollectionDirectoryOnly(w1);
            String fullSchema = TrackE2ELiveBatteryLlmTest.buildOutlineWorldPromptSchema(w1, null);

            List<Map<String, Object>> rows = new ArrayList<>();
            int totalRawSteps = 0, totalFailedProbes = 0, totalDeadEnds = 0, totalPrunedSteps = 0;
            int crystallizedOk = 0, batch1Exact = 0, batch2Exact = 0, emptyGuardBlocked = 0;
            double totalExploreWallMs = 0.0, totalReplayMs = 0.0;

            for (LiveC5Topic topic : topics) {
                long exploreT0 = System.nanoTime();
                List<TraceStep> liveTrace = new ArrayList<>();
                List<String> turn1ObsLog = new ArrayList<>();
                int stepSeq = 0;

                // ── Turn 1: Coarse Discovery Probe (only collection names visible -> genuine probes & compiler errors) ──
                String t1Sys = """
                        You are in Phase 1 (Exploratory Discovery) on an unfamiliar 50-entity battery OntologyWorld.
                        You currently only see the 50 root collection names (not exact field names yet).
                        Emit a JSON array of 3 exploratory Outline VirtualSet probe expressions:
                        - 1 or 2 `.count()` probes on candidate collections to check data volume / alternative grains, AND
                        - 1 tentative filter/metric expression guessing plausible field names for the goal.
                        Output ONLY a JSON array of strings, e.g. ["batteryPacks.count()", "batteryCells.count()", "..."].
                        """;
                String t1Usr = "Collections in world:\n" + collectionNamesOnly
                        + "\n\nExploratory Goal: " + topic.exploratoryGoal()
                        + "\nOutput ONLY the JSON array of 3 probe expressions:";

                LiveLlmClient.LlmReply r1 = llm.complete(LiveLlmClient.MODEL_SONNET, t1Sys, t1Usr, 300);
                List<String> probes = parseStringArray(r1.text());
                for (String rawProbe : probes) {
                    String expr = LiveLlmClient.sanitizeOutlineArrows(rawProbe.trim());
                    String sid = "s" + (++stepSeq);
                    var inf = w1.compileService().inferExecutionOnPublished(pubBuilt.asf(), pubMeta, topic.id() + "-" + sid, expr);
                    if (!inf.success()) {
                        liveTrace.add(TraceStep.failure(sid, expr, "GCP_PreIO_Error"));
                        turn1ObsLog.add("Probe `" + expr + "` -> COMPILER ERROR: " + inf.errors());
                        totalFailedProbes++;
                    } else {
                        try {
                            Object val = w1.eval(expr).toJava();
                            // Exploratory probes in Turn 1 are non-terminal discovery steps (contributedToConclusion=false)
                            liveTrace.add(TraceStep.success(sid, expr, false, List.of()));
                            turn1ObsLog.add("Probe `" + expr + "` -> OK: " + val);
                            totalDeadEnds++;
                        } catch (Exception ex) {
                            liveTrace.add(TraceStep.failure(sid, expr, "RuntimeError"));
                            turn1ObsLog.add("Probe `" + expr + "` -> RUNTIME ERROR: " + ex.getMessage());
                            totalFailedProbes++;
                        }
                    }
                }

                // ── Turn 2: Schema-Grounded Contributing Expression + HITL Grain Disambiguation ──
                String t2Sys = """
                        You are in Phase 2 (HITL-Confirmed Synthesis) on the 50-entity battery OntologyWorld.
                        Using the Turn-1 exploration observations, exact world schema, and the human analyst's HITL parameter lock,
                        output ONLY a single final Outline VirtualSet expression (no markdown fences, no prose).
                        IMPORTANT: Use the exact literal value specified in the HITL clarification so RoutineCrystallizer can parameterize it!
                        """;
                String t2Usr = "Turn-1 Exploratory Observations:\n" + String.join("\n", turn1ObsLog)
                        + "\n\nHuman HITL Clarification & Locked Default Literal:\n" + topic.hitlClarification()
                        + "\nExpected return shape: " + topic.compareMode()
                        + "\n\nExact World Schema:\n" + fullSchema
                        + "\nOutput ONLY the single final Outline VirtualSet expression:";

                String finalStepId = null;
                String finalExpr = "";
                String curUsr = t2Usr;
                for (int attempt = 1; attempt <= 2; attempt++) {
                    LiveLlmClient.LlmReply r2 = llm.complete(LiveLlmClient.MODEL_SONNET, t2Sys, curUsr, 300);
                    String expr = LiveLlmClient.sanitizeOutlineArrows(LiveLlmClient.cleanCodeReply(r2.text()));
                    String sid = "s" + (++stepSeq);
                    var inf = w1.compileService().inferExecutionOnPublished(pubBuilt.asf(), pubMeta, topic.id() + "-" + sid, expr);
                    if (!inf.success()) {
                        liveTrace.add(TraceStep.failure(sid, expr, "GCP_PreIO_Error"));
                        totalFailedProbes++;
                        curUsr = t2Usr + "\n\nPrevious attempt failed GCP static check:\n" + expr + "\nDiagnostic: " + inf.errors()
                                + "\nOutput ONLY the corrected VirtualSet expression:";
                    } else {
                        w1.eval(expr); // verify clean execution on batch 1
                        liveTrace.add(TraceStep.success(sid, expr, true, List.of()));
                        finalStepId = sid;
                        finalExpr = expr;
                        break;
                    }
                }
                double exploreWallMs = (System.nanoTime() - exploreT0) / 1_000_000.0;
                totalExploreWallMs += exploreWallMs;
                totalRawSteps += liveTrace.size();

                assertThat(finalStepId).as("Failed to reach contributing step on " + topic.id()).isNotNull();

                // ── Phase 3: Crystallize Live Trace into ParameterizedRoutine ──
                ParameterizedRoutine rt = RoutineCrystallizer.crystallize(
                        topic.id(), topic.domain(), "battery-forecast", "v43", w1, liveTrace, topic.hitlBindings());
                crystallizedOk++;
                totalPrunedSteps += rt.provenance().prunedStepCount();

                // Verify Batch-1 (seed 42) replay equivalence
                Object b1Direct = w1.eval(finalExpr).toJava();
                var b1Exec = RoutineExecutor.execute(w1, rt, Map.of());
                boolean b1Match = b1Exec.succeeded()
                        && ExperimentSupport.valuesEquivalent(b1Exec.stepOutputs().get(finalStepId), b1Direct, topic.compareMode());
                if (b1Match) batch1Exact++;

                // Verify Unseen Batch-2 (seed 99) zero-LLM parameter-rebound replay vs. independent ground-truth!
                Object b2Gold = w2.eval(topic.batch2GroundTruthExpr()).toJava();
                long repT0 = System.nanoTime();
                var b2Exec = RoutineExecutor.execute(w2, rt, topic.batch2Bindings());
                double replayMs = (System.nanoTime() - repT0) / 1_000_000.0;
                totalReplayMs += replayMs;

                boolean b2Match = b2Exec.succeeded()
                        && ExperimentSupport.valuesEquivalent(b2Exec.stepOutputs().get(finalStepId), b2Gold, topic.compareMode());
                if (b2Match) batch2Exact++;

                // Verify Empty-World (0-row) AnalysisProfile precondition guard!
                var emptyExec = RoutineExecutor.execute(wEmpty, rt, Map.of());
                boolean emptyBlocked = !emptyExec.succeeded() && !emptyExec.preconditionFailures().isEmpty();
                if (emptyBlocked) emptyGuardBlocked++;

                Map<String, Object> row = new LinkedHashMap<>();
                row.put("topic_id", topic.id());
                row.put("domain", topic.domain());
                row.put("raw_trace_steps", liveTrace.size());
                row.put("pruned_routine_steps", rt.provenance().prunedStepCount());
                row.put("removed_failed_steps", rt.provenance().removedFailedSteps());
                row.put("removed_dead_end_steps", rt.provenance().removedDeadEndSteps());
                row.put("final_crystallized_template", rt.steps().getLast().expressionTemplate());
                row.put("batch1_seed42_match", b1Match);
                row.put("batch2_seed99_gold", String.valueOf(b2Gold));
                row.put("batch2_seed99_replay_output", String.valueOf(b2Exec.stepOutputs().get(finalStepId)));
                row.put("batch2_seed99_exact_match", b2Match);
                row.put("batch2_llm_calls", 0);
                row.put("empty_world_profile_blocked", emptyBlocked);
                row.put("live_explore_ms", Math.round(exploreWallMs * 100.0) / 100.0);
                row.put("crystallized_replay_ms", Math.round(replayMs * 100.0) / 100.0);
                rows.add(row);
            }

            ExperimentSupport.writeJsonl(OUT_DIR.resolve("e6b-live-crystallized-routines.jsonl"), rows);

            double compressionPct = Math.round((1.0 - (double) totalPrunedSteps / totalRawSteps) * 10000.0) / 100.0;
            double speedupFactor = totalReplayMs > 0 ? Math.round((totalExploreWallMs / totalReplayMs) * 10.0) / 10.0 : 0.0;

            Map<String, Object> summary = new LinkedHashMap<>();
            summary.put("suite", "S3 (Track E6-B Live Multi-Turn Exploration -> Crystallize -> Unseen Batch Zero-LLM Replay)");
            summary.put("note", "Evaluates C5 separately from RQ3.");
            summary.put("run_utc", Instant.now().toString());
            summary.put("model_for_exploration", LiveLlmClient.MODEL_SONNET);
            summary.put("topics_total", topics.size());
            summary.put("routines_crystallized", crystallizedOk);
            summary.put("total_live_raw_steps", totalRawSteps);
            summary.put("total_live_failed_probes_pruned", totalFailedProbes);
            summary.put("total_live_dead_end_probes_pruned", totalDeadEnds);
            summary.put("total_pruned_routine_steps", totalPrunedSteps);
            summary.put("step_pruning_reduction_pct", compressionPct);
            summary.put("batch1_seed42_equivalence", batch1Exact + "/" + topics.size());
            summary.put("batch2_seed99_unseen_exact_matches", batch2Exact + "/" + topics.size());
            summary.put("batch2_seed99_accuracy_pct", Math.round((10000.0 * batch2Exact) / topics.size()) / 100.0);
            summary.put("batch2_wilson95", ExperimentSupport.wilson95(batch2Exact, topics.size()));
            summary.put("llm_calls_on_batch2_replay", 0);
            summary.put("empty_table_precondition_guard", emptyGuardBlocked + "/" + topics.size());
            summary.put("avg_live_exploration_ms", Math.round((totalExploreWallMs / topics.size()) * 100.0) / 100.0);
            summary.put("avg_crystallized_replay_ms", Math.round((totalReplayMs / topics.size()) * 100.0) / 100.0);
            summary.put("end_to_end_latency_speedup_x", speedupFactor);

            ExperimentSupport.writeJson(OUT_DIR.resolve("summary.json"), summary);
            ExperimentSupport.writeJson(OUT_DIR.resolve("manifest.json"), Map.of(
                    "suite", "S3",
                    "run_utc", summary.get("run_utc"),
                    "artifacts", List.of("e6b-live-crystallized-routines.jsonl", "summary.json")
            ));

            assertThat(crystallizedOk).isEqualTo(topics.size());
            assertThat(batch1Exact).isEqualTo(topics.size());
            assertThat(emptyGuardBlocked).isEqualTo(topics.size());
        }
    }

    private static String buildCollectionDirectoryOnly(OntologyWorld world) {
        List<String> names = new ArrayList<>();
        for (var schema : world.schemas().values()) {
            String col = schema.collectionType();
            names.add(Character.toLowerCase(col.charAt(0)) + col.substring(1));
        }
        return String.join(", ", names);
    }

    private static List<String> parseStringArray(String raw) {
        String s = LiveLlmClient.cleanCodeReply(raw);
        int lb = s.indexOf('[');
        int rb = s.lastIndexOf(']');
        if (lb >= 0 && rb > lb) s = s.substring(lb, rb + 1);
        try {
            JsonNode arr = ExperimentSupport.JSON_COMPACT.readTree(s);
            if (arr.isArray()) {
                List<String> out = new ArrayList<>();
                for (JsonNode n : arr) {
                    if (n.isTextual() && !n.asText().isBlank()) out.add(n.asText());
                }
                if (!out.isEmpty()) return out;
            }
        } catch (Exception ignored) {
        }
        return List.of("batteryPacks.count()");
    }

    private static List<LiveC5Topic> build10LiveC5Topics() {
        return List.of(
                new LiveC5Topic("c5-live-01-dcir-packs", "usage-to-core",
                        "Find distinct pack serial numbers whose cells exceed a DCIR growth threshold.",
                        "Lock grain to `BatteryPack.pack_sn` (distinct unordered list) via `cellUsageProfiles` with literal threshold `15.0` on `estimated_dcir_growth_pct`.",
                        List.of(new RoutineCrystallizer.HitlBinding("15.0",
                                new ParameterizedRoutine.ParameterSpec("dcir_thr", ParameterizedRoutine.ParamType.DOUBLE, "CellUsageProfile", "DCIR growth % cutoff", 15.0))),
                        Map.of("dcir_thr", 20.0),
                        "cellUsageProfiles.filter(u -> u.estimated_dcir_growth_pct > 20.0).map(u -> u.cell().pack().pack_sn).distinct().to_list()",
                        "bag_string"),

                new LiveC5Topic("c5-live-02-vspread-count", "pack-usage",
                        "Count packs whose maximum cell voltage spread exceeds a safety threshold.",
                        "Query `packUsageProfiles` filtering `max_cell_voltage_spread_mv > 50.0` and return `.count()`.",
                        List.of(new RoutineCrystallizer.HitlBinding("50.0",
                                new ParameterizedRoutine.ParameterSpec("spread_mv", ParameterizedRoutine.ParamType.DOUBLE, "PackUsageProfile", "Voltage spread cutoff mV", 50.0))),
                        Map.of("spread_mv", 80.0),
                        "packUsageProfiles.filter(u -> u.max_cell_voltage_spread_mv > 80.0).count()",
                        "scalar_long"),

                new LiveC5Topic("c5-live-03-iqc-lots", "bom-quality",
                        "Count incoming material lots matching a given IQC release verdict.",
                        "Filter `materialLots` by `iqc_status == \"PASS\"` and return `.count()`.",
                        List.of(new RoutineCrystallizer.HitlBinding("\"PASS\"",
                                new ParameterizedRoutine.ParameterSpec("verdict", ParameterizedRoutine.ParamType.STRING, "MaterialLot", "IQC verdict", "PASS"))),
                        Map.of("verdict", "PASS"),
                        "materialLots.filter(m -> m.iqc_status == \"PASS\").count()",
                        "scalar_long"),

                new LiveC5Topic("c5-live-04-edge-slot-cells", "cell-geometry",
                        "Count battery cells positioned near the pack edge up to a slot index cutoff.",
                        "Filter `batteryCells` by `cell_index_in_pack <= 10` and return `.count()`.",
                        List.of(new RoutineCrystallizer.HitlBinding("10",
                                new ParameterizedRoutine.ParameterSpec("max_slot", ParameterizedRoutine.ParamType.INT, "BatteryCell", "Max slot index", 10))),
                        Map.of("max_slot", 25),
                        "batteryCells.filter(c -> c.cell_index_in_pack <= 25).count()",
                        "scalar_long"),

                new LiveC5Topic("c5-live-05-cathode-consumptions", "bom-lineage",
                        "Count cell material consumption records for a specific material specification category.",
                        "Filter `materialConsumptions` where `mc.material_lot().material_spec().material_category == \"LFP_CATHODE\"` and return `.count()`.",
                        List.of(new RoutineCrystallizer.HitlBinding("\"LFP_CATHODE\"",
                                new ParameterizedRoutine.ParameterSpec("mat_cat", ParameterizedRoutine.ParamType.STRING, "MaterialSpec", "Material category", "LFP_CATHODE"))),
                        Map.of("mat_cat", "GRAPHITE_ANODE"),
                        "materialConsumptions.filter(mc -> mc.material_lot().material_spec().material_category == \"GRAPHITE_ANODE\").count()",
                        "scalar_long"),

                new LiveC5Topic("c5-live-06-eol-route-count", "process-eol",
                        "Count grading end-of-line records belonging to cells of a specific assembly route.",
                        "Filter `gradingEndOfLineRecords` where `g.cell().assembly_route == \"STACKING\"` and return `.count()`.",
                        List.of(new RoutineCrystallizer.HitlBinding("\"STACKING\"",
                                new ParameterizedRoutine.ParameterSpec("route", ParameterizedRoutine.ParamType.STRING, "BatteryCell", "Assembly route", "STACKING"))),
                        Map.of("route", "WINDING"),
                        "gradingEndOfLineRecords.filter(g -> g.cell().assembly_route == \"WINDING\").count()",
                        "scalar_long"),

                new LiveC5Topic("c5-live-07-electrolyte-hf-lots", "bom-iqc",
                        "List distinct internal lot numbers for electrolyte IQC records exceeding an HF ppm threshold.",
                        "Filter `electrolyteQualities` by `hf_ppm > 12.0` and return `.map(eq -> eq.material_lot().internal_lot_no).distinct().to_list()`.",
                        List.of(new RoutineCrystallizer.HitlBinding("12.0",
                                new ParameterizedRoutine.ParameterSpec("hf_limit", ParameterizedRoutine.ParamType.DOUBLE, "ElectrolyteQuality", "HF ppm threshold", 12.0))),
                        Map.of("hf_limit", 10.0),
                        "electrolyteQualities.filter(eq -> eq.hf_ppm > 10.0).map(eq -> eq.material_lot().internal_lot_no).distinct().to_list()",
                        "bag_string"),

                new LiveC5Topic("c5-live-08-equipment-hours", "process-equipment",
                        "Count manufacturing equipment units whose cumulative run hours exceed a maintenance threshold.",
                        "Filter `equipments` by `cumulative_run_hours > 10000.0` and return `.count()`.",
                        List.of(new RoutineCrystallizer.HitlBinding("10000.0",
                                new ParameterizedRoutine.ParameterSpec("hours_thr", ParameterizedRoutine.ParamType.DOUBLE, "Equipment", "Run hours cutoff", 10000.0))),
                        Map.of("hours_thr", 8000.0),
                        "equipments.filter(e -> e.cumulative_run_hours > 8000.0).count()",
                        "scalar_long"),

                new LiveC5Topic("c5-live-09-low-soh-cells", "usage-health",
                        "Count cells whose estimated SOH percentage has dropped below a health threshold.",
                        "Filter `cellUsageProfiles` by `estimated_soh_pct < 90.0` and return `.count()`.",
                        List.of(new RoutineCrystallizer.HitlBinding("90.0",
                                new ParameterizedRoutine.ParameterSpec("soh_floor", ParameterizedRoutine.ParamType.DOUBLE, "CellUsageProfile", "SOH floor %", 90.0))),
                        Map.of("soh_floor", 92.0),
                        "cellUsageProfiles.filter(u -> u.estimated_soh_pct < 92.0).count()",
                        "scalar_long"),

                new LiveC5Topic("c5-live-10-pack-binding-grain", "core-binding",
                        "Count temporal cell bindings attached to a specific pack serial number.",
                        "Filter `packCellBindings` where `b.pack().pack_sn == \"PACK-2026-00001\"` and return `.count()`.",
                        List.of(new RoutineCrystallizer.HitlBinding("\"PACK-2026-00001\"",
                                new ParameterizedRoutine.ParameterSpec("pack_sn", ParameterizedRoutine.ParamType.STRING, "BatteryPack", "Target pack SN", "PACK-2026-00001"))),
                        Map.of("pack_sn", "PACK-2026-00002"),
                        "packCellBindings.filter(b -> b.pack().pack_sn == \"PACK-2026-00002\").count()",
                        "scalar_long")
        );
    }
}
