package org.twelve.thesis.ogasep;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;
import org.twelve.entitir.ontology.compile.PublishedMetaSource;
import org.twelve.entitir.ontology.db.SQLiteRepository;
import org.twelve.entitir.ontology.event.InMemoryEventBus;
import org.twelve.entitir.ontology.rag.OntologyRagWorld;
import org.twelve.entitir.ontology.world.OntologyWorld;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Strengthening Suite S4 (Track E2-D Ablation — Closing Methodological Boundary M-NOTE-3):
 *
 *  Evaluates whether Ontology-RAG Heavy Mode's multi-hop advantage on Official HippoRAG MuSiQue
 *  depends on the prompt `hop_type` header (`2hop` / `3hop` / `4hop`) disclosed in M-NOTE-3.
 *
 *  Controlled Design:
 *   - Corpus: Exact 11,656 official HippoRAG Wikipedia passages (`p:00000`..`p:11655`) grouped into
 *     9,838 `Document`s (`doc:00000`..`doc:09837`) + deterministic zero-LLM wikilink `EXPLICIT_REFERENCE`
 *     `DocumentLink`s inside the identical 8-Definition Spine v2 `OntologyWorld` (`musique-spine-v2.db`).
 *   - Sample: Fixed-seed (`seed=20261124`) stratified sample of `n = 120` official MuSiQue queries
 *     (`40` 2-hop, `40` 3-hop, `40` 4-hop).
 *   - Arms (all using identical `BAAI/bge-base-en-v1.5` embeddings and `claude-haiku-5-5` at temperature=0.0):
 *       1. `M1_Flat_BGE_Base`: Top-5 flat BGE-base chunks + single-turn reader (0 graph traversal)
 *       2. `Heavy_VirtualSet_With_HopTag`: Iterative VirtualSet traversal WITH `[Hop Type: 2hop/3hop/4hop]`
 *       3. `Heavy_VirtualSet_No_HopHint`: Iterative VirtualSet traversal WITHOUT any hop-depth tag!
 */
class TrackE2DMuSiQueHopAblationTest {

    private static final Path OUT_DIR = ExperimentSupport.RESULTS_ROOT.resolve("s4-musique-hop-ablation");
    private static final Path SQLITE_FIXTURE = ExperimentSupport.FIXTURES_DIR.resolve("musique-spine-v2.db");
    private static final Path JSON_FIXTURE = ExperimentSupport.FIXTURES_DIR.resolve("musique-ablation-n120-fixture.json");
    private static final Pattern CHUNK_KEY_RE = Pattern.compile("p:\\d{5}");

    @Test
    void runSuiteS4MuSiQueNoHopHintAblation() throws Exception {
        Files.createDirectories(OUT_DIR);
        assertThat(Files.exists(SQLITE_FIXTURE)).as("Missing MuSiQue SQLite fixture: " + SQLITE_FIXTURE).isTrue();
        assertThat(Files.exists(JSON_FIXTURE)).as("Missing MuSiQue JSON fixture: " + JSON_FIXTURE).isTrue();

        JsonNode fixtureRoot = ExperimentSupport.JSON.readTree(JSON_FIXTURE.toFile());
        JsonNode queriesNode = fixtureRoot.path("queries");
        assertThat(queriesNode.size()).isEqualTo(120);

        LiveLlmClient llm = new LiveLlmClient();
        AtomicInteger totalEvalCalls = new AtomicInteger(0);
        AtomicInteger validEvalCalls = new AtomicInteger(0);

        try (SQLiteRepository repo = new SQLiteRepository("jdbc:sqlite:" + SQLITE_FIXTURE.toAbsolutePath())) {
            OntologyWorld world = OntologyWorld.builder()
                    .definitions(TrackE2DOntoRagSotaAuditTest.spineV2Definitions())
                    .repository(repo)
                    .eventBus(new InMemoryEventBus())
                    .textEmbedder(OntologyRagWorld.demoEmbedder())
                    .withStandardActions()
                    .build();

            PublishedMetaSource pubMeta = new PublishedMetaSource(world.entityOutlineCode(), "");
            var pubBuilt = world.compileService().buildPublished(pubMeta);
            assertThat(pubBuilt.success()).isTrue();

            // Smoke verify world counts
            long nDocs = ((Number) world.eval("documents.count()").toJava()).longValue();
            long nChunks = ((Number) world.eval("chunks.count()").toJava()).longValue();
            assertThat(nDocs).isEqualTo(9838L);
            assertThat(nChunks).isEqualTo(11656L);

            List<JsonNode> queryList = new ArrayList<>();
            queriesNode.forEach(queryList::add);

            AtomicInteger doneCount = new AtomicInteger(0);
            ExecutorService pool = Executors.newFixedThreadPool(6);
            List<Future<Map<String, Object>>> futures = new ArrayList<>();
            for (JsonNode qNode : queryList) {
                futures.add(pool.submit(() -> {
                    Map<String, Object> r = evaluateSingleQueryPaired(
                            llm, qNode, world, pubBuilt.asf(), pubMeta, totalEvalCalls, validEvalCalls);
                    int done = doneCount.incrementAndGet();
                    if (done % 15 == 0 || done == queryList.size()) {
                        System.out.println("[S4 MuSiQue Ablation] Completed " + done + "/" + queryList.size() + " paired queries");
                    }
                    return r;
                }));
            }
            pool.shutdown();
            assertThat(pool.awaitTermination(35, TimeUnit.MINUTES)).isTrue();

            List<Map<String, Object>> rows = new ArrayList<>();
            for (Future<Map<String, Object>> f : futures) {
                rows.add(f.get());
            }
            rows.sort(Comparator.comparingInt(r -> ((Number) r.get("qi")).intValue()));
            ExperimentSupport.writeJsonl(OUT_DIR.resolve("s4-musique-hop-ablation-n120.jsonl"), rows);

            Map<String, Object> m1Stats = summarizeArm(rows, "m1");
            Map<String, Object> withTagStats = summarizeArm(rows, "with_tag");
            Map<String, Object> noHintStats = summarizeArm(rows, "no_hint");

            int totCalls = totalEvalCalls.get();
            int okCalls = validEvalCalls.get();
            double compilePct = totCalls == 0 ? 0.0 : Math.round((10000.0 * okCalls) / totCalls) / 100.0;

            Map<String, Object> summary = new LinkedHashMap<>();
            summary.put("suite", "S4 (Track E2-D Ablation — Official MuSiQue With-Hop-Tag vs. No-Hop-Hint)");
            summary.put("closes_boundary", "M-NOTE-3 (Quantifies prompt hop_type tag effect under identical OntologyWorld & LLM)");
            summary.put("run_utc", Instant.now().toString());
            summary.put("dataset", "HippoRAG Official MuSiQue (11,656 Wikipedia passages, 9,838 Documents, 0 indexing LLM calls)");
            summary.put("stratified_sample_n", 120);
            summary.put("hop_splits", Map.of("2hop", 40, "3hop", 40, "4hop", 40));
            summary.put("seed", 20261124);
            summary.put("embedder", "BAAI/bge-base-en-v1.5 (109M, 768d)");
            summary.put("llm_model", LiveLlmClient.MODEL_HAIKU + " (temperature=0.0)");
            summary.put("live_virtualset_eval_calls", Map.of(
                    "total", totCalls,
                    "compiled_and_executed_ok", okCalls,
                    "compile_pass_pct", compilePct,
                    "compile_wilson95", ExperimentSupport.wilson95(okCalls, totCalls)
            ));
            summary.put("arm_m1_flat_bge_base", m1Stats);
            summary.put("arm_heavy_with_hop_tag", withTagStats);
            summary.put("arm_heavy_no_hop_hint", noHintStats);

            double deltaR5 = round2(((Number) ((Map<?, ?>) noHintStats.get("overall")).get("R@5")).doubleValue()
                    - ((Number) ((Map<?, ?>) withTagStats.get("overall")).get("R@5")).doubleValue());
            double deltaF1 = round2(((Number) ((Map<?, ?>) noHintStats.get("overall")).get("F1")).doubleValue()
                    - ((Number) ((Map<?, ?>) withTagStats.get("overall")).get("F1")).doubleValue());
            double gainOverM1R5 = round2(((Number) ((Map<?, ?>) noHintStats.get("overall")).get("R@5")).doubleValue()
                    - ((Number) ((Map<?, ?>) m1Stats.get("overall")).get("R@5")).doubleValue());
            double gainOverM1F1 = round2(((Number) ((Map<?, ?>) noHintStats.get("overall")).get("F1")).doubleValue()
                    - ((Number) ((Map<?, ?>) m1Stats.get("overall")).get("F1")).doubleValue());

            summary.put("key_ablation_deltas", Map.of(
                    "no_hop_hint_minus_with_hop_tag_R@5_pp", deltaR5,
                    "no_hop_hint_minus_with_hop_tag_F1_pp", deltaF1,
                    "no_hop_hint_gain_over_m1_flat_R@5_pp", gainOverM1R5,
                    "no_hop_hint_gain_over_m1_flat_F1_pp", gainOverM1F1
            ));

            ExperimentSupport.writeJson(OUT_DIR.resolve("summary.json"), summary);
            ExperimentSupport.writeJson(OUT_DIR.resolve("manifest.json"), Map.of(
                    "suite", "S4",
                    "run_utc", summary.get("run_utc"),
                    "artifacts", List.of("s4-musique-hop-ablation-n120.jsonl", "summary.json")
            ));
        }
    }

    private Map<String, Object> evaluateSingleQueryPaired(
            LiveLlmClient llm,
            JsonNode qNode,
            OntologyWorld world,
            org.twelve.gcp.ast.ASF pubAsf,
            PublishedMetaSource pubMeta,
            AtomicInteger totalEvalCalls,
            AtomicInteger validEvalCalls
    ) throws Exception {
        int qi = qNode.path("qi").asInt();
        String qid = qNode.path("qid").asText();
        String hopType = qNode.path("hop_type").asText();
        String question = qNode.path("question").asText();
        String goldAns = qNode.path("gold_answer").asText();
        List<String> aliases = new ArrayList<>();
        aliases.add(goldAns);
        qNode.path("aliases").forEach(a -> aliases.add(a.asText()));

        List<String> goldPassages = new ArrayList<>();
        qNode.path("gold_passages").forEach(g -> goldPassages.add(g.asText()));

        // 1. Arm A: M1 Flat BGE-Base top-5 + identical single-turn reader
        List<String> m1RankedKeys = new ArrayList<>();
        StringBuilder m1Context = new StringBuilder();
        JsonNode m1Top10 = qNode.path("m1_flat_top10");
        for (int i = 0; i < m1Top10.size(); i++) {
            JsonNode ch = m1Top10.get(i);
            m1RankedKeys.add(ch.path("chunk_key").asText());
            if (i < 5) {
                m1Context.append("[").append(ch.path("chunk_key").asText()).append(" | ")
                        .append(ch.path("title").asText()).append("]: ")
                        .append(ch.path("content").asText()).append("\n\n");
            }
        }
        String readerSys = "Answer the multi-hop question concisely using ONLY the supplied Wikipedia passages. "
                + "Output ONLY the exact short entity/date/number answer span (no full sentence, no explanation).";
        LiveLlmClient.LlmReply m1Rep = llm.complete(
                LiveLlmClient.MODEL_HAIKU,
                readerSys,
                "Passages:\n" + m1Context + "Question: " + question + "\nConcise Answer:",
                80
        );
        String m1Ans = LiveLlmClient.cleanCodeReply(m1Rep.text());

        // 2. Arm B: Heavy VirtualSet WITH hop_type tag
        HeavyTrace withTag = runHeavyTraversal(llm, qNode, world, pubAsf, pubMeta, true, totalEvalCalls, validEvalCalls);

        // 3. Arm C: Heavy VirtualSet WITHOUT hop_type tag (No-Hop-Hint)
        HeavyTrace noHint = runHeavyTraversal(llm, qNode, world, pubAsf, pubMeta, false, totalEvalCalls, validEvalCalls);

        Map<String, Object> row = new LinkedHashMap<>();
        row.put("qi", qi);
        row.put("qid", qid);
        row.put("hop_type", hopType);
        row.put("question", question);
        row.put("gold_answer", goldAns);
        row.put("gold_passages", goldPassages);

        attachArmScores(row, "m1", m1RankedKeys, m1Ans, goldPassages, aliases);
        attachArmScores(row, "with_tag", withTag.rankedChunkKeys, withTag.answer, goldPassages, aliases);
        attachArmScores(row, "no_hint", noHint.rankedChunkKeys, noHint.answer, goldPassages, aliases);
        row.put("with_tag_eval_calls", withTag.evalCalls);
        row.put("no_hint_eval_calls", noHint.evalCalls);
        return row;
    }

    private record HeavyTrace(List<String> rankedChunkKeys, String answer, int evalCalls) {}

    private HeavyTrace runHeavyTraversal(
            LiveLlmClient llm,
            JsonNode qNode,
            OntologyWorld world,
            org.twelve.gcp.ast.ASF pubAsf,
            PublishedMetaSource pubMeta,
            boolean includeHopTag,
            AtomicInteger totalEvalCalls,
            AtomicInteger validEvalCalls
    ) throws Exception {
        String hopType = qNode.path("hop_type").asText();
        String question = qNode.path("question").asText();

        StringBuilder seedBlock = new StringBuilder();
        for (JsonNode sd : qNode.path("seed_docs")) {
            seedBlock.append("- ").append(sd.path("doc_key").asText())
                    .append(" | title=\"").append(sd.path("title").asText()).append("\"\n");
        }

        String sysPrompt = """
                You are an Ontology-RAG multi-hop reasoning agent querying an 8-Definition Wikipedia OntologyWorld via Outline VirtualSet.
                Your goal is to uncover hidden bridge entities hop-by-hop, rank the exact supporting chunk_keys (`p:XXXXX`) in positions 1..5, and output a concise span answer.

                Schema & VirtualSet patterns (use thin arrow `->`, double-quoted strings):
                1. Read chunks of seed/target documents:
                   `chunks.filter(c -> c.document().doc_key == "doc:00001" || c.document().doc_key == "doc:00002").take(12).map(c -> [c.chunk_key, c.document().title, c.content]).to_list()`
                2. Traverse outgoing wikilink bridges (`DocumentLink`) from discovered documents:
                   `documents.filter(d -> d.doc_key == "doc:00001").outgoing_doc_links().order_desc_by(l -> l.weight).take(15).map(l -> [l.weight, l.target_doc().doc_key, l.target_doc().title]).to_list()`
                3. Search documents or chunks by newly uncovered hidden bridge entity name:
                   `documents.filter(d -> d.title.contains("Bridge Entity")).take(8).map(d -> [d.doc_key, d.title, d.summary]).to_list()`
                   `chunks.filter(c -> c.content.contains("Bridge Entity") && c.content.contains("keyword")).take(10).map(c -> [c.chunk_key, c.document().doc_key, c.document().title, c.content]).to_list()`

                At each step, respond with ONLY a JSON object in ONE of these two formats:
                Format A (explore further, 1 to 3 VirtualSet expressions):
                  {"action":"eval","expressions":["<VirtualSet expr 1>","<VirtualSet expr 2>"]}
                Format B (final answer once supporting passages for all hops are verified):
                  {"action":"answer","top_chunks":["p:00001","p:00002","p:00003","p:00004","p:00005"],"answer":"<concise exact span>"}
                """;

        String headerLine = includeHopTag
                ? ("Question [" + hopType + "]: " + question)
                : ("Question: " + question);

        StringBuilder history = new StringBuilder();
        history.append(headerLine).append("\nRound-0 Seed Documents (BGE-base top-8):\n").append(seedBlock);

        LinkedHashSet<String> observedChunkKeys = new LinkedHashSet<>();
        int evalCount = 0;

        for (int round = 1; round <= 4; round++) {
            String roundInstruction = (round < 4)
                    ? "\nRound " + round + "/4: Emit Format A (`eval`) to read chunks / follow links for uncovered hops, or Format B (`answer`) if all hops are verified:"
                    : "\nRound 4/4 (FINAL): You MUST now emit Format B (`answer`) with your best `top_chunks` (up to 5 `p:XXXXX` keys) and concise `answer`:";

            LiveLlmClient.LlmReply rep = llm.complete(LiveLlmClient.MODEL_HAIKU, sysPrompt, history + roundInstruction, 550);
            JsonNode act = parseJsonObj(rep.text());
            String action = act.path("action").asText("");

            if ("answer".equalsIgnoreCase(action) || round == 4) {
                List<String> ranked = new ArrayList<>();
                JsonNode tc = act.path("top_chunks");
                if (tc.isArray()) {
                    for (JsonNode k : tc) {
                        String ck = k.asText("").trim();
                        if (CHUNK_KEY_RE.matcher(ck).matches() && !ranked.contains(ck)) {
                            ranked.add(ck);
                        }
                    }
                }
                for (String seen : observedChunkKeys) {
                    if (ranked.size() >= 10) break;
                    if (!ranked.contains(seen)) ranked.add(seen);
                }
                for (JsonNode m1 : qNode.path("m1_flat_top10")) {
                    if (ranked.size() >= 10) break;
                    String ck = m1.path("chunk_key").asText();
                    if (!ranked.contains(ck)) ranked.add(ck);
                }
                String ans = act.path("answer").asText("Unknown").trim();
                return new HeavyTrace(ranked, ans, evalCount);
            }

            JsonNode exprs = act.path("expressions");
            if (!exprs.isArray() || exprs.isEmpty()) {
                history.append("\n[Round ").append(round).append("]: Invalid JSON; emit Format A or Format B.\n");
                continue;
            }

            StringBuilder obs = new StringBuilder("\n[Round " + round + " Observations]:\n");
            int limit = Math.min(3, exprs.size());
            for (int i = 0; i < limit; i++) {
                String expr = LiveLlmClient.sanitizeOutlineArrows(LiveLlmClient.cleanCodeReply(exprs.get(i).asText("")));
                if (expr.isBlank()) continue;
                evalCount++;
                totalEvalCalls.incrementAndGet();

                String outStr;
                synchronized (world) {
                    var inf = world.compileService().inferExecutionOnPublished(pubAsf, pubMeta, "mq-r" + round + "-" + i, expr);
                    if (!inf.success()) {
                        outStr = "COMPILER_ERROR: " + inf.errors();
                    } else {
                        try {
                            Object val = world.eval(expr).toJava();
                            validEvalCalls.incrementAndGet();
                            outStr = String.valueOf(val);
                            Matcher m = CHUNK_KEY_RE.matcher(outStr);
                            while (m.find()) {
                                observedChunkKeys.add(m.group());
                            }
                        } catch (Exception ex) {
                            outStr = "RUNTIME_ERROR: " + ex.getMessage();
                        }
                    }
                }
                if (outStr.length() > 2400) {
                    outStr = outStr.substring(0, 2400) + "...(truncated)";
                }
                obs.append("Expr: ").append(expr).append("\nResult: ").append(outStr).append("\n");
            }
            history.append(obs);
        }
        return new HeavyTrace(new ArrayList<>(observedChunkKeys), "Unknown", evalCount);
    }

    private static void attachArmScores(
            Map<String, Object> row,
            String prefix,
            List<String> rankedKeys,
            String predAns,
            List<String> goldKeys,
            List<String> goldAliases
    ) {
        double r2 = recallAtK(rankedKeys, goldKeys, 2);
        double r5 = recallAtK(rankedKeys, goldKeys, 5);
        double allGold5 = (!goldKeys.isEmpty() && rankedKeys.subList(0, Math.min(5, rankedKeys.size())).containsAll(goldKeys)) ? 1.0 : 0.0;

        double bestEm = 0.0;
        double bestF1 = 0.0;
        for (String ga : goldAliases) {
            if (ga == null || ga.isBlank()) continue;
            bestEm = Math.max(bestEm, exactMatch(predAns, ga));
            bestF1 = Math.max(bestF1, tokenF1(predAns, ga));
        }

        row.put(prefix + "_top5", rankedKeys.subList(0, Math.min(5, rankedKeys.size())));
        row.put(prefix + "_ans", predAns);
        row.put(prefix + "_r2", r2);
        row.put(prefix + "_r5", r5);
        row.put(prefix + "_all_gold5", allGold5);
        row.put(prefix + "_em", bestEm);
        row.put(prefix + "_f1", bestF1);
    }

    private static Map<String, Object> summarizeArm(List<Map<String, Object>> rows, String prefix) {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("overall", computeSlice(rows, prefix, null));
        out.put("2hop", computeSlice(rows, prefix, "2hop"));
        out.put("3hop", computeSlice(rows, prefix, "3hop"));
        out.put("4hop", computeSlice(rows, prefix, "4hop"));
        return out;
    }

    private static Map<String, Object> computeSlice(List<Map<String, Object>> rows, String prefix, String hopFilter) {
        int n = 0;
        double sumR2 = 0, sumR5 = 0, sumAg5 = 0, sumEm = 0, sumF1 = 0;
        int ag5Int = 0, emInt = 0;
        for (Map<String, Object> r : rows) {
            if (hopFilter != null && !hopFilter.equals(r.get("hop_type"))) continue;
            n++;
            sumR2 += ((Number) r.get(prefix + "_r2")).doubleValue();
            sumR5 += ((Number) r.get(prefix + "_r5")).doubleValue();
            double ag = ((Number) r.get(prefix + "_all_gold5")).doubleValue();
            double em = ((Number) r.get(prefix + "_em")).doubleValue();
            sumAg5 += ag;
            sumEm += em;
            if (ag >= 0.999) ag5Int++;
            if (em >= 0.999) emInt++;
            sumF1 += ((Number) r.get(prefix + "_f1")).doubleValue();
        }
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("n", n);
        m.put("R@2", round2(100.0 * sumR2 / n));
        m.put("R@5", round2(100.0 * sumR5 / n));
        m.put("AllGold@5", round2(100.0 * sumAg5 / n));
        m.put("AllGold@5_wilson95", ExperimentSupport.wilson95(ag5Int, n));
        m.put("EM", round2(100.0 * sumEm / n));
        m.put("EM_wilson95", ExperimentSupport.wilson95(emInt, n));
        m.put("F1", round2(100.0 * sumF1 / n));
        return m;
    }

    private static double recallAtK(List<String> ranked, List<String> gold, int k) {
        if (gold.isEmpty()) return 0.0;
        Set<String> topK = new HashSet<>(ranked.subList(0, Math.min(k, ranked.size())));
        int hit = 0;
        for (String g : gold) {
            if (topK.contains(g)) hit++;
        }
        return (double) hit / gold.size();
    }

    private static String normalizeAnswer(String s) {
        if (s == null) return "";
        String low = s.toLowerCase(Locale.ROOT);
        low = low.replaceAll("[\\p{Punct}]", " ");
        low = low.replaceAll("\\b(a|an|the)\\b", " ");
        return low.trim().replaceAll("\\s+", " ");
    }

    private static double exactMatch(String pred, String gold) {
        return normalizeAnswer(pred).equals(normalizeAnswer(gold)) ? 1.0 : 0.0;
    }

    private static double tokenF1(String pred, String gold) {
        String np = normalizeAnswer(pred);
        String ng = normalizeAnswer(gold);
        if (np.isEmpty() && ng.isEmpty()) return 1.0;
        if (np.isEmpty() || ng.isEmpty()) return 0.0;
        String[] pt = np.split(" ");
        String[] gt = ng.split(" ");
        Map<String, Integer> counts = new HashMap<>();
        for (String w : gt) counts.merge(w, 1, Integer::sum);
        int common = 0;
        for (String w : pt) {
            Integer c = counts.get(w);
            if (c != null && c > 0) {
                common++;
                counts.put(w, c - 1);
            }
        }
        if (common == 0) return 0.0;
        double prec = (double) common / pt.length;
        double rec = (double) common / gt.length;
        return 2.0 * prec * rec / (prec + rec);
    }

    private static JsonNode parseJsonObj(String raw) {
        String s = LiveLlmClient.cleanCodeReply(raw);
        int lb = s.indexOf('{');
        int rb = s.lastIndexOf('}');
        if (lb >= 0 && rb > lb) s = s.substring(lb, rb + 1);
        try {
            return ExperimentSupport.JSON_COMPACT.readTree(s);
        } catch (Exception e) {
            return ExperimentSupport.JSON_COMPACT.createObjectNode();
        }
    }

    private static double round2(double v) {
        return Math.round(v * 100.0) / 100.0;
    }
}
