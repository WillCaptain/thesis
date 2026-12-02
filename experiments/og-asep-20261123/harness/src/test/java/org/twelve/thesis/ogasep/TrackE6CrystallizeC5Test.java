package org.twelve.thesis.ogasep;

import org.junit.jupiter.api.Test;
import org.twelve.entitir.ontology.db.SQLiteRepository;
import org.twelve.entitir.ontology.event.InMemoryEventBus;
import org.twelve.entitir.ontology.routine.ParameterizedRoutine;
import org.twelve.entitir.ontology.routine.RoutineCrystallizer;
import org.twelve.entitir.ontology.routine.RoutineExecutor;
import org.twelve.entitir.ontology.routine.TraceStep;
import org.twelve.entitir.ontology.world.OntologyWorld;

import java.nio.file.Path;
import java.time.Instant;
import java.util.*;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Track E6 (C5 — Separate Last Question, strictly excluded from RQ3):
 * Evaluates Exploration -> HITL Grain Disambiguation -> Parameterized VirtualSet Routine Crystallization
 * across 5 battery-forecast analysis routines and two independent seeded batches (seed 42 vs. seed 99).
 */
class TrackE6CrystallizeC5Test {

    private static final Path OUT_DIR = ExperimentSupport.RESULTS_ROOT.resolve("e6-c5");

    @Test
    void runTrackE6CrystallizationSuite() throws Exception {
        Path batch1Db = ExperimentSupport.ensureBatterySqliteFixture(12, 42L);
        Path batch2Db = ExperimentSupport.ensureBatterySqliteFixture(12, 99L);
        List<String> defs = ExperimentSupport.loadBatteryDefinitions();

        List<Map<String, Object>> routineRows = new ArrayList<>();
        int totalOrigSteps = 0;
        int totalPrunedSteps = 0;
        int totalBatch1Matches = 0;
        int totalBatch2Matches = 0;
        int totalLlmCallsOnReplay = 0;
        int emptyTableGuarded = 0;

        try (SQLiteRepository repo1 = new SQLiteRepository("jdbc:sqlite:" + batch1Db.toAbsolutePath());
             SQLiteRepository repo2 = new SQLiteRepository("jdbc:sqlite:" + batch2Db.toAbsolutePath());
             SQLiteRepository emptyRepo = SQLiteRepository.inMemory()) {

            OntologyWorld w1 = OntologyWorld.builder()
                    .definitions(defs).repository(repo1).eventBus(new InMemoryEventBus()).withStandardActions().build();
            OntologyWorld w2 = OntologyWorld.builder()
                    .definitions(defs).repository(repo2).eventBus(new InMemoryEventBus()).withStandardActions().build();
            OntologyWorld wEmpty = OntologyWorld.builder()
                    .definitions(defs).repository(emptyRepo).eventBus(new InMemoryEventBus()).withStandardActions().build();

            // 5 realistic exploratory traces modeled on battery-forecast Nov 20–23 sessions
            record Scenario(String id, String topic, List<TraceStep> trace,
                            List<RoutineCrystallizer.HitlBinding> hitl,
                            Map<String, Object> batch2Bindings,
                            String terminalStepId) {}

            List<Scenario> scenarios = List.of(
                    new Scenario(
                            "c5-rt01-pack-dcir", "find-factor",
                            List.of(
                                    TraceStep.failure("t1", "batteryPacks.filter(p -> p.dcir > 15).count()", "MissingMember"),
                                    TraceStep.failure("t2", "batteryPacks.first().aggregate(a -> a.count())", "E000012_WrongReceiver"),
                                    TraceStep.success("t3", "batteryCells.count()", false, List.of()), // dead-end grain probe
                                    TraceStep.success("t4", "batteryCells.filter(c -> c.cell_index_in_pack == 1).count()", false, List.of()), // rejected cell-position grain
                                    TraceStep.success("t5", "cellUsageProfiles.filter(u -> u.estimated_dcir_growth_pct > 15.0).map(u -> u.cell().pack().pack_sn).distinct().to_list()", true, List.of()),
                                    TraceStep.success("t6", "cellUsageProfiles.filter(u -> u.estimated_dcir_growth_pct > 15.0).map(u -> u.cell().pack().pack_sn).distinct().to_list()", true, List.of()), // dup
                                    TraceStep.success("t7", "batteryPacks.filter(p -> p.pack_sn == \"PACK-2026-00001\").avg(p -> p.rated_energy_kwh)", true, List.of("t5"))
                            ),
                            List.of(
                                    new RoutineCrystallizer.HitlBinding("15.0",
                                            new ParameterizedRoutine.ParameterSpec("dcir_threshold", ParameterizedRoutine.ParamType.DOUBLE, "CellUsageProfile", "DCIR anomaly cutoff", 15.0)),
                                    new RoutineCrystallizer.HitlBinding("\"PACK-2026-00001\"",
                                            new ParameterizedRoutine.ParameterSpec("target_pack_sn", ParameterizedRoutine.ParamType.STRING, "BatteryPack", "HITL locked pack grain (disambiguated from cell/position)", "PACK-2026-00001"))
                            ),
                            Map.of("dcir_threshold", 18.0, "target_pack_sn", "PACK-2026-00002"),
                            "t5"
                    ),
                    new Scenario(
                            "c5-rt02-voltage-spread", "find-factor",
                            List.of(
                                    TraceStep.failure("v1", "packUsageProfiles.order_desc_by(u -> u.v_spread).take(3).to_list()", "MissingMember"),
                                    TraceStep.success("v2", "packUsageProfiles.count()", false, List.of()),
                                    TraceStep.success("v3", "packRecallCases.count()", false, List.of()),
                                    TraceStep.success("v4", "packUsageProfiles.order_desc_by(u -> u.max_cell_voltage_spread_mv).take(1).map(u -> u.pack().pack_sn).to_list()", true, List.of()),
                                    TraceStep.success("v5", "packUsageProfiles.filter(u -> u.max_cell_voltage_spread_mv > 50.0).count()", true, List.of("v4"))
                            ),
                            List.of(new RoutineCrystallizer.HitlBinding("50.0",
                                    new ParameterizedRoutine.ParameterSpec("spread_mv", ParameterizedRoutine.ParamType.DOUBLE, "PackUsageProfile", "Voltage spread cutoff", 50.0))),
                            Map.of("spread_mv", 30.0),
                            "v5"
                    ),
                    new Scenario(
                            "c5-rt03-bom-iqc", "bom-audit",
                            List.of(
                                    TraceStep.failure("b1", "materialLots.filter(m -> m.iqc_result == \"OK\").count()", "MissingMember"),
                                    TraceStep.failure("b2", "materialConsumptions.filter(c -> c.stage == \"FILLING\").count()", "MissingMember"),
                                    TraceStep.success("b3", "materialLots.count()", false, List.of()),
                                    TraceStep.success("b4", "materialLots.filter(m -> m.iqc_status == \"OK\").count()", true, List.of()),
                                    TraceStep.success("b5", "materialConsumptions.group_by(c -> c.consumption_stage).count()", true, List.of("b4"))
                            ),
                            List.of(new RoutineCrystallizer.HitlBinding("\"OK\"",
                                    new ParameterizedRoutine.ParameterSpec("iqc_status", ParameterizedRoutine.ParamType.STRING, "MaterialLot", "IQC release status", "OK"))),
                            Map.of("iqc_status", "OK"),
                            "b5"
                    ),
                    new Scenario(
                            "c5-rt04-process-lineage", "process-lineage",
                            List.of(
                                    TraceStep.failure("p1", "equipments.map(e -> e.production_line().factory().factory_code).to_list()", "SkippedHop"),
                                    TraceStep.success("p2", "factories.count()", false, List.of()),
                                    TraceStep.success("p3", "workshops.count()", false, List.of()),
                                    TraceStep.success("p4", "equipments.map(e -> e.production_line().workshop().factory().factory_code).distinct().to_list()", true, List.of()),
                                    TraceStep.success("p5", "factories.map(f -> f.workshops().count()).sum(n -> n)", true, List.of("p4"))
                            ),
                            List.of(),
                            Map.of(),
                            "p5"
                    ),
                    new Scenario(
                            "c5-rt05-cell-route", "cell-quality",
                            List.of(
                                    TraceStep.failure("r1", "batteryCells.group_by(c -> c.route).count()", "MissingMember"),
                                    TraceStep.success("r2", "identityLinks.count()", false, List.of()),
                                    TraceStep.success("r3", "batteryCells.filter(c -> c.cell_index_in_pack <= 10).count()", true, List.of()),
                                    TraceStep.success("r4", "batteryCells.group_by(c -> c.assembly_route).count()", true, List.of("r3"))
                            ),
                            List.of(new RoutineCrystallizer.HitlBinding("10",
                                    new ParameterizedRoutine.ParameterSpec("max_slot", ParameterizedRoutine.ParamType.INT, "BatteryCell", "Edge-slot range", 10))),
                            Map.of("max_slot", 20),
                            "r3"
                    )
            );

            for (Scenario sc : scenarios) {
                // Measure exploratory trace execution latency (all successful steps in raw trace)
                long expT0 = System.nanoTime();
                for (TraceStep ts : sc.trace()) {
                    if (ts.succeeded()) {
                        w1.eval(ts.expression());
                    }
                }
                double exploreExecMs = (System.nanoTime() - expT0) / 1_000_000.0;

                // Crystallize on batch 1 (seed 42)
                ParameterizedRoutine rt = RoutineCrystallizer.crystallize(
                        sc.id(), sc.topic(), "battery-forecast", "v43", w1, sc.trace(), sc.hitl());
                totalOrigSteps += rt.provenance().originalStepCount();
                totalPrunedSteps += rt.provenance().prunedStepCount();

                // Replay on batch 1 (default bindings) and verify exact agreement with direct eval
                var exec1 = RoutineExecutor.execute(w1, rt, Map.of());
                totalLlmCallsOnReplay += exec1.llmCalls();
                String termExpr1 = rt.instantiate(
                        rt.steps().stream().filter(s -> s.stepId().equals(sc.terminalStepId())).findFirst().orElseThrow().expressionTemplate(),
                        Map.of());
                Object direct1 = w1.eval(termExpr1).toJava();
                boolean b1Match = exec1.succeeded() && Objects.equals(exec1.stepOutputs().get(sc.terminalStepId()), direct1);
                if (b1Match) totalBatch1Matches++;

                // Replay on unseen batch 2 (seed 99, new parameter values) with 0 LLM calls
                var exec2 = RoutineExecutor.execute(w2, rt, sc.batch2Bindings());
                totalLlmCallsOnReplay += exec2.llmCalls();
                String termExpr2 = rt.instantiate(
                        rt.steps().stream().filter(s -> s.stepId().equals(sc.terminalStepId())).findFirst().orElseThrow().expressionTemplate(),
                        sc.batch2Bindings());
                Object direct2 = w2.eval(termExpr2).toJava();
                boolean b2Match = exec2.succeeded() && Objects.equals(exec2.stepOutputs().get(sc.terminalStepId()), direct2);
                if (b2Match) totalBatch2Matches++;

                // Precondition fail-closed check on empty world
                var emptyExec = RoutineExecutor.execute(wEmpty, rt, Map.of());
                boolean guarded = !emptyExec.succeeded() && !emptyExec.preconditionFailures().isEmpty();
                if (guarded) emptyTableGuarded++;

                Map<String, Object> row = new LinkedHashMap<>();
                row.put("routine_id", sc.id());
                row.put("topic", sc.topic());
                row.put("original_steps", rt.provenance().originalStepCount());
                row.put("pruned_steps", rt.provenance().prunedStepCount());
                row.put("removed_failed", rt.provenance().removedFailedSteps());
                row.put("removed_dead_end", rt.provenance().removedDeadEndSteps());
                row.put("removed_duplicate", rt.provenance().removedDuplicateSteps());
                row.put("compression_ratio", Math.round(rt.provenance().pruningCompressionRatio() * 10000.0) / 10000.0);
                row.put("preconditions_emitted", rt.preconditions().size());
                row.put("empty_table_fail_closed", guarded);
                row.put("batch1_zero_llm_match", b1Match);
                row.put("batch2_unseen_seed_zero_llm_match", b2Match);
                row.put("replay_llm_calls", exec1.llmCalls() + exec2.llmCalls());
                row.put("explore_successful_steps_ms", Math.round(exploreExecMs * 100.0) / 100.0);
                row.put("crystallized_replay_ms", Math.round(exec1.elapsedMs() * 100.0) / 100.0);
                routineRows.add(row);
            }
        }

        ExperimentSupport.writeJsonl(OUT_DIR.resolve("e6-crystallize-routines.jsonl"), routineRows);
        double overallCompression = (double) (totalOrigSteps - totalPrunedSteps) / totalOrigSteps;

        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("track", "E6-C5");
        summary.put("note", "Separate last question (C5); strictly excluded from RQ3 pass criteria.");
        summary.put("run_utc", Instant.now().toString());
        summary.put("entitir_commit", ExperimentSupport.gitRev(Path.of("/Users/imac/Documents/code/github/entitir")));
        summary.put("routines_evaluated", routineRows.size());
        summary.put("total_original_steps", totalOrigSteps);
        summary.put("total_pruned_steps", totalPrunedSteps);
        summary.put("overall_pruning_compression_ratio", Math.round(overallCompression * 10000.0) / 10000.0);
        summary.put("batch1_zero_llm_matches", totalBatch1Matches);
        summary.put("batch2_unseen_seed_zero_llm_matches", totalBatch2Matches);
        summary.put("total_llm_calls_across_all_replays", totalLlmCallsOnReplay);
        summary.put("empty_table_precondition_fail_closed", emptyTableGuarded);

        ExperimentSupport.writeJson(OUT_DIR.resolve("summary.json"), summary);
        ExperimentSupport.writeJson(OUT_DIR.resolve("manifest.json"), Map.of(
                "track", "E6-C5",
                "run_utc", summary.get("run_utc"),
                "batches", List.of("battery-p12-seed42.db", "battery-p12-seed99.db"),
                "artifacts", List.of("e6-crystallize-routines.jsonl", "summary.json")
        ));

        assertThat(totalBatch1Matches).isEqualTo(5);
        assertThat(totalBatch2Matches).isEqualTo(5);
        assertThat(totalLlmCallsOnReplay).isZero();
        assertThat(emptyTableGuarded).isEqualTo(5);
    }
}
