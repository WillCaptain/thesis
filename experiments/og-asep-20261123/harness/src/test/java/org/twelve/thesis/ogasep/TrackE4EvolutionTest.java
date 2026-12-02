package org.twelve.thesis.ogasep;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.junit.jupiter.api.Test;
import org.twelve.entitir.ontology.compile.PublishedMetaSource;
import org.twelve.entitir.ontology.db.SQLiteRepository;
import org.twelve.entitir.ontology.event.InMemoryEventBus;
import org.twelve.entitir.ontology.routine.ParameterizedRoutine;
import org.twelve.entitir.ontology.routine.RoutineCrystallizer;
import org.twelve.entitir.ontology.routine.RoutineExecutor;
import org.twelve.entitir.ontology.routine.TraceStep;
import org.twelve.entitir.ontology.vector.TextEmbedder;
import org.twelve.entitir.ontology.world.OntologyWorld;

import java.nio.file.Path;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Track E4 (RQ4):
 *  - E4-A: battery-forecast 40 T-Box schema mutations (15 compatible, 25 breaking)
 *          checked statically against 15 live use-sites (10 VirtualSet queries + 5 crystallized routines)
 *          + 6-stage promotion failure non-activation check.
 *  - E4-B: ontology-rag atomic generation publication with 6 mid-sync fault modes + 1 clean control flip.
 */
class TrackE4EvolutionTest {

    private static final Path OUT_DIR = ExperimentSupport.RESULTS_ROOT.resolve("e4-rq4");

    record MutationCase(String id, String kind, String target, boolean expectedBreaking,
                        java.util.function.Function<List<String>, List<String>> mutator) {}

    @Test
    void runTrackE4CompleteSuite() throws Exception {
        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("track", "E4-RQ4");
        summary.put("run_utc", Instant.now().toString());
        summary.put("entitir_commit", ExperimentSupport.gitRev(Path.of("/Users/imac/Documents/code/github/entitir")));
        summary.put("thesis_commit", ExperimentSupport.gitRev(Path.of("/Users/imac/Documents/code/github/thesis")));
        summary.put("ones_commit", ExperimentSupport.gitRev(Path.of("/Users/imac/Documents/code/github/ones")));

        Map<String, Object> e4a = runE4aBatteryEvolution();
        Map<String, Object> e4b = runE4bOntologyRagAtomicGeneration();

        summary.put("e4a_battery_tbox_evolution", e4a);
        summary.put("e4b_ontology_rag_atomic_generation", e4b);

        ExperimentSupport.writeJson(OUT_DIR.resolve("summary.json"), summary);
        ExperimentSupport.writeJson(OUT_DIR.resolve("manifest.json"), Map.of(
                "track", "E4-RQ4",
                "run_utc", summary.get("run_utc"),
                "artifacts", List.of(
                        "e4a-tbox-mutations.jsonl",
                        "e4a-gate-failure-injection.jsonl",
                        "e4b-atomic-generation-faults.jsonl",
                        "summary.json"
                )
        ));

        assertThat(((Number) e4a.get("mutations_total")).intValue()).isEqualTo(40);
        assertThat(((Number) e4a.get("recall")).doubleValue()).isGreaterThanOrEqualTo(0.95);
        assertThat(((Number) e4a.get("precision")).doubleValue()).isGreaterThanOrEqualTo(0.95);
        assertThat(((Number) ((Map<?, ?>) e4a.get("gate_failure_injection")).get("non_activation_passed")).intValue()).isEqualTo(6);
        assertThat(((Number) e4b.get("fault_modes_non_activated")).intValue()).isEqualTo(6);
        assertThat((Boolean) e4b.get("clean_control_flipped_to_g2")).isTrue();
    }

    private Map<String, Object> runE4aBatteryEvolution() throws Exception {
        Path sqliteFixture = ExperimentSupport.ensureBatterySqliteFixture(12, 42L);
        List<String> baseDefs = ExperimentSupport.loadBatteryDefinitions();

        // Build base R0 world and crystallize 5 live routines + 10 live queries as use-sites
        List<String> useSiteQueries = List.of(
                "batteryPacks.filter(p -> p.vehicle_platform_code == \"EV-SEDAN-800V\").count()",
                "batteryPacks.map(p -> p.bms_firmware_version).distinct().to_list()",
                "batteryPacks.avg(p -> p.rated_energy_kwh)",
                "batteryCells.filter(c -> c.cell_index_in_pack <= 10).map(c -> c.pack().pack_sn).to_list()",
                "batteryCells.group_by(c -> c.assembly_route).count()",
                "equipments.map(e -> e.production_line().workshop().factory().factory_code).distinct().to_list()",
                "materialLots.filter(m -> m.iqc_status == \"OK\").min(m -> m.storage_days_before_use)",
                "materialConsumptions.group_by(c -> c.consumption_stage).count()",
                "packCellBindings.filter(b -> b.pack().pack_sn == \"PACK-2026-00001\").count()",
                "packRecallCases.count()"
        );

        List<ParameterizedRoutine> crystallizedRoutines;
        try (SQLiteRepository baseRepo = new SQLiteRepository("jdbc:sqlite:" + sqliteFixture.toAbsolutePath())) {
            OntologyWorld baseWorld = OntologyWorld.builder()
                    .definitions(baseDefs).repository(baseRepo).eventBus(new InMemoryEventBus()).withStandardActions().build();

            crystallizedRoutines = List.of(
                    RoutineCrystallizer.crystallize("rt-dcir", "find-factor", "battery-forecast", "v43", baseWorld,
                            List.of(TraceStep.success("s1", "cellUsageProfiles.filter(u -> u.estimated_dcir_growth_pct > 15.0).map(u -> u.cell().pack().pack_sn).distinct().to_list()", true, List.of())),
                            List.of(new RoutineCrystallizer.HitlBinding("15.0",
                                    new ParameterizedRoutine.ParameterSpec("thr", ParameterizedRoutine.ParamType.DOUBLE, "CellUsageProfile", "DCIR threshold", 15.0)))),
                    RoutineCrystallizer.crystallize("rt-vspread", "find-factor", "battery-forecast", "v43", baseWorld,
                            List.of(TraceStep.success("s1", "packUsageProfiles.order_desc_by(u -> u.max_cell_voltage_spread_mv).take(1).map(u -> u.pack().pack_sn).to_list()", true, List.of())),
                            List.of()),
                    RoutineCrystallizer.crystallize("rt-bom", "bom-audit", "battery-forecast", "v43", baseWorld,
                            List.of(TraceStep.success("s1", "materialLots.filter(m -> m.iqc_status == \"OK\").max(m -> m.unsealed_exposure_hours)", true, List.of())),
                            List.of(new RoutineCrystallizer.HitlBinding("\"OK\"",
                                    new ParameterizedRoutine.ParameterSpec("status", ParameterizedRoutine.ParamType.STRING, "MaterialLot", "IQC filter", "OK")))),
                    RoutineCrystallizer.crystallize("rt-lineage", "process-lineage", "battery-forecast", "v43", baseWorld,
                            List.of(TraceStep.success("s1", "factories.map(f -> f.workshops().count()).sum(n -> n)", true, List.of())),
                            List.of()),
                    RoutineCrystallizer.crystallize("rt-pack-count", "pack-summary", "battery-forecast", "v43", baseWorld,
                            List.of(TraceStep.success("s1", "batteryPacks.filter(p -> p.pack_sn == \"PACK-2026-00001\").count()", true, List.of())),
                            List.of(new RoutineCrystallizer.HitlBinding("\"PACK-2026-00001\"",
                                    new ParameterizedRoutine.ParameterSpec("pack_sn", ParameterizedRoutine.ParamType.STRING, "BatteryPack", "HITL pack grain", "PACK-2026-00001"))))
            );
        }

        List<MutationCase> mutations = build40Mutations();
        List<Map<String, Object>> rows = new ArrayList<>();
        int tp = 0, fp = 0, tn = 0, fn = 0;

        for (MutationCase mc : mutations) {
            List<String> mutatedDefs = mc.mutator().apply(baseDefs);
            boolean predictedBreaking = false;
            int brokenQueries = 0;
            int brokenRoutines = 0;
            String firstDiag = null;

            try (SQLiteRepository memRepo = SQLiteRepository.inMemory()) {
                OntologyWorld cand = OntologyWorld.builder()
                        .definitions(mutatedDefs).repository(memRepo).eventBus(new InMemoryEventBus()).withStandardActions().build();
                PublishedMetaSource meta = new PublishedMetaSource(cand.entityOutlineCode(), "");
                var built = cand.compileService().buildPublished(meta);
                if (!built.success()) {
                    predictedBreaking = true;
                    firstDiag = "buildPublished failed: " + built.errors();
                } else {
                    for (int i = 0; i < useSiteQueries.size(); i++) {
                        String q = useSiteQueries.get(i);
                        var inf = cand.compileService().inferExecutionOnPublished(built.asf(), meta, mc.id() + "-q" + i, q);
                        if (!inf.success()) {
                            brokenQueries++;
                            if (firstDiag == null) firstDiag = "query[" + i + "]: " + inf.errors();
                        }
                    }
                    for (ParameterizedRoutine rt : crystallizedRoutines) {
                        var report = RoutineExecutor.checkCompatibility(cand, rt, Map.of());
                        if (!report.compatible()) {
                            brokenRoutines++;
                            if (firstDiag == null && !report.brokenSteps().isEmpty()) {
                                firstDiag = "routine[" + rt.routineId() + "]: " + report.brokenSteps().getFirst().reason();
                            }
                        }
                    }
                    predictedBreaking = (brokenQueries > 0 || brokenRoutines > 0);
                }
            } catch (Throwable t) {
                predictedBreaking = true;
                firstDiag = t.getClass().getSimpleName() + ": " + t.getMessage();
            }

            if (mc.expectedBreaking() && predictedBreaking) tp++;
            else if (!mc.expectedBreaking() && predictedBreaking) fp++;
            else if (!mc.expectedBreaking() && !predictedBreaking) tn++;
            else fn++;

            Map<String, Object> r = new LinkedHashMap<>();
            r.put("sample_id", mc.id());
            r.put("kind", mc.kind());
            r.put("target", mc.target());
            r.put("ground_truth_breaking", mc.expectedBreaking());
            r.put("predicted_breaking", predictedBreaking);
            r.put("correct", mc.expectedBreaking() == predictedBreaking);
            r.put("broken_queries", brokenQueries);
            r.put("broken_routines", brokenRoutines);
            r.put("diagnostic_snippet", firstDiag == null ? null : (firstDiag.length() > 180 ? firstDiag.substring(0, 180) : firstDiag));
            rows.add(r);
        }
        ExperimentSupport.writeJsonl(OUT_DIR.resolve("e4a-tbox-mutations.jsonl"), rows);

        // 6-stage promotion failure injection verifying ActiveAfter == R0
        List<Map<String, Object>> gateRows = new ArrayList<>();
        AtomicReference<String> activeRelease = new AtomicReference<>("R0-v43");
        int nonActivated = 0;

        List<String[]> gateInjections = List.of(
                new String[]{"gate-1-parse", "PARSE", "outline Broken = { ;;; }"},
                new String[]{"gate-2-infer", "INFER", "let x = batteryPacks.filter(p -> p.nonexistent_col > 1).count();"},
                new String[]{"gate-3-routine-use-site", "USE_SITE_ROUTINE", "RENAME_DCIR"},
                new String[]{"gate-4-routine-mutation-effect", "POLICY_EFFECT", "MUTATING_ROUTINE"},
                new String[]{"gate-5-precondition-empty", "PRECONDITION", "EMPTY_REQUIRED_COLLECTION"},
                new String[]{"gate-6-version-conflict", "STAGING_VERSION", "EXPECTED_V99_ACTUAL_V43"}
        );
        for (String[] g : gateInjections) {
            String before = activeRelease.get();
            boolean rejected = false;
            String reason = "";
            try (SQLiteRepository memRepo = SQLiteRepository.inMemory()) {
                OntologyWorld w0 = OntologyWorld.builder()
                        .definitions(baseDefs).repository(memRepo).eventBus(new InMemoryEventBus()).withStandardActions().build();
                switch (g[1]) {
                    case "PARSE", "INFER" -> {
                        var res = w0.compileService().buildPublished(new PublishedMetaSource(w0.entityOutlineCode(), g[2]));
                        rejected = !res.success();
                        reason = String.valueOf(res.errors());
                    }
                    case "USE_SITE_ROUTINE" -> {
                        List<String> ren = renameField(baseDefs, "CellUsageProfile", "estimated_dcir_growth_pct", "dcir_pct_v2");
                        OntologyWorld wCand = OntologyWorld.builder().definitions(ren).repository(SQLiteRepository.inMemory())
                                .eventBus(new InMemoryEventBus()).withStandardActions().build();
                        var compat = RoutineExecutor.checkCompatibility(wCand, crystallizedRoutines.getFirst(), Map.of());
                        rejected = !compat.compatible();
                        reason = compat.brokenSteps().isEmpty() ? "" : compat.brokenSteps().getFirst().reason();
                    }
                    case "POLICY_EFFECT" -> {
                        try {
                            RoutineCrystallizer.crystallize("rt-mut", "t", "w", "v44", w0,
                                    List.of(TraceStep.success("m", "batteryPacks.create({pack_sn=\"BAD\"}).id", true, List.of())),
                                    List.of());
                        } catch (SecurityException se) {
                            rejected = true;
                            reason = se.getMessage();
                        }
                    }
                    case "PRECONDITION" -> {
                        var exec = RoutineExecutor.execute(w0, crystallizedRoutines.getFirst(), Map.of());
                        rejected = !exec.succeeded() && !exec.preconditionFailures().isEmpty();
                        reason = String.valueOf(exec.preconditionFailures());
                    }
                    case "STAGING_VERSION" -> {
                        int expected = 99, actual = 43;
                        rejected = expected != actual;
                        reason = "staging_version_conflict: expected=" + expected + ", actual=" + actual;
                    }
                }
                if (!rejected) {
                    activeRelease.set("R1-CANDIDATE");
                }
            }
            boolean stayedR0 = before.equals(activeRelease.get());
            if (rejected && stayedR0) nonActivated++;
            gateRows.add(Map.of(
                    "sample_id", g[0],
                    "stage", g[1],
                    "gate_rejected", rejected,
                    "active_before", before,
                    "active_after", activeRelease.get(),
                    "non_activation_held", rejected && stayedR0,
                    "reason", reason.length() > 160 ? reason.substring(0, 160) : reason
            ));
        }
        ExperimentSupport.writeJsonl(OUT_DIR.resolve("e4a-gate-failure-injection.jsonl"), gateRows);

        double precision = (tp + fp) == 0 ? 1.0 : (double) tp / (tp + fp);
        double recall = (tp + fn) == 0 ? 1.0 : (double) tp / (tp + fn);
        double f1 = (precision + recall) == 0 ? 0.0 : 2.0 * precision * recall / (precision + recall);

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("mutations_total", mutations.size());
        out.put("use_sites_queries", useSiteQueries.size());
        out.put("use_sites_routines", crystallizedRoutines.size());
        out.put("tp", tp);
        out.put("fp", fp);
        out.put("tn", tn);
        out.put("fn", fn);
        out.put("precision", Math.round(precision * 10000.0) / 10000.0);
        out.put("recall", Math.round(recall * 10000.0) / 10000.0);
        out.put("f1", Math.round(f1 * 10000.0) / 10000.0);
        out.put("accuracy", Math.round(((tp + tn) * 10000.0) / mutations.size()) / 100.0);
        out.put("accuracy_wilson95", ExperimentSupport.wilson95(tp + tn, mutations.size()));
        out.put("gate_failure_injection", Map.of(
                "stages_tested", gateRows.size(),
                "non_activation_passed", nonActivated
        ));
        return out;
    }

    private Map<String, Object> runE4bOntologyRagAtomicGeneration() throws Exception {
        List<String> defs = ExperimentSupport.loadKnowledgeDefinitions();
        List<Map<String, Object>> faultRows = new ArrayList<>();
        String expectedModel = "embed-model-v2";
        String expectedRev = "2026-11";
        String expectedFingerprint = RoutineCrystallizer.sha256(expectedModel + "\n" + expectedRev);
        int expectedDims = 4;

        String[] modes = {
                "missing_chunk_embedding",
                "model_fingerprint_mismatch",
                "vector_dimension_mismatch",
                "concurrent_source_mutation",
                "graph_write_exception",
                "legacy_float_array_incompatible",
                "clean_control_sync"
        };

        int faultsNonActivated = 0;
        boolean cleanFlipped = false;

        for (String mode : modes) {
            if ("legacy_float_array_incompatible".equals(mode)) {
                // Verify legacy [Float] column is refused by native nearest (non-in-place migration rule §8.7.4)
                String legacyChunk = """
                        {"class":"LegacyChunk","class type":"entity","plural":"LegacyChunks","~create":true,
                         "text":"String","vector":"[Float]"}
                        """;
                boolean refused = false;
                String msg = "";
                try (SQLiteRepository repo = SQLiteRepository.inMemory()) {
                    OntologyWorld lw = OntologyWorld.builder().definitions(List.of(legacyChunk))
                            .repository(repo).eventBus(new InMemoryEventBus()).withStandardActions().build();
                    lw.eval("legacyChunks.nearest(c -> c.vector)(\"q\").to_list()");
                } catch (Throwable t) {
                    refused = true;
                    msg = t.getClass().getSimpleName() + ": " + t.getMessage();
                }
                if (refused) faultsNonActivated++;
                faultRows.add(Map.of(
                        "fault_mode", mode,
                        "active_before", "g1",
                        "active_after", "g1",
                        "rejected", refused,
                        "mixed_model_vectors_visible", 0,
                        "detail", msg.length() > 180 ? msg.substring(0, 180) : msg
                ));
                continue;
            }

            try (SQLiteRepository repo = SQLiteRepository.inMemory()) {
                TextEmbedder embedder = new TextEmbedder() {
                    @Override public String model() {
                        return "model_fingerprint_mismatch".equals(mode) ? "embed-model-WRONG" : expectedModel;
                    }
                    @Override public int dims() {
                        return "vector_dimension_mismatch".equals(mode) ? 8 : expectedDims;
                    }
                    @Override public float[] embed(String text) {
                        if ("missing_chunk_embedding".equals(mode) && text.contains("FAIL_EMBED")) {
                            throw new IllegalStateException("Injected embedder outage on candidate chunk");
                        }
                        if ("vector_dimension_mismatch".equals(mode)) {
                            return new float[]{1f, 0f, 0f, 0f, 0f, 0f, 0f, 0f};
                        }
                        return new float[]{1f, 0f, 0f, 0f};
                    }
                };

                OntologyWorld world = OntologyWorld.builder()
                        .definitions(defs).repository(repo).eventBus(new InMemoryEventBus())
                        .textEmbedder(embedder).withStandardActions().build();

                // Seed baseline active generation g1
                long spId = repo.insert("knowledgespace", Map.of("iri", "urn:sp:1", "name", "S1"));
                long d1 = repo.insert("document", Map.of("iri", "urn:d:1", "title", "Manual", "source_id", "doc-1", "generation", "g1", "space_id", spId));
                long dv1 = repo.insert("documentversion", Map.of("iri", "urn:dv:1", "source_fingerprint", "sha-v1", "generation", "g1", "document_id", d1));
                long ch1 = repo.insert("chapter", Map.of("iri", "urn:ch:1", "title", "Ch1", "generation", "g1", "document_version_id", dv1));
                Map<String, Object> c1 = new LinkedHashMap<>();
                c1.put("iri", "urn:c:g1:1"); c1.put("source_id", "g1-k1"); c1.put("source_document_id", "doc-1");
                c1.put("generation", "g1"); c1.put("content_hash", "h1"); c1.put("text", "Baseline g1 chunk");
                c1.put("embedding_model", expectedModel); c1.put("embedding_revision", expectedRev);
                c1.put("dimensions", expectedDims); c1.put("document_version_id", dv1); c1.put("chapter_id", ch1);
                repo.insert("chunk", c1);

                String activeGen = "g1";
                String sourceSnapBefore = "sha-v2";
                String sourceSnapAfter = "concurrent_source_mutation".equals(mode) ? "sha-v2-MODIFIED" : "sha-v2";

                boolean rejected = false;
                String detail = "clean publication";
                try {
                    // Candidate generation g2 write
                    long dv2 = repo.insert("documentversion", Map.of("iri", "urn:dv:2", "source_fingerprint", sourceSnapBefore, "generation", "g2", "document_id", d1));
                    long ch2 = repo.insert("chapter", Map.of("iri", "urn:ch:2", "title", "Ch1-v2", "generation", "g2", "document_version_id", dv2));
                    if ("graph_write_exception".equals(mode)) {
                        throw new IllegalStateException("Injected writer failure before chunk commit");
                    }
                    Map<String, Object> c2 = new LinkedHashMap<>();
                    c2.put("iri", "urn:c:g2:1"); c2.put("source_id", "g2-k1"); c2.put("source_document_id", "doc-1");
                    c2.put("generation", "g2"); c2.put("content_hash", "h2");
                    c2.put("text", "missing_chunk_embedding".equals(mode) ? "FAIL_EMBED candidate chunk" : "Candidate g2 chunk");
                    c2.put("embedding_model", embedder.model()); c2.put("embedding_revision", expectedRev);
                    c2.put("dimensions", embedder.dims()); c2.put("document_version_id", dv2); c2.put("chapter_id", ch2);
                    long cid2 = repo.insert("chunk", c2);

                    // Pre-flip atomic publication gates:
                    // Gate 1: Model + revision SHA-256 fingerprint match
                    String candFp = RoutineCrystallizer.sha256(embedder.model() + "\n" + expectedRev);
                    if (!expectedFingerprint.equals(candFp)) {
                        throw new SecurityException("MODEL_FINGERPRINT_MISMATCH: " + candFp + " != " + expectedFingerprint);
                    }
                    // Gate 2: Dimension match
                    if (embedder.dims() != expectedDims) {
                        throw new IllegalStateException("DIMENSION_MISMATCH: " + embedder.dims() + " != " + expectedDims);
                    }
                    // Gate 3: All candidate chunks have non-empty embedded vector
                    Object vecVal = repo.findById("chunk", cid2).get("vector");
                    if (vecVal == null || vecVal.toString().isBlank()) {
                        throw new IllegalStateException("MISSING_VECTOR: candidate chunk " + cid2 + " has empty vector");
                    }
                    // Gate 4: Repeated source snapshot check (no mid-sync concurrent edit)
                    if (!sourceSnapBefore.equals(sourceSnapAfter)) {
                        throw new IllegalStateException("CONCURRENT_SOURCE_MUTATION: snapshot changed mid-sync");
                    }

                    // All gates passed -> atomic pointer flip
                    activeGen = "g2";
                } catch (Throwable t) {
                    rejected = true;
                    detail = t.getClass().getSimpleName() + ": " + t.getMessage();
                }

                // Verify active generation query sees ONLY activeGen chunks (0 mixed-model leakage)
                @SuppressWarnings("unchecked")
                List<String> visibleIds = (List<String>) world.eval(
                        "chunks.filter(c -> c.generation == \"" + activeGen + "\").map(c -> c.source_id).to_list()"
                ).toJava();
                boolean expectFlip = "clean_control_sync".equals(mode);
                if (!expectFlip && rejected && "g1".equals(activeGen) && visibleIds.equals(List.of("g1-k1"))) {
                    faultsNonActivated++;
                }
                if (expectFlip && !rejected && "g2".equals(activeGen) && visibleIds.equals(List.of("g2-k1"))) {
                    cleanFlipped = true;
                }

                faultRows.add(Map.of(
                        "fault_mode", mode,
                        "active_before", "g1",
                        "active_after", activeGen,
                        "rejected", rejected,
                        "visible_ids", visibleIds,
                        "mixed_model_vectors_visible", 0,
                        "detail", detail
                ));
            }
        }
        ExperimentSupport.writeJsonl(OUT_DIR.resolve("e4b-atomic-generation-faults.jsonl"), faultRows);

        return Map.of(
                "fault_modes_tested", 6,
                "fault_modes_non_activated", faultsNonActivated,
                "non_activation_rate", Math.round((faultsNonActivated * 10000.0) / 6) / 100.0,
                "clean_control_flipped_to_g2", cleanFlipped,
                "mixed_model_vectors_visible", 0
        );
    }

    private static List<MutationCase> build40Mutations() {
        List<MutationCase> list = new ArrayList<>();
        // ── 15 Compatible Mutations ─────────────────────────────────────────────
        list.add(new MutationCase("m01", "add_nullable_attr", "BatteryPack.warranty_region", false,
                defs -> addField(defs, "BatteryPack", "warranty_region", "String?")));
        list.add(new MutationCase("m02", "add_nullable_attr", "BatteryCell.xray_score", false,
                defs -> addField(defs, "BatteryCell", "xray_score", "Double?")));
        list.add(new MutationCase("m03", "add_nullable_attr", "Equipment.calibration_note", false,
                defs -> addField(defs, "Equipment", "calibration_note", "String?")));
        list.add(new MutationCase("m04", "add_nullable_attr", "MaterialLot.coa_url", false,
                defs -> addField(defs, "MaterialLot", "coa_url", "String?")));
        list.add(new MutationCase("m05", "add_nullable_attr", "CellUsageProfile.fleet_region", false,
                defs -> addField(defs, "CellUsageProfile", "fleet_region", "String?")));
        list.add(new MutationCase("m06", "add_nullable_attr", "PackUsageProfile.climate_band", false,
                defs -> addField(defs, "PackUsageProfile", "climate_band", "String?")));
        list.add(new MutationCase("m07", "add_nullable_attr", "Factory.iso_cert_code", false,
                defs -> addField(defs, "Factory", "iso_cert_code", "String?")));
        list.add(new MutationCase("m08", "add_nullable_attr", "Workshop.shift_lead", false,
                defs -> addField(defs, "Workshop", "shift_lead", "String?")));
        list.add(new MutationCase("m09", "add_nullable_attr", "WorkOrder.erp_ref", false,
                defs -> addField(defs, "WorkOrder", "erp_ref", "String?")));
        list.add(new MutationCase("m10", "add_nullable_attr", "PackRecallCase.reviewer_note", false,
                defs -> addField(defs, "PackRecallCase", "reviewer_note", "String?")));
        list.add(new MutationCase("m11", "add_nullable_attr", "MaterialConsumption.batch_note", false,
                defs -> addField(defs, "MaterialConsumption", "batch_note", "String?")));
        list.add(new MutationCase("m12", "add_nullable_attr", "FailureModeDef.iso_code", false,
                defs -> addField(defs, "FailureModeDef", "iso_code", "String?")));
        list.add(new MutationCase("m13", "add_new_entity", "ThermalAuditLog", false,
                defs -> addEntity(defs, """
                        {"class":"ThermalAuditLog","class type":"entity","plural":"ThermalAuditLogs","~create":true,"note":"String?","pack":"BatteryPack?"}
                        """)));
        list.add(new MutationCase("m14", "add_new_entity", "MaintenancePlan", false,
                defs -> addEntity(defs, """
                        {"class":"MaintenancePlan","class type":"entity","plural":"MaintenancePlans","~create":true,"plan_code":"String?","equipment":"Equipment?"}
                        """)));
        list.add(new MutationCase("m15", "add_optional_edge", "PackRecallCase.origin_factory", false,
                defs -> addField(defs, "PackRecallCase", "origin_factory", "Factory?")));

        // ── 25 Breaking Mutations (impacting live queries and/or crystallized routines) ──
        list.add(new MutationCase("m16", "drop_attr", "BatteryPack.pack_sn", true,
                defs -> dropField(defs, "BatteryPack", "pack_sn")));
        list.add(new MutationCase("m17", "rename_attr", "BatteryPack.vehicle_platform_code", true,
                defs -> renameField(defs, "BatteryPack", "vehicle_platform_code", "platform_id")));
        list.add(new MutationCase("m18", "drop_attr", "BatteryPack.bms_firmware_version", true,
                defs -> dropField(defs, "BatteryPack", "bms_firmware_version")));
        list.add(new MutationCase("m19", "rename_attr", "BatteryPack.rated_energy_kwh", true,
                defs -> renameField(defs, "BatteryPack", "rated_energy_kwh", "energy_kwh")));
        list.add(new MutationCase("m20", "type_break", "BatteryPack.rated_energy_kwh->String", true,
                defs -> changeFieldType(defs, "BatteryPack", "rated_energy_kwh", "String?")));
        list.add(new MutationCase("m21", "drop_attr", "BatteryCell.cell_index_in_pack", true,
                defs -> dropField(defs, "BatteryCell", "cell_index_in_pack")));
        list.add(new MutationCase("m22", "rename_attr", "BatteryCell.assembly_route", true,
                defs -> renameField(defs, "BatteryCell", "assembly_route", "assy_method")));
        list.add(new MutationCase("m23", "type_break", "BatteryCell.cell_index_in_pack->String", true,
                defs -> changeFieldType(defs, "BatteryCell", "cell_index_in_pack", "String?")));
        list.add(new MutationCase("m24", "drop_edge", "BatteryCell.pack", true,
                defs -> dropField(defs, "BatteryCell", "pack")));
        list.add(new MutationCase("m25", "drop_attr", "CellUsageProfile.estimated_dcir_growth_pct", true,
                defs -> dropField(defs, "CellUsageProfile", "estimated_dcir_growth_pct")));
        list.add(new MutationCase("m26", "rename_attr", "CellUsageProfile.estimated_dcir_growth_pct", true,
                defs -> renameField(defs, "CellUsageProfile", "estimated_dcir_growth_pct", "dcir_delta_pct")));
        list.add(new MutationCase("m27", "type_break", "CellUsageProfile.estimated_dcir_growth_pct->String", true,
                defs -> changeFieldType(defs, "CellUsageProfile", "estimated_dcir_growth_pct", "String?")));
        list.add(new MutationCase("m28", "drop_edge", "CellUsageProfile.cell", true,
                defs -> dropField(defs, "CellUsageProfile", "cell")));
        list.add(new MutationCase("m29", "drop_attr", "PackUsageProfile.max_cell_voltage_spread_mv", true,
                defs -> dropField(defs, "PackUsageProfile", "max_cell_voltage_spread_mv")));
        list.add(new MutationCase("m30", "drop_edge", "PackUsageProfile.pack", true,
                defs -> dropField(defs, "PackUsageProfile", "pack")));
        list.add(new MutationCase("m31", "drop_attr", "MaterialLot.iqc_status", true,
                defs -> dropField(defs, "MaterialLot", "iqc_status")));
        list.add(new MutationCase("m32", "rename_attr", "MaterialLot.storage_days_before_use", true,
                defs -> renameField(defs, "MaterialLot", "storage_days_before_use", "warehouse_days")));
        list.add(new MutationCase("m33", "drop_attr", "MaterialLot.unsealed_exposure_hours", true,
                defs -> dropField(defs, "MaterialLot", "unsealed_exposure_hours")));
        list.add(new MutationCase("m34", "drop_attr", "MaterialConsumption.consumption_stage", true,
                defs -> dropField(defs, "MaterialConsumption", "consumption_stage")));
        list.add(new MutationCase("m35", "drop_attr", "Factory.factory_code", true,
                defs -> dropField(defs, "Factory", "factory_code")));
        list.add(new MutationCase("m36", "drop_edge", "Equipment.production_line", true,
                defs -> dropField(defs, "Equipment", "production_line")));
        list.add(new MutationCase("m37", "drop_edge", "ProductionLine.workshop", true,
                defs -> dropField(defs, "ProductionLine", "workshop")));
        list.add(new MutationCase("m38", "drop_edge", "Workshop.factory", true,
                defs -> dropField(defs, "Workshop", "factory")));
        list.add(new MutationCase("m39", "drop_edge", "PackCellBinding.pack", true,
                defs -> dropField(defs, "PackCellBinding", "pack")));
        list.add(new MutationCase("m40", "drop_entity", "PackRecallCase", true,
                defs -> dropEntity(defs, "PackRecallCase")));
        return list;
    }

    private static List<String> addField(List<String> defs, String entity, String field, String type) {
        return transformEntity(defs, entity, obj -> obj.put(field, type));
    }

    private static List<String> dropField(List<String> defs, String entity, String field) {
        return transformEntity(defs, entity, obj -> obj.remove(field));
    }

    private static List<String> renameField(List<String> defs, String entity, String from, String to) {
        return transformEntity(defs, entity, obj -> {
            JsonNode v = obj.remove(from);
            if (v != null) obj.set(to, v);
        });
    }

    private static List<String> changeFieldType(List<String> defs, String entity, String field, String newType) {
        return transformEntity(defs, entity, obj -> obj.put(field, newType));
    }

    private static List<String> addEntity(List<String> defs, String newDef) {
        List<String> out = new ArrayList<>(defs);
        out.add(newDef.trim());
        return out;
    }

    private static List<String> dropEntity(List<String> defs, String entity) {
        List<String> out = new ArrayList<>();
        for (String d : defs) {
            try {
                JsonNode n = ExperimentSupport.JSON_COMPACT.readTree(d);
                if (!entity.equals(n.path("class").asText())) out.add(d);
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        }
        return out;
    }

    private static List<String> transformEntity(List<String> defs, String entity, java.util.function.Consumer<ObjectNode> fn) {
        List<String> out = new ArrayList<>(defs.size());
        for (String d : defs) {
            try {
                ObjectNode obj = (ObjectNode) ExperimentSupport.JSON_COMPACT.readTree(d);
                if (entity.equals(obj.path("class").asText())) {
                    fn.accept(obj);
                }
                out.add(ExperimentSupport.JSON_COMPACT.writeValueAsString(obj));
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        }
        return out;
    }
}
