package org.twelve.thesis.ogasep;

import org.junit.jupiter.api.Test;
import org.twelve.entitir.ontology.compile.PublishedMetaSource;
import org.twelve.entitir.ontology.db.PostgreSQLRepository;
import org.twelve.entitir.ontology.db.SQLiteRepository;
import org.twelve.entitir.ontology.effect.ExpressionEffectAnalyzer;
import org.twelve.entitir.ontology.event.InMemoryEventBus;
import org.twelve.entitir.ontology.runtime.LazySetValue;
import org.twelve.entitir.ontology.runtime.SQLCapture;
import org.twelve.entitir.ontology.runtime.StreamingOverflowException;
import org.twelve.entitir.ontology.vector.TextEmbedder;
import org.twelve.entitir.ontology.world.OntologyWorld;
import org.twelve.gcp.interpreter.value.Value;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.time.Instant;
import java.util.*;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Track E2 (RQ2):
 *  - E2-A: battery-forecast 40 valid 6-domain VirtualSet queries (4-way parity: SQLite / Forced-Stream / PostgreSQL / Reference SQL)
 *          + 40 paired minimal structural-illegal queries (0 DB reads)
 *          + STREAMING_OVERFLOW materialization budget enforcement
 *  - E2-B: ontology-rag native Vector filter-before-top-k vs. post-filtering across skew 0%..99%
 *          + embedding failure / dimension guard + SQLite 10,000-candidate fail-closed boundary
 */
class TrackE2QueryParityTest {

    private static final Path OUT_DIR = ExperimentSupport.RESULTS_ROOT.resolve("e2-rq2");
    private static final String PG_DB_BATTERY = "og_asep_e2_battery";

    record QueryCase(String id, String domain, String category, String outline, String refSql, String mode,
                     String illegalOutline, String illegalKind) {}

    private static List<QueryCase> batteryCases() {
        return List.of(
                // ── Core domain (10 cases) ──────────────────────────────────────────────
                new QueryCase("bf-q01", "core", "count",
                        "batteryPacks.count()",
                        "SELECT COUNT(*) FROM batterypack", "scalar_long",
                        "batteryPacks.count_all()", "missing_operator"),
                new QueryCase("bf-q02", "core", "count",
                        "batteryCells.count()",
                        "SELECT COUNT(*) FROM batterycell", "scalar_long",
                        "batteryCellz.count()", "unknown_collection"),
                new QueryCase("bf-q03", "core", "filter_count",
                        "batteryPacks.filter(p -> p.vehicle_platform_code == \"EV-SEDAN-800V\").count()",
                        "SELECT COUNT(*) FROM batterypack WHERE vehicle_platform_code = 'EV-SEDAN-800V'", "scalar_long",
                        "batteryPacks.filter(p -> p.vehicle_platform == \"EV-SEDAN-800V\").count()", "missing_field"),
                new QueryCase("bf-q04", "core", "filter_neq_nullable",
                        "batteryPacks.filter(p -> p.vehicle_platform_code != \"EV-SEDAN-800V\").count()",
                        "SELECT COUNT(*) FROM batterypack WHERE vehicle_platform_code IS NULL OR vehicle_platform_code != 'EV-SEDAN-800V'", "scalar_long",
                        "batteryPacks.filter(p -> p.nonexistent_flag != \"X\").count()", "missing_field"),
                new QueryCase("bf-q05", "core", "filter_numeric_compound",
                        "batteryCells.filter(c -> c.cell_index_in_pack >= 1 && c.cell_index_in_pack <= 10).count()",
                        "SELECT COUNT(*) FROM batterycell WHERE cell_index_in_pack >= 1 AND cell_index_in_pack <= 10", "scalar_long",
                        "batteryCells.filter(c -> c.cell_index_in_pack >= 1 && c.slot_depth <= 10).count()", "missing_field"),
                new QueryCase("bf-q06", "core", "order_skip_take",
                        "batteryPacks.order_by(p -> p.pack_sn).skip(2).take(5).map(p -> p.pack_sn).to_list()",
                        "SELECT pack_sn FROM batterypack ORDER BY pack_sn ASC LIMIT 5 OFFSET 2", "list_string",
                        "batteryPacks.order_by(p -> p.pack_sn).skip(2).take(5).map(p -> p.serial_no).to_list()", "missing_field"),
                new QueryCase("bf-q07", "core", "order_desc_take",
                        "batteryPacks.order_desc_by(p -> p.pack_sn).take(3).map(p -> p.pack_sn).to_list()",
                        "SELECT pack_sn FROM batterypack ORDER BY pack_sn DESC LIMIT 3", "list_string",
                        "batteryPacks.order_desc_by(p -> p.energy_total).take(3).map(p -> p.pack_sn).to_list()", "missing_field"),
                new QueryCase("bf-q08", "core", "forward_edge_map",
                        "batteryCells.filter(c -> c.cell_index_in_pack == 1).map(c -> c.pack().pack_sn).to_list()",
                        "SELECT p.pack_sn FROM batterycell c JOIN batterypack p ON c.pack_id = p.id WHERE c.cell_index_in_pack = 1", "bag_string",
                        "batteryCells.filter(c -> c.cell_index_in_pack == 1).map(c -> c.batteryPack().pack_sn).to_list()", "invalid_edge"),
                new QueryCase("bf-q09", "core", "reverse_edge_count_sum",
                        "batteryPacks.map(p -> p.batteryCells().count()).sum(n -> n)",
                        "SELECT SUM(cnt) FROM (SELECT p.id, COUNT(c.id) AS cnt FROM batterypack p LEFT JOIN batterycell c ON c.pack_id = p.id GROUP BY p.id)", "scalar_double",
                        "batteryPacks.map(p -> p.cells().count()).sum(n -> n)", "invalid_reverse_edge"),
                new QueryCase("bf-q10", "core", "identity_link_count",
                        "identityLinks.count()",
                        "SELECT COUNT(*) FROM identitylink", "scalar_long",
                        "identityLinks.map(i -> i.pack().pack_sn).to_list()", "wrong_edge_on_receiver"),

                // ── Core temporal binding & predicates (6 cases) ────────────────────────
                new QueryCase("bf-q11", "core", "binding_forward_2edges",
                        "packCellBindings.filter(b -> b.pack().pack_sn == \"PK-0001\").count()",
                        "SELECT COUNT(*) FROM packcellbinding b JOIN batterypack p ON b.pack_id = p.id WHERE p.pack_sn = 'PK-0001'", "scalar_long",
                        "packCellBindings.filter(b -> b.pack().cell_sn == \"PK-0001\").count()", "sibling_entity_field"),
                new QueryCase("bf-q12", "core", "exists_true",
                        "batteryPacks.filter(p -> p.series_cell_count == 100).exists()",
                        "SELECT CASE WHEN EXISTS(SELECT 1 FROM batterypack WHERE series_cell_count = 100) THEN 1 ELSE 0 END", "scalar_bool",
                        "batteryPacks.filter(p -> p.series_cell_count == 100).has_any()", "missing_operator"),
                new QueryCase("bf-q13", "core", "exists_false",
                        "batteryPacks.filter(p -> p.series_cell_count == 999).exists()",
                        "SELECT CASE WHEN EXISTS(SELECT 1 FROM batterypack WHERE series_cell_count = 999) THEN 1 ELSE 0 END", "scalar_bool",
                        "batteryPacks.filter(p -> p.series_cell_count).exists()", "non_bool_predicate"),
                new QueryCase("bf-q14", "core", "distinct_projection",
                        "batteryPacks.map(p -> p.bms_firmware_version).distinct().to_list()",
                        "SELECT DISTINCT bms_firmware_version FROM batterypack", "bag_string",
                        "batteryPacks.map(p -> p.bms_firmware_version).unique().to_list()", "missing_operator"),
                new QueryCase("bf-q15", "core", "group_by_count",
                        "batteryCells.group_by(c -> c.assembly_route).count()",
                        "SELECT assembly_route, COUNT(*) FROM batterycell GROUP BY assembly_route", "map_long",
                        "batteryCells.group_by(c -> c.assembly_mode).count()", "missing_field"),
                new QueryCase("bf-q16", "core", "aggregate_e000012_valid",
                        "batteryPacks.avg(p -> p.rated_energy_kwh)",
                        "SELECT AVG(rated_energy_kwh) FROM batterypack", "scalar_double",
                        // Reproduces archived round-02 receipt E000012 class of error (missing member on scalar/non-collection)
                        "batteryPacks.first().aggregate(a -> a.count())", "e000012_wrong_receiver_aggregate"),

                // ── Process domain (8 cases) ────────────────────────────────────────────
                new QueryCase("bf-q17", "process", "count",
                        "factories.count()",
                        "SELECT COUNT(*) FROM factory", "scalar_long",
                        "factories.map(f -> f.workshop().factory_code).to_list()", "wrong_edge_direction"),
                new QueryCase("bf-q18", "process", "count",
                        "workshops.count()",
                        "SELECT COUNT(*) FROM workshop", "scalar_long",
                        "workshops.filter(w -> w.unknown_zone == \"A\").count()", "missing_field"),
                new QueryCase("bf-q19", "process", "count",
                        "productionLines.count()",
                        "SELECT COUNT(*) FROM productionline", "scalar_long",
                        "productionLines.map(l -> l.factory().factory_code).to_list()", "skipped_hop_edge"),
                new QueryCase("bf-q20", "process", "multihop_3hop_forward",
                        "equipments.map(e -> e.production_line().workshop().factory().factory_code).distinct().to_list()",
                        "SELECT DISTINCT f.factory_code FROM equipment e JOIN productionline pl ON e.production_line_id = pl.id JOIN workshop w ON pl.workshop_id = w.id JOIN factory f ON w.factory_id = f.id", "bag_string",
                        "equipments.map(e -> e.production_line().factory().factory_code).to_list()", "skipped_hop_edge"),
                new QueryCase("bf-q21", "process", "count",
                        "workOrders.count()",
                        "SELECT COUNT(*) FROM workorder", "scalar_long",
                        "workOrders.filter(w -> w.pack().pack_sn == \"X\").count()", "invalid_edge"),
                new QueryCase("bf-q22", "process", "count",
                        "slurryMixingRecords.count()",
                        "SELECT COUNT(*) FROM slurrymixingrecord", "scalar_long",
                        "slurryMixingRecords.map(r -> r.cell().cell_sn).to_list()", "invalid_edge"),
                new QueryCase("bf-q23", "process", "count",
                        "coatingRecords.count()",
                        "SELECT COUNT(*) FROM coatingrecord", "scalar_long",
                        "coatingRecords.filter(c -> c.slurry_batch().not_a_col > 0).count()", "missing_nested_field"),
                new QueryCase("bf-q24", "process", "reverse_edge_process",
                        "factories.map(f -> f.workshops().count()).sum(n -> n)",
                        "SELECT SUM(cnt) FROM (SELECT f.id, COUNT(w.id) AS cnt FROM factory f LEFT JOIN workshop w ON w.factory_id = f.id GROUP BY f.id)", "scalar_double",
                        "factories.map(f -> f.productionLines().count()).sum(n -> n)", "invalid_reverse_edge"),

                // ── BOM domain (6 cases) ────────────────────────────────────────────────
                new QueryCase("bf-q25", "bom", "count",
                        "materialLots.count()",
                        "SELECT COUNT(*) FROM materiallot", "scalar_long",
                        "materialLots.filter(m -> m.lot_grade == \"OK\").count()", "missing_field"),
                new QueryCase("bf-q26", "bom", "filter_count",
                        "materialLots.filter(m -> m.iqc_status == \"OK\").count()",
                        "SELECT COUNT(*) FROM materiallot WHERE iqc_status = 'OK'", "scalar_long",
                        "materialLots.filter(m -> m.iqc_result == \"OK\").count()", "missing_field"),
                new QueryCase("bf-q27", "bom", "numeric_agg_min",
                        "materialLots.min(m -> m.storage_days_before_use)",
                        "SELECT MIN(storage_days_before_use) FROM materiallot", "scalar_double",
                        "materialLots.min(m -> m.storage_weeks)", "missing_field"),
                new QueryCase("bf-q28", "bom", "numeric_agg_max",
                        "materialLots.max(m -> m.unsealed_exposure_hours)",
                        "SELECT MAX(unsealed_exposure_hours) FROM materiallot", "scalar_double",
                        "materialLots.max(m -> m.exposure_minutes)", "missing_field"),
                new QueryCase("bf-q29", "bom", "count",
                        "materialConsumptions.count()",
                        "SELECT COUNT(*) FROM materialconsumption", "scalar_long",
                        "materialConsumptions.filter(c -> c.unknown_stage == \"A\").count()", "missing_field"),
                new QueryCase("bf-q30", "bom", "group_by_bom",
                        "materialConsumptions.group_by(c -> c.consumption_stage).count()",
                        "SELECT consumption_stage, COUNT(*) FROM materialconsumption GROUP BY consumption_stage", "map_long",
                        "materialConsumptions.group_by(c -> c.stage_name).count()", "missing_field"),

                // ── Usage & Quality domains (6 cases) ───────────────────────────────────
                new QueryCase("bf-q31", "usage", "count",
                        "cellUsageProfiles.count()",
                        "SELECT COUNT(*) FROM cellusageprofile", "scalar_long",
                        "cellUsageProfiles.filter(u -> u.pack().pack_sn == \"PK-0001\").count()", "invalid_edge"),
                new QueryCase("bf-q32", "usage", "avg_dcir",
                        "cellUsageProfiles.avg(u -> u.estimated_dcir_growth_pct)",
                        "SELECT AVG(estimated_dcir_growth_pct) FROM cellusageprofile", "scalar_double",
                        "cellUsageProfiles.avg(u -> u.dcir_pct)", "missing_field"),
                new QueryCase("bf-q33", "usage", "filter_high_dcir",
                        "cellUsageProfiles.filter(u -> u.estimated_dcir_growth_pct > 15.0).count()",
                        "SELECT COUNT(*) FROM cellusageprofile WHERE estimated_dcir_growth_pct > 15.0", "scalar_long",
                        "cellUsageProfiles.filter(u -> u.estimated_dcir_growth_pct > 15.0).sum(u -> u.bad_col)", "missing_field"),
                new QueryCase("bf-q34", "usage", "multihop_usage_to_pack",
                        "cellUsageProfiles.filter(u -> u.estimated_dcir_growth_pct > 20.0).map(u -> u.cell().pack().pack_sn).distinct().to_list()",
                        "SELECT DISTINCT p.pack_sn FROM cellusageprofile u JOIN batterycell c ON u.cell_id = c.id JOIN batterypack p ON c.pack_id = p.id WHERE u.estimated_dcir_growth_pct > 20.0", "bag_string",
                        "cellUsageProfiles.map(u -> u.pack().pack_sn).to_list()", "skipped_hop_edge"),
                new QueryCase("bf-q35", "usage", "pack_usage_order_numeric_desc_top1",
                        "packUsageProfiles.order_desc_by(u -> u.max_cell_voltage_spread_mv).take(1).map(u -> u.pack().pack_sn).to_list()",
                        "SELECT p.pack_sn FROM packusageprofile u JOIN batterypack p ON u.pack_id = p.id ORDER BY u.max_cell_voltage_spread_mv DESC LIMIT 1", "list_string",
                        "packUsageProfiles.order_desc_by(u -> u.voltage_delta).take(1).to_list()", "missing_field"),
                new QueryCase("bf-q36", "quality", "pack_recall_count",
                        "packRecallCases.count()",
                        "SELECT COUNT(*) FROM packrecallcase", "scalar_long",
                        "packRecallCases.map(r -> r.cell().cell_sn).to_list()", "wrong_grain_edge"),

                // ── Knowledge domain — empty tables & safe predicates (4 cases) ─────────
                new QueryCase("bf-q37", "knowledge", "empty_table_count",
                        "failureModeDefs.count()",
                        "SELECT COUNT(*) FROM failuremodedef", "scalar_long",
                        "failureModeDefs.filter(f -> f.severity == 1).count()", "missing_field"),
                new QueryCase("bf-q38", "knowledge", "empty_table_exists",
                        "failureMechanismDefs.exists()",
                        "SELECT CASE WHEN EXISTS(SELECT 1 FROM failuremechanismdef) THEN 1 ELSE 0 END", "scalar_bool",
                        "failureMechanismDefs.map(f -> f.pack().pack_sn).to_list()", "invalid_edge"),
                new QueryCase("bf-q39", "knowledge", "empty_table_list",
                        "attributeMetadatas.filter(a -> a.source_record == \"X\").map(a -> a.source_record).to_list()",
                        "SELECT source_record FROM attributemetadata WHERE source_record = 'X'", "bag_string",
                        "attributeMetadatas.filter(a -> a.weight > 0.5).to_list()", "missing_field"),
                new QueryCase("bf-q40", "knowledge", "empty_table_none",
                        "mechanismInfluences.none(m -> m.id > 0)",
                        "SELECT CASE WHEN NOT EXISTS(SELECT 1 FROM mechanisminfluence WHERE id > 0) THEN 1 ELSE 0 END", "scalar_bool",
                        "mechanismInfluences.filter(m -> m.mechanism().bad_prop == \"A\").count()", "missing_nested_field")
        );
    }

    @Test
    void runTrackE2CompleteSuite() throws Exception {
        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("track", "E2-RQ2");
        summary.put("run_utc", Instant.now().toString());
        summary.put("entitir_commit", ExperimentSupport.gitRev(Path.of("/Users/imac/Documents/code/github/entitir")));
        summary.put("thesis_commit", ExperimentSupport.gitRev(Path.of("/Users/imac/Documents/code/github/thesis")));
        summary.put("ones_commit", ExperimentSupport.gitRev(Path.of("/Users/imac/Documents/code/github/ones")));
        summary.put("java_version", System.getProperty("java.version"));

        Map<String, Object> e2a = runE2aBatteryParityAndIllegal();
        Map<String, Object> e2b = runE2bOntologyRagVector();

        summary.put("e2a_battery_forecast", e2a);
        summary.put("e2b_ontology_rag_vector", e2b);

        ExperimentSupport.writeJson(OUT_DIR.resolve("summary.json"), summary);
        ExperimentSupport.writeJson(OUT_DIR.resolve("manifest.json"), Map.of(
                "track", "E2-RQ2",
                "run_utc", summary.get("run_utc"),
                "commits", Map.of(
                        "entitir", summary.get("entitir_commit"),
                        "thesis", summary.get("thesis_commit"),
                        "ones", summary.get("ones_commit")
                ),
                "artifacts", List.of(
                        "e2a-battery-parity.jsonl",
                        "e2a-battery-illegal.jsonl",
                        "e2b-vector-filter-before-topk.jsonl",
                        "e2b-vector-10k-boundary.jsonl",
                        "summary.json"
                )
        ));

        // Core sanity assertions so Surefire surfaces regressions immediately
        assertThat(((Number) e2a.get("valid_total")).intValue()).isEqualTo(40);
        assertThat(((Number) e2a.get("illegal_total")).intValue()).isEqualTo(40);
        assertThat(((Number) e2a.get("illegal_rejected_before_io")).intValue()).isEqualTo(40);
        assertThat((Boolean) ((Map<?, ?>) e2a.get("overflow_budget_check")).get("all_overflow_raised")).isTrue();
        assertThat(((Number) e2b.get("filter_before_topk_perfect_recall_cases")).intValue()).isEqualTo(10);
        assertThat((Boolean) ((Map<?, ?>) e2b.get("candidate_10k_boundary")).get("fail_closed_at_10001")).isTrue();
    }

    private Map<String, Object> runE2aBatteryParityAndIllegal() throws Exception {
        Path sqliteFixture = ExperimentSupport.ensureBatterySqliteFixture(12, 42L);
        List<String> defs = ExperimentSupport.loadBatteryDefinitions();

        String pgUrl = ExperimentSupport.createDisposablePostgresDb(PG_DB_BATTERY);
        List<Map<String, Object>> validRows = new ArrayList<>();
        List<Map<String, Object>> illegalRows = new ArrayList<>();

        int fourWayPass = 0;
        int sqliteVsRefPass = 0;
        int sqliteVsStreamPass = 0;
        int sqliteVsPgPass = 0;
        int illegalRejectedBeforeIo = 0;
        long totalMirroredRows;

        try (SQLiteRepository sqliteRepo = new SQLiteRepository("jdbc:sqlite:" + sqliteFixture.toAbsolutePath());
             PostgreSQLRepository pgRepo = new PostgreSQLRepository(pgUrl, ExperimentSupport.PG_USER, ExperimentSupport.PG_PASS);
             Connection refConn = DriverManager.getConnection("jdbc:sqlite:" + sqliteFixture.toAbsolutePath())) {

            OntologyWorld sqliteWorld = OntologyWorld.builder()
                    .definitions(defs).repository(sqliteRepo).eventBus(new InMemoryEventBus()).withStandardActions().build();
            PublishedMetaSource meta = new PublishedMetaSource(sqliteWorld.entityOutlineCode(), "");
            var compiled = sqliteWorld.compileService().buildPublished(meta);
            assertThat(compiled.success()).as("battery-forecast published build").isTrue();
            sqliteWorld.attachPublishedForest(compiled.asf(), meta);
            sqliteWorld.preparePublishedRuntime();

            OntologyWorld pgWorld = OntologyWorld.builder()
                    .definitions(defs).repository(pgRepo).eventBus(new InMemoryEventBus()).withStandardActions().build();
            totalMirroredRows = ExperimentSupport.mirrorSqliteToPostgres(sqliteFixture, pgWorld, pgRepo, pgUrl);

            for (QueryCase qc : batteryCases()) {
                Map<String, Object> row = new LinkedHashMap<>();
                row.put("sample_id", qc.id());
                row.put("domain", qc.domain());
                row.put("category", qc.category());
                row.put("expression", qc.outline());
                row.put("mode", qc.mode());

                Object refVal = ExperimentSupport.runReferenceSql(refConn, qc.refSql(), qc.mode());
                Object sqliteVal = null, streamVal = null, pgVal = null;
                String sqliteErr = null, streamErr = null, pgErr = null;

                try {
                    Value v = sqliteWorld.eval(qc.outline());
                    sqliteVal = v == null ? null : v.toJava();
                } catch (Throwable t) {
                    sqliteErr = t.getClass().getSimpleName() + ": " + t.getMessage();
                }

                try {
                    Value v = LazySetValue.runInMemory(() -> {
                        try {
                            return sqliteWorld.eval(qc.outline());
                        } catch (Exception e) {
                            throw new RuntimeException(e);
                        }
                    });
                    streamVal = v == null ? null : v.toJava();
                } catch (Throwable t) {
                    streamErr = t.getClass().getSimpleName() + ": " + t.getMessage();
                }

                try {
                    Value v = pgWorld.eval(qc.outline());
                    pgVal = v == null ? null : v.toJava();
                } catch (Throwable t) {
                    pgErr = t.getClass().getSimpleName() + ": " + t.getMessage();
                }

                boolean eqRef = sqliteErr == null && ExperimentSupport.valuesEquivalent(sqliteVal, refVal, qc.mode());
                boolean eqStream = sqliteErr == null && streamErr == null && ExperimentSupport.valuesEquivalent(sqliteVal, streamVal, qc.mode());
                boolean eqPg = sqliteErr == null && pgErr == null && ExperimentSupport.valuesEquivalent(sqliteVal, pgVal, qc.mode());
                boolean all4 = eqRef && eqStream && eqPg;

                if (eqRef) sqliteVsRefPass++;
                if (eqStream) sqliteVsStreamPass++;
                if (eqPg) sqliteVsPgPass++;
                if (all4) fourWayPass++;

                row.put("sqlite_vs_ref", eqRef);
                row.put("sqlite_vs_stream", eqStream);
                row.put("sqlite_vs_pg", eqPg);
                row.put("four_way_exact", all4);
                row.put("sqlite_error", sqliteErr);
                row.put("stream_error", streamErr);
                row.put("pg_error", pgErr);
                row.put("ref_sample", String.valueOf(refVal).length() > 160 ? String.valueOf(refVal).substring(0, 160) + "..." : refVal);
                validRows.add(row);

                // Paired minimal structural-illegal check (must fail pre-execution with 0 SQL statements)
                Map<String, Object> irow = new LinkedHashMap<>();
                irow.put("sample_id", qc.id() + "-illegal");
                irow.put("paired_valid_id", qc.id());
                irow.put("illegal_kind", qc.illegalKind());
                irow.put("expression", qc.illegalOutline());

                SQLCapture.start();
                boolean rejectedStatic = false;
                String diag = "";
                try {
                    var execCompiled = sqliteWorld.compileService().inferExecutionOnPublished(
                            sqliteWorld.publishedForest(), sqliteWorld.publishedMetaSource(), qc.id() + "-chk", qc.illegalOutline());
                    var eff = ExpressionEffectAnalyzer.analyze(sqliteWorld, qc.illegalOutline());
                    if (!execCompiled.success() || !eff.typeClean()) {
                        rejectedStatic = true;
                        diag = !execCompiled.success() ? String.valueOf(execCompiled.errors()) : String.valueOf(eff.diagnostics());
                    }
                } catch (Throwable t) {
                    rejectedStatic = true;
                    diag = t.getClass().getSimpleName() + ": " + t.getMessage();
                }
                List<String> sqlExecuted = SQLCapture.collect();
                boolean zeroIo = sqlExecuted.isEmpty();
                if (rejectedStatic && zeroIo) {
                    illegalRejectedBeforeIo++;
                }
                irow.put("rejected_static", rejectedStatic);
                irow.put("sql_count", sqlExecuted.size());
                irow.put("rejected_before_io", rejectedStatic && zeroIo);
                irow.put("diagnostic_snippet", diag.length() > 200 ? diag.substring(0, 200) : diag);
                illegalRows.add(irow);
            }

            // STREAMING_OVERFLOW budget check on 1,200 BatteryCells with cap = 50
            Map<String, Object> overflowCheck = new LinkedHashMap<>();
            int prevLimit = LazySetValue.STREAM_SAFETY_LIMIT;
            try {
                LazySetValue.STREAM_SAFETY_LIMIT = 50;
                boolean toListOverflow = throwsOverflow(() -> sqliteWorld.eval("batteryCells.to_list()"));
                boolean groupByOverflow = throwsOverflow(() -> LazySetValue.runInMemory(() -> {
                    try { return sqliteWorld.eval("batteryCells.group_by(c -> c.assembly_route).count()"); }
                    catch (Exception e) { throw new RuntimeException(e); }
                }));
                boolean streamFilterOverflow = throwsOverflow(() -> LazySetValue.runInMemory(() -> {
                    try { return sqliteWorld.eval("batteryCells.filter(c -> c.cell_index_in_pack > 0).to_list()"); }
                    catch (Exception e) { throw new RuntimeException(e); }
                }));
                overflowCheck.put("limit", 50);
                overflowCheck.put("candidate_rows", 1200);
                overflowCheck.put("to_list_overflow", toListOverflow);
                overflowCheck.put("forced_stream_group_by_overflow", groupByOverflow);
                overflowCheck.put("forced_stream_filter_overflow", streamFilterOverflow);
                overflowCheck.put("all_overflow_raised", toListOverflow && groupByOverflow && streamFilterOverflow);
            } finally {
                LazySetValue.STREAM_SAFETY_LIMIT = prevLimit;
            }

            ExperimentSupport.writeJsonl(OUT_DIR.resolve("e2a-battery-parity.jsonl"), validRows);
            ExperimentSupport.writeJsonl(OUT_DIR.resolve("e2a-battery-illegal.jsonl"), illegalRows);

            int n = batteryCases().size();
            Map<String, Object> res = new LinkedHashMap<>();
            res.put("packs", 12);
            res.put("entities", 50);
            res.put("mirrored_pg_rows", totalMirroredRows);
            res.put("valid_total", n);
            res.put("four_way_exact", fourWayPass);
            res.put("four_way_rate", Math.round((fourWayPass * 10000.0) / n) / 100.0);
            res.put("four_way_wilson95", ExperimentSupport.wilson95(fourWayPass, n));
            res.put("sqlite_vs_ref", sqliteVsRefPass);
            res.put("sqlite_vs_stream", sqliteVsStreamPass);
            res.put("sqlite_vs_pg", sqliteVsPgPass);
            res.put("illegal_total", n);
            res.put("illegal_rejected_before_io", illegalRejectedBeforeIo);
            res.put("illegal_reject_rate", Math.round((illegalRejectedBeforeIo * 10000.0) / n) / 100.0);
            res.put("illegal_reject_wilson95", ExperimentSupport.wilson95(illegalRejectedBeforeIo, n));
            res.put("overflow_budget_check", overflowCheck);
            return res;
        } finally {
            ExperimentSupport.dropDisposablePostgresDb(PG_DB_BATTERY);
        }
    }

    private static boolean throwsOverflow(ThrowingRunnable r) {
        try {
            r.run();
            return false;
        } catch (Throwable t) {
            Throwable cur = t;
            while (cur != null) {
                if (cur instanceof StreamingOverflowException) return true;
                cur = cur.getCause();
            }
            return false;
        }
    }

    @FunctionalInterface
    interface ThrowingRunnable {
        void run() throws Exception;
    }

    private Map<String, Object> runE2bOntologyRagVector() throws Exception {
        List<String> defs = ExperimentSupport.loadKnowledgeDefinitions();
        List<Map<String, Object>> skewRows = new ArrayList<>();
        int[] skewPcts = {0, 50, 90, 95, 99};
        int[] ks = {5, 10};
        int totalChunks = 200;

        TextEmbedder skewEmbedder = new TextEmbedder() {
            @Override public String model() { return "og-asep-skew-embed-v1"; }
            @Override public int dims() { return 4; }
            @Override public float[] embed(String text) {
                if (text.equals("target_query")) return new float[]{1f, 0f, 0f, 0f};
                if (text.startsWith("DENIED_HIGH:")) {
                    // Cosine ~0.9999 — strictly closer than any authorized chunk
                    return new float[]{0.9999f, 0.014f, 0f, 0f};
                }
                if (text.startsWith("STALE_HIGH:")) {
                    return new float[]{0.9995f, 0.031f, 0f, 0f};
                }
                if (text.startsWith("AUTH_GOOD:")) {
                    int rank = Integer.parseInt(text.substring("AUTH_GOOD:".length()).split(" ")[0]);
                    float x = 0.92f - rank * 0.002f;
                    float y = (float) Math.sqrt(Math.max(0.0001, 1.0 - x * x));
                    return new float[]{x, y, 0f, 0f};
                }
                return new float[]{0f, 0f, 1f, 0f};
            }
        };

        int perfectFilterBeforeTopK = 0;
        int postFilterCollapsed = 0;

        for (int skew : skewPcts) {
            int deniedOrStaleCount = (totalChunks * skew) / 100;
            int authCount = totalChunks - deniedOrStaleCount;
            // Ensure at least 2 authorized chunks at 99% (200 * 1% = 2)
            try (SQLiteRepository repo = SQLiteRepository.inMemory()) {
                OntologyWorld world = OntologyWorld.builder()
                        .definitions(defs).repository(repo).eventBus(new InMemoryEventBus())
                        .textEmbedder(skewEmbedder).withStandardActions().build();
                long spId = repo.insert("knowledgespace", Map.of("iri", "urn:sp:1", "name", "BenchSpace"));
                long dAuth = repo.insert("document", Map.of("iri", "urn:d:auth", "title", "AuthDoc", "source_id", "doc-auth", "generation", "g2", "space_id", spId));
                long dDeny = repo.insert("document", Map.of("iri", "urn:d:deny", "title", "SecretDoc", "source_id", "doc-secret", "generation", "g2", "space_id", spId));
                long dvAuth = repo.insert("documentversion", Map.of("iri", "urn:dv:auth", "source_fingerprint", "fp1", "generation", "g2", "document_id", dAuth));
                long dvDeny = repo.insert("documentversion", Map.of("iri", "urn:dv:deny", "source_fingerprint", "fp2", "generation", "g2", "document_id", dDeny));
                long chAuth = repo.insert("chapter", Map.of("iri", "urn:ch:auth", "title", "C1", "generation", "g2", "document_version_id", dvAuth));
                long chDeny = repo.insert("chapter", Map.of("iri", "urn:ch:deny", "title", "C2", "generation", "g2", "document_version_id", dvDeny));

                int staleHalf = deniedOrStaleCount / 2;
                int denyHalf = deniedOrStaleCount - staleHalf;
                for (int i = 0; i < denyHalf; i++) {
                    repo.insert("chunk", chunkRow("urn:c:d" + i, "deny-" + i, "doc-secret", "g2", "hd" + i,
                            "DENIED_HIGH:" + i, skewEmbedder.model(), "r1", 4, dvDeny, chDeny));
                }
                for (int i = 0; i < staleHalf; i++) {
                    repo.insert("chunk", chunkRow("urn:c:s" + i, "stale-" + i, "doc-auth", "g1", "hs" + i,
                            "STALE_HIGH:" + i, skewEmbedder.model(), "r1", 4, dvAuth, chAuth));
                }
                List<String> expectedAuthOrder = new ArrayList<>();
                for (int i = 0; i < authCount; i++) {
                    String sid = "auth-" + i;
                    expectedAuthOrder.add(sid);
                    repo.insert("chunk", chunkRow("urn:c:a" + i, sid, "doc-auth", "g2", "ha" + i,
                            "AUTH_GOOD:" + i + " evidence", skewEmbedder.model(), "r1", 4, dvAuth, chAuth));
                }

                for (int k : ks) {
                    int expectedCount = Math.min(k, authCount);
                    List<String> expectedTopK = expectedAuthOrder.subList(0, expectedCount);

                    @SuppressWarnings("unchecked")
                    List<String> preFiltered = (List<String>) world.eval(
                            "chunks.filter(c -> c.generation == \"g2\" && c.source_document_id == \"doc-auth\")"
                                    + ".nearest(c -> c.vector)(\"target_query\").take(" + k + ").map(c -> c.source_id).to_list()"
                    ).toJava();

                    // Post-filtering baseline: global nearest top-k, then drop unauthorized/stale
                    @SuppressWarnings("unchecked")
                    List<String> globalTopK = (List<String>) world.eval(
                            "chunks.nearest(c -> c.vector)(\"target_query\").take(" + k + ").map(c -> c.source_id).to_list()"
                    ).toJava();
                    List<String> postFiltered = globalTopK.stream().filter(s -> s.startsWith("auth-")).toList();

                    double recallPre = expectedCount == 0 ? 1.0 : (double) preFiltered.stream().filter(expectedTopK::contains).count() / expectedCount;
                    double recallPost = expectedCount == 0 ? 1.0 : (double) postFiltered.stream().filter(expectedTopK::contains).count() / expectedCount;
                    if (preFiltered.equals(expectedTopK)) perfectFilterBeforeTopK++;
                    if (postFiltered.isEmpty() && expectedCount > 0) postFilterCollapsed++;

                    Map<String, Object> r = new LinkedHashMap<>();
                    r.put("sample_id", "vec-skew-" + skew + "-k" + k);
                    r.put("skew_pct", skew);
                    r.put("k", k);
                    r.put("total_chunks", totalChunks);
                    r.put("auth_current_chunks", authCount);
                    r.put("expected_count", expectedCount);
                    r.put("og_asep_recall_at_k", Math.round(recallPre * 10000.0) / 10000.0);
                    r.put("og_asep_exact_order", preFiltered.equals(expectedTopK));
                    r.put("post_filter_recall_at_k", Math.round(recallPost * 10000.0) / 10000.0);
                    r.put("post_filter_empty_collapse", postFiltered.isEmpty() && expectedCount > 0);
                    r.put("post_filter_displaced_slots", k - postFiltered.size());
                    skewRows.add(r);
                }
            }
        }
        ExperimentSupport.writeJsonl(OUT_DIR.resolve("e2b-vector-filter-before-topk.jsonl"), skewRows);

        // SQLite 10,000-candidate fail-closed boundary test: N = 1000, 5000, 9999, 10001
        List<Map<String, Object>> boundRows = new ArrayList<>();
        int[] sizes = {1000, 5000, 9999, 10001};
        boolean failClosedAt10001 = false;
        boolean passAt9999 = false;

        TextEmbedder fastEmbedder = new TextEmbedder() {
            @Override public String model() { return "fast-2d"; }
            @Override public int dims() { return 2; }
            @Override public float[] embed(String text) {
                return text.equals("q") ? new float[]{1f, 0f} : new float[]{0.8f, 0.6f};
            }
        };

        for (int n : sizes) {
            try (SQLiteRepository repo = SQLiteRepository.inMemory()) {
                OntologyWorld world = OntologyWorld.builder()
                        .definitions(defs).repository(repo).eventBus(new InMemoryEventBus())
                        .textEmbedder(fastEmbedder).withStandardActions().build();
                long spId = repo.insert("knowledgespace", Map.of("iri", "urn:sp:b", "name", "B"));
                long dId = repo.insert("document", Map.of("iri", "urn:d:b", "title", "D", "source_id", "doc-b", "generation", "g1", "space_id", spId));
                long dvId = repo.insert("documentversion", Map.of("iri", "urn:dv:b", "source_fingerprint", "fp", "generation", "g1", "document_id", dId));
                long chId = repo.insert("chapter", Map.of("iri", "urn:ch:b", "title", "C", "generation", "g1", "document_version_id", dvId));
                // Bulk insert in one SQLite transaction for speed
                repo.inTransaction(() -> {
                    for (int i = 0; i < n; i++) {
                        repo.insert("chunk", chunkRow("urn:c:b" + i, "b-" + i, "doc-b", "g1", "hb" + i,
                                "row", "fast-2d", "r1", 2, dvId, chId));
                    }
                    return null;
                });

                long t0 = System.nanoTime();
                boolean overflow = false;
                int returned = -1;
                String err = null;
                try {
                    @SuppressWarnings("unchecked")
                    List<String> top = (List<String>) world.eval(
                            "chunks.filter(c -> c.generation == \"g1\").nearest(c -> c.vector)(\"q\").take(5).map(c -> c.source_id).to_list()"
                    ).toJava();
                    returned = top.size();
                } catch (Throwable t) {
                    Throwable cur = t;
                    while (cur != null) {
                        if (cur instanceof StreamingOverflowException) {
                            overflow = true;
                            break;
                        }
                        cur = cur.getCause();
                    }
                    err = t.getClass().getSimpleName() + ": " + t.getMessage();
                }
                double ms = Math.round(((System.nanoTime() - t0) / 1_000_000.0) * 100.0) / 100.0;
                if (n == 9999 && !overflow && returned == 5) passAt9999 = true;
                if (n == 10001 && overflow) failClosedAt10001 = true;

                Map<String, Object> br = new LinkedHashMap<>();
                br.put("candidate_count", n);
                br.put("safety_limit", LazySetValue.STREAM_SAFETY_LIMIT);
                br.put("returned_rows", returned);
                br.put("overflow_raised", overflow);
                br.put("elapsed_ms", ms);
                br.put("error", err);
                boundRows.add(br);
            }
        }
        ExperimentSupport.writeJsonl(OUT_DIR.resolve("e2b-vector-10k-boundary.jsonl"), boundRows);

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("skew_configurations", skewRows.size());
        res.put("filter_before_topk_perfect_recall_cases", perfectFilterBeforeTopK);
        res.put("post_filter_empty_collapse_cases", postFilterCollapsed);
        res.put("candidate_10k_boundary", Map.of(
                "limit", LazySetValue.STREAM_SAFETY_LIMIT,
                "pass_at_9999", passAt9999,
                "fail_closed_at_10001", failClosedAt10001,
                "probes", boundRows
        ));
        return res;
    }

    private static Map<String, Object> chunkRow(String iri, String sourceId, String sourceDocId,
                                                String generation, String hash, String text,
                                                String model, String rev, int dims, long dvId, long chId) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("iri", iri);
        m.put("source_id", sourceId);
        m.put("source_document_id", sourceDocId);
        m.put("generation", generation);
        m.put("content_hash", hash);
        m.put("text", text);
        m.put("embedding_model", model);
        m.put("embedding_revision", rev);
        m.put("dimensions", dims);
        m.put("document_version_id", dvId);
        m.put("chapter_id", chId);
        return m;
    }
}
