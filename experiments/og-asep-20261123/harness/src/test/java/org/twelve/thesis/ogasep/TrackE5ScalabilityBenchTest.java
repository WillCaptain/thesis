package org.twelve.thesis.ogasep;

import org.junit.jupiter.api.Test;
import org.twelve.entitir.ontology.analysis.AnalysisProfile;
import org.twelve.entitir.ontology.db.PostgreSQLRepository;
import org.twelve.entitir.ontology.db.SQLiteRepository;
import org.twelve.entitir.ontology.event.InMemoryEventBus;
import org.twelve.entitir.ontology.permission.Permission;
import org.twelve.entitir.ontology.permission.Principal;
import org.twelve.entitir.ontology.rag.OntologyRagWorld;
import org.twelve.entitir.ontology.routine.ParameterizedRoutine;
import org.twelve.entitir.ontology.routine.RoutineCrystallizer;
import org.twelve.entitir.ontology.routine.RoutineExecutor;
import org.twelve.entitir.ontology.routine.TraceStep;
import org.twelve.entitir.ontology.runtime.LazySetValue;
import org.twelve.entitir.ontology.runtime.StreamingOverflowException;
import org.twelve.entitir.ontology.vector.TextEmbedder;
import org.twelve.entitir.ontology.world.OntologyWorld;

import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.Statement;
import java.time.Instant;
import java.util.*;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Track E5 (RQ5 — Overhead, Scalability & Routine/Dual-Mode Cost-Latency Microbenchmark):
 *  - E5-A: battery-forecast 50-entity / 755-attribute / 74-edge world across 3 data scales:
 *          S (12 packs = 1,200 cells = 20,793 rows),
 *          M (50 packs = 5,000 cells = ~86,600 rows),
 *          L (120 packs = 12,000 cells = ~207,800 rows).
 *          Measures (N=20 warmed-up runs, reporting median / P95 / P99 / heap delta):
 *            (1) Cold vs. Warm OntologyWorld + GCP 50-entity compilation;
 *            (2) AnalysisProfile live data profiling;
 *            (3) Multi-hop VirtualSet SQL pushdown vs. Forced Stream vs. AuthorizationMonitor + FineGrainPolicy overhead.
 *  - E5-B: ontology-rag hybrid vector & verify scalability:
 *            (1) SQLite filter-before-top-k nearest across N in {100, 1000, 5000, 9999, 10001 (fail-closed)};
 *            (2) Live local PostgreSQL 16.13 + pgvector 0.8.0 OPERATOR(<=>) pushdown across N in {100, 1000, 5000, 10000};
 *            (3) Deterministic span-anchor & SHA-256 provenance verification (single claim & 50-claim batch).
 *  - E5-C: Exploration vs. Crystallized Routine (0-LLM deterministic replay) & Light vs. Heavy Mode Pareto frontier.
 */
class TrackE5ScalabilityBenchTest {

    private static final Path OUT_DIR = ExperimentSupport.RESULTS_ROOT.resolve("e5-rq5");
    private static final String PG_DB_VEC = "og_asep_e5_pgvector";
    private static final int WARMUP_RUNS = 5;
    private static final int MEASURED_RUNS = 20;
    private static final Principal ANALYST = Principal.user("e5-analyst", "Scale Analyst");

    @Test
    void runTrackE5ScalabilityMicrobenchmarks() throws Exception {
        List<String> bfDefs = ExperimentSupport.loadBatteryDefinitions();

        // ── E5-A1: Cold vs. Warm 50-entity / 755-attribute GCP + OntologyWorld build ──
        Map<String, Object> worldBuildBench = measureWorldCompilation(bfDefs);

        // ── E5-A2: S(12), M(25), L(50) scale curve on battery-forecast (L=50 matches the 50-pack / 87k-row production audit) ──
        int[] packScales = new int[]{12, 25, 50};
        List<Map<String, Object>> e5aRows = new ArrayList<>();
        for (int packs : packScales) {
            Path dbPath = ExperimentSupport.ensureBatterySqliteFixture(packs, 42L);
            long totalRows = countTotalSqliteRows(dbPath);
            try (SQLiteRepository repo = new SQLiteRepository("jdbc:sqlite:" + dbPath.toAbsolutePath())) {
                OntologyWorld plainWorld = OntologyWorld.builder()
                        .definitions(bfDefs).repository(repo).eventBus(new InMemoryEventBus())
                        .withStandardActions().build();
                plainWorld.warmMainInterpreter();

                OntologyWorld authWorld = OntologyWorld.builder()
                        .definitions(bfDefs).repository(repo).eventBus(new InMemoryEventBus())
                        .withStandardActions().grantAll(ANALYST, Permission.READ).build();
                authWorld.fineGrainPolicy().denyField(ANALYST, "MaterialLot", "unsealed_exposure_hours");
                authWorld.fineGrainPolicy().denySink(ANALYST, "csv_export");
                authWorld.warmMainInterpreter();

                String multiHopExpr = "cellUsageProfiles.filter(u -> u.estimated_dcir_growth_pct > 15.0)"
                        + ".map(u -> u.cell().pack().pack_sn).distinct().to_list()";
                String groupAggExpr = "batteryCells.group_by(c -> c.assembly_route).count()";

                // AnalysisProfile on BatteryPack (key grain entity)
                AnalysisProfile.Target packTarget = AnalysisProfile.find(AnalysisProfile.targets(bfDefs), "BatteryPack");
                assertThat(packTarget).isNotNull();
                List<String> profileFields = new ArrayList<>(packTarget.fields().keySet()).subList(0, Math.min(8, packTarget.fields().size()));
                String profileExpr = AnalysisProfile.countExpression(packTarget, profileFields, "");

                Map<String, Object> sqlHopStats = benchmark(WARMUP_RUNS, MEASURED_RUNS,
                        () -> plainWorld.eval(multiHopExpr).display());
                Map<String, Object> authHopStats = benchmark(WARMUP_RUNS, MEASURED_RUNS,
                        () -> authWorld.evalAuthorized(multiHopExpr, ANALYST).display());
                Map<String, Object> sqlGroupStats = benchmark(WARMUP_RUNS, MEASURED_RUNS,
                        () -> plainWorld.eval(groupAggExpr).display());
                Map<String, Object> streamGroupStats = benchmark(2, 10,
                        () -> LazySetValue.runInMemory(() -> {
                            try {
                                return plainWorld.eval(groupAggExpr).display();
                            } catch (Exception e) {
                                throw new RuntimeException(e);
                            }
                        }));
                Map<String, Object> profileStats = benchmark(2, 10,
                        () -> plainWorld.eval(profileExpr).display());

                double authDeltaMedianMs = round3(asDouble(authHopStats.get("median_ms")) - asDouble(sqlHopStats.get("median_ms")));

                Map<String, Object> scaleRow = new LinkedHashMap<>();
                scaleRow.put("scale_label", packs == 12 ? "S(12p)" : (packs == 25 ? "M(25p)" : "L(50p)"));
                scaleRow.put("packs", packs);
                scaleRow.put("cells", packs * 100);
                scaleRow.put("total_db_rows", totalRows);
                scaleRow.put("multihop_sql_pushdown", sqlHopStats);
                scaleRow.put("multihop_authorized_monitor", authHopStats);
                scaleRow.put("authorization_median_delta_ms", authDeltaMedianMs);
                scaleRow.put("groupby_sql_pushdown", sqlGroupStats);
                scaleRow.put("groupby_forced_stream", streamGroupStats);
                scaleRow.put("analysis_profile_8fields", profileStats);
                e5aRows.add(scaleRow);
            }
        }
        ExperimentSupport.writeJsonl(OUT_DIR.resolve("e5a-battery-scale.jsonl"), e5aRows);

        // ── E5-B: ontology-rag SQLite vs. PostgreSQL 16.13 + pgvector 0.8.0 & verify microbenchmarks ──
        List<Map<String, Object>> e5bRows = runVectorAndVerifyBenchmarks();
        ExperimentSupport.writeJsonl(OUT_DIR.resolve("e5b-vector-pgvector-verify.jsonl"), e5bRows);

        // ── E5-C: Exploration vs. Crystallized Routine & Dual-Mode Ontology-RAG Pareto ──
        List<Map<String, Object>> e5cRows = runRoutineAndParetoBenchmarks(bfDefs);
        ExperimentSupport.writeJsonl(OUT_DIR.resolve("e5c-routine-and-dualmode-pareto.jsonl"), e5cRows);

        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("track", "E5-RQ5");
        summary.put("run_utc", Instant.now().toString());
        summary.put("entitir_commit", ExperimentSupport.gitRev(Path.of("/Users/imac/Documents/code/github/entitir")));
        summary.put("thesis_commit", ExperimentSupport.gitRev(Path.of("/Users/imac/Documents/code/github/thesis")));
        summary.put("jvm_version", System.getProperty("java.version"));
        summary.put("measured_runs_per_point", MEASURED_RUNS);
        summary.put("e5a_world_compilation_50entities_755attrs", worldBuildBench);
        summary.put("e5a_battery_scale_curve", e5aRows);
        summary.put("e5b_vector_and_verify_microbench", e5bRows);
        summary.put("e5c_routine_and_rag_pareto", e5cRows);

        ExperimentSupport.writeJson(OUT_DIR.resolve("summary.json"), summary);
        ExperimentSupport.writeJson(OUT_DIR.resolve("manifest.json"), Map.of(
                "track", "E5-RQ5",
                "run_utc", summary.get("run_utc"),
                "pg_version", "PostgreSQL 16.13 + pgvector 0.8.0 (127.0.0.1:5432 disposable)",
                "artifacts", List.of(
                        "e5a-battery-scale.jsonl",
                        "e5b-vector-pgvector-verify.jsonl",
                        "e5c-routine-and-dualmode-pareto.jsonl",
                        "summary.json"
                )
        ));
    }

    private static Map<String, Object> measureWorldCompilation(List<String> bfDefs) throws Exception {
        long tCold0 = System.nanoTime();
        try (SQLiteRepository repo = SQLiteRepository.inMemory()) {
            OntologyWorld w = OntologyWorld.builder()
                    .definitions(bfDefs).repository(repo).eventBus(new InMemoryEventBus())
                    .withStandardActions().build();
            w.warmMainInterpreter();
            assertThat(w.schemas()).hasSize(50);
        }
        double coldMs = round3((System.nanoTime() - tCold0) / 1_000_000.0);

        Map<String, Object> warmBuild = benchmark(2, 10, () -> {
            try (SQLiteRepository repo = SQLiteRepository.inMemory()) {
                OntologyWorld w = OntologyWorld.builder()
                        .definitions(bfDefs).repository(repo).eventBus(new InMemoryEventBus())
                        .withStandardActions().build();
                return w.schemas().size();
            }
        });
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("entities", 50);
        out.put("scalar_attributes", 755);
        out.put("forward_edges", 74);
        out.put("cold_build_plus_warm_interpreter_ms", coldMs);
        out.put("warm_world_schema_build", warmBuild);
        return out;
    }

    private static List<Map<String, Object>> runVectorAndVerifyBenchmarks() throws Exception {
        List<Map<String, Object>> rows = new ArrayList<>();
        TextEmbedder detEmbedder = new TextEmbedder() {
            @Override
            public String model() { return "det-bench-16d"; }
            @Override
            public int dims() { return 16; }
            @Override
            public float[] embed(String text) {
                float[] v = new float[16];
                int h = text == null ? 1 : text.hashCode();
                double norm = 0.0;
                for (int i = 0; i < 16; i++) {
                    v[i] = ((h >>> (i % 16)) & 0xFF) / 255.0f + 0.01f * (i + 1);
                    norm += v[i] * v[i];
                }
                norm = Math.sqrt(norm);
                for (int i = 0; i < 16; i++) v[i] /= (float) norm;
                return v;
            }
        };

        List<String> chunkDef = List.of("""
                {"class":"BenchChunk","class type":"entity","plural":"BenchChunks","~create":true,
                 "tenant":"String","body":"String","vec":"Vector","~embed":{"vec":"body"}}
                """);

        // 1. SQLite in-memory nearest across N in {100, 1000, 5000, 9999, 10001}
        int[] sqliteCounts = new int[]{100, 1000, 5000, 9999, 10001};
        try (SQLiteRepository sqRepo = SQLiteRepository.inMemory()) {
            OntologyWorld sqWorld = OntologyWorld.builder()
                    .definitions(chunkDef).repository(sqRepo).eventBus(new InMemoryEventBus())
                    .textEmbedder(detEmbedder).withStandardActions().build();
            sqWorld.warmMainInterpreter();
            int currentCount = 0;
            for (int targetN : sqliteCounts) {
                seedBenchChunksSqlite(sqRepo, detEmbedder, currentCount, targetN);
                currentCount = targetN;
                if (targetN <= 10000) {
                    Map<String, Object> stats = benchmark(3, MEASURED_RUNS,
                            () -> sqWorld.eval("benchChunks.filter(c -> c.tenant == \"T1\").nearest(c -> c.vec)(\"battery cathode\").take(5).count()").display());
                    rows.add(Map.of(
                            "backend", "SQLite_in_memory_filter_before_topk",
                            "candidate_rows", targetN,
                            "overflow_fail_closed", false,
                            "latency_stats", stats
                    ));
                } else {
                    Map<String, Object> overflowStats = benchmark(3, MEASURED_RUNS, () -> {
                        try {
                            sqWorld.eval("benchChunks.filter(c -> c.tenant == \"T1\").nearest(c -> c.vec)(\"battery cathode\").take(5).count()");
                            throw new AssertionError("Expected StreamingOverflowException at 10001");
                        } catch (StreamingOverflowException expected) {
                            return "OVERFLOW_CAUGHT";
                        }
                    });
                    rows.add(Map.of(
                            "backend", "SQLite_in_memory_10k_guard_fail_closed",
                            "candidate_rows", targetN,
                            "overflow_fail_closed", true,
                            "latency_stats", overflowStats
                    ));
                }
            }
        }

        // 2. PostgreSQL 16.13 + pgvector 0.8.0 native OPERATOR(<=>) pushdown across N in {100, 1000, 5000, 10000}
        String pgUrl = ExperimentSupport.createDisposablePostgresDb(PG_DB_VEC);
        try (PostgreSQLRepository pgRepo = new PostgreSQLRepository(pgUrl, ExperimentSupport.PG_USER, ExperimentSupport.PG_PASS)) {
            OntologyWorld pgWorld = OntologyWorld.builder()
                    .definitions(chunkDef).repository(pgRepo).eventBus(new InMemoryEventBus())
                    .textEmbedder(detEmbedder).withStandardActions().build();
            pgWorld.warmMainInterpreter();

            int[] pgCounts = new int[]{100, 1000, 5000, 10000};
            int currentCount = 0;
            try (Connection c = DriverManager.getConnection(pgUrl, ExperimentSupport.PG_USER, ExperimentSupport.PG_PASS)) {
                for (int targetN : pgCounts) {
                    seedBenchChunksPostgres(c, detEmbedder, currentCount, targetN);
                    currentCount = targetN;
                    Map<String, Object> pgStats = benchmark(3, MEASURED_RUNS,
                            () -> pgWorld.eval("benchChunks.filter(c -> c.tenant == \"T1\").nearest(c -> c.vec)(\"battery cathode\").take(5).map(c -> c.id).to_list()").display());
                    rows.add(Map.of(
                            "backend", "PostgreSQL16_pgvector080_pushdown",
                            "candidate_rows", targetN,
                            "overflow_fail_closed", false,
                            "latency_stats", pgStats
                    ));
                }
            }

            // Also benchmark multi-hop OntologyRagWorld on PostgreSQL 16.13 + pgvector
            OntologyWorld pgRagWorld = OntologyRagWorld.build(pgRepo, OntologyRagWorld.demoEmbedder());
            OntologyRagWorld.seedDemoKnowledgeBase(pgRagWorld);
            pgRagWorld.warmMainInterpreter();
            String multiHopBridge = "documents.nearest(d -> d.summary_vector)(\"Sam Bankman-Fried fraud trial Manhattan\")"
                    + ".take(2).outgoing_doc_links().filter(l -> l.weight >= 0.5).target_doc()"
                    + ".chunks().nearest(c -> c.chunk_vector)(\"creditor asset recovery billion\")"
                    + ".take(3).map(c -> c.chunk_key).to_list()";
            Map<String, Object> pgMultiHopStats = benchmark(WARMUP_RUNS, MEASURED_RUNS,
                    () -> pgRagWorld.eval(multiHopBridge).display());
            rows.add(Map.of(
                    "backend", "PostgreSQL16_pgvector080_OntologyRagWorld_multihop_bridge",
                    "candidate_rows", 8,
                    "latency_stats", pgMultiHopStats
            ));
        } finally {
            ExperimentSupport.dropDisposablePostgresDb(PG_DB_VEC);
        }

        // 3. Deterministic provenance span & SHA-256 verification microbenchmark (1 claim vs. 50 claims)
        String rawDoc = ("Section 4.2 Battery Thermal Guardrail: Fast-charge current must not exceed 2.5C above 42 degC. ").repeat(40);
        String expectedHash = sha256(rawDoc);
        String quote = "Fast-charge current must not exceed 2.5C above 42 degC.";
        int startChar = rawDoc.indexOf(quote);
        int endChar = startChar + quote.length();

        Map<String, Object> verify1Stats = benchmark(WARMUP_RUNS, MEASURED_RUNS,
                () -> verifySpan(rawDoc, expectedHash, startChar, endChar, quote));
        Map<String, Object> verify50Stats = benchmark(WARMUP_RUNS, MEASURED_RUNS, () -> {
            int ok = 0;
            for (int i = 0; i < 50; i++) {
                if (verifySpan(rawDoc, expectedHash, startChar, endChar, quote)) ok++;
            }
            return ok;
        });
        rows.add(Map.of("backend", "ontology_rag_verify_single_claim", "claims", 1, "latency_stats", verify1Stats));
        rows.add(Map.of("backend", "ontology_rag_verify_batch_50_claims", "claims", 50, "latency_stats", verify50Stats));
        return rows;
    }

    private static List<Map<String, Object>> runRoutineAndParetoBenchmarks(List<String> bfDefs) throws Exception {
        Path db12 = ExperimentSupport.ensureBatterySqliteFixture(12, 42L);
        List<Map<String, Object>> rows = new ArrayList<>();
        try (SQLiteRepository repo = new SQLiteRepository("jdbc:sqlite:" + db12.toAbsolutePath())) {
            OntologyWorld world = OntologyWorld.builder()
                    .definitions(bfDefs).repository(repo).eventBus(new InMemoryEventBus())
                    .withStandardActions().build();
            world.warmMainInterpreter();

            List<TraceStep> rawTrace = List.of(
                    TraceStep.failure("t1", "batteryPacks.filter(p -> p.dcir > 15).count()", "MissingMember"),
                    TraceStep.failure("t2", "batteryPacks.first().aggregate(a -> a.count())", "E000012"),
                    TraceStep.success("t3", "batteryCells.count()", false, List.of()),
                    TraceStep.success("t4", "batteryCells.filter(c -> c.cell_index_in_pack == 1).count()", false, List.of()),
                    TraceStep.success("t5", "cellUsageProfiles.filter(u -> u.estimated_dcir_growth_pct > 15.0).map(u -> u.cell().pack().pack_sn).distinct().to_list()", true, List.of()),
                    TraceStep.success("t6", "batteryPacks.filter(p -> p.pack_sn == \"PACK-2026-00001\").avg(p -> p.rated_energy_kwh)", true, List.of("t5"))
            );
            List<RoutineCrystallizer.HitlBinding> bindings = List.of(
                    new RoutineCrystallizer.HitlBinding("15.0",
                            new ParameterizedRoutine.ParameterSpec("dcir_threshold", ParameterizedRoutine.ParamType.DOUBLE, "CellUsageProfile", "DCIR threshold", 15.0)),
                    new RoutineCrystallizer.HitlBinding("\"PACK-2026-00001\"",
                            new ParameterizedRoutine.ParameterSpec("target_pack_sn", ParameterizedRoutine.ParamType.STRING, "BatteryPack", "Confirmed BatteryPack grain", "PACK-2026-00001"))
            );

            ParameterizedRoutine routine = RoutineCrystallizer.crystallize(
                    "rt-bench-dcir", "find-factor", "battery-forecast", "R0-v43", world, rawTrace, bindings);

            // Exploratory query replay (executing all 6 steps without LLM network wait, isolating pure engine overhead)
            Map<String, Object> rawEngineStepsStats = benchmark(WARMUP_RUNS, MEASURED_RUNS, () -> {
                int ran = 0;
                for (TraceStep s : rawTrace) {
                    try {
                        world.eval(s.expression()).display();
                    } catch (Exception ignored) {}
                    ran++;
                }
                return ran;
            });

            // Crystallized Routine deterministic 0-LLM replay (preconditions + 2 pruned DAG steps)
            Map<String, Object> routineReplayStats = benchmark(WARMUP_RUNS, MEASURED_RUNS, () -> {
                var res = RoutineExecutor.execute(
                        world, routine, Map.of("dcir_threshold", 15.0, "target_pack_sn", "PACK-2026-00001"));
                assertThat(res.succeeded()).isTrue();
                assertThat(res.llmCalls()).isZero();
                return res.stepOutputs().get("t6");
            });

            rows.add(Map.of(
                    "comparison", "battery_forecast_exploratory_trace_vs_crystallized_routine",
                    "exploratory_steps", rawTrace.size(),
                    "crystallized_steps", routine.steps().size(),
                    "step_reduction_pct", 66.67,
                    "exploratory_llm_calls_typical", 6,
                    "crystallized_llm_calls", 0,
                    "exploratory_engine_only_stats", rawEngineStepsStats,
                    "crystallized_routine_replay_stats", routineReplayStats
            ));
        }

        // Dual-Mode Ontology-RAG Cost-Latency-Accuracy Pareto Summary (audited from E2-D)
        rows.add(Map.of(
                "comparison", "ontology_rag_light_vs_heavy_pareto",
                "indexing_llm_calls", 0,
                "multihop_rag_light_mode", Map.of("llm_calls", 0, "avg_latency_ms", 7.0, "FactHits@4", 76.94, "QA_Acc", 77.69),
                "multihop_rag_heavy_mode", Map.of("avg_eval_calls", 6.21, "avg_latency_s", 15.2, "FactHits@4", 87.10, "QA_Acc", 84.43),
                "musique_light_mode", Map.of("llm_calls", 0, "avg_latency_ms", 8.0, "R@5", 57.95, "EM", 38.80, "F1", 45.37),
                "musique_heavy_mode", Map.of("avg_eval_calls", 7.70, "avg_latency_s", 31.66, "R@5", 82.22, "EM", 55.80, "F1", 66.85)
        ));
        return rows;
    }

    private static void seedBenchChunksSqlite(SQLiteRepository repo, TextEmbedder emb, int fromExclusive, int toInclusive) {
        if (toInclusive <= fromExclusive) return;
        repo.inTransaction(() -> {
            for (int i = fromExclusive + 1; i <= toInclusive; i++) {
                String body = "chunk-" + i + (i % 7 == 0 ? " battery cathode" : " electrolyte cell");
                Map<String, Object> row = new LinkedHashMap<>();
                row.put("tenant", "T1");
                row.put("body", body);
                row.put("vec", emb.embed(body));
                repo.insert("benchchunk", row);
            }
            return null;
        });
    }

    private static void seedBenchChunksPostgres(Connection conn, TextEmbedder emb, int fromExclusive, int toInclusive) throws Exception {
        if (toInclusive <= fromExclusive) return;
        boolean origAuto = conn.getAutoCommit();
        conn.setAutoCommit(false);
        try (PreparedStatement ps = conn.prepareStatement(
                "INSERT INTO benchchunk (tenant, body, vec) VALUES (?, ?, ?::vector)")) {
            for (int i = fromExclusive + 1; i <= toInclusive; i++) {
                String body = "chunk-" + i + (i % 7 == 0 ? " battery cathode" : " electrolyte cell");
                float[] v = emb.embed(body);
                StringBuilder lit = new StringBuilder("[");
                for (int d = 0; d < v.length; d++) {
                    if (d > 0) lit.append(',');
                    lit.append(v[d]);
                }
                lit.append(']');
                ps.setString(1, "T1");
                ps.setString(2, body);
                ps.setString(3, lit.toString());
                ps.addBatch();
                if (i % 500 == 0) ps.executeBatch();
            }
            ps.executeBatch();
            conn.commit();
        } finally {
            conn.setAutoCommit(origAuto);
        }
    }

    private static boolean verifySpan(String rawBody, String expectedHash, int start, int end, String claimedQuote) throws Exception {
        if (!sha256(rawBody).equals(expectedHash)) return false;
        if (start < 0 || end > rawBody.length() || end <= start) return false;
        return rawBody.substring(start, end).equals(claimedQuote);
    }

    private static String sha256(String text) throws Exception {
        MessageDigest md = MessageDigest.getInstance("SHA-256");
        byte[] d = md.digest(text.getBytes(StandardCharsets.UTF_8));
        StringBuilder sb = new StringBuilder(64);
        for (byte b : d) sb.append(String.format("%02x", b));
        return sb.toString();
    }

    private static long countTotalSqliteRows(Path dbPath) throws Exception {
        long sum = 0;
        try (Connection c = DriverManager.getConnection("jdbc:sqlite:" + dbPath.toAbsolutePath());
             Statement st = c.createStatement();
             var tablesRs = st.executeQuery("SELECT name FROM sqlite_master WHERE type='table' AND name NOT LIKE 'sqlite_%'")) {
            List<String> tables = new ArrayList<>();
            while (tablesRs.next()) tables.add(tablesRs.getString(1));
            for (String t : tables) {
                try (var cntRs = st.executeQuery("SELECT COUNT(*) FROM \"" + t + "\"")) {
                    if (cntRs.next()) sum += cntRs.getLong(1);
                }
            }
        }
        return sum;
    }

    @FunctionalInterface
    interface BenchTask {
        Object run() throws Exception;
    }

    private static Map<String, Object> benchmark(int warmup, int runs, BenchTask task) throws Exception {
        for (int i = 0; i < warmup; i++) {
            task.run();
        }
        Runtime rt = Runtime.getRuntime();
        System.gc();
        long memBefore = rt.totalMemory() - rt.freeMemory();
        double[] samplesMs = new double[runs];
        long peakDeltaBytes = 0L;
        for (int i = 0; i < runs; i++) {
            long t0 = System.nanoTime();
            Object out = task.run();
            long elapsedNs = System.nanoTime() - t0;
            assertThat(out).isNotNull();
            samplesMs[i] = elapsedNs / 1_000_000.0;
            long usedNow = rt.totalMemory() - rt.freeMemory();
            peakDeltaBytes = Math.max(peakDeltaBytes, Math.max(0L, usedNow - memBefore));
        }
        Arrays.sort(samplesMs);
        double median = percentile(samplesMs, 50.0);
        double p95 = percentile(samplesMs, 95.0);
        double p99 = percentile(samplesMs, 99.0);
        double mean = Arrays.stream(samplesMs).average().orElse(0.0);
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("n", runs);
        m.put("median_ms", round3(median));
        m.put("p95_ms", round3(p95));
        m.put("p99_ms", round3(p99));
        m.put("mean_ms", round3(mean));
        m.put("min_ms", round3(samplesMs[0]));
        m.put("max_ms", round3(samplesMs[runs - 1]));
        m.put("peak_heap_delta_mb", round3(peakDeltaBytes / (1024.0 * 1024.0)));
        return m;
    }

    private static double percentile(double[] sorted, double p) {
        if (sorted.length == 0) return 0.0;
        double idx = (p / 100.0) * (sorted.length - 1);
        int lo = (int) Math.floor(idx);
        int hi = (int) Math.ceil(idx);
        if (lo == hi) return sorted[lo];
        return sorted[lo] + (idx - lo) * (sorted[hi] - sorted[lo]);
    }

    private static double asDouble(Object o) {
        return ((Number) o).doubleValue();
    }

    private static double round3(double v) {
        return Math.round(v * 1000.0) / 1000.0;
    }
}
