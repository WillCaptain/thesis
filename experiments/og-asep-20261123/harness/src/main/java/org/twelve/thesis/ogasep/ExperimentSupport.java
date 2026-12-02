package org.twelve.thesis.ogasep;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import org.twelve.entitir.bff.schema.BffDictionaryLoader;
import org.twelve.entitir.bff.schema.BffWorldSchemas;
import org.twelve.entitir.bff.server.BffOutlineWorld;
import org.twelve.entitir.bff.sim.BffSimulation;
import org.twelve.entitir.ontology.db.EntitirRepository;
import org.twelve.entitir.ontology.db.PostgreSQLRepository;
import org.twelve.entitir.ontology.db.SQLiteRepository;
import org.twelve.entitir.ontology.schema.EntitySchema;
import org.twelve.entitir.ontology.world.OntologyWorld;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.*;
import java.time.Instant;
import java.util.*;

/** Shared deterministic fixtures, PostgreSQL mirroring, normalization, and JSON/JSONL IO. */
public final class ExperimentSupport {

    public static final ObjectMapper JSON = new ObjectMapper().enable(SerializationFeature.INDENT_OUTPUT);
    public static final ObjectMapper JSON_COMPACT = new ObjectMapper();

    public static final Path HARNESS_DIR = Path.of("").toAbsolutePath();
    public static final Path BATTERY_DICT_DIR = HARNESS_DIR.resolve("src/main/resources/battery");
    public static final Path KNOWLEDGE_DEFS_PATH = HARNESS_DIR.resolve("src/main/resources/ontology-rag/knowledge-world-definitions.json");
    public static final Path RESULTS_ROOT = HARNESS_DIR.getParent().resolve("results");
    public static final Path FIXTURES_DIR = RESULTS_ROOT.resolve("fixtures");

    public static final String PG_HOST = System.getenv().getOrDefault("OG_ASEP_PG_HOST", "127.0.0.1");
    public static final String PG_PORT = System.getenv().getOrDefault("OG_ASEP_PG_PORT", "5432");
    public static final String PG_USER = System.getenv().getOrDefault("OG_ASEP_PG_USER", System.getProperty("user.name"));
    public static final String PG_PASS = System.getenv().getOrDefault("OG_ASEP_PG_PASS", "");

    private ExperimentSupport() {}

    public static BffDictionaryLoader loadBatteryDictionary() {
        return new BffDictionaryLoader(BATTERY_DICT_DIR);
    }

    public static List<String> loadBatteryDefinitions() {
        return BffWorldSchemas.buildEntityDefinitions(loadBatteryDictionary());
    }

    public static List<String> loadKnowledgeDefinitions() throws IOException {
        JsonNode root = JSON.readTree(KNOWLEDGE_DEFS_PATH.toFile());
        List<String> defs = new ArrayList<>();
        for (JsonNode n : root) {
            defs.add(JSON_COMPACT.writeValueAsString(n));
        }
        return List.copyOf(defs);
    }

    /** Seeds the canonical battery-forecast SQLite fixture once and caches it under results/fixtures/. */
    public static Path ensureBatterySqliteFixture(int packs, long seed) throws Exception {
        Files.createDirectories(FIXTURES_DIR);
        Path dbPath = FIXTURES_DIR.resolve("battery-p" + packs + "-seed" + seed + ".db");
        Path doneMarker = FIXTURES_DIR.resolve("battery-p" + packs + "-seed" + seed + ".ready");
        if (Files.exists(dbPath) && Files.exists(doneMarker)) {
            return dbPath;
        }
        // Clean partial files if any
        Files.deleteIfExists(dbPath);
        Files.deleteIfExists(dbPath.resolveSibling(dbPath.getFileName() + "-wal"));
        Files.deleteIfExists(dbPath.resolveSibling(dbPath.getFileName() + "-shm"));
        Files.deleteIfExists(dbPath.resolveSibling(dbPath.getFileName() + ".dataset-id"));
        Files.deleteIfExists(dbPath.resolveSibling(dbPath.getFileName() + ".schema-version"));
        Files.deleteIfExists(dbPath.resolveSibling(dbPath.getFileName() + ".model.json"));
        Files.deleteIfExists(dbPath.resolveSibling(dbPath.getFileName() + ".owner.lock"));

        BffDictionaryLoader dict = loadBatteryDictionary();
        try (BffOutlineWorld bw = new BffOutlineWorld(dbPath, dict)) {
            BffSimulation.generate(bw, packs, seed);
        }
        Files.writeString(doneMarker, Instant.now().toString() + "\n");
        return dbPath;
    }

    /** Creates a fresh disposable PostgreSQL database and returns its JDBC URL. */
    public static String createDisposablePostgresDb(String dbName) throws SQLException {
        String adminUrl = "jdbc:postgresql://" + PG_HOST + ":" + PG_PORT + "/postgres";
        try (Connection c = DriverManager.getConnection(adminUrl, PG_USER, PG_PASS);
             Statement st = c.createStatement()) {
            st.execute("DROP DATABASE IF EXISTS " + dbName + " WITH (FORCE)");
            st.execute("CREATE DATABASE " + dbName);
        }
        return "jdbc:postgresql://" + PG_HOST + ":" + PG_PORT + "/" + dbName + "?sslmode=disable&connectTimeout=30&socketTimeout=60";
    }

    public static void dropDisposablePostgresDb(String dbName) {
        String adminUrl = "jdbc:postgresql://" + PG_HOST + ":" + PG_PORT + "/postgres";
        try (Connection c = DriverManager.getConnection(adminUrl, PG_USER, PG_PASS);
             Statement st = c.createStatement()) {
            st.execute("DROP DATABASE IF EXISTS " + dbName + " WITH (FORCE)");
        } catch (SQLException ignored) {
            // best-effort cleanup
        }
    }

    /**
     * Mirrors every table in {@code world.schemas()} from {@code sqlitePath} into {@code pgUrl},
     * preserving exact row IDs and resetting PostgreSQL sequences.
     */
    public static long mirrorSqliteToPostgres(Path sqlitePath,
                                              OntologyWorld pgWorld,
                                              PostgreSQLRepository pgRepo,
                                              String pgUrl) throws SQLException {
        for (EntitySchema schema : pgWorld.schemas().values()) {
            pgRepo.createTable(schema);
        }
        long totalCopied = 0;
        try (Connection src = DriverManager.getConnection("jdbc:sqlite:" + sqlitePath.toAbsolutePath());
             Connection dst = DriverManager.getConnection(pgUrl, PG_USER, PG_PASS)) {
            dst.setAutoCommit(false);
            for (EntitySchema schema : pgWorld.schemas().values()) {
                String table = schema.tableName();
                List<String> cols = new ArrayList<>();
                cols.add("id");
                for (String col : schema.dbColumns().keySet()) {
                    if (!"id".equals(col)) cols.add(col);
                }
                String colList = String.join(", ", cols);
                String placeholders = String.join(", ", Collections.nCopies(cols.size(), "?"));
                String selectSql = "SELECT " + colList + " FROM " + table + " ORDER BY id";
                String insertSql = "INSERT INTO " + table + " (" + colList + ") VALUES (" + placeholders + ")";
                try (Statement sst = src.createStatement();
                     ResultSet rs = sst.executeQuery(selectSql);
                     PreparedStatement pst = dst.prepareStatement(insertSql)) {
                    int batchCount = 0;
                    while (rs.next()) {
                        for (int i = 1; i <= cols.size(); i++) {
                            Object val = rs.getObject(i);
                            if (val == null) {
                                pst.setObject(i, null);
                            } else if (val instanceof Integer iv) {
                                pst.setLong(i, iv.longValue());
                            } else if (val instanceof Long lv) {
                                pst.setLong(i, lv);
                            } else if (val instanceof Number nv) {
                                pst.setDouble(i, nv.doubleValue());
                            } else {
                                pst.setString(i, val.toString());
                            }
                        }
                        pst.addBatch();
                        batchCount++;
                        totalCopied++;
                        if (batchCount % 500 == 0) {
                            pst.executeBatch();
                        }
                    }
                    if (batchCount % 500 != 0) {
                        pst.executeBatch();
                    }
                }
                try (Statement seqSt = dst.createStatement()) {
                    seqSt.execute("SELECT setval(pg_get_serial_sequence('" + table + "', 'id'), COALESCE((SELECT MAX(id) FROM " + table + "), 1), true)");
                } catch (SQLException ignored) {
                    // ignore if sequence not present
                }
            }
            dst.commit();
        }
        return totalCopied;
    }

    /** Executes an independent reference SQL query directly over JDBC. */
    public static Object runReferenceSql(Connection conn, String sql, String mode) throws SQLException {
        try (Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            return switch (mode) {
                case "scalar_long" -> rs.next() ? rs.getLong(1) : 0L;
                case "scalar_double" -> {
                    if (!rs.next()) yield 0.0;
                    Object o = rs.getObject(1);
                    yield o == null ? 0.0 : ((Number) o).doubleValue();
                }
                case "scalar_bool" -> rs.next() && rs.getLong(1) != 0L;
                case "scalar_string" -> rs.next() ? rs.getString(1) : null;
                case "list_string", "bag_string" -> {
                    List<String> out = new ArrayList<>();
                    while (rs.next()) out.add(rs.getString(1));
                    yield out;
                }
                case "list_long", "bag_long" -> {
                    List<Long> out = new ArrayList<>();
                    while (rs.next()) out.add(rs.getLong(1));
                    yield out;
                }
                case "map_long" -> {
                    Map<String, Long> out = new LinkedHashMap<>();
                    while (rs.next()) {
                        String k = rs.getString(1);
                        out.put(k == null ? "null" : k, rs.getLong(2));
                    }
                    yield out;
                }
                default -> throw new IllegalArgumentException("Unknown reference SQL mode: " + mode);
            };
        }
    }

    /** Compares two query results according to comparison semantics. */
    public static boolean valuesEquivalent(Object actual, Object expected, String mode) {
        if (actual == null && expected == null) return true;
        if (actual == null || expected == null) return false;
        return switch (mode) {
            case "scalar_long" -> toLong(actual) == toLong(expected);
            case "scalar_double" -> Math.abs(toDouble(actual) - toDouble(expected)) <= 1e-4;
            case "scalar_bool" -> Boolean.parseBoolean(actual.toString()) == Boolean.parseBoolean(expected.toString());
            case "scalar_string" -> Objects.equals(String.valueOf(actual), String.valueOf(expected));
            case "list_string" -> toStringList(actual).equals(toStringList(expected));
            case "bag_string" -> {
                List<String> a = new ArrayList<>(toStringList(actual));
                List<String> b = new ArrayList<>(toStringList(expected));
                Collections.sort(a);
                Collections.sort(b);
                yield a.equals(b);
            }
            case "list_long" -> toLongList(actual).equals(toLongList(expected));
            case "bag_long" -> {
                List<Long> a = new ArrayList<>(toLongList(actual));
                List<Long> b = new ArrayList<>(toLongList(expected));
                Collections.sort(a);
                Collections.sort(b);
                yield a.equals(b);
            }
            case "map_long" -> toLongMap(actual).equals(toLongMap(expected));
            default -> Objects.equals(actual, expected);
        };
    }

    private static long toLong(Object o) {
        if (o instanceof Number n) return n.longValue();
        return Long.parseLong(o.toString().trim());
    }

    private static double toDouble(Object o) {
        if (o instanceof Number n) return n.doubleValue();
        return Double.parseDouble(o.toString().trim());
    }

    private static List<String> toStringList(Object o) {
        if (o instanceof Collection<?> c) {
            List<String> out = new ArrayList<>(c.size());
            for (Object item : c) out.add(item == null ? "null" : String.valueOf(item));
            return out;
        }
        return List.of(String.valueOf(o));
    }

    private static List<Long> toLongList(Object o) {
        if (o instanceof Collection<?> c) {
            List<Long> out = new ArrayList<>(c.size());
            for (Object item : c) out.add(toLong(item));
            return out;
        }
        return List.of(toLong(o));
    }

    private static Map<String, Long> toLongMap(Object o) {
        if (o instanceof Map<?, ?> m) {
            Map<String, Long> out = new TreeMap<>();
            for (var e : m.entrySet()) {
                out.put(e.getKey() == null ? "null" : String.valueOf(e.getKey()), toLong(e.getValue()));
            }
            return out;
        }
        throw new IllegalArgumentException("Not a map: " + o);
    }

    /** Wilson 95% confidence interval [low, high] for k/n proportion. */
    public static double[] wilson95(int k, int n) {
        if (n <= 0) return new double[]{0.0, 0.0};
        double z = 1.959963984540054;
        double p = (double) k / n;
        double denom = 1.0 + z * z / n;
        double center = (p + z * z / (2.0 * n)) / denom;
        double margin = (z * Math.sqrt((p * (1.0 - p) + z * z / (4.0 * n)) / n)) / denom;
        return new double[]{
                Math.max(0.0, Math.round((center - margin) * 10000.0) / 10000.0),
                Math.min(1.0, Math.round((center + margin) * 10000.0) / 10000.0)
        };
    }

    public static void writeJson(Path path, Object data) throws IOException {
        Files.createDirectories(path.getParent());
        Files.writeString(path, JSON.writeValueAsString(data) + "\n");
    }

    public static void writeJsonl(Path path, List<Map<String, Object>> rows) throws IOException {
        Files.createDirectories(path.getParent());
        StringBuilder sb = new StringBuilder();
        for (Map<String, Object> row : rows) {
            sb.append(JSON_COMPACT.writeValueAsString(row)).append('\n');
        }
        Files.writeString(path, sb.toString());
    }

    public static String gitRev(Path repoDir) {
        try {
            Process p = new ProcessBuilder("git", "-C", repoDir.toString(), "rev-parse", "--short", "HEAD")
                    .redirectErrorStream(true).start();
            String out = new String(p.getInputStream().readAllBytes()).trim();
            return p.waitFor() == 0 ? out : "unknown";
        } catch (Exception e) {
            return "unknown";
        }
    }
}
