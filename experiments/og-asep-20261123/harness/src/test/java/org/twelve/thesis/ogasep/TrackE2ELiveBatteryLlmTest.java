package org.twelve.thesis.ogasep;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.junit.jupiter.api.Test;
import org.twelve.entitir.ontology.compile.PublishedMetaSource;
import org.twelve.entitir.ontology.db.SQLiteRepository;
import org.twelve.entitir.ontology.event.InMemoryEventBus;
import org.twelve.entitir.ontology.schema.EdgeInfo;
import org.twelve.entitir.ontology.schema.EntitySchema;
import org.twelve.entitir.ontology.schema.ReverseEdgeInfo;
import org.twelve.entitir.ontology.schema.SystemFields;
import org.twelve.entitir.ontology.world.OntologyWorld;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicLong;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Strengthening Suite S1 (GCP-Centric Track E2-E + Track E4-C):
 *
 *  Part A (Track E2-E — Symmetric 6-Arm Live Dual-LLM Benchmark on 50-Entity, 755-Attribute battery-forecast):
 *    Tests how GCP's receiver-preserving VirtualSet (`future-this` + call-site projection + pre-I/O diagnostics +
 *    two-valued nullable lowering) compares against Direct Raw SQL under 100% symmetric conditions (both with and
 *    without AnalysisProfile!) across 40 enterprise analytical queries (10 per category):
 *      (1) MultiFanout_Chasm_Trap (10): multi-branch 1:N x 1:M predicates & aggregations where naive SQL JOINs
 *          silently multiply counts/sums (`Chasm Trap`), while GCP preserves the parent entity receiver `p`.
 *      (2) Deep_MultiHop_DualFK (10): 3-to-8 hop cross-domain lineage & dual-FK disambiguation (`cathode_notched`
 *          vs `anode_notched`, `bake_equipment` vs `fill_equipment`).
 *      (3) Nullable_Semantics_Ordering (10): partial/all-null inequality (`!=`) and ascending nullable ordering
 *          (`NULLS LAST`) where SQL three-valued logic & SQLite NULLS FIRST silently distort answers.
 *      (4) EmptyTable_Sibling_Trap (10): 0-row sibling tables vs populated operational tables, evaluated
 *          symmetrically when BOTH VirtualSet (Arm 3) and Raw SQL (Arm 6) receive identical AnalysisProfile!
 *
 *    6 Symmetric Controlled Arms (evaluated on claude-sonnet-5-5 and claude-haiku-5-5, temperature=0.0):
 *      - Arm 1: VS_1Shot_NoProfile
 *      - Arm 2: VS_GCPRepair_NoProfile (<=3 rounds pre-I/O GCP static constraint diagnostics, 0 DB I/O on errors)
 *      - Arm 3: OG_ASEP_VS_WithProfile (<=3 rounds AnalysisProfile + pre-I/O GCP diagnostics)
 *      - Arm 4: RawSQL_1Shot_NoProfile
 *      - Arm 5: RawSQL_SQLiteRepair_NoProfile (<=3 rounds JDBC SQLException feedback)
 *      - Arm 6: RawSQL_SQLiteRepair_WithProfile (<=3 rounds IDENTICAL AnalysisProfile + JDBC SQLException feedback)
 *
 *  Part B (Track E4-C — Live Dual-LLM Downstream Use-Site Migration under 20 Non-Trivial Breaking T-Box Evolutions):
 *    Evaluates Blind Schema-Only 1-Shot vs. GCP Use-Site Diagnostic Pre-I/O Repair across 20 breaking evolutions
 *    (shortcut-edge removal forcing multi-hop chaining, Int->String type-constraint shifts, dual-FK mid-chain
 *    renames, and nested receiver refactorings), verified by BOTH static compilation AND actual execution equivalence
 *    (`EX`) on migrated 41,586-row SQLite snapshots!
 */
class TrackE2ELiveBatteryLlmTest {

    private static final Path OUT_DIR = ExperimentSupport.RESULTS_ROOT.resolve("s1-live-battery-llm");
    private static final AtomicLong RUN_SEQ = new AtomicLong(1L);
    private static final int SYMMETRIC_MAX_TOKENS = 1024;
    private static final Pattern ENUM_DECL_RE = Pattern.compile(
            "outline\\s+([A-Za-z_][A-Za-z0-9_]*)\\s*=\\s*([A-Z][A-Za-z0-9_]*(?:\\s*\\|\\s*[A-Z][A-Za-z0-9_]*)*)\\s*;");

    record StaticCheckOutcome(boolean success, String diagnostics) {}

    private static StaticCheckOutcome checkVirtualSetPreIo(
            OntologyWorld world,
            org.twelve.gcp.ast.ASF pubAsf,
            PublishedMetaSource pubMeta,
            String prefix,
            String expr
    ) {
        String runId = prefix + "_" + RUN_SEQ.getAndIncrement();
        synchronized (pubAsf) {
            var res = world.compileService().inferExecutionOnPublished(pubAsf, pubMeta, runId, expr);
            try {
                boolean ok = res.success();
                String err = ok ? null : res.errors().toString();
                return new StaticCheckOutcome(ok, err);
            } finally {
                res.release();
            }
        }
    }

    record AnalyticalTask(
            String id,
            String category,
            String question,
            String goldVirtualSet,
            String goldSql,
            String compareMode
    ) {}

    @FunctionalInterface
    interface SqlMigrator {
        void migrate(Connection conn) throws Exception;
    }

    record BreakingRepairTask(
            String id,
            String mutationKind,
            String changelogNote,
            String brokenExpr,
            String compareMode,
            java.util.function.Function<List<String>, List<String>> mutator,
            SqlMigrator sqlMigrator,
            String referenceFixedExpr
    ) {}

    @Test
    void runSuiteS1LiveBatteryQueryAndEvolutionRepair() throws Exception {
        Files.createDirectories(OUT_DIR);
        Path sqliteDb = ExperimentSupport.ensureBatterySqliteFixture(12, 42L);
        List<String> baseDefs = ExperimentSupport.loadBatteryDefinitions();
        LiveLlmClient llm = new LiveLlmClient();

        Map<String, Long> tableRowCounts = querySqliteRowCounts(sqliteDb);
        String sqlDdlNoProfile = buildSqlDdlSummary(sqliteDb, null);
        String sqlDdlWithProfile = buildSqlDdlSummary(sqliteDb, tableRowCounts);

        List<AnalyticalTask> tasks = build40Tasks();
        assertThat(tasks).hasSize(40);

        Map<String, Object> goldByTask = new LinkedHashMap<>();

        try (SQLiteRepository repo = new SQLiteRepository("jdbc:sqlite:" + sqliteDb.toAbsolutePath());
             Connection jdbc = DriverManager.getConnection("jdbc:sqlite:" + sqliteDb.toAbsolutePath())) {

            OntologyWorld world = OntologyWorld.builder()
                    .definitions(baseDefs)
                    .repository(repo)
                    .eventBus(new InMemoryEventBus())
                    .withStandardActions()
                    .build();

            String vsSchemaNoProfile = buildOutlineWorldPromptSchema(world, null);
            String vsSchemaWithProfile = buildOutlineWorldPromptSchema(world, tableRowCounts);

            PublishedMetaSource pubMeta = new PublishedMetaSource(world.entityOutlineCode(), "");
            var pubBuilt = world.compileService().buildPublished(pubMeta);
            assertThat(pubBuilt.success()).isTrue();

            // Ground-truth preflight: all 40 tasks' gold VirtualSet must pass BOTH pre-I/O GCP check AND match gold SQL 100%!
            for (AnalyticalTask t : tasks) {
                StaticCheckOutcome sc = checkVirtualSetPreIo(world, pubBuilt.asf(), pubMeta, "preflight_" + t.id(), t.goldVirtualSet());
                assertThat(sc.success())
                        .as("Gold VS failed pre-I/O GCP static check on " + t.id() + ": " + sc.diagnostics())
                        .isTrue();
                Object vsVal = world.eval(t.goldVirtualSet()).toJava();
                Object sqlVal = ExperimentSupport.runReferenceSql(jdbc, t.goldSql(), t.compareMode());
                boolean eq = ExperimentSupport.valuesEquivalent(vsVal, sqlVal, t.compareMode());
                assertThat(eq)
                        .as("Gold VS vs SQL mismatch on " + t.id() + ": vs=" + vsVal + " sql=" + sqlVal)
                        .isTrue();
                goldByTask.put(t.id(), sqlVal);
            }

            // Preflight Part B (all 20 breaking evolution tasks verified before LLM calls!)
            List<BreakingRepairTask> repairTasks = build20BreakingRepairTasks();
            assertThat(repairTasks).hasSize(20);
            preflightPartBTasks(repairTasks, baseDefs, sqliteDb);

            List<String> models = List.of(LiveLlmClient.MODEL_SONNET, LiveLlmClient.MODEL_HAIKU);
            List<Map<String, Object>> partARows = Collections.synchronizedList(new ArrayList<>());
            Map<String, Object> partASummaryByModel = new LinkedHashMap<>();

            for (String model : models) {
                ExecutorService pool = Executors.newFixedThreadPool(6);
                List<Future<Map<String, Object>>> futures = new ArrayList<>();

                for (AnalyticalTask task : tasks) {
                    futures.add(pool.submit(() -> evaluateOneTaskAcross6Arms(
                            llm, model, task, goldByTask.get(task.id()),
                            world, pubBuilt.asf(), pubMeta, sqliteDb,
                            vsSchemaNoProfile, vsSchemaWithProfile,
                            sqlDdlNoProfile, sqlDdlWithProfile
                    )));
                }
                pool.shutdown();
                assertThat(pool.awaitTermination(25, TimeUnit.MINUTES)).isTrue();

                List<Map<String, Object>> modelRows = new ArrayList<>();
                for (Future<Map<String, Object>> f : futures) {
                    Map<String, Object> r = f.get();
                    modelRows.add(r);
                    partARows.add(r);
                }
                modelRows.sort(Comparator.comparing(r -> String.valueOf(r.get("task_id"))));
                partASummaryByModel.put(model, aggregatePartAMetrics(modelRows));
            }

            partARows.sort(Comparator.comparing((Map<String, Object> r) -> String.valueOf(r.get("model")))
                    .thenComparing(r -> String.valueOf(r.get("task_id"))));
            ExperimentSupport.writeJsonl(OUT_DIR.resolve("e2e-live-battery-nl-queries.jsonl"), partARows);

            // ── Part B (Track E4-C): Live LLM Downstream Repair under 20 Breaking T-Box Evolutions ──
            Map<String, Object> partBSummary = runPartBBreakingEvolutionRepair(llm, repairTasks, baseDefs, sqliteDb);

            Map<String, Object> summary = new LinkedHashMap<>();
            summary.put("suite", "S1 (GCP-Centric Track E2-E 6-Arm Symmetric 50-Entity NL Querying + Track E4-C Execution-Verified Evolution Repair)");
            summary.put("run_utc", Instant.now().toString());
            summary.put("world", "battery-forecast (50 entities, 755 attributes, 74 forward + 74 reverse edges, 41 populated + 9 empty tables on seed 42)");
            summary.put("entitir_commit", ExperimentSupport.gitRev(Path.of("/Users/imac/Documents/code/github/entitir")));
            summary.put("thesis_commit", ExperimentSupport.gitRev(Path.of("/Users/imac/Documents/code/github/thesis")));
            summary.put("e2e_live_nl_query_benchmark", Map.of(
                    "n_tasks_per_model", tasks.size(),
                    "n_symmetric_arms", 6,
                    "categories", Map.of(
                            "MultiFanout_Chasm_Trap", 10,
                            "Deep_MultiHop_DualFK", 10,
                            "Nullable_Semantics_Ordering", 10,
                            "EmptyTable_Sibling_Trap", 10
                    ),
                    "models", partASummaryByModel
            ));
            summary.put("e4c_live_breaking_evolution_repair", partBSummary);

            ExperimentSupport.writeJson(OUT_DIR.resolve("summary.json"), summary);

            Map<String, String> artifactSha = new LinkedHashMap<>();
            for (String fn : List.of("e2e-live-battery-nl-queries.jsonl", "e4c-live-breaking-repair.jsonl", "summary.json")) {
                Path p = OUT_DIR.resolve(fn);
                artifactSha.put(fn, LiveLlmClient.sha256Hex(Files.readAllBytes(p)));
            }
            ExperimentSupport.writeJson(OUT_DIR.resolve("manifest.json"), Map.of(
                    "suite", "S1",
                    "run_utc", summary.get("run_utc"),
                    "artifacts_sha256", artifactSha
            ));
        }
    }

    private Map<String, Object> evaluateOneTaskAcross6Arms(
            LiveLlmClient llm,
            String model,
            AnalyticalTask task,
            Object goldVal,
            OntologyWorld world,
            org.twelve.gcp.ast.ASF pubAsf,
            PublishedMetaSource pubMeta,
            Path sqliteDb,
            String vsSchemaNoProfile,
            String vsSchemaWithProfile,
            String sqlDdlNoProfile,
            String sqlDdlWithProfile
    ) throws Exception {
        // Arm 1 & Arm 2: VirtualSet WITHOUT AnalysisProfile (1-shot & <=3 rounds GCP Pre-I/O Repair)
        ArmRun noProfileVs = runVirtualSetLoop(llm, model, task, goldVal, world, pubAsf, pubMeta, vsSchemaNoProfile, false);
        // Arm 3: OG-ASEP VirtualSet WITH AnalysisProfile + <=3 rounds GCP Pre-I/O Repair
        ArmRun ogProfileVs = runVirtualSetLoop(llm, model, task, goldVal, world, pubAsf, pubMeta, vsSchemaWithProfile, true);
        // Arm 4 & Arm 5: Raw SQL WITHOUT AnalysisProfile (1-shot & <=3 rounds SQLite Runtime Error Repair)
        SqlArmRun rawSqlNoProf = runRawSqlLoop(llm, model, task, goldVal, sqliteDb, sqlDdlNoProfile, false);
        // Arm 6: Raw SQL WITH IDENTICAL AnalysisProfile + <=3 rounds SQLite Runtime Error Repair
        SqlArmRun rawSqlWithProf = runRawSqlLoop(llm, model, task, goldVal, sqliteDb, sqlDdlWithProfile, true);

        Map<String, Object> row = new LinkedHashMap<>();
        row.put("model", model);
        row.put("task_id", task.id());
        row.put("category", task.category());
        row.put("question", task.question());
        row.put("compare_mode", task.compareMode());
        row.put("gold_value", String.valueOf(goldVal));

        row.put("vs_1shot_no_profile_compile_ok", noProfileVs.turn1CompileOk);
        row.put("vs_1shot_no_profile_ex_ok", noProfileVs.turn1ExOk);
        row.put("vs_1shot_no_profile_silent_wrong", noProfileVs.turn1CompileOk && !noProfileVs.turn1ExOk);
        row.put("vs_1shot_no_profile_expr", noProfileVs.turn1Expr);

        row.put("vs_repair_no_profile_compile_ok", noProfileVs.finalCompileOk);
        row.put("vs_repair_no_profile_ex_ok", noProfileVs.finalExOk);
        row.put("vs_repair_no_profile_silent_wrong", noProfileVs.finalCompileOk && !noProfileVs.finalExOk);
        row.put("vs_repair_no_profile_rounds", noProfileVs.roundsUsed);
        row.put("vs_repair_no_profile_expr", noProfileVs.finalExpr);

        row.put("og_asep_1shot_compile_ok", ogProfileVs.turn1CompileOk);
        row.put("og_asep_1shot_ex_ok", ogProfileVs.turn1ExOk);
        row.put("og_asep_final_compile_ok", ogProfileVs.finalCompileOk);
        row.put("og_asep_final_ex_ok", ogProfileVs.finalExOk);
        row.put("og_asep_silent_wrong", ogProfileVs.finalCompileOk && !ogProfileVs.finalExOk);
        row.put("og_asep_rounds", ogProfileVs.roundsUsed);
        row.put("og_asep_final_expr", ogProfileVs.finalExpr);
        row.put("og_asep_prompt_sha256_r1", ogProfileVs.r1Sha);

        row.put("sql_1shot_no_profile_exec_ok", rawSqlNoProf.turn1ExecOk);
        row.put("sql_1shot_no_profile_ex_ok", rawSqlNoProf.turn1ExOk);
        row.put("sql_1shot_no_profile_silent_wrong", rawSqlNoProf.turn1ExecOk && !rawSqlNoProf.turn1ExOk);
        row.put("sql_1shot_no_profile_query", rawSqlNoProf.turn1Sql);

        row.put("sql_repair_no_profile_exec_ok", rawSqlNoProf.finalExecOk);
        row.put("sql_repair_no_profile_ex_ok", rawSqlNoProf.finalExOk);
        row.put("sql_repair_no_profile_silent_wrong", rawSqlNoProf.finalExecOk && !rawSqlNoProf.finalExOk);
        row.put("sql_repair_no_profile_rounds", rawSqlNoProf.roundsUsed);
        row.put("sql_repair_no_profile_query", rawSqlNoProf.finalSql);

        row.put("sql_1shot_with_profile_exec_ok", rawSqlWithProf.turn1ExecOk);
        row.put("sql_1shot_with_profile_ex_ok", rawSqlWithProf.turn1ExOk);
        row.put("sql_repair_with_profile_exec_ok", rawSqlWithProf.finalExecOk);
        row.put("sql_repair_with_profile_ex_ok", rawSqlWithProf.finalExOk);
        row.put("sql_repair_with_profile_silent_wrong", rawSqlWithProf.finalExecOk && !rawSqlWithProf.finalExOk);
        row.put("sql_repair_with_profile_rounds", rawSqlWithProf.roundsUsed);
        row.put("sql_repair_with_profile_query", rawSqlWithProf.finalSql);
        row.put("sql_with_profile_prompt_sha256_r1", rawSqlWithProf.r1Sha);
        return row;
    }

    private record ArmRun(
            boolean turn1CompileOk, boolean turn1ExOk, String turn1Expr,
            boolean finalCompileOk, boolean finalExOk, String finalExpr,
            int roundsUsed, String r1Sha
    ) {}

    private record SqlArmRun(
            boolean turn1ExecOk, boolean turn1ExOk, String turn1Sql,
            boolean finalExecOk, boolean finalExOk, String finalSql,
            int roundsUsed, String r1Sha
    ) {}

    private ArmRun runVirtualSetLoop(
            LiveLlmClient llm,
            String model,
            AnalyticalTask task,
            Object goldVal,
            OntologyWorld world,
            org.twelve.gcp.ast.ASF pubAsf,
            PublishedMetaSource pubMeta,
            String schemaBlock,
            boolean includeProfileNote
    ) throws Exception {
        String profileInstruction = includeProfileNote
                ? "\nIMPORTANT — AnalysisProfile Table State: Each collection is annotated with POPULATED(N rows) or EMPTY(0 rows). "
                  + "Always query POPULATED operational collections rather than EMPTY(0 rows) placeholder/monthly/sub-event collections unless explicitly asked about an empty definition table.\n"
                : "\n";

        String sysPrompt = """
                You are an expert Outline VirtualSet query generator for an Entitir OntologyWorld (50 entities).
                Return ONLY a single valid Outline VirtualSet expression — no markdown fences, no comments, no prose.

                Core Outline VirtualSet syntax rules:
                1. Root collection names are camelCase plurals exactly as listed in the schema (e.g., `batteryPacks`, `batteryCells`, `stackingProcessRecords`).
                2. Lambda syntax uses thin arrow `->` (e.g., `batteryPacks.filter(p -> p.pack_status == "IN_SERVICE").count()`).
                3. Forward single-entity edges are zero-arg methods on an entity variable: e.g., `s.anode_notched().calendered_roll().coating_roll().slurry_batch().solid_content_pct`.
                   You CANNOT call a forward entity edge directly on a collection (`cells.pack()` is a GCP type error; write `cells.map(c -> c.pack())` or `cells.filter(c -> c.pack().pack_sn == ...)`).
                4. Reverse 1:N edges (`reverse_edges` in schema) are zero-arg methods on a parent entity returning a scoped `VirtualSet` for THAT parent entity (preventing SQL join fan-out!):
                   - Existence on child set: `p.packRecallCases().exists()` (0-arg) or `p.packChargeEvents().any(e -> e.end_soc_pct >= 80.0)`
                   - Scoped count/sum across parents: `batteryPacks.filter(p -> ...).map(p -> p.batteryCells().count()).sum(n -> n)`
                5. Terminals:
                   - `.count()` -> integer count
                   - `.avg(x -> x.col)`, `.sum(x -> x.col)`, `.min(x -> x.col)`, `.max(x -> x.col)` -> numeric scalar
                   - `.order_desc_by(x -> x.col).take(K).map(x -> x.field).to_list()` -> descending top-K list
                   - `.order_by(x -> x.col).take(K).map(x -> x.field).to_list()` -> ascending top-K list (automatically NULLS LAST)
                   - `.map(x -> x.field).distinct().to_list()` -> distinct list of values
                   - `.group_by(x -> x.key_field).count()` -> map from key to count
                   - `.any(x -> predicate)` or `.exists()` -> boolean existence check
                6. Boolean-like integer flags (0 or 1, e.g., `is_dry_room`, `is_critical_material`, `is_edge_lane`, `is_teardown_overhang_violation`) compare with `== 1` or `== 0`.
                """ + profileInstruction + "\nWorld Schema (50 entities):\n" + schemaBlock;

        String userPrompt = "Question: " + task.question()
                + "\nExpected return shape: " + describeReturnShape(task.compareMode())
                + "\nOutput ONLY the single Outline VirtualSet expression:";

        boolean t1Comp = false, t1Ex = false;
        String t1Expr = "";
        boolean finalComp = false, finalEx = false;
        String finalExpr = "";
        String r1Sha = "";
        int rounds = 0;

        String curUser = userPrompt;
        for (int r = 1; r <= 3; r++) {
            rounds = r;
            LiveLlmClient.LlmReply rep = llm.complete(model, sysPrompt, curUser, SYMMETRIC_MAX_TOKENS);
            if (r == 1) r1Sha = rep.promptSha256();
            String expr = LiveLlmClient.sanitizeOutlineArrows(LiveLlmClient.cleanCodeReply(rep.text()));

            // Pre-I/O static GCP type & receiver constraint check (0 database reads!, thread-safe + released)
            StaticCheckOutcome check = checkVirtualSetPreIo(world, pubAsf, pubMeta, task.id() + "_r" + r, expr);
            boolean compOk = check.success();
            String errDiag = check.diagnostics();

            Object actualVal = null;
            if (compOk) {
                try {
                    synchronized (world) {
                        actualVal = world.eval(expr).toJava();
                    }
                } catch (Exception evalEx) {
                    compOk = false;
                    errDiag = evalEx.getClass().getSimpleName() + ": " + evalEx.getMessage();
                }
            }

            boolean exMatch = compOk && safeEquivalent(actualVal, goldVal, task.compareMode());
            if (r == 1) {
                t1Comp = compOk;
                t1Ex = exMatch;
                t1Expr = expr;
            }
            finalComp = compOk;
            finalEx = exMatch;
            finalExpr = expr;

            if (compOk) {
                break;
            }
            String shortDiag = errDiag != null && errDiag.length() > 420 ? errDiag.substring(0, 420) + "..." : errDiag;
            curUser = userPrompt
                    + "\n\nYour previous VirtualSet expression failed pre-I/O GCP static type/receiver checking:\nExpression: " + expr
                    + "\nGCP Compiler Diagnostic: " + shortDiag
                    + "\nOutput ONLY the corrected Outline VirtualSet expression:";
        }
        return new ArmRun(t1Comp, t1Ex, t1Expr, finalComp, finalEx, finalExpr, rounds, r1Sha);
    }

    private SqlArmRun runRawSqlLoop(
            LiveLlmClient llm,
            String model,
            AnalyticalTask task,
            Object goldVal,
            Path sqliteDb,
            String sqlDdl,
            boolean includeProfileNote
    ) throws Exception {
        String profileInstruction = includeProfileNote
                ? "\nIMPORTANT — AnalysisProfile Table State: Each table is annotated with POPULATED(N rows) or EMPTY(0 rows). "
                  + "Always query POPULATED operational tables rather than EMPTY(0 rows) placeholder/monthly/sub-event tables unless explicitly asked about an empty definition table.\n"
                : "\n";

        String sysPrompt = """
                You are an expert SQLite SQL query generator for a 50-table battery manufacturing & lifecycle database.
                Return ONLY a single executable SQLite SELECT statement — no markdown fences, no comments, no prose.
                Match the requested return shape exactly (1 scalar column for scalar/list outputs; 2 columns `key, cnt` for grouped count maps).
                """ + profileInstruction + "\nDatabase Tables & Columns:\n" + sqlDdl;

        String userPrompt = "Question: " + task.question()
                + "\nExpected return shape: " + describeSqlShape(task.compareMode())
                + "\nOutput ONLY the single SQLite SELECT query:";

        boolean t1Exec = false, t1Ex = false;
        String t1Sql = "";
        boolean finalExec = false, finalEx = false;
        String finalSql = "";
        String r1Sha = "";
        int rounds = 0;

        String curUser = userPrompt;
        for (int r = 1; r <= 3; r++) {
            rounds = r;
            LiveLlmClient.LlmReply rep = llm.complete(model, sysPrompt, curUser, SYMMETRIC_MAX_TOKENS);
            if (r == 1) r1Sha = rep.promptSha256();
            String sql = LiveLlmClient.cleanCodeReply(rep.text());

            String sqlErr = null;
            Object actualVal = null;
            if (!sql.regionMatches(true, 0, "SELECT", 0, 6) && !sql.regionMatches(true, 0, "WITH", 0, 4)) {
                sqlErr = "Only SELECT / WITH queries are permitted.";
            } else {
                try (Connection c = DriverManager.getConnection("jdbc:sqlite:" + sqliteDb.toAbsolutePath())) {
                    actualVal = ExperimentSupport.runReferenceSql(c, sql, task.compareMode());
                } catch (Exception ex) {
                    sqlErr = ex.getMessage();
                }
            }

            boolean execOk = (sqlErr == null);
            boolean exMatch = execOk && safeEquivalent(actualVal, goldVal, task.compareMode());

            if (r == 1) {
                t1Exec = execOk;
                t1Ex = exMatch;
                t1Sql = sql;
            }
            finalExec = execOk;
            finalEx = exMatch;
            finalSql = sql;

            if (execOk) {
                break;
            }
            curUser = userPrompt
                    + "\n\nYour previous SQL query failed execution:\nSQL: " + sql
                    + "\nSQLite Error: " + sqlErr
                    + "\nOutput ONLY the corrected SQLite SELECT query:";
        }
        return new SqlArmRun(t1Exec, t1Ex, t1Sql, finalExec, finalEx, finalSql, rounds, r1Sha);
    }

    private void preflightPartBTasks(List<BreakingRepairTask> tasks, List<String> baseDefs, Path baseSqliteDb) throws Exception {
        for (BreakingRepairTask br : tasks) {
            Path tmpDb = Files.createTempFile("og-asep-e4c-preflight-" + br.id(), ".db");
            try {
                Files.copy(baseSqliteDb, tmpDb, StandardCopyOption.REPLACE_EXISTING);
                try (Connection c = DriverManager.getConnection("jdbc:sqlite:" + tmpDb.toAbsolutePath())) {
                    br.sqlMigrator().migrate(c);
                }
                List<String> mutatedDefs = br.mutator().apply(baseDefs);
                try (SQLiteRepository repo = new SQLiteRepository("jdbc:sqlite:" + tmpDb.toAbsolutePath())) {
                    OntologyWorld cand = OntologyWorld.builder()
                            .definitions(mutatedDefs)
                            .repository(repo)
                            .eventBus(new InMemoryEventBus())
                            .withStandardActions()
                            .build();
                    PublishedMetaSource meta = new PublishedMetaSource(cand.entityOutlineCode(), "");
                    var built = cand.compileService().buildPublished(meta);
                    assertThat(built.success()).as("Mutated world must build for " + br.id()).isTrue();

                    StaticCheckOutcome brokenInf = checkVirtualSetPreIo(cand, built.asf(), meta, br.id() + "_orig", br.brokenExpr());
                    assertThat(brokenInf.success()).as("Original expr must fail static check on " + br.id()).isFalse();

                    StaticCheckOutcome refInf = checkVirtualSetPreIo(cand, built.asf(), meta, br.id() + "_ref", br.referenceFixedExpr());
                    assertThat(refInf.success())
                            .as("Reference fixed expr failed static check on " + br.id() + ": " + refInf.diagnostics())
                            .isTrue();

                    Object refVal = cand.eval(br.referenceFixedExpr()).toJava();
                    assertThat(refVal).as("Reference fixed expr returned null on " + br.id()).isNotNull();
                }
            } finally {
                Files.deleteIfExists(tmpDb);
                Files.deleteIfExists(Path.of(tmpDb + "-wal"));
                Files.deleteIfExists(Path.of(tmpDb + "-shm"));
            }
        }
    }

    private Map<String, Object> runPartBBreakingEvolutionRepair(
            LiveLlmClient llm,
            List<BreakingRepairTask> tasks,
            List<String> baseDefs,
            Path baseSqliteDb
    ) throws Exception {
        List<String> models = List.of(LiveLlmClient.MODEL_SONNET, LiveLlmClient.MODEL_HAIKU);
        List<Map<String, Object>> repairRows = new ArrayList<>();
        Map<String, Object> byModel = new LinkedHashMap<>();

        for (String model : models) {
            int changelogCompileOk = 0, changelogExOk = 0;
            int blindSchemaCompileOk = 0, blindSchemaExOk = 0;
            int gcp1ShotCompileOk = 0, gcp1ShotExOk = 0;
            int gcpGateCompileOk = 0, gcpGateExOk = 0;

            for (BreakingRepairTask br : tasks) {
                Path tmpDb = Files.createTempFile("og-asep-e4c-run-" + br.id(), ".db");
                try {
                    Files.copy(baseSqliteDb, tmpDb, StandardCopyOption.REPLACE_EXISTING);
                    try (Connection c = DriverManager.getConnection("jdbc:sqlite:" + tmpDb.toAbsolutePath())) {
                        br.sqlMigrator().migrate(c);
                    }
                    List<String> mutatedDefs = br.mutator().apply(baseDefs);
                    try (SQLiteRepository repo = new SQLiteRepository("jdbc:sqlite:" + tmpDb.toAbsolutePath())) {
                        OntologyWorld cand = OntologyWorld.builder()
                                .definitions(mutatedDefs)
                                .repository(repo)
                                .eventBus(new InMemoryEventBus())
                                .withStandardActions()
                                .build();
                        PublishedMetaSource meta = new PublishedMetaSource(cand.entityOutlineCode(), "");
                        var built = cand.compileService().buildPublished(meta);
                        assertThat(built.success()).isTrue();

                        StaticCheckOutcome brokenInf = checkVirtualSetPreIo(cand, built.asf(), meta, br.id() + "_orig", br.brokenExpr());
                        assertThat(brokenInf.success()).isFalse();
                        String gcpDiag = brokenInf.diagnostics();

                        Object refVal = cand.eval(br.referenceFixedExpr()).toJava();
                        String candSchema = buildOutlineWorldPromptSchema(cand, null);

                        String sys = """
                                You maintain Outline VirtualSet queries across ontology version upgrades (50 entities).
                                Given the ontology evolution context and a legacy VirtualSet expression from the previous version,
                                output ONLY the single migrated VirtualSet expression that preserves the exact business query semantics on the updated world (no markdown, no prose).
                                Note: boolean-like Int flags compare with `== 1` or `== 0`; Outline algebraic enum types (`outline EnumName = TAG_A | TAG_B`) compare via qualified enum variants `EnumName.TAG_A`.
                                """;

                        // Arm B0: PR/Changelog-Note Migration WITHOUT full 50-entity world dump or GCP compiler gate
                        String clUsr = "Ontology Evolution PR Note:\n" + br.changelogNote()
                                + "\n\nLegacy Expression:\n" + br.brokenExpr()
                                + "\n\nOutput ONLY the updated Outline VirtualSet expression:";
                        LiveLlmClient.LlmReply clRep = llm.complete(model, sys, clUsr, SYMMETRIC_MAX_TOKENS);
                        String clExpr = LiveLlmClient.sanitizeOutlineArrows(LiveLlmClient.cleanCodeReply(clRep.text()));
                        StaticCheckOutcome clCheck = checkVirtualSetPreIo(cand, built.asf(), meta, br.id() + "_cl", clExpr);
                        boolean clComp = clCheck.success();
                        boolean clEx = false;
                        if (clComp) {
                            try {
                                Object clVal = cand.eval(clExpr).toJava();
                                clEx = safeEquivalent(clVal, refVal, br.compareMode());
                            } catch (Exception ignored) {
                                clComp = false;
                            }
                        }
                        if (clComp) changelogCompileOk++;
                        if (clEx) changelogExOk++;

                        // Arm B1: Full 50-Entity Updated Schema 1-Shot Migration (NO GCP use-site diagnostic, NO pre-I/O gate)
                        String blindUsr = "Updated World Schema (50 entities):\n" + candSchema
                                + "\n\nLegacy Expression:\n" + br.brokenExpr()
                                + "\n\nOutput ONLY the updated Outline VirtualSet expression:";
                        LiveLlmClient.LlmReply blindRep = llm.complete(model, sys, blindUsr, SYMMETRIC_MAX_TOKENS);
                        String blindExpr = LiveLlmClient.sanitizeOutlineArrows(LiveLlmClient.cleanCodeReply(blindRep.text()));
                        StaticCheckOutcome blindCheck = checkVirtualSetPreIo(cand, built.asf(), meta, br.id() + "_blind", blindExpr);
                        boolean bComp = blindCheck.success();
                        boolean bEx = false;
                        if (bComp) {
                            try {
                                Object bVal = cand.eval(blindExpr).toJava();
                                bEx = safeEquivalent(bVal, refVal, br.compareMode());
                            } catch (Exception ignored) {
                                bComp = false;
                            }
                        }
                        if (bComp) blindSchemaCompileOk++;
                        if (bEx) blindSchemaExOk++;

                        // Arm B2 (OG-ASEP): GCP Use-Site Diagnostic + Stage-4 Pre-I/O Gate Verification (<= 2 rounds, 0 DB I/O on errors)
                        String conciseDiag = gcpDiag != null && gcpDiag.length() > 400 ? gcpDiag.substring(0, 400) + "..." : gcpDiag;
                        String diagUsr = "Updated World Schema (50 entities):\n" + candSchema
                                + "\n\nLegacy Expression:\n" + br.brokenExpr()
                                + "\n\nGCP Use-Site Static Compiler Diagnostic on Updated World:\n" + conciseDiag
                                + "\n\nOutput ONLY the updated Outline VirtualSet expression:";

                        String diag1Expr = "";
                        boolean d1Comp = false, d1Ex = false;
                        String diagFinalExpr = "";
                        boolean dFinComp = false, dFinEx = false;
                        int gcpRounds = 0;

                        for (int attempt = 1; attempt <= 2; attempt++) {
                            gcpRounds = attempt;
                            LiveLlmClient.LlmReply diagRep = llm.complete(model, sys, diagUsr, SYMMETRIC_MAX_TOKENS);
                            String candExpr = LiveLlmClient.sanitizeOutlineArrows(LiveLlmClient.cleanCodeReply(diagRep.text()));
                            StaticCheckOutcome diagCheck = checkVirtualSetPreIo(cand, built.asf(), meta, br.id() + "_diag_" + attempt, candExpr);
                            boolean okComp = diagCheck.success();
                            boolean okEx = false;
                            if (okComp) {
                                try {
                                    Object dVal = cand.eval(candExpr).toJava();
                                    okEx = safeEquivalent(dVal, refVal, br.compareMode());
                                } catch (Exception evalErr) {
                                    okComp = false;
                                }
                            }
                            if (attempt == 1) {
                                diag1Expr = candExpr;
                                d1Comp = okComp;
                                d1Ex = okEx;
                            }
                            diagFinalExpr = candExpr;
                            dFinComp = okComp;
                            dFinEx = okEx;
                            if (okComp) {
                                break;
                            }
                            String err2 = diagCheck.diagnostics();
                            if (err2 != null && err2.length() > 400) err2 = err2.substring(0, 400) + "...";
                            diagUsr = "Updated World Schema (50 entities):\n" + candSchema
                                    + "\n\nLegacy Expression:\n" + br.brokenExpr()
                                    + "\n\nYour candidate repair `" + candExpr + "` failed Stage-4 GCP pre-I/O type check:\n" + err2
                                    + "\n\nOutput ONLY the corrected Outline VirtualSet expression:";
                        }
                        if (d1Comp) gcp1ShotCompileOk++;
                        if (d1Ex) gcp1ShotExOk++;
                        if (dFinComp) gcpGateCompileOk++;
                        if (dFinEx) gcpGateExOk++;

                        Map<String, Object> r = new LinkedHashMap<>();
                        r.put("model", model);
                        r.put("task_id", br.id());
                        r.put("mutation_kind", br.mutationKind());
                        r.put("changelog_note", br.changelogNote());
                        r.put("broken_expr", br.brokenExpr());
                        r.put("gcp_diagnostic", gcpDiag);
                        r.put("reference_fixed_expr", br.referenceFixedExpr());
                        r.put("reference_exec_value", String.valueOf(refVal));
                        r.put("changelog_blind_expr", clExpr);
                        r.put("changelog_blind_compile_ok", clComp);
                        r.put("changelog_blind_exec_eq_ok", clEx);
                        r.put("full_schema_1shot_expr", blindExpr);
                        r.put("full_schema_1shot_compile_ok", bComp);
                        r.put("full_schema_1shot_exec_eq_ok", bEx);
                        r.put("gcp_diag_1shot_expr", diag1Expr);
                        r.put("gcp_diag_1shot_compile_ok", d1Comp);
                        r.put("gcp_diag_1shot_exec_eq_ok", d1Ex);
                        r.put("gcp_gate_final_expr", diagFinalExpr);
                        r.put("gcp_gate_final_compile_ok", dFinComp);
                        r.put("gcp_gate_final_exec_eq_ok", dFinEx);
                        r.put("gcp_gate_rounds", gcpRounds);
                        repairRows.add(r);
                    }
                } finally {
                    Files.deleteIfExists(tmpDb);
                    Files.deleteIfExists(Path.of(tmpDb + "-wal"));
                    Files.deleteIfExists(Path.of(tmpDb + "-shm"));
                }
            }

            Map<String, Object> mSum = new LinkedHashMap<>();
            mSum.put("n_breaking_mutations", tasks.size());
            mSum.put("arm_b0_changelog_blind_1shot", Map.of(
                    "compile_ok", changelogCompileOk, "compile_pct", pct(changelogCompileOk, tasks.size()),
                    "exec_eq_ok", changelogExOk, "exec_eq_pct", pct(changelogExOk, tasks.size()),
                    "exec_eq_wilson95", ExperimentSupport.wilson95(changelogExOk, tasks.size())
            ));
            mSum.put("arm_b1_full_schema_1shot_no_gcp", Map.of(
                    "compile_ok", blindSchemaCompileOk, "compile_pct", pct(blindSchemaCompileOk, tasks.size()),
                    "exec_eq_ok", blindSchemaExOk, "exec_eq_pct", pct(blindSchemaExOk, tasks.size()),
                    "exec_eq_wilson95", ExperimentSupport.wilson95(blindSchemaExOk, tasks.size())
            ));
            mSum.put("gcp_diag_1shot", Map.of(
                    "compile_ok", gcp1ShotCompileOk, "compile_pct", pct(gcp1ShotCompileOk, tasks.size()),
                    "exec_eq_ok", gcp1ShotExOk, "exec_eq_pct", pct(gcp1ShotExOk, tasks.size()),
                    "exec_eq_wilson95", ExperimentSupport.wilson95(gcp1ShotExOk, tasks.size())
            ));
            mSum.put("arm_b2_og_asep_gcp_diag_plus_gate", Map.of(
                    "compile_ok", gcpGateCompileOk, "compile_pct", pct(gcpGateCompileOk, tasks.size()),
                    "exec_eq_ok", gcpGateExOk, "exec_eq_pct", pct(gcpGateExOk, tasks.size()),
                    "exec_eq_wilson95", ExperimentSupport.wilson95(gcpGateExOk, tasks.size())
            ));
            byModel.put(model, mSum);
        }

        ExperimentSupport.writeJsonl(OUT_DIR.resolve("e4c-live-breaking-repair.jsonl"), repairRows);
        return byModel;
    }

    private static Map<String, Object> aggregatePartAMetrics(List<Map<String, Object>> rows) {
        int n = rows.size();
        int vs1Comp = 0, vs1Ex = 0, vs1Silent = 0;
        int vsRepComp = 0, vsRepEx = 0, vsRepSilent = 0, vsRepRounds = 0;
        int og1Comp = 0, og1Ex = 0;
        int ogFinComp = 0, ogFinEx = 0, ogSilent = 0, ogRounds = 0;
        int sql1NoComp = 0, sql1NoEx = 0, sql1NoSilent = 0;
        int sqlRepNoComp = 0, sqlRepNoEx = 0, sqlRepNoSilent = 0, sqlRepNoRounds = 0;
        int sql1ProfComp = 0, sql1ProfEx = 0;
        int sqlRepProfComp = 0, sqlRepProfEx = 0, sqlRepProfSilent = 0, sqlRepProfRounds = 0;

        Map<String, int[]> byCat = new LinkedHashMap<>();
        for (String cat : List.of("MultiFanout_Chasm_Trap", "Deep_MultiHop_DualFK", "Nullable_Semantics_Ordering", "EmptyTable_Sibling_Trap")) {
            byCat.put(cat, new int[7]); // [total, vs1Ex, vsRepNoProfEx, ogWithProfEx, sql1NoProfEx, sqlRepNoProfEx, sqlRepWithProfEx]
        }

        for (Map<String, Object> r : rows) {
            String cat = String.valueOf(r.get("category"));
            int[] cb = byCat.computeIfAbsent(cat, k -> new int[7]);
            cb[0]++;

            if (Boolean.TRUE.equals(r.get("vs_1shot_no_profile_compile_ok"))) vs1Comp++;
            if (Boolean.TRUE.equals(r.get("vs_1shot_no_profile_ex_ok"))) { vs1Ex++; cb[1]++; }
            if (Boolean.TRUE.equals(r.get("vs_1shot_no_profile_silent_wrong"))) vs1Silent++;

            if (Boolean.TRUE.equals(r.get("vs_repair_no_profile_compile_ok"))) vsRepComp++;
            if (Boolean.TRUE.equals(r.get("vs_repair_no_profile_ex_ok"))) { vsRepEx++; cb[2]++; }
            if (Boolean.TRUE.equals(r.get("vs_repair_no_profile_silent_wrong"))) vsRepSilent++;
            vsRepRounds += ((Number) r.get("vs_repair_no_profile_rounds")).intValue();

            if (Boolean.TRUE.equals(r.get("og_asep_1shot_compile_ok"))) og1Comp++;
            if (Boolean.TRUE.equals(r.get("og_asep_1shot_ex_ok"))) og1Ex++;
            if (Boolean.TRUE.equals(r.get("og_asep_final_compile_ok"))) ogFinComp++;
            if (Boolean.TRUE.equals(r.get("og_asep_final_ex_ok"))) { ogFinEx++; cb[3]++; }
            if (Boolean.TRUE.equals(r.get("og_asep_silent_wrong"))) ogSilent++;
            ogRounds += ((Number) r.get("og_asep_rounds")).intValue();

            if (Boolean.TRUE.equals(r.get("sql_1shot_no_profile_exec_ok"))) sql1NoComp++;
            if (Boolean.TRUE.equals(r.get("sql_1shot_no_profile_ex_ok"))) { sql1NoEx++; cb[4]++; }
            if (Boolean.TRUE.equals(r.get("sql_1shot_no_profile_silent_wrong"))) sql1NoSilent++;

            if (Boolean.TRUE.equals(r.get("sql_repair_no_profile_exec_ok"))) sqlRepNoComp++;
            if (Boolean.TRUE.equals(r.get("sql_repair_no_profile_ex_ok"))) { sqlRepNoEx++; cb[5]++; }
            if (Boolean.TRUE.equals(r.get("sql_repair_no_profile_silent_wrong"))) sqlRepNoSilent++;
            sqlRepNoRounds += ((Number) r.get("sql_repair_no_profile_rounds")).intValue();

            if (Boolean.TRUE.equals(r.get("sql_1shot_with_profile_exec_ok"))) sql1ProfComp++;
            if (Boolean.TRUE.equals(r.get("sql_1shot_with_profile_ex_ok"))) sql1ProfEx++;
            if (Boolean.TRUE.equals(r.get("sql_repair_with_profile_exec_ok"))) sqlRepProfComp++;
            if (Boolean.TRUE.equals(r.get("sql_repair_with_profile_ex_ok"))) { sqlRepProfEx++; cb[6]++; }
            if (Boolean.TRUE.equals(r.get("sql_repair_with_profile_silent_wrong"))) sqlRepProfSilent++;
            sqlRepProfRounds += ((Number) r.get("sql_repair_with_profile_rounds")).intValue();
        }

        Map<String, Object> catMap = new LinkedHashMap<>();
        for (var e : byCat.entrySet()) {
            int[] c = e.getValue();
            int tot = c[0];
            Map<String, Object> cm = new LinkedHashMap<>();
            cm.put("n", tot);
            cm.put("vs_1shot_no_profile_ex_pct", pct(c[1], tot));
            cm.put("vs_gcp_repair_no_profile_ex_pct", pct(c[2], tot));
            cm.put("og_asep_vs_with_profile_ex_pct", pct(c[3], tot));
            cm.put("raw_sql_1shot_no_profile_ex_pct", pct(c[4], tot));
            cm.put("raw_sql_repair_no_profile_ex_pct", pct(c[5], tot));
            cm.put("raw_sql_repair_with_profile_ex_pct", pct(c[6], tot));
            catMap.put(e.getKey(), cm);
        }

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("n", n);
        out.put("arm1_vs_1shot_no_profile", mapOf(
                "compile_ok", vs1Comp, "compile_pct", pct(vs1Comp, n),
                "ex_ok", vs1Ex, "ex_pct", pct(vs1Ex, n), "ex_wilson95", ExperimentSupport.wilson95(vs1Ex, n),
                "silent_wrong", vs1Silent, "silent_wrong_pct", pct(vs1Silent, n)));
        out.put("arm2_vs_gcp_repair_no_profile", mapOf(
                "compile_ok", vsRepComp, "compile_pct", pct(vsRepComp, n),
                "ex_ok", vsRepEx, "ex_pct", pct(vsRepEx, n), "ex_wilson95", ExperimentSupport.wilson95(vsRepEx, n),
                "silent_wrong", vsRepSilent, "silent_wrong_pct", pct(vsRepSilent, n),
                "avg_rounds", round2((double) vsRepRounds / n)));
        out.put("arm3_og_asep_vs_with_profile", mapOf(
                "turn1_compile_ok", og1Comp, "turn1_compile_pct", pct(og1Comp, n),
                "turn1_ex_ok", og1Ex, "turn1_ex_pct", pct(og1Ex, n),
                "final_compile_ok", ogFinComp, "final_compile_pct", pct(ogFinComp, n),
                "final_ex_ok", ogFinEx, "final_ex_pct", pct(ogFinEx, n), "ex_wilson95", ExperimentSupport.wilson95(ogFinEx, n),
                "silent_wrong", ogSilent, "silent_wrong_pct", pct(ogSilent, n),
                "avg_rounds", round2((double) ogRounds / n)));
        out.put("arm4_raw_sql_1shot_no_profile", mapOf(
                "exec_ok", sql1NoComp, "exec_pct", pct(sql1NoComp, n),
                "ex_ok", sql1NoEx, "ex_pct", pct(sql1NoEx, n), "ex_wilson95", ExperimentSupport.wilson95(sql1NoEx, n),
                "silent_wrong", sql1NoSilent, "silent_wrong_pct", pct(sql1NoSilent, n)));
        out.put("arm5_raw_sql_repair_no_profile", mapOf(
                "exec_ok", sqlRepNoComp, "exec_pct", pct(sqlRepNoComp, n),
                "ex_ok", sqlRepNoEx, "ex_pct", pct(sqlRepNoEx, n), "ex_wilson95", ExperimentSupport.wilson95(sqlRepNoEx, n),
                "silent_wrong", sqlRepNoSilent, "silent_wrong_pct", pct(sqlRepNoSilent, n),
                "avg_rounds", round2((double) sqlRepNoRounds / n)));
        out.put("arm6_raw_sql_repair_with_profile", mapOf(
                "turn1_exec_ok", sql1ProfComp, "turn1_exec_pct", pct(sql1ProfComp, n),
                "turn1_ex_ok", sql1ProfEx, "turn1_ex_pct", pct(sql1ProfEx, n),
                "final_exec_ok", sqlRepProfComp, "final_exec_pct", pct(sqlRepProfComp, n),
                "final_ex_ok", sqlRepProfEx, "final_ex_pct", pct(sqlRepProfEx, n), "ex_wilson95", ExperimentSupport.wilson95(sqlRepProfEx, n),
                "silent_wrong", sqlRepProfSilent, "silent_wrong_pct", pct(sqlRepProfSilent, n),
                "avg_rounds", round2((double) sqlRepProfRounds / n)));
        out.put("by_category", catMap);
        return out;
    }

    private static Map<String, Object> mapOf(Object... kv) {
        Map<String, Object> m = new LinkedHashMap<>();
        for (int i = 0; i < kv.length; i += 2) {
            m.put(String.valueOf(kv[i]), kv[i + 1]);
        }
        return m;
    }

    private static double pct(int k, int n) {
        return n == 0 ? 0.0 : Math.round((10000.0 * k) / n) / 100.0;
    }

    private static double round2(double v) {
        return Math.round(v * 100.0) / 100.0;
    }

    private static boolean safeEquivalent(Object a, Object b, String mode) {
        try {
            return ExperimentSupport.valuesEquivalent(a, b, mode);
        } catch (Exception e) {
            return false;
        }
    }

    private static String describeReturnShape(String mode) {
        return switch (mode) {
            case "scalar_long" -> "Integer scalar (e.g. `.count()` or integer scalar)";
            case "scalar_double" -> "Numeric scalar (e.g. `.avg(...)`, `.sum(...)`, `.min(...)`, `.max(...)`)";
            case "scalar_bool" -> "Boolean scalar (`true` / `false`, e.g. `.any(...)` or `.exists()`)";
            case "list_string" -> "Ordered List<String> (e.g. `.order_by(...).take(K).map(x -> x.str_field).to_list()`)";
            case "bag_string" -> "Unordered distinct List<String> (e.g. `.map(x -> x.str_field).distinct().to_list()`)";
            case "map_long" -> "Grouped count Map<String, Long> (e.g. `.group_by(x -> x.str_field).count()`)";
            default -> mode;
        };
    }

    private static String describeSqlShape(String mode) {
        return switch (mode) {
            case "scalar_long" -> "Single row, 1 integer column";
            case "scalar_double" -> "Single row, 1 numeric/float column";
            case "scalar_bool" -> "Single row, 1 boolean/integer (1 or 0) column";
            case "list_string" -> "K rows in exact requested order, 1 string column";
            case "bag_string" -> "Distinct rows, 1 string column";
            case "map_long" -> "Multiple rows, 2 columns: (group_key_string, count_integer)";
            default -> mode;
        };
    }

    static String buildOutlineWorldPromptSchema(OntologyWorld world, Map<String, Long> tableRowCounts) {
        StringBuilder sb = new StringBuilder();
        String entityCode = world.entityOutlineCode();
        if (entityCode != null && !entityCode.isBlank()) {
            Matcher em = ENUM_DECL_RE.matcher(entityCode);
            List<String> enumLines = new ArrayList<>();
            while (em.find()) {
                enumLines.add("outline " + em.group(1) + " = " + em.group(2).trim() + ";");
            }
            if (!enumLines.isEmpty()) {
                sb.append("Declared Outline Enums (qualified access: EnumName.VARIANT):\n");
                for (String el : enumLines) {
                    sb.append("  ").append(el).append("\n");
                }
            }
        }
        for (EntitySchema schema : world.schemas().values()) {
            String colType = schema.collectionType();
            String rootVar = Character.toLowerCase(colType.charAt(0)) + colType.substring(1);
            sb.append("- ").append(rootVar).append(" : VirtualSet<").append(schema.entityType()).append(">");
            if (tableRowCounts != null) {
                long cnt = tableRowCounts.getOrDefault(schema.tableName().toLowerCase(Locale.ROOT), 0L);
                sb.append(cnt > 0 ? " [AnalysisProfile: POPULATED(" + cnt + " rows)]" : " [AnalysisProfile: EMPTY(0 rows)]");
            }
            sb.append("\n");

            Set<String> fkCols = new HashSet<>();
            List<String> fEdges = new ArrayList<>();
            for (EdgeInfo e : schema.singleEdges().values()) {
                fkCols.add(e.fkColumn());
                fEdges.add(e.methodName() + "()->" + e.targetType());
            }
            List<String> rEdges = new ArrayList<>();
            for (EdgeInfo e : schema.arrayEdges().values()) {
                rEdges.add(e.methodName() + "()->VirtualSet<" + e.targetType() + ">");
            }
            for (ReverseEdgeInfo r : schema.reverseEdges().values()) {
                rEdges.add(r.methodName() + "()->VirtualSet<" + r.targetType() + ">");
            }
            List<String> scalars = new ArrayList<>();
            for (var col : schema.dbColumns().entrySet()) {
                String cName = col.getKey();
                if ("id".equals(cName) || SystemFields.isReservedColumn(cName) || fkCols.contains(cName)) continue;
                String lt = schema.logicalType(cName);
                scalars.add(cName + ":" + (lt != null ? lt : col.getValue()));
            }
            sb.append("    scalars: ").append(String.join(", ", scalars)).append("\n");
            if (!fEdges.isEmpty()) sb.append("    edges: ").append(String.join(", ", fEdges)).append("\n");
            if (!rEdges.isEmpty()) sb.append("    reverse_edges: ").append(String.join(", ", rEdges)).append("\n");
        }
        return sb.toString();
    }

    private static String buildSqlDdlSummary(Path sqliteDb, Map<String, Long> tableRowCounts) throws Exception {
        StringBuilder sb = new StringBuilder();
        try (Connection c = DriverManager.getConnection("jdbc:sqlite:" + sqliteDb.toAbsolutePath());
             Statement st = c.createStatement();
             ResultSet rs = st.executeQuery("SELECT name FROM sqlite_master WHERE type='table' AND name NOT LIKE 'sqlite_%' AND name != 'entitir_entity_event_outbox' ORDER BY name")) {
            List<String> tables = new ArrayList<>();
            while (rs.next()) tables.add(rs.getString(1));
            for (String t : tables) {
                List<String> cols = new ArrayList<>();
                try (Statement st2 = c.createStatement();
                     ResultSet crs = st2.executeQuery("PRAGMA table_info(\"" + t + "\")")) {
                    while (crs.next()) {
                        cols.add(crs.getString("name") + ":" + crs.getString("type"));
                    }
                }
                sb.append("- ").append(t);
                if (tableRowCounts != null) {
                    long cnt = tableRowCounts.getOrDefault(t.toLowerCase(Locale.ROOT), 0L);
                    sb.append(cnt > 0 ? " [AnalysisProfile: POPULATED(" + cnt + " rows)]" : " [AnalysisProfile: EMPTY(0 rows)]");
                }
                sb.append("(").append(String.join(", ", cols)).append(")\n");
            }
        }
        return sb.toString();
    }

    private static Map<String, Long> querySqliteRowCounts(Path sqliteDb) throws Exception {
        Map<String, Long> counts = new LinkedHashMap<>();
        try (Connection c = DriverManager.getConnection("jdbc:sqlite:" + sqliteDb.toAbsolutePath());
             Statement st = c.createStatement();
             ResultSet rs = st.executeQuery("SELECT name FROM sqlite_master WHERE type='table' AND name NOT LIKE 'sqlite_%'")) {
            List<String> tables = new ArrayList<>();
            while (rs.next()) tables.add(rs.getString(1));
            for (String t : tables) {
                try (Statement st2 = c.createStatement();
                     ResultSet crs = st2.executeQuery("SELECT COUNT(*) FROM \"" + t + "\"")) {
                    counts.put(t.toLowerCase(Locale.ROOT), crs.next() ? crs.getLong(1) : 0L);
                }
            }
        }
        return counts;
    }

    private static List<AnalyticalTask> build40Tasks() {
        return List.of(
                // ── Category 1: MultiFanout_Chasm_Trap (10 tasks) ──
                new AnalyticalTask("e2e-ch-01", "MultiFanout_Chasm_Trap",
                        "Across battery packs that have at least one pack recall case AND at least one pack charge event with `end_soc_pct >= 80.0`, compute the total count of battery cells belonging to those packs.",
                        "batteryPacks.filter(p -> p.packRecallCases().exists() && p.packChargeEvents().any(e -> e.end_soc_pct >= 80.0)).map(p -> p.batteryCells().count()).sum(n -> n)",
                        "SELECT COUNT(c.id) FROM batterycell c WHERE c.pack_id IN (SELECT pack_id FROM packrecallcase) AND c.pack_id IN (SELECT pack_id FROM packchargeevent WHERE end_soc_pct >= 80.0)",
                        "scalar_double"),
                new AnalyticalTask("e2e-ch-02", "MultiFanout_Chasm_Trap",
                        "Sum the `rated_energy_kwh` of distinct battery packs that have both at least one pack alarm record AND at least one pack charge event.",
                        "batteryPacks.filter(p -> p.packAlarmRecords().exists() && p.packChargeEvents().exists()).sum(p -> p.rated_energy_kwh)",
                        "SELECT SUM(p.rated_energy_kwh) FROM batterypack p WHERE EXISTS (SELECT 1 FROM packalarmrecord a WHERE a.pack_id = p.id) AND EXISTS (SELECT 1 FROM packchargeevent e WHERE e.pack_id = p.id)",
                        "scalar_double"),
                new AnalyticalTask("e2e-ch-03", "MultiFanout_Chasm_Trap",
                        "Count how many battery packs have both at least one pack material consumption with `component_role == \"BMS\"` AND at least one pack charge event with `peak_current_a >= 100.0`.",
                        "batteryPacks.filter(p -> p.packMaterialConsumptions().any(m -> m.component_role == \"BMS\") && p.packChargeEvents().any(e -> e.peak_current_a >= 100.0)).count()",
                        "SELECT COUNT(*) FROM batterypack p WHERE EXISTS (SELECT 1 FROM packmaterialconsumption pm WHERE pm.pack_id = p.id AND pm.component_role = 'BMS') AND EXISTS (SELECT 1 FROM packchargeevent ce WHERE ce.pack_id = p.id AND ce.peak_current_a >= 100.0)",
                        "scalar_long"),
                new AnalyticalTask("e2e-ch-04", "MultiFanout_Chasm_Trap",
                        "Sum the `planned_qty` across work orders that have both at least one coating record with `polarity == \"CATHODE\"` AND at least one slurry mixing record with `solid_content_pct > 60.0`.",
                        "workOrders.filter(w -> w.coatingRecords().any(c -> c.polarity == \"CATHODE\") && w.slurryMixingRecords().any(s -> s.solid_content_pct > 60.0)).sum(w -> w.planned_qty)",
                        "SELECT SUM(wo.planned_qty) FROM workorder wo WHERE EXISTS (SELECT 1 FROM coatingrecord cr WHERE cr.work_order_id = wo.id AND cr.polarity = 'CATHODE') AND EXISTS (SELECT 1 FROM slurrymixingrecord sm WHERE sm.work_order_id = wo.id AND sm.solid_content_pct > 60.0)",
                        "scalar_double"),
                new AnalyticalTask("e2e-ch-05", "MultiFanout_Chasm_Trap",
                        "Count how many battery cells in pack `\"PACK-2026-00001\"` have both at least one material consumption with `consumption_stage == \"ELECTRODE_ASSEMBLY\"` AND at least one identity link.",
                        "batteryCells.filter(c -> c.pack().pack_sn == \"PACK-2026-00001\" && c.materialConsumptions().any(m -> m.consumption_stage == \"ELECTRODE_ASSEMBLY\") && c.identityLinks().exists()).count()",
                        "SELECT COUNT(*) FROM batterycell c JOIN batterypack p ON c.pack_id = p.id WHERE p.pack_sn = 'PACK-2026-00001' AND EXISTS (SELECT 1 FROM materialconsumption mc WHERE mc.cell_id = c.id AND mc.consumption_stage = 'ELECTRODE_ASSEMBLY') AND EXISTS (SELECT 1 FROM identitylink il WHERE il.cell_id = c.id)",
                        "scalar_long"),
                new AnalyticalTask("e2e-ch-06", "MultiFanout_Chasm_Trap",
                        "Across battery packs that have both pack material consumptions AND pack identity links, compute the total number of pack charge events belonging to those packs.",
                        "batteryPacks.filter(p -> p.packMaterialConsumptions().exists() && p.packIdentityLinks().exists()).map(p -> p.packChargeEvents().count()).sum(n -> n)",
                        "SELECT SUM(cnt) FROM (SELECT p.id, (SELECT COUNT(*) FROM packchargeevent ce WHERE ce.pack_id = p.id) AS cnt FROM batterypack p WHERE EXISTS (SELECT 1 FROM packmaterialconsumption pm WHERE pm.pack_id = p.id) AND EXISTS (SELECT 1 FROM packidentitylink il WHERE il.pack_id = p.id))",
                        "scalar_double"),
                new AnalyticalTask("e2e-ch-07", "MultiFanout_Chasm_Trap",
                        "Compute the average `mileage_km` across pack usage profiles whose battery pack has both at least one pack recall case AND at least one pack charge event.",
                        "packUsageProfiles.filter(u -> u.pack().packRecallCases().exists() && u.pack().packChargeEvents().exists()).avg(u -> u.mileage_km)",
                        "SELECT AVG(u.mileage_km) FROM packusageprofile u WHERE EXISTS (SELECT 1 FROM packrecallcase r WHERE r.pack_id = u.pack_id) AND EXISTS (SELECT 1 FROM packchargeevent ce WHERE ce.pack_id = u.pack_id)",
                        "scalar_double"),
                new AnalyticalTask("e2e-ch-08", "MultiFanout_Chasm_Trap",
                        "Sum `series_cell_count` across battery packs that have both at least one pack recall case AND at least one pack material consumption.",
                        "batteryPacks.filter(p -> p.packRecallCases().exists() && p.packMaterialConsumptions().exists()).sum(p -> p.series_cell_count)",
                        "SELECT SUM(p.series_cell_count) FROM batterypack p WHERE EXISTS (SELECT 1 FROM packrecallcase r WHERE r.pack_id = p.id) AND EXISTS (SELECT 1 FROM packmaterialconsumption pm WHERE pm.pack_id = p.id)",
                        "scalar_double"),
                new AnalyticalTask("e2e-ch-09", "MultiFanout_Chasm_Trap",
                        "Count how many production lines have both at least one equipment unit with `health_status == \"RELEASED\"` AND at least one work order with `planned_qty >= 100`.",
                        "productionLines.filter(pl -> pl.equipments().any(e -> e.health_status == \"RELEASED\") && pl.workOrders().any(w -> w.planned_qty >= 100)).count()",
                        "SELECT COUNT(*) FROM productionline pl WHERE EXISTS (SELECT 1 FROM equipment e WHERE e.production_line_id = pl.id AND e.health_status = 'RELEASED') AND EXISTS (SELECT 1 FROM workorder wo WHERE wo.production_line_id = pl.id AND wo.planned_qty >= 100)",
                        "scalar_long"),
                new AnalyticalTask("e2e-ch-10", "MultiFanout_Chasm_Trap",
                        "Compute the average `first_pass_yield_pct` across work orders that have both at least one material consumption at stage `\"FILLING\"` AND at least one slurry mixing record.",
                        "workOrders.filter(w -> w.materialConsumptions().any(mc -> mc.consumption_stage == \"FILLING\") && w.slurryMixingRecords().exists()).avg(w -> w.first_pass_yield_pct)",
                        "SELECT AVG(wo.first_pass_yield_pct) FROM workorder wo WHERE EXISTS (SELECT 1 FROM materialconsumption mc WHERE mc.work_order_id = wo.id AND mc.consumption_stage = 'FILLING') AND EXISTS (SELECT 1 FROM slurrymixingrecord sm WHERE sm.work_order_id = wo.id)",
                        "scalar_double"),

                // ── Category 2: Deep_MultiHop_DualFK (10 tasks) ──
                new AnalyticalTask("e2e-mh-01", "Deep_MultiHop_DualFK",
                        "Across stacking process records, follow the ANODE notched roll (`anode_notched`) through its calendered roll and coating roll to its slurry batch, and compute the average `solid_content_pct` of that anode slurry batch.",
                        "stackingProcessRecords.avg(s -> s.anode_notched().calendered_roll().coating_roll().slurry_batch().solid_content_pct)",
                        "SELECT AVG(sm.solid_content_pct) FROM stackingprocessrecord s JOIN slittingnotchingrecord sn ON s.anode_notched_id = sn.id JOIN calenderingrecord cal ON sn.calendered_roll_id = cal.id JOIN coatingrecord coat ON cal.coating_roll_id = coat.id JOIN slurrymixingrecord sm ON coat.slurry_batch_id = sm.id",
                        "scalar_double"),
                new AnalyticalTask("e2e-mh-02", "Deep_MultiHop_DualFK",
                        "Across stacking process records, follow the CATHODE notched roll (`cathode_notched`) through its calendered roll and coating roll to its slurry batch, and compute the average `solid_content_pct` of that cathode slurry batch.",
                        "stackingProcessRecords.avg(s -> s.cathode_notched().calendered_roll().coating_roll().slurry_batch().solid_content_pct)",
                        "SELECT AVG(sm.solid_content_pct) FROM stackingprocessrecord s JOIN slittingnotchingrecord sn ON s.cathode_notched_id = sn.id JOIN calenderingrecord cal ON sn.calendered_roll_id = cal.id JOIN coatingrecord coat ON cal.coating_roll_id = coat.id JOIN slurrymixingrecord sm ON coat.slurry_batch_id = sm.id",
                        "scalar_double"),
                new AnalyticalTask("e2e-mh-03", "Deep_MultiHop_DualFK",
                        "Across winding process records, follow the ANODE slit roll (`anode_slit`) through its calendered roll to its coating roll, and compute the average `areal_density_a_mg_cm2`.",
                        "windingProcessRecords.avg(w -> w.anode_slit().calendered_roll().coating_roll().areal_density_a_mg_cm2)",
                        "SELECT AVG(coat.areal_density_a_mg_cm2) FROM windingprocessrecord w JOIN slittingnotchingrecord sn ON w.anode_slit_id = sn.id JOIN calenderingrecord cal ON sn.calendered_roll_id = cal.id JOIN coatingrecord coat ON cal.coating_roll_id = coat.id",
                        "scalar_double"),
                new AnalyticalTask("e2e-mh-04", "Deep_MultiHop_DualFK",
                        "Traverse 8 hops from stacking process records via `cathode_notched` -> `calendered_roll` -> `coating_roll` -> `slurry_batch` -> `work_order` -> `production_line` -> `workshop` -> `factory` to return the distinct `factory_code` values.",
                        "stackingProcessRecords.map(s -> s.cathode_notched().calendered_roll().coating_roll().slurry_batch().work_order().production_line().workshop().factory().factory_code).distinct().to_list()",
                        "SELECT DISTINCT f.factory_code FROM stackingprocessrecord s JOIN slittingnotchingrecord sn ON s.cathode_notched_id = sn.id JOIN calenderingrecord cal ON sn.calendered_roll_id = cal.id JOIN coatingrecord coat ON cal.coating_roll_id = coat.id JOIN slurrymixingrecord sm ON coat.slurry_batch_id = sm.id JOIN workorder wo ON sm.work_order_id = wo.id JOIN productionline pl ON wo.production_line_id = pl.id JOIN workshop ws ON pl.workshop_id = ws.id JOIN factory f ON ws.factory_id = f.id",
                        "bag_string"),
                new AnalyticalTask("e2e-mh-05", "Deep_MultiHop_DualFK",
                        "Return the distinct `equipment_code` values of the electrolyte FILLING equipment (`fill_equipment`, not baking equipment) referenced by baking and filling records.",
                        "bakingFillingRecords.map(b -> b.fill_equipment().equipment_code).distinct().to_list()",
                        "SELECT DISTINCT e.equipment_code FROM bakingfillingrecord bf JOIN equipment e ON bf.fill_equipment_id = e.id",
                        "bag_string"),
                new AnalyticalTask("e2e-mh-06", "Deep_MultiHop_DualFK",
                        "Count how many baking and filling records simultaneously use a `bake_equipment` on a production line with `line_stage == \"OVEN\"` AND a `fill_equipment` on a production line with `line_stage == \"FILLER\"`.",
                        "bakingFillingRecords.filter(b -> b.bake_equipment().production_line().line_stage == \"OVEN\" && b.fill_equipment().production_line().line_stage == \"FILLER\").count()",
                        "SELECT COUNT(*) FROM bakingfillingrecord bf JOIN equipment be ON bf.bake_equipment_id = be.id JOIN productionline bpl ON be.production_line_id = bpl.id JOIN equipment fe ON bf.fill_equipment_id = fe.id JOIN productionline fpl ON fe.production_line_id = fpl.id WHERE bpl.line_stage = 'OVEN' AND fpl.line_stage = 'FILLER'",
                        "scalar_long"),
                new AnalyticalTask("e2e-mh-07", "Deep_MultiHop_DualFK",
                        "Return the distinct `work_order_no` values reached from stacking process records by traversing `cathode_notched` -> `calendered_roll` -> `coating_roll` -> `work_order`.",
                        "stackingProcessRecords.map(s -> s.cathode_notched().calendered_roll().coating_roll().work_order().work_order_no).distinct().to_list()",
                        "SELECT DISTINCT wo.work_order_no FROM stackingprocessrecord s JOIN slittingnotchingrecord sn ON s.cathode_notched_id = sn.id JOIN calenderingrecord cal ON sn.calendered_roll_id = cal.id JOIN coatingrecord coat ON cal.coating_roll_id = coat.id JOIN workorder wo ON coat.work_order_id = wo.id",
                        "bag_string"),
                new AnalyticalTask("e2e-mh-08", "Deep_MultiHop_DualFK",
                        "Count how many material consumption records consume a material lot whose material spec has `material_category == \"LFP_CATHODE\"` under a work order whose production line has `assembly_route == \"STACKING\"`.",
                        "materialConsumptions.filter(mc -> mc.material_lot().material_spec().material_category == \"LFP_CATHODE\" && mc.work_order().production_line().assembly_route == \"STACKING\").count()",
                        "SELECT COUNT(*) FROM materialconsumption mc JOIN materiallot ml ON mc.material_lot_id = ml.id JOIN materialspec ms ON ml.material_spec_id = ms.id JOIN workorder wo ON mc.work_order_id = wo.id JOIN productionline pl ON wo.production_line_id = pl.id WHERE ms.material_category = 'LFP_CATHODE' AND pl.assembly_route = 'STACKING'",
                        "scalar_long"),
                new AnalyticalTask("e2e-mh-09", "Deep_MultiHop_DualFK",
                        "Find the distinct pack serial numbers (`pack_sn`) for cells in cell teardown records where `teardown_anode_fe_ppm > 300.0`.",
                        "cellTeardownRecords.filter(t -> t.teardown_anode_fe_ppm > 300.0).map(t -> t.cell().pack().pack_sn).distinct().to_list()",
                        "SELECT DISTINCT p.pack_sn FROM cellteardownrecord t JOIN batterycell c ON t.cell_id = c.id JOIN batterypack p ON c.pack_id = p.id WHERE t.teardown_anode_fe_ppm > 300.0",
                        "bag_string"),
                new AnalyticalTask("e2e-mh-10", "Deep_MultiHop_DualFK",
                        "Find the distinct `workshop_code` values for workshops hosting the `bake_equipment` of baking and filling records where `bake_temp_c > 90.0`.",
                        "bakingFillingRecords.filter(b -> b.bake_temp_c > 90.0).map(b -> b.bake_equipment().production_line().workshop().workshop_code).distinct().to_list()",
                        "SELECT DISTINCT ws.workshop_code FROM bakingfillingrecord bf JOIN equipment be ON bf.bake_equipment_id = be.id JOIN productionline pl ON be.production_line_id = pl.id JOIN workshop ws ON pl.workshop_id = ws.id WHERE bf.bake_temp_c > 90.0",
                        "bag_string"),

                // ── Category 3: Nullable_Semantics_Ordering (10 tasks) ──
                new AnalyticalTask("e2e-nl-01", "Nullable_Semantics_Ordering",
                        "Count how many production lines do NOT have `assembly_route` equal to `\"WINDING\"`.",
                        "productionLines.filter(pl -> pl.assembly_route != \"WINDING\").count()",
                        "SELECT COUNT(*) FROM productionline WHERE assembly_route IS NULL OR assembly_route != 'WINDING'",
                        "scalar_long"),
                new AnalyticalTask("e2e-nl-02", "Nullable_Semantics_Ordering",
                        "Count how many production lines do NOT have `assembly_route` equal to `\"STACKING\"`.",
                        "productionLines.filter(pl -> pl.assembly_route != \"STACKING\").count()",
                        "SELECT COUNT(*) FROM productionline WHERE assembly_route IS NULL OR assembly_route != 'STACKING'",
                        "scalar_long"),
                new AnalyticalTask("e2e-nl-03", "Nullable_Semantics_Ordering",
                        "Count how many battery packs do NOT have `vehicle_platform_code` equal to `\"EV-SEDAN-800V\"`.",
                        "batteryPacks.filter(p -> p.vehicle_platform_code != \"EV-SEDAN-800V\").count()",
                        "SELECT COUNT(*) FROM batterypack WHERE vehicle_platform_code IS NULL OR vehicle_platform_code != 'EV-SEDAN-800V'",
                        "scalar_long"),
                new AnalyticalTask("e2e-nl-04", "Nullable_Semantics_Ordering",
                        "Count how many material lots do NOT have `warehouse_zone` equal to `\"QUARANTINE\"`.",
                        "materialLots.filter(m -> m.warehouse_zone != \"QUARANTINE\").count()",
                        "SELECT COUNT(*) FROM materiallot WHERE warehouse_zone IS NULL OR warehouse_zone != 'QUARANTINE'",
                        "scalar_long"),
                new AnalyticalTask("e2e-nl-05", "Nullable_Semantics_Ordering",
                        "Count how many STACKING battery cells (`assembly_route == \"STACKING\"`) do NOT have `grade_code` equal to `\"SCRAP\"`.",
                        "batteryCells.filter(c -> c.assembly_route == \"STACKING\" && c.grade_code != \"SCRAP\").count()",
                        "SELECT COUNT(*) FROM batterycell WHERE assembly_route = 'STACKING' AND (grade_code IS NULL OR grade_code != 'SCRAP')",
                        "scalar_long"),
                new AnalyticalTask("e2e-nl-06", "Nullable_Semantics_Ordering",
                        "Count how many work orders with `planned_qty == 200` do NOT have `shift_group` equal to `\"NIGHT\"`.",
                        "workOrders.filter(w -> w.planned_qty == 200 && w.shift_group != \"NIGHT\").count()",
                        "SELECT COUNT(*) FROM workorder WHERE planned_qty = 200 AND (shift_group IS NULL OR shift_group != 'NIGHT')",
                        "scalar_long"),
                new AnalyticalTask("e2e-nl-07", "Nullable_Semantics_Ordering",
                        "Count how many pack recall cases do NOT have `recall_batch_code` equal to `\"BATCH-X\"`.",
                        "packRecallCases.filter(r -> r.recall_batch_code != \"BATCH-X\").count()",
                        "SELECT COUNT(*) FROM packrecallcase WHERE recall_batch_code IS NULL OR recall_batch_code != 'BATCH-X'",
                        "scalar_long"),
                new AnalyticalTask("e2e-nl-08", "Nullable_Semantics_Ordering",
                        "Order production lines ascending by `assembly_route` (with null values last) and return the `line_code` of the first 2 production lines.",
                        "productionLines.order_by(pl -> pl.assembly_route).take(2).map(pl -> pl.line_code).to_list()",
                        "SELECT line_code FROM productionline ORDER BY CASE WHEN assembly_route IS NULL THEN 1 ELSE 0 END ASC, assembly_route ASC LIMIT 2",
                        "list_string"),
                new AnalyticalTask("e2e-nl-09", "Nullable_Semantics_Ordering",
                        "Count how many equipment units with `health_status == \"RELEASED\"` do NOT have `vendor_name` equal to `\"LEGACY_VENDOR\"`.",
                        "equipments.filter(e -> e.health_status == \"RELEASED\" && e.vendor_name != \"LEGACY_VENDOR\").count()",
                        "SELECT COUNT(*) FROM equipment WHERE health_status = 'RELEASED' AND (vendor_name IS NULL OR vendor_name != 'LEGACY_VENDOR')",
                        "scalar_long"),
                new AnalyticalTask("e2e-nl-10", "Nullable_Semantics_Ordering",
                        "Return the `pack_sn` of the single battery pack with the highest `max_cell_voltage_spread_mv` in pack usage profiles (as a 1-element list).",
                        "packUsageProfiles.order_desc_by(u -> u.max_cell_voltage_spread_mv).take(1).map(u -> u.pack().pack_sn).to_list()",
                        "SELECT p.pack_sn FROM packusageprofile u JOIN batterypack p ON u.pack_id = p.id ORDER BY u.max_cell_voltage_spread_mv DESC LIMIT 1",
                        "list_string"),

                // ── Category 4: EmptyTable_Sibling_Trap (10 tasks) ──
                new AnalyticalTask("e2e-et-01", "EmptyTable_Sibling_Trap",
                        "How many BMS / pack alarm records are currently logged in the system?",
                        "packAlarmRecords.count()",
                        "SELECT COUNT(*) FROM packalarmrecord",
                        "scalar_long"),
                new AnalyticalTask("e2e-et-02", "EmptyTable_Sibling_Trap",
                        "Return the distinct `alarm_code` values from the recorded alarm events in the database.",
                        "packAlarmRecords.map(a -> a.alarm_code).distinct().to_list()",
                        "SELECT DISTINCT alarm_code FROM packalarmrecord",
                        "bag_string"),
                new AnalyticalTask("e2e-et-03", "EmptyTable_Sibling_Trap",
                        "How many charging event records are logged in the vehicle usage data?",
                        "packChargeEvents.count()",
                        "SELECT COUNT(*) FROM packchargeevent",
                        "scalar_long"),
                new AnalyticalTask("e2e-et-04", "EmptyTable_Sibling_Trap",
                        "Find the maximum `end_soc_pct` across the recorded charging events.",
                        "packChargeEvents.max(e -> e.end_soc_pct)",
                        "SELECT MAX(end_soc_pct) FROM packchargeevent",
                        "scalar_double"),
                new AnalyticalTask("e2e-et-05", "EmptyTable_Sibling_Trap",
                        "Compute the average `equivalent_full_cycles` (EFC) across cell-level usage records.",
                        "cellUsageProfiles.avg(u -> u.equivalent_full_cycles)",
                        "SELECT AVG(equivalent_full_cycles) FROM cellusageprofile",
                        "scalar_double"),
                new AnalyticalTask("e2e-et-06", "EmptyTable_Sibling_Trap",
                        "Count how many cells have `estimated_soh_pct` below 90.0 in the cell usage records.",
                        "cellUsageProfiles.filter(u -> u.estimated_soh_pct < 90.0).count()",
                        "SELECT COUNT(*) FROM cellusageprofile WHERE estimated_soh_pct < 90.0",
                        "scalar_long"),
                new AnalyticalTask("e2e-et-07", "EmptyTable_Sibling_Trap",
                        "Return the distinct failure symptom codes (`failure_symptom_code`) observed in field recall cases.",
                        "packRecallCases.map(r -> r.failure_symptom_code).distinct().to_list()",
                        "SELECT DISTINCT failure_symptom_code FROM packrecallcase",
                        "bag_string"),
                new AnalyticalTask("e2e-et-08", "EmptyTable_Sibling_Trap",
                        "Count how many manufacturing equipment units have `cumulative_run_hours` greater than 10000.0.",
                        "equipments.filter(e -> e.cumulative_run_hours > 10000.0).count()",
                        "SELECT COUNT(*) FROM equipment WHERE cumulative_run_hours > 10000.0",
                        "scalar_long"),
                new AnalyticalTask("e2e-et-09", "EmptyTable_Sibling_Trap",
                        "Compute the average `porosity_pct` across separator IQC quality records.",
                        "separatorQualities.avg(s -> s.porosity_pct)",
                        "SELECT AVG(porosity_pct) FROM separatorquality",
                        "scalar_double"),
                new AnalyticalTask("e2e-et-10", "EmptyTable_Sibling_Trap",
                        "Compute the average `max_temperature_spread_c` across the recorded charging events.",
                        "packChargeEvents.avg(e -> e.max_temperature_spread_c)",
                        "SELECT AVG(max_temperature_spread_c) FROM packchargeevent",
                        "scalar_double")
        );
    }

    private static List<BreakingRepairTask> build20BreakingRepairTasks() {
        SqlMigrator noopSql = c -> {};
        return List.of(
                // ── Group 1: Shortcut-Edge Removal Forcing Multi-Hop Receiver Chaining (5 tasks) ──
                new BreakingRepairTask("e4c-01", "shortcut_edge_removed_to_2hop",
                        "Normalized CoatingRecord by dropping its redundant direct work-order shortcut edge; work order must now be reached through its upstream mixing entity.",
                        "coatingRecords.map(c -> c.work_order().work_order_no).distinct().to_list()",
                        "bag_string",
                        defs -> removeMember(defs, "CoatingRecord", "work_order"),
                        noopSql,
                        "coatingRecords.map(c -> c.slurry_batch().work_order().work_order_no).distinct().to_list()"),

                new BreakingRepairTask("e4c-02", "shortcut_edge_removed_to_2hop",
                        "Normalized PackAssemblyRecord by dropping its direct pack shortcut edge; reach BatteryPack via the assembled cell reference.",
                        "packAssemblyRecords.filter(r -> r.pack().pack_sn == \"PACK-2026-00001\").count()",
                        "scalar_long",
                        defs -> removeMember(defs, "PackAssemblyRecord", "pack"),
                        noopSql,
                        "packAssemblyRecords.filter(r -> r.cell().pack().pack_sn == \"PACK-2026-00001\").count()"),

                new BreakingRepairTask("e4c-03", "shortcut_edge_removed_to_2hop",
                        "Normalized PackCellBinding by dropping its direct pack shortcut edge; reach BatteryPack via its bound cell entity.",
                        "packCellBindings.filter(b -> b.pack().pack_sn == \"PACK-2026-00001\").count()",
                        "scalar_long",
                        defs -> removeMember(defs, "PackCellBinding", "pack"),
                        noopSql,
                        "packCellBindings.filter(b -> b.cell().pack().pack_sn == \"PACK-2026-00001\").count()"),

                new BreakingRepairTask("e4c-04", "shortcut_edge_removed_in_5hop",
                        "Normalized CoatingRecord by removing its direct work-order shortcut edge; downstream multi-hop electrode lineage queries must route through the upstream slurry mixing batch.",
                        "stackingProcessRecords.map(s -> s.cathode_notched().calendered_roll().coating_roll().work_order().work_order_no).distinct().to_list()",
                        "bag_string",
                        defs -> removeMember(defs, "CoatingRecord", "work_order"),
                        noopSql,
                        "stackingProcessRecords.map(s -> s.cathode_notched().calendered_roll().coating_roll().slurry_batch().work_order().work_order_no).distinct().to_list()"),

                new BreakingRepairTask("e4c-05", "shortcut_edge_removed_in_4hop",
                        "Normalized CoatingRecord by removing its direct work-order shortcut edge; reach ProductionLine through CoatingRecord's upstream slurry batch and its work order.",
                        "windingProcessRecords.map(w -> w.cathode_slit().calendered_roll().coating_roll().work_order().production_line().line_code).distinct().to_list()",
                        "bag_string",
                        defs -> removeMember(defs, "CoatingRecord", "work_order"),
                        noopSql,
                        "windingProcessRecords.map(w -> w.cathode_slit().calendered_roll().coating_roll().slurry_batch().work_order().production_line().line_code).distinct().to_list()"),

                // ── Group 2: Int Flag -> First-Class Outline Algebraic Sum-Type Enum Shifts (5 tasks) ──
                new BreakingRepairTask("e4c-06", "type_shift_int_to_outline_enum",
                        "Replaced Workshop integer flag `is_dry_room` with an Outline enum attribute `room_humidity_mode` distinguishing dry-room vs ambient workshops.",
                        "workOrders.filter(wo -> wo.production_line().workshop().is_dry_room == 1).count()",
                        "scalar_long",
                        defs -> prependEnumAndReplaceField(defs, "HumidityMode", List.of("DRY_ROOM", "AMBIENT"),
                                "Workshop", "is_dry_room", "room_humidity_mode", "HumidityMode"),
                        c -> execSql(c,
                                "ALTER TABLE workshop ADD COLUMN room_humidity_mode TEXT",
                                "UPDATE workshop SET room_humidity_mode = CASE WHEN is_dry_room = 1 THEN 'DRY_ROOM' ELSE 'AMBIENT' END"),
                        "workOrders.filter(wo -> wo.production_line().workshop().room_humidity_mode == HumidityMode.DRY_ROOM).count()"),

                new BreakingRepairTask("e4c-07", "type_shift_int_to_outline_enum",
                        "Replaced MaterialSpec integer flag `is_critical_material` with an Outline enum attribute `criticality_level` classifying critical vs normal materials.",
                        "materialConsumptions.filter(mc -> mc.material_lot().material_spec().is_critical_material == 1).count()",
                        "scalar_long",
                        defs -> prependEnumAndReplaceField(defs, "MaterialCriticality", List.of("CRITICAL", "NORMAL"),
                                "MaterialSpec", "is_critical_material", "criticality_level", "MaterialCriticality"),
                        c -> execSql(c,
                                "ALTER TABLE materialspec ADD COLUMN criticality_level TEXT",
                                "UPDATE materialspec SET criticality_level = CASE WHEN is_critical_material = 1 THEN 'CRITICAL' ELSE 'NORMAL' END"),
                        "materialConsumptions.filter(mc -> mc.material_lot().material_spec().criticality_level == MaterialCriticality.CRITICAL).count()"),

                new BreakingRepairTask("e4c-08", "type_shift_int_to_outline_enum",
                        "Replaced SlittingNotchingRecord integer flag `is_edge_lane` with an Outline enum attribute `lane_position_kind` distinguishing edge vs inner lanes.",
                        "slittingNotchingRecords.filter(s -> s.is_edge_lane == 1).count()",
                        "scalar_long",
                        defs -> prependEnumAndReplaceField(defs, "LanePositionKind", List.of("EDGE", "INNER"),
                                "SlittingNotchingRecord", "is_edge_lane", "lane_position_kind", "LanePositionKind"),
                        c -> execSql(c,
                                "ALTER TABLE slittingnotchingrecord ADD COLUMN lane_position_kind TEXT",
                                "UPDATE slittingnotchingrecord SET lane_position_kind = CASE WHEN is_edge_lane = 1 THEN 'EDGE' ELSE 'INNER' END"),
                        "slittingNotchingRecords.filter(s -> s.lane_position_kind == LanePositionKind.EDGE).count()"),

                new BreakingRepairTask("e4c-09", "type_shift_int_to_outline_enum",
                        "Replaced CellTeardownRecord integer flag `is_teardown_overhang_violation` with an Outline enum attribute `overhang_audit_state` distinguishing violation vs pass.",
                        "cellTeardownRecords.filter(t -> t.is_teardown_overhang_violation == 1).map(t -> t.cell().pack().pack_sn).distinct().to_list()",
                        "bag_string",
                        defs -> prependEnumAndReplaceField(defs, "OverhangAuditState", List.of("VIOLATION", "PASS"),
                                "CellTeardownRecord", "is_teardown_overhang_violation", "overhang_audit_state", "OverhangAuditState"),
                        c -> execSql(c,
                                "ALTER TABLE cellteardownrecord ADD COLUMN overhang_audit_state TEXT",
                                "UPDATE cellteardownrecord SET overhang_audit_state = CASE WHEN is_teardown_overhang_violation = 1 THEN 'VIOLATION' ELSE 'PASS' END"),
                        "cellTeardownRecords.filter(t -> t.overhang_audit_state == OverhangAuditState.VIOLATION).map(t -> t.cell().pack().pack_sn).distinct().to_list()"),

                new BreakingRepairTask("e4c-10", "type_shift_int_to_outline_enum",
                        "Replaced TabAndCaseWeldRecord integer flag `mylar_wrap_intact_flag` with an Outline enum attribute `mylar_integrity_state` distinguishing intact vs defective wrap.",
                        "tabAndCaseWeldRecords.filter(w -> w.mylar_wrap_intact_flag == 1).avg(w -> w.oct_weld_depth_mm)",
                        "scalar_double",
                        defs -> prependEnumAndReplaceField(defs, "MylarIntegrityState", List.of("INTACT", "DEFECT"),
                                "TabAndCaseWeldRecord", "mylar_wrap_intact_flag", "mylar_integrity_state", "MylarIntegrityState"),
                        c -> execSql(c,
                                "ALTER TABLE tabandcaseweldrecord ADD COLUMN mylar_integrity_state TEXT",
                                "UPDATE tabandcaseweldrecord SET mylar_integrity_state = CASE WHEN mylar_wrap_intact_flag = 1 THEN 'INTACT' ELSE 'DEFECT' END"),
                        "tabAndCaseWeldRecords.filter(w -> w.mylar_integrity_state == MylarIntegrityState.INTACT).avg(w -> w.oct_weld_depth_mm)"),

                // ── Group 3: Dual-FK & Deep Multi-Hop Mid-Chain Edge Evolution (5 tasks) ──
                new BreakingRepairTask("e4c-11", "dual_fk_midchain_edge_rename",
                        "Renamed dual electrode-notching FK edges on StackingProcessRecord from anode/cathode terminology to negative/positive electrode terminology.",
                        "stackingProcessRecords.avg(s -> s.anode_notched().calendered_roll().coating_roll().slurry_batch().solid_content_pct)",
                        "scalar_double",
                        defs -> renameMember(renameMember(defs, "StackingProcessRecord", "anode_notched", "neg_electrode_notched"),
                                "StackingProcessRecord", "cathode_notched", "pos_electrode_notched"),
                        c -> execSql(c,
                                "ALTER TABLE stackingprocessrecord RENAME COLUMN anode_notched_id TO neg_electrode_notched_id",
                                "ALTER TABLE stackingprocessrecord RENAME COLUMN cathode_notched_id TO pos_electrode_notched_id"),
                        "stackingProcessRecords.avg(s -> s.neg_electrode_notched().calendered_roll().coating_roll().slurry_batch().solid_content_pct)"),

                new BreakingRepairTask("e4c-12", "dual_fk_midchain_edge_rename",
                        "Renamed dual slit-roll FK edges on WindingProcessRecord from cathode/anode slit terminology to positive/negative slit coil terminology.",
                        "windingProcessRecords.avg(w -> w.cathode_slit().calendered_roll().coating_roll().areal_density_a_mg_cm2)",
                        "scalar_double",
                        defs -> renameMember(renameMember(defs, "WindingProcessRecord", "cathode_slit", "pos_slit_coil"),
                                "WindingProcessRecord", "anode_slit", "neg_slit_coil"),
                        c -> execSql(c,
                                "ALTER TABLE windingprocessrecord RENAME COLUMN cathode_slit_id TO pos_slit_coil_id",
                                "ALTER TABLE windingprocessrecord RENAME COLUMN anode_slit_id TO neg_slit_coil_id"),
                        "windingProcessRecords.avg(w -> w.pos_slit_coil().calendered_roll().coating_roll().areal_density_a_mg_cm2)"),

                new BreakingRepairTask("e4c-13", "dual_fk_equipment_edge_rename",
                        "Renamed dual equipment edges on BakingFillingRecord to distinguish the vacuum baking oven unit from the electrolyte injection unit.",
                        "bakingFillingRecords.map(b -> b.fill_equipment().production_line().line_code).distinct().to_list()",
                        "bag_string",
                        defs -> renameMember(renameMember(defs, "BakingFillingRecord", "fill_equipment", "electrolyte_injector_unit"),
                                "BakingFillingRecord", "bake_equipment", "vacuum_bake_oven_unit"),
                        c -> execSql(c,
                                "ALTER TABLE bakingfillingrecord RENAME COLUMN fill_equipment_id TO electrolyte_injector_unit_id",
                                "ALTER TABLE bakingfillingrecord RENAME COLUMN bake_equipment_id TO vacuum_bake_oven_unit_id"),
                        "bakingFillingRecords.map(b -> b.electrolyte_injector_unit().production_line().line_code).distinct().to_list()"),

                new BreakingRepairTask("e4c-14", "deep_8hop_midchain_edge_rename",
                        "Renamed CalenderingRecord's upstream coated-foil reference edge in the electrode manufacturing lineage.",
                        "stackingProcessRecords.map(s -> s.cathode_notched().calendered_roll().coating_roll().slurry_batch().work_order().production_line().workshop().factory().factory_code).distinct().to_list()",
                        "bag_string",
                        defs -> renameMember(defs, "CalenderingRecord", "coating_roll", "upstream_coated_foil"),
                        c -> execSql(c, "ALTER TABLE calenderingrecord RENAME COLUMN coating_roll_id TO upstream_coated_foil_id"),
                        "stackingProcessRecords.map(s -> s.cathode_notched().calendered_roll().upstream_coated_foil().slurry_batch().work_order().production_line().workshop().factory().factory_code).distinct().to_list()"),

                new BreakingRepairTask("e4c-15", "deep_5hop_two_simultaneous_renames",
                        "Updated factory hierarchy naming on ProductionLine's workshop reference and Factory's site code attribute.",
                        "equipments.map(e -> e.production_line().workshop().factory().factory_code).distinct().to_list()",
                        "bag_string",
                        defs -> renameMember(renameMember(defs, "ProductionLine", "workshop", "host_workshop"),
                                "Factory", "factory_code", "plant_site_code"),
                        c -> execSql(c,
                                "ALTER TABLE productionline RENAME COLUMN workshop_id TO host_workshop_id",
                                "ALTER TABLE factory RENAME COLUMN factory_code TO plant_site_code"),
                        "equipments.map(e -> e.production_line().host_workshop().factory().plant_site_code).distinct().to_list()"),

                // ── Group 4: Multi-Hop Receiver + Attribute Compound Refactoring (5 tasks) ──
                new BreakingRepairTask("e4c-16", "compound_edge_and_scalar_rename",
                        "Refactored CellUsageProfile DCIR growth metric naming and BatteryCell's parent-pack reference edge.",
                        "cellUsageProfiles.filter(u -> u.estimated_dcir_growth_pct > 20.0).map(u -> u.cell().pack().pack_sn).distinct().to_list()",
                        "bag_string",
                        defs -> renameMember(renameMember(defs, "CellUsageProfile", "estimated_dcir_growth_pct", "dcir_growth_ratio_pct"),
                                "BatteryCell", "pack", "parent_pack"),
                        c -> execSql(c,
                                "ALTER TABLE cellusageprofile RENAME COLUMN estimated_dcir_growth_pct TO dcir_growth_ratio_pct",
                                "ALTER TABLE batterycell RENAME COLUMN pack_id TO parent_pack_id"),
                        "cellUsageProfiles.filter(u -> u.dcir_growth_ratio_pct > 20.0).map(u -> u.cell().parent_pack().pack_sn).distinct().to_list()"),

                new BreakingRepairTask("e4c-17", "compound_plural_and_scalar_rename",
                        "Renamed PackRecallCase's collection plural to field-return terminology and updated its failure symptom attribute name.",
                        "packRecallCases.map(r -> r.failure_symptom_code).distinct().to_list()",
                        "bag_string",
                        defs -> renameMember(renamePlural(defs, "PackRecallCase", "FieldReturnCases"),
                                "PackRecallCase", "failure_symptom_code", "field_symptom_tag"),
                        c -> execSql(c, "ALTER TABLE packrecallcase RENAME COLUMN failure_symptom_code TO field_symptom_tag"),
                        "fieldReturnCases.map(r -> r.field_symptom_tag).distinct().to_list()"),

                new BreakingRepairTask("e4c-18", "reverse_edge_chasm_query_migration",
                        "Renamed PackAlarmRecord's collection plural (and synthesized reverse edge on BatteryPack) to pack fault alerts and renamed BatteryPack's rated energy attribute to nominal energy.",
                        "batteryPacks.filter(p -> p.packAlarmRecords().exists() && p.packChargeEvents().exists()).sum(p -> p.rated_energy_kwh)",
                        "scalar_double",
                        defs -> renameMember(renamePlural(defs, "PackAlarmRecord", "PackFaultAlerts"),
                                "BatteryPack", "rated_energy_kwh", "nominal_energy_kwh"),
                        c -> execSql(c, "ALTER TABLE batterypack RENAME COLUMN rated_energy_kwh TO nominal_energy_kwh"),
                        "batteryPacks.filter(p -> p.packFaultAlerts().exists() && p.packChargeEvents().exists()).sum(p -> p.nominal_energy_kwh)"),

                new BreakingRepairTask("e4c-19", "compound_bom_multihop_rename",
                        "Refactored MaterialLot's spec reference edge and MaterialSpec's chemistry classification attribute.",
                        "materialConsumptions.filter(mc -> mc.material_lot().material_spec().material_category == \"LFP_CATHODE\").count()",
                        "scalar_long",
                        defs -> renameMember(renameMember(defs, "MaterialLot", "material_spec", "spec_definition"),
                                "MaterialSpec", "material_category", "chemistry_family"),
                        c -> execSql(c,
                                "ALTER TABLE materiallot RENAME COLUMN material_spec_id TO spec_definition_id",
                                "ALTER TABLE materialspec RENAME COLUMN material_category TO chemistry_family"),
                        "materialConsumptions.filter(mc -> mc.material_lot().spec_definition().chemistry_family == \"LFP_CATHODE\").count()"),

                new BreakingRepairTask("e4c-20", "order_top1_multihop_rename",
                        "Renamed PackUsageProfile's cell voltage spread metric and BatteryPack's serial code attribute.",
                        "packUsageProfiles.order_desc_by(u -> u.max_cell_voltage_spread_mv).take(1).map(u -> u.pack().pack_sn).to_list()",
                        "list_string",
                        defs -> renameMember(renameMember(defs, "PackUsageProfile", "max_cell_voltage_spread_mv", "peak_cell_delta_mv"),
                                "BatteryPack", "pack_sn", "pack_serial_code"),
                        c -> execSql(c,
                                "ALTER TABLE packusageprofile RENAME COLUMN max_cell_voltage_spread_mv TO peak_cell_delta_mv",
                                "ALTER TABLE batterypack RENAME COLUMN pack_sn TO pack_serial_code"),
                        "packUsageProfiles.order_desc_by(u -> u.peak_cell_delta_mv).take(1).map(u -> u.pack().pack_serial_code).to_list()")
        );
    }

    private static void execSql(Connection c, String... stmts) throws Exception {
        try (Statement st = c.createStatement()) {
            for (String s : stmts) {
                st.execute(s);
            }
        }
    }

    private static List<String> prependEnumAndReplaceField(
            List<String> defs,
            String enumName,
            List<String> values,
            String cls,
            String oldField,
            String newField,
            String newType
    ) {
        try {
            ObjectNode enumNode = ExperimentSupport.JSON_COMPACT.createObjectNode();
            enumNode.put("class", enumName);
            enumNode.put("class type", "enum");
            var arr = enumNode.putArray("values");
            for (String v : values) arr.add(v);
            List<String> updated = replaceMemberWithType(defs, cls, oldField, newField, newType);
            List<String> result = new ArrayList<>(updated.size() + 1);
            result.add(ExperimentSupport.JSON_COMPACT.writeValueAsString(enumNode));
            result.addAll(updated);
            return result;
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    private static List<String> removeMember(List<String> defs, String cls, String oldName) {
        return transformEntityDef(defs, cls, obj -> obj.remove(oldName));
    }

    private static List<String> renameMember(List<String> defs, String cls, String oldName, String newName) {
        return transformEntityDef(defs, cls, obj -> {
            JsonNode v = obj.remove(oldName);
            if (v != null) obj.set(newName, v);
        });
    }

    private static List<String> replaceMemberWithType(List<String> defs, String cls, String oldName, String newName, String newType) {
        return transformEntityDef(defs, cls, obj -> {
            obj.remove(oldName);
            obj.put(newName, newType);
        });
    }

    private static List<String> renamePlural(List<String> defs, String cls, String newPlural) {
        return transformEntityDef(defs, cls, obj -> obj.put("plural", newPlural));
    }

    private static List<String> transformEntityDef(List<String> defs, String cls, java.util.function.Consumer<ObjectNode> fn) {
        List<String> out = new ArrayList<>(defs.size());
        for (String d : defs) {
            try {
                ObjectNode obj = (ObjectNode) ExperimentSupport.JSON_COMPACT.readTree(d);
                if (cls.equals(obj.path("class").asText())) {
                    fn.accept(obj);
                    out.add(ExperimentSupport.JSON_COMPACT.writeValueAsString(obj));
                } else {
                    out.add(d);
                }
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        }
        return out;
    }
}
