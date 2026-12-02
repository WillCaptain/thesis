package org.twelve.thesis.ogasep;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.io.IOException;
import java.io.OutputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Deterministic-caching live LLM client for OG-ASEP strengthening experiments.
 *
 * Security & scientific-integrity properties:
 *  - Reads ANTHROPIC_BASE_URL and ANTHROPIC_AUTH_TOKEN / ANTHROPIC_API_KEY from environment
 *    or ~/.zshrc without ever logging, printing, or persisting any credential.
 *  - Executes real HTTP calls at temperature=0.0 when uncached, and caches responses keyed by
 *    SHA-256(model | maxTokens | systemPrompt | userPrompt) under results/llm-cache/ so repeated
 *    verification runs are deterministic and auditable.
 */
public final class LiveLlmClient {

    public static final String MODEL_SONNET = "claude-sonnet-5-5";
    public static final String MODEL_HAIKU = "claude-haiku-5-5";

    private static final Path CACHE_DIR = ExperimentSupport.RESULTS_ROOT.resolve("llm-cache");
    private static final Pattern EXPORT_RE = Pattern.compile("export\\s+([A-Z0-9_]+)=[\"']?([^\"'\\n]+)[\"']?");
    private static final Semaphore HTTP_GATE = new Semaphore(3, true);

    private final String baseUrl;
    private final String token;
    private final HttpClient http;

    public record LlmReply(
            String model,
            String text,
            String promptSha256,
            boolean cacheHit,
            long latencyMs,
            int inputTokens,
            int outputTokens,
            String timestampUtc
    ) {}

    public LiveLlmClient() {
        Map<String, String> zshEnv = readZshExports();
        String url = firstNonBlank(
                System.getenv("OG_ASEP_LLM_BASE_URL"),
                System.getenv("ANTHROPIC_BASE_URL"),
                zshEnv.get("ANTHROPIC_BASE_URL"),
                "https://api.anthropic.com"
        );
        while (url.endsWith("/")) {
            url = url.substring(0, url.length() - 1);
        }
        String key = firstNonBlank(
                System.getenv("OG_ASEP_LLM_API_KEY"),
                System.getenv("ANTHROPIC_AUTH_TOKEN"),
                System.getenv("ANTHROPIC_API_KEY"),
                zshEnv.get("ANTHROPIC_AUTH_TOKEN"),
                zshEnv.get("ANTHROPIC_API_KEY"),
                ""
        );
        if (key.isBlank()) {
            throw new IllegalStateException("Live LLM credential not configured in env or ~/.zshrc (no secret disclosed)");
        }
        this.baseUrl = url;
        this.token = key;
        this.http = HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_1_1)
                .connectTimeout(Duration.ofSeconds(30))
                .followRedirects(HttpClient.Redirect.NEVER)
                .build();
    }

    public LlmReply complete(String model, String systemPrompt, String userPrompt, int maxTokens) throws Exception {
        Files.createDirectories(CACHE_DIR);
        String sys = systemPrompt == null ? "" : systemPrompt;
        String usr = userPrompt == null ? "" : userPrompt;
        String canonical = model + "\n0.0\n" + maxTokens + "\n<<<SYS>>>\n" + sys + "\n<<<USR>>>\n" + usr;
        String sha = sha256Hex(canonical.getBytes(StandardCharsets.UTF_8));
        Path cacheFile = CACHE_DIR.resolve(sha + ".json");

        boolean forceLive = "true".equalsIgnoreCase(System.getenv("OG_ASEP_FORCE_LIVE_LLM"));
        if (!forceLive && Files.exists(cacheFile)) {
            JsonNode cached = ExperimentSupport.JSON.readTree(cacheFile.toFile());
            return new LlmReply(
                    cached.path("model").asText(model),
                    cached.path("text").asText(""),
                    sha,
                    true,
                    cached.path("latency_ms").asLong(0L),
                    cached.path("input_tokens").asInt(0),
                    cached.path("output_tokens").asInt(0),
                    cached.path("timestamp_utc").asText("")
            );
        }

        ObjectNode reqBody = ExperimentSupport.JSON_COMPACT.createObjectNode();
        reqBody.put("model", model);
        reqBody.put("max_tokens", maxTokens);
        reqBody.put("temperature", 0.0);
        if (!sys.isBlank()) {
            reqBody.put("system", sys);
        }
        ArrayNode messages = reqBody.putArray("messages");
        ObjectNode msg = messages.addObject();
        msg.put("role", "user");
        msg.put("content", usr);

        String endpoint = baseUrl.endsWith("/v1") ? (baseUrl + "/messages") : (baseUrl + "/v1/messages");
        byte[] payload = ExperimentSupport.JSON_COMPACT.writeValueAsBytes(reqBody);

        Exception lastErr = null;
        HttpClient activeClient = this.http;
        for (int attempt = 1; attempt <= 8; attempt++) {
            long t0 = System.nanoTime();
            HTTP_GATE.acquire();
            try {
                String respBody;
                int statusCode;
                if (attempt <= 2) {
                    HttpRequest req = HttpRequest.newBuilder(URI.create(endpoint))
                            .version(HttpClient.Version.HTTP_1_1)
                            .timeout(Duration.ofSeconds(150))
                            .header("Content-Type", "application/json")
                            .header("anthropic-version", "2023-06-01")
                            .header("x-api-key", token)
                            .header("Authorization", "Bearer " + token)
                            .header("User-Agent", "claude-cli/1.0.0")
                            .POST(HttpRequest.BodyPublishers.ofByteArray(payload))
                            .build();
                    HttpResponse<String> resp = activeClient.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
                    statusCode = resp.statusCode();
                    respBody = resp.body();
                } else {
                    // Fallback to macOS native curl (LibreSSL) via stdin config so zero secrets appear in argv/ps
                    CurlResult cr = sendViaCurlStdin(endpoint, payload);
                    statusCode = cr.statusCode();
                    respBody = cr.body();
                }
                long elapsedMs = (System.nanoTime() - t0) / 1_000_000L;
                if (statusCode != 200) {
                    lastErr = new IOException("LLM HTTP status " + statusCode + " on attempt " + attempt);
                    if (statusCode == 429 || statusCode >= 500 || statusCode == 408 || statusCode == 0) {
                        continue;
                    }
                    throw lastErr;
                }
                JsonNode root = ExperimentSupport.JSON.readTree(respBody);
                StringBuilder sb = new StringBuilder();
                JsonNode contentArr = root.path("content");
                if (contentArr.isArray()) {
                    for (JsonNode item : contentArr) {
                        if ("text".equals(item.path("type").asText())) {
                            sb.append(item.path("text").asText(""));
                        }
                    }
                }
                String replyText = sb.toString().trim();
                String actualModel = root.path("model").asText(model);
                int inTok = root.path("usage").path("input_tokens").asInt(0);
                int outTok = root.path("usage").path("output_tokens").asInt(0);
                String now = Instant.now().toString();

                Map<String, Object> cacheRecord = new LinkedHashMap<>();
                cacheRecord.put("prompt_sha256", sha);
                cacheRecord.put("requested_model", model);
                cacheRecord.put("model", actualModel);
                cacheRecord.put("temperature", 0.0);
                cacheRecord.put("max_tokens", maxTokens);
                cacheRecord.put("latency_ms", elapsedMs);
                cacheRecord.put("input_tokens", inTok);
                cacheRecord.put("output_tokens", outTok);
                cacheRecord.put("timestamp_utc", now);
                cacheRecord.put("text", replyText);
                ExperimentSupport.writeJson(cacheFile, cacheRecord);

                return new LlmReply(actualModel, replyText, sha, false, elapsedMs, inTok, outTok, now);
            } catch (Exception ex) {
                lastErr = new IOException("LLM call failed on attempt " + attempt + " (" + ex.getClass().getSimpleName() + ")");
            } finally {
                HTTP_GATE.release();
            }
            if (attempt < 8) {
                Thread.sleep(2000L * attempt);
                activeClient = HttpClient.newBuilder()
                        .version(HttpClient.Version.HTTP_1_1)
                        .connectTimeout(Duration.ofSeconds(30))
                        .followRedirects(HttpClient.Redirect.NEVER)
                        .build();
            }
        }
        throw lastErr != null ? lastErr : new IOException("LLM call failed");
    }

    private record CurlResult(int statusCode, String body) {}

    private CurlResult sendViaCurlStdin(String endpoint, byte[] payload) throws Exception {
        Path tmpPayload = Files.createTempFile("ogasep-req-", ".json");
        try {
            Files.write(tmpPayload, payload);
            String cfg = "url = \"" + endpoint + "\"\n"
                    + "request = \"POST\"\n"
                    + "header = \"Content-Type: application/json\"\n"
                    + "header = \"anthropic-version: 2023-06-01\"\n"
                    + "header = \"x-api-key: " + token + "\"\n"
                    + "header = \"Authorization: Bearer " + token + "\"\n"
                    + "header = \"User-Agent: claude-cli/1.0.0\"\n"
                    + "data-binary = \"@" + tmpPayload.toAbsolutePath() + "\"\n"
                    + "write-out = \"\\n__HTTP_STATUS__:%{http_code}\"\n"
                    + "max-time = 150\n"
                    + "silent\nshow-error\n";
            Process proc = new ProcessBuilder("curl", "--config", "-")
                    .redirectErrorStream(true)
                    .start();
            try (OutputStream os = proc.getOutputStream()) {
                os.write(cfg.getBytes(StandardCharsets.UTF_8));
            }
            boolean finished = proc.waitFor(160, TimeUnit.SECONDS);
            if (!finished) {
                proc.destroyForcibly();
                throw new IOException("curl timed out");
            }
            String out = new String(proc.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
            int marker = out.lastIndexOf("\n__HTTP_STATUS__:");
            if (marker < 0) {
                return new CurlResult(0, "");
            }
            String body = out.substring(0, marker).trim();
            int code = Integer.parseInt(out.substring(marker + "\n__HTTP_STATUS__:".length()).trim());
            return new CurlResult(code, body);
        } finally {
            Files.deleteIfExists(tmpPayload);
        }
    }

    /** Strips markdown code fences and extracts a clean single expression or SQL statement (even if preceded by brief reasoning prose). */
    public static String cleanCodeReply(String raw) {
        if (raw == null) return "";
        String s = raw.trim();
        // 1. If any markdown code fence appears anywhere in the reply, extract the last fenced block.
        int lastCloseFence = s.lastIndexOf("```");
        if (lastCloseFence > 0) {
            int openFence = s.lastIndexOf("```", lastCloseFence - 1);
            if (openFence >= 0) {
                int nl = s.indexOf('\n', openFence);
                if (nl > openFence && nl < lastCloseFence) {
                    s = s.substring(nl + 1, lastCloseFence).trim();
                }
            }
        } else if (s.startsWith("```")) {
            int nl = s.indexOf('\n');
            if (nl > 0) {
                s = s.substring(nl + 1).trim();
            }
        }

        // 2. Symmetric prose-prefix stripper when a model prepends reasoning text before SQL or Outline code.
        String upper = s.toUpperCase();
        boolean startsAsSql = upper.startsWith("SELECT ") || upper.startsWith("SELECT\n")
                || upper.startsWith("WITH ") || upper.startsWith("WITH\n");
        boolean startsAsOutline = s.matches("(?s)^[a-z][A-Za-z0-9_]*\\s*\\..*");
        if (!startsAsSql && !startsAsOutline && s.contains("\n")) {
            // Check for a trailing SQL statement block starting on a new line
            Matcher sqlMatcher = Pattern.compile("(?im)^\\s*(WITH\\b|SELECT\\b)").matcher(s);
            int lastSqlStart = -1;
            while (sqlMatcher.find()) {
                lastSqlStart = sqlMatcher.start(1);
            }
            if (lastSqlStart > 0) {
                s = s.substring(lastSqlStart).trim();
            } else {
                // Check for a trailing Outline VirtualSet paragraph/line
                String[] paragraphs = s.split("\\n\\s*\\n");
                for (int i = paragraphs.length - 1; i >= 0; i--) {
                    String cand = stripInlineBackticks(paragraphs[i].trim());
                    if (cand.matches("(?s)^[a-z][A-Za-z0-9_]*\\s*\\..*\\(.*\\).*")) {
                        s = cand;
                        break;
                    }
                }
                if (!s.matches("(?s)^[a-z][A-Za-z0-9_]*\\s*\\..*")) {
                    String[] lines = s.split("\\n");
                    for (int i = lines.length - 1; i >= 0; i--) {
                        String cand = stripInlineBackticks(lines[i].trim());
                        if (cand.matches("^[a-z][A-Za-z0-9_]*\\s*\\..*\\(.*\\)$")) {
                            s = cand;
                            break;
                        }
                    }
                }
            }
        }

        s = stripInlineBackticks(s.trim());
        while (s.endsWith(";")) {
            s = s.substring(0, s.length() - 1).trim();
        }
        return s;
    }

    private static String stripInlineBackticks(String s) {
        if (s.startsWith("`") && s.endsWith("`") && s.length() > 2 && !s.contains("\n")) {
            return s.substring(1, s.length() - 1).trim();
        }
        return s;
    }

    /** String-literal-aware fat-arrow (`=>` -> `->`) sanitizer matching OntologyRagRetriever. */
    public static String sanitizeOutlineArrows(String expr) {
        if (expr == null || !expr.contains("=>")) return expr;
        StringBuilder out = new StringBuilder(expr.length());
        boolean inStr = false;
        char quote = 0;
        for (int i = 0; i < expr.length(); i++) {
            char c = expr.charAt(i);
            if (inStr) {
                out.append(c);
                if (c == '\\' && i + 1 < expr.length()) {
                    out.append(expr.charAt(++i));
                } else if (c == quote) {
                    inStr = false;
                }
            } else {
                if (c == '"' || c == '\'') {
                    inStr = true;
                    quote = c;
                    out.append(c);
                } else if (c == '=' && i + 1 < expr.length() && expr.charAt(i + 1) == '>') {
                    // Preserve `>=>` or `<=>`, only rewrite lambda `=>`
                    char prev = i > 0 ? expr.charAt(i - 1) : ' ';
                    if (prev != '<' && prev != '>') {
                        out.append("->");
                        i++;
                    } else {
                        out.append(c);
                    }
                } else {
                    out.append(c);
                }
            }
        }
        return out.toString();
    }

    private static Map<String, String> readZshExports() {
        Map<String, String> out = new LinkedHashMap<>();
        Path zshrc = Path.of(System.getProperty("user.home"), ".zshrc");
        if (Files.exists(zshrc)) {
            try {
                String content = Files.readString(zshrc);
                Matcher m = EXPORT_RE.matcher(content);
                while (m.find()) {
                    out.put(m.group(1), m.group(2).trim());
                }
            } catch (IOException ignored) {
            }
        }
        return out;
    }

    private static String firstNonBlank(String... candidates) {
        for (String c : candidates) {
            if (c != null && !c.isBlank()) return c.trim();
        }
        return "";
    }

    public static String sha256Hex(byte[] bytes) throws Exception {
        MessageDigest md = MessageDigest.getInstance("SHA-256");
        byte[] digest = md.digest(bytes);
        StringBuilder sb = new StringBuilder(digest.length * 2);
        for (byte b : digest) sb.append(String.format("%02x", b));
        return sb.toString();
    }
}
