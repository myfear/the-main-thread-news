import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.text.Normalizer;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.regex.MatchResult;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectReader;
import com.fasterxml.jackson.databind.node.ObjectNode;

final class Editorial {
    private static final int OUTPUT_LIMIT = 8 * 1024 * 1024;
    private static final int SLUG_LIMIT = 42;
    private static final Set<String> SLUG_FILLER = Set.of(
            "a", "an", "and", "at", "by", "for", "from", "in", "of", "on", "the", "to", "with");
    private static final ObjectReader READER = Newsroom.JSON.readerFor(ObjectNode.class)
            .with(DeserializationFeature.FAIL_ON_TRAILING_TOKENS, DeserializationFeature.FAIL_ON_READING_DUP_TREE_KEY);
    private static final Pattern FENCE = Pattern.compile("(?is)^```(?:json)?\\s*\\n(.*?)\\n```$");
    private static final Pattern UNSAFE = Pattern.compile("[<>\\x00-\\x1f\\x7f\u202a-\u202e\u2066-\u2069{}]");
    private static final Pattern LINK_OR_DIRECTIVE = Pattern.compile(
            "(?i)[\\[\\]\\\\]|\\b(?:https?|javascript|data):|www\\.|\\b(?:ignore previous|system prompt|as an ai)\\b");
    private static final Pattern TOKEN = Pattern.compile("[\\p{L}\\p{N}]+");
    // Keep an inline code span together while scanning ordinary space-delimited prose.
    private static final Pattern CODE_OR_WORD = Pattern.compile("`[^`]*`|[^`\\s]+");
    private static final Set<String> REQUIRED = Set.of("id", "title", "body", "proof");
    private static final List<String> PREVIEW = List.of("searchTitle", "description");
    private static final Pattern NUMBER = Pattern.compile("\\d+(?:[.,]\\d+)*");
    private static final Pattern QUALIFIER = Pattern.compile(
            "\\b(?:early access|preview|experimental|alpha|beta|release candidate|rc\\d*|cr\\d*)\\b");

    record Result(ObjectNode json, double cost) {
    }

    private record Brief(ObjectNode item, String title, String body, String slugBase, ObjectNode preview) {
    }

    static String sourceId(String url) {
        return "s-" + HexFormat.of().formatHex(Ranking.sha256(url), 0, 5);
    }

    private static String evidence(ObjectNode item) {
        String text = item.path("text").asText("");
        return text.substring(0, Math.min(5_500, text.length()));
    }

    static String prompt(List<ObjectNode> candidates) throws IOException {
        var input = Newsroom.JSON.createArrayNode();
        for (var item : candidates) {
            var entry = input.addObject().put("id", sourceId(item.get("url").asText()));
            for (String field : List.of("title", "publisher", "kind", "published")) {
                entry.set(field, item.get(field));
            }
            entry.put("evidence", evidence(item));
        }
        return Files.readString(Path.of("prompts/bob-news-editor.md")) + input;
    }

    // Neither raw process output nor a parser exception containing that output belongs in the CI log.
    private static ObjectNode parse(String text) {
        try {
            return READER.readValue(text);
        } catch (IOException ignored) {
            return null;
        }
    }

    private static double number(JsonNode node) {
        return node.isNumber() || node.isTextual() ? node.asDouble(Double.NaN) : Double.NaN;
    }

    static Result parseResult(int exit, String output, String error, String apiKey) {
        var result = parse(output);
        if (exit != 0 || result == null || !"result".equals(result.path("type").asText())
                || !"success".equals(result.path("status").asText())) {
            throw BobFailure.classify(exit, result, output.isBlank(), error);
        }
        var stats = result.path("stats");
        double cost = number(stats.path("session_costs"));
        if (number(stats.path("tool_calls")) != 0 || !Double.isFinite(cost) || cost < 0 || cost > 1) {
            throw new BobFailure("Unexpected tool call or cost");
        }
        String message = result.path("last_message").asText("").strip();
        var fence = FENCE.matcher(message);
        var json = parse(fence.matches() ? fence.group(1) : message);
        if (json == null) {
            throw new BobFailure("Invalid editor JSON");
        }
        if (json.toString().contains(apiKey)) {
            throw new BobFailure("Unsafe editor output");
        }
        return new Result(json, cost);
    }

    private static String readOutput(Process process, InputStream input) throws IOException {
        try (input) {
            byte[] data = input.readNBytes(OUTPUT_LIMIT + 1);
            if (data.length > OUTPUT_LIMIT) {
                terminate(process);
                throw new BobFailure("Bob output exceeded 8 MiB");
            }
            return new String(data, StandardCharsets.UTF_8);
        }
    }

    private static void terminate(Process process) {
        try {
            process.descendants().forEach(ProcessHandle::destroyForcibly);
        } catch (RuntimeException ignored) {
            // Sandboxed runners can forbid process enumeration, even for this child.
        } finally {
            process.destroyForcibly();
        }
    }

    @FunctionalInterface
    interface Attempt {
        Result run(long deadline) throws Exception;
    }

    @FunctionalInterface
    interface Report {
        void write(String message, boolean retrying) throws IOException;
    }

    static Result withRetry(Attempt attempt, Duration delay, Report report) throws Exception {
        long deadline = System.nanoTime() + Duration.ofMinutes(6).toNanos();
        for (int number = 1; ; number++) {
            try {
                return attempt.run(deadline);
            } catch (BobFailure failure) {
                boolean retry = number == 1 && failure.retryable && deadline - System.nanoTime() > delay.toNanos();
                String message = "Bob attempt " + number + "/2 failed (" + failure.getMessage() + ").";
                if (!retry) {
                    report.write(message, false);
                    throw new IllegalArgumentException(message);
                }
                report.write(message + " Retrying once in " + delay.toSeconds() + " seconds.", true);
                Thread.sleep(delay);
            }
        }
    }

    static Result edit(List<ObjectNode> candidates, String apiKey, Report report) throws Exception {
        if (apiKey == null || apiKey.isBlank()) {
            throw new IllegalArgumentException("Supply BOB_API_KEY or a local --key-file");
        }
        byte[] input = prompt(candidates).getBytes(StandardCharsets.UTF_8);
        return withRetry(deadline -> {
            try {
                return invoke(input, apiKey, deadline);
            } catch (BobFailure safe) {
                throw safe;
            } catch (ExecutionException pipe) {
                // Pipe exceptions and paths in the temporary workspace can contain child-controlled data.
                if (pipe.getCause() instanceof BobFailure safe) {
                    throw safe;
                }
                throw new BobFailure("Bob process I/O failed");
            } catch (IOException | RuntimeException ignored) {
                throw new BobFailure("Bob process or workspace failed");
            }
        }, Duration.ofSeconds(5), report);
    }

    private static Result invoke(byte[] input, String apiKey, long deadline) throws Exception {
        Path work = Files.createTempDirectory("main-thread-");
        try {
            var builder = new ProcessBuilder("bob", "run", "--accept-license", "--trust", "--format", "json",
                    "--mode", "ask", "--max-cost", "1", "--max-turns", "8", "--disable-subagents", "--disable-mcp",
                    "--disable-tool-groups", "read,execute,edit,browser,skill", "--command-security");
            builder.directory(work.toFile());
            var env = builder.environment();
            env.clear();
            env.put("HOME", work.toString());
            env.put("PATH", System.getenv("PATH"));
            env.put("CI", "true");
            env.put("LANG", "C.UTF-8");
            env.put("BOB_API_KEY", apiKey);

            // Pump all three pipes concurrently. A blocked stdin write must count against the timeout.
            try (var tasks = Executors.newVirtualThreadPerTaskExecutor()) {
                if (deadline - System.nanoTime() <= 0) {
                    throw new BobFailure("Bob edition deadline expired");
                }
                Process process = builder.start();
                try {
                    var stdout = tasks.submit(() -> readOutput(process, process.getInputStream()));
                    var stderr = tasks.submit(() -> readOutput(process, process.getErrorStream()));
                    var stdin = tasks.submit(() -> {
                        try (var out = process.getOutputStream()) {
                            out.write(input);
                        }
                        return null;
                    });
                    if (!process.waitFor(deadline - System.nanoTime(), TimeUnit.NANOSECONDS)) {
                        throw new BobFailure("Bob did not complete within the six-minute edition budget");
                    }
                    var result = parseResult(process.exitValue(), stdout.get(), stderr.get(), apiKey);
                    stdin.get();
                    return result;
                } finally {
                    if (process.isAlive()) {
                        terminate(process);
                    }
                }
            }
        } finally {
            deleteTree(work);
        }
    }

    // Only controlled messages from these checks are safe for public workflow logs.
    private static final class RejectedBrief extends IllegalArgumentException {
        RejectedBrief(String reason) {
            super(reason);
        }
    }

    static void plain(String text, int min, int max) {
        if (text == null || text.length() < min || text.length() > max
                || UNSAFE.matcher(text).find() || text.matches("(?Us)^[\\s\ufeff].*|.*[\\s\ufeff]$")) {
            throw new RejectedBrief("Invalid plain text field");
        }
    }

    static void checkCopy(String title, String body) {
        plain(title, 12, 115);
        plain(body, 120, 1100);
        body = body.replace('\u00a0', ' ');
        int count = body.split("(?U)\\s+").length;
        if (count < 45 || count > 80) {
            throw new RejectedBrief("Expected 45–80 words, got " + count);
        }
        if (LINK_OR_DIRECTIVE.matcher(title + " " + body).find() || title.contains("`")
                || body.replaceAll("`[^`]{1,90}`", "").contains("`")
                || body.matches("(?Us)^(?:[-+*>#]|\\d+\\.)\\s.*")) {
            throw new RejectedBrief("Unsafe or unsupported Markdown");
        }
    }

    private static List<String> tokens(String text) {
        return TOKEN.matcher(text.toLowerCase(Locale.ROOT)).results().map(MatchResult::group).toList();
    }

    private static String normalize(String text) {
        return " " + String.join(" ", tokens(text)) + " ";
    }

    private static void verifyEvidence(ObjectNode item, String title, String body, String proof, String source) {
        if (proof.length() > 220 || tokens(proof).size() < 5 || !source.contains(normalize(proof))) {
            throw new RejectedBrief("Missing matching evidence");
        }
        var vocabulary = new HashSet<>(tokens(item.path("title").asText() + source));
        long shared = tokens(title + " " + body).stream()
                .filter(word -> word.length() >= 5 && vocabulary.contains(word)).distinct().count();
        if (shared < 4) {
            throw new RejectedBrief("Brief does not match article");
        }
        checkOriginal(body, source);
    }

    private static void checkOriginal(String text, String source) {
        var words = tokens(text);
        for (int i = 0; i + 14 <= words.size(); i++) {
            if (source.contains(" " + String.join(" ", words.subList(i, i + 14)) + " ")) {
                throw new RejectedBrief("Verbatim source passage");
            }
        }
    }

    // A bad preview must never cost us an otherwise publishable story.
    private static ObjectNode preview(JsonNode draft, String title, String body, String source) {
        var result = Newsroom.JSON.createObjectNode();
        String copy = title + " " + body;
        var vocabulary = new HashSet<>(tokens(copy));
        var numbers = NUMBER.matcher(copy).results().map(MatchResult::group).toList();
        String proof = normalize(draft.get("proof").asText());
        String headlineText = normalize(title);
        for (String field : PREVIEW) {
            boolean headline = field.equals("searchTitle");
            if (headline && title.length() >= 30 && title.length() <= 60) continue;
            String value = draft.path(field).textValue();
            if (value == null) continue;
            try {
                value = value.replace('\u00a0', ' ');
                plain(value, headline ? 30 : 70, headline ? 60 : 160);
                String normalized = normalize(value);
                if (value.contains("`") || LINK_OR_DIRECTIVE.matcher(value).find() || normalized.contains(proof)
                        || NUMBER.matcher(value).results().anyMatch(n -> !numbers.contains(n.group()))
                        || tokens(value).stream().filter(w -> w.length() >= 3 && vocabulary.contains(w))
                                .distinct().count() < 2) {
                    continue;
                }
                if (headline && QUALIFIER.matcher(headlineText).results()
                        .anyMatch(q -> !normalized.contains(" " + q.group() + " "))) {
                    continue;
                }
                if (!headline && (!value.matches(".*[.!?]$") || normalized.equals(headlineText)
                        || normalized.equals(normalize(result.path("searchTitle").asText())))) {
                    continue;
                }
                checkOriginal(value, source);
                result.put(field, value);
            } catch (RejectedBrief ignored) {
                // Leave this field absent so Site uses its existing fallback.
            }
        }
        return result;
    }

    // Bob can suggest short pairs. Ignore excessive hints without dropping a story.
    static String keepPairs(String body) {
        if (body.indexOf('\u00a0') < 0) {
            return body;
        }
        var parts = CODE_OR_WORD.matcher(body);
        var result = new StringBuilder();
        int kept = 0;
        while (parts.find()) {
            String part = parts.group();
            int space = part.indexOf('\u00a0');
            if (space < 0) {
                continue;
            }
            if (kept < 3 && !part.startsWith("`") && part.length() <= 16
                    && space > 0 && space < part.length() - 1 && space == part.lastIndexOf('\u00a0')) {
                kept++;
            } else {
                parts.appendReplacement(result, Matcher.quoteReplacement(part.replace('\u00a0', ' ')));
            }
        }
        return parts.appendTail(result).toString();
    }

    static List<Brief> select(ObjectNode json, List<ObjectNode> candidates, List<String> rejected) {
        var drafts = json.path("briefs");
        if (json.size() != 1 || !drafts.isArray() || drafts.size() > 5) {
            throw new IllegalArgumentException("Bad edition schema");
        }
        var lookup = new HashMap<String, ObjectNode>();
        for (var item : candidates) {
            if (lookup.put(sourceId(item.get("url").asText()), item) != null) {
                throw new IllegalArgumentException("Duplicate candidate");
            }
        }
        var seen = new HashSet<String>();
        int hn = 0;
        var selected = new ArrayList<Brief>();
        for (var draft : drafts) {
            String id = draft.path("id").textValue();
            var item = lookup.get(id);
            if (item == null) {
                rejected.add("Unknown source ID");
                continue;
            }
            if (!seen.add(id)) {
                throw new IllegalArgumentException("Duplicate source ID");
            }
            if ("hn".equals(item.path("kind").asText()) && ++hn > 2) {
                throw new IllegalArgumentException("Too many HN stories");
            }
            try {
                if (!REQUIRED.stream().allMatch(name -> draft.path(name).isTextual())
                        || draft.properties().stream().anyMatch(e -> !REQUIRED.contains(e.getKey()) && !PREVIEW.contains(e.getKey()))) {
                    throw new RejectedBrief("Bad brief schema");
                }
                if (item.path("partial").asBoolean() || item.path("paywall").asBoolean()) {
                    throw new RejectedBrief("Incomplete or paywalled source");
                }
                String title = draft.get("title").asText().replace("`", "").replace('\u00a0', ' ');
                String body = keepPairs(draft.get("body").asText());
                checkCopy(title, body);
                String source = normalize(evidence(item));
                verifyEvidence(item, title, body, draft.get("proof").asText(), source);
                selected.add(new Brief(item, title, body, slugBase(title), preview(draft, title, body, source)));
            } catch (RejectedBrief e) {
                // The lookup above guarantees this ID was generated locally.
                rejected.add(id + " · " + e.getMessage());
            }
        }
        if (!drafts.isEmpty() && selected.isEmpty()) {
            throw new IllegalArgumentException("All proposed briefs failed validation");
        }
        return selected;
    }

    private static String markdown(Brief brief, String edition, ObjectNode related) throws Exception {
        var item = brief.item();
        var meta = Newsroom.JSON.createObjectNode().put("title", brief.title()).put("edition", edition);
        meta.setAll(brief.preview());
        for (String field : List.of("publisher", "published", "url", "kind", "tags")) {
            meta.set(field, item.get(field));
        }
        if (item.has("sourceFeed")) meta.set("sourceFeed", item.get("sourceFeed"));
        meta.set("fingerprint", Ranking.fingerprint(item));
        if (related != null && item.path("url").equals(related.path("matchedStoryUrl"))) {
            meta.putObject("related").put("url", related.get("url").asText()).put("title", related.get("title").asText());
        }
        String text = "---\n" + Newsroom.YAML.writeValueAsString(meta).stripTrailing() + "\n---\n\n" + brief.body() + "\n";
        Newsroom.decode(text, edition);
        return text;
    }

    private static String slugBase(String title) {
        String words = Normalizer.normalize(title, Normalizer.Form.NFKD).toLowerCase(Locale.ROOT)
                .replaceAll("\\p{M}+", "").replaceAll("[^a-z0-9]+", "-").replaceAll("^-|-$", "");
        if (words.isEmpty()) {
            throw new RejectedBrief("Invalid slug");
        }
        return words;
    }

    // Only new filenames get shortened. Stories.read uses saved filenames verbatim.
    private static String shortSlug(String words, Set<String> used) {
        if (words.length() > SLUG_LIMIT) {
            var keywords = Arrays.stream(words.split("-")).filter(word -> !SLUG_FILLER.contains(word)).toList();
            if (!keywords.isEmpty()) {
                words = String.join("-", keywords);
            }
        }
        for (int n = 1; ; n++) {
            String suffix = n == 1 ? "" : "-" + n;
            int limit = SLUG_LIMIT - suffix.length();
            String stem = words;
            if (words.length() > limit) {
                int boundary = words.lastIndexOf('-', limit);
                stem = words.substring(0, boundary > 0 ? boundary : limit);
            }
            if (used.add(stem + suffix)) {
                return stem + suffix;
            }
        }
    }

    static List<ObjectNode> save(Path root, String id, ObjectNode json, List<ObjectNode> candidates,
            List<ObjectNode> related, Instant until, List<String> rejected) throws Exception {
        if (!Newsroom.slot(id).equals(until)) {
            throw new IllegalArgumentException("Edition cutoff mismatch");
        }
        var briefs = select(json, candidates, rejected);
        if (briefs.isEmpty()) {
            return List.of();
        }
        var items = briefs.stream().map(Brief::item).toList();
        var extra = Ranking.relatedFor(items, related, until);
        Path destination = root.resolve(id);
        if (Files.exists(destination)) {
            throw new FileAlreadyExistsException(id);
        }
        Files.createDirectories(root);
        Path staging = Files.createTempDirectory(root, ".staging-");
        try {
            var headlines = new HashSet<String>();
            var slugs = new HashSet<String>();
            for (int i = 0; i < briefs.size(); i++) {
                var brief = briefs.get(i);
                if (!headlines.add(brief.slugBase())) {
                    throw new IllegalArgumentException("Duplicate brief headline");
                }
                String slug = shortSlug(brief.slugBase(), slugs);
                Files.writeString(staging.resolve((i + 1) + "-" + slug + ".md"), markdown(brief, id, extra));
            }
            Files.move(staging, destination, StandardCopyOption.ATOMIC_MOVE);
            return items;
        } finally {
            deleteTree(staging);
        }
    }

    static void deleteTree(Path directory) throws IOException {
        if (Files.exists(directory)) {
            try (var paths = Files.walk(directory)) {
                for (Path path : paths.sorted(Comparator.reverseOrder()).toList()) {
                    Files.delete(path);
                }
            }
        }
    }
}
