import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import com.fasterxml.jackson.databind.node.ObjectNode;

/** Offline contract checks for the shortlist, Bob envelope and committed Markdown. */
final class EditorialTests {
    private static final Instant UNTIL = Instant.parse("2026-03-26T14:00:00Z");
    private static final String EDITION = "2026-03-07-berlin";
    private static final String PROOF = "Published evidence describes Quarkus test runner configuration";
    private static final String BODY = "A Quarkus developer can run this sample with `java` and inspect the output in a terminal. "
            + "The test runner checks the application against its configuration and lists the differences in the report. "
            + "That gives the developer a place to start before rerunning a longer integration test suite.";

    @FunctionalInterface
    private interface Checked {
        void run() throws Exception;
    }

    private static void reject(Checked action) throws Exception {
        try {
            action.run();
        } catch (IllegalArgumentException | FileAlreadyExistsException expected) {
            return;
        }
        throw new AssertionError("Invalid input accepted");
    }

    private static void check(boolean valid, String reason) {
        if (!valid) {
            throw new AssertionError(reason);
        }
    }

    private static ObjectNode story(String title) {
        return Newsroom.JSON.createObjectNode().put("title", title).put("text", "").put("kind", "feed")
                .put("url", "https://example.com/" + Integer.toUnsignedString(title.hashCode()))
                .put("published", "2026-03-26T13:00:00Z").put("publisher", "Example");
    }

    private static List<ObjectNode> rank(ObjectNode... items) {
        return Ranking.rank(List.of(items), List.of(), UNTIL);
    }

    private static void tags(String title, String... expected) {
        var matches = rank(story(title));
        check(matches.size() == 1 && matches.getFirst().get("tags").equals(Newsroom.JSON.valueToTree(expected)), title);
    }

    private static void topics() {
        check(Newsroom.topics().equals(List.of("Java", "Quarkus", "LangChain4j", "Agents", "MCP", "Skills")), "Topic order");
        tags("JDK28 changes", "Java");
        tags("Jakarta EE and GraalVM", "Java");
        tags("Spring AI adds tool calling", "Java");
        tags("OpenJDK ships JEP 999", "Java");
        tags("SmallRye with Java and LangChain4j", "Java", "Quarkus", "LangChain4j");
        tags("Model Context Protocol", "MCP");
        tags("An MCP gateway for coding agents", "Agents", "MCP");
        tags("A2A for LLM orchestration", "Agents");
        tags("SKILL.md validation for agent harnesses", "Agents", "Skills");
        tags("IBM Bob and agentic workflows", "Agents");
        for (String noisy : List.of("Advanced JavaScript skills", "Java-Script debates", "Teaching job skills",
                "Travel agents and insurance agents", "MCP marketing conference", "Island of Java", "Sponsored by Java",
                "Hiring a Quarkus engineer", "JDK podcast", "Coupon for IBM Bob", "Free JavaFX giveaway", "A trip through the Java Sea")) {
            check(rank(story(noisy).put("kind", "hn").put("points", 999)).isEmpty(), noisy);
        }
        check(rank(story("Java").put("url", "http://example.org/thread"),
                story("Java").put("url", "https://name:password@example.com/invalid"),
                story("Quarkus").put("paywall", true), story("Java").put("podcast", true),
                story("JVM").put("kind", "related"), story("JDK").put("url", "https://the-main-thread.com/p/example"),
                story("JVM").put("kind", "hn").put("url", "https://www.the-main-thread.com/p/another"),
                story("Java").put("published", "2026-03-26T14:00:01Z"), story("JVM").put("published", "invalid")).isEmpty(),
                "Ineligible sources");
        check(rank(story("JVM").put("kind", "hn").put("partial", true)).size() == 1, "Enrich partial stories");
        var lead = story("A new release").put("text", "This fixes a Quarkus crash.").put("published", UNTIL.toString());
        check(rank(lead).getFirst().get("score").asDouble() == 4.25, "Opening text weight");
        check(rank(lead.put("text", " ".repeat(650) + "Quarkus")).isEmpty(), "Lead length");
    }

    private static void scoring() {
        var java = story("Project Loom");
        var popular = story("MCP clients").put("kind", "hn").put("points", 12_345);
        var old = story("OpenJDK internals").put("published", "2026-03-24T05:10:00Z");
        var recent = story("Coding agents").put("kind", "hn").put("points", 5);
        var titles = rank(recent, old, popular, java).stream().map(item -> item.path("title").asText()).toList();
        check(titles.equals(List.of("Project Loom", "OpenJDK internals", "MCP clients", "Coding agents")), "Ranking order");
        check(rank(java, popular.put("weight", 2)).getFirst().get("title").equals(popular.get("title")), "Source weight");
        var items = new ArrayList<ObjectNode>();
        for (int i = 0; i < 30; i++) {
            items.add(story("New Java API for MCP agents " + i).put("kind", "hn").put("points", 999));
        }
        for (int i = 0; i < 5; i++) {
            items.add(story("MCP clients " + i));
        }
        var shortlist = Ranking.rank(items, List.of(), UNTIL);
        check(shortlist.size() == 15 && shortlist.stream().filter(item -> item.path("kind").asText().equals("feed")).count() == 5,
                "Reserve room for five direct sources");
        Collections.reverse(items);
        check(shortlist.equals(Ranking.rank(items, List.of(), UNTIL)), "Deterministic order");
    }

    private static void fingerprints() throws Exception {
        // These exact fingerprints came from the original ranking code. Existing editions keep their history.
        check(Ranking.fingerprint(candidate()).equals(Newsroom.JSON.readTree("""
                {"url":"tMR-jG8qEQCeGJaU","id":"wIIoNGf0zyJdb07d","title":"QQ8ZZ0uM1IdItu31",
                 "terms":["zVM0mHr9B2yWy2s6","cp1440p8gpFh0jWo","h1uTgIZunVbnEQsO"],"anchors":[],"published":1772857800000}
                """)), "Published fingerprint format");
        var release = candidate().put("title", "Quarkus 3.40.1 released with performance improvements")
                .put("url", "https://www.example.org/p/guide/?r=r&b=~%40&triedRedirect=true&a=1&utm_source=test#heading");
        check(Ranking.fingerprint(release).equals(Newsroom.JSON.readTree("""
                {"url":"W0Ude_f_xIqUR0O9","id":"wIIoNGf0zyJdb07d","title":"_sDKCPm4dE4zvv1h","numbers":"eMjJsqWHGTU2-eLf",
                 "terms":["zVM0mHr9B2yWy2s6","0p6uE3LDliR9r2J0","ShiYcW72d5b8yAx0","J3cr-ir08Q3zigQS"],
                 "anchors":["z8LLUFbe16mMcTdX"],"published":1772857800000}
                """)), "Canonical URL, terms, numbers and release anchors");
        var direct = story("JDK internals").put("url", "https://example.com/path?a=1&b=2");
        var hn = story("New Java release").put("kind", "hn").put("points", 1000)
                .put("url", "https://www.example.com/path/?b=2&utm_campaign=hello&a=1#heading");
        var distinct = story("JVM bytecode").put("url", "https://example.com/path?a=1&b=3");
        check(rank(hn, direct, distinct).equals(rank(direct, distinct)), "Prefer direct links, preserve significant query values");
        check(Ranking.rank(List.of(hn), List.of(Ranking.fingerprint(direct)), UNTIL).isEmpty(), "Drop previous URLs");
        var original = story("Inside the Quarkus scheduler and virtual threads").put("id", "guid").put("text", "Article excerpt");
        var key = Ranking.fingerprint(original);
        check(!key.toString().matches(".*(guid|example.com|Quarkus|Article excerpt).*"), "Hashed metadata only");
        var renamed = story("An update for Java developers").put("id", "guid");
        var mirror = story("Inside Quarkus scheduler with virtual threads").put("url", "https://other.example/jvm");
        check(Ranking.rank(List.of(renamed, mirror), List.of(key), UNTIL).isEmpty(), "GUID and similar headlines");
        check(Ranking.rank(List.of(renamed.put("url", "https://another.example/abc")), List.of(key), UNTIL).size() == 1,
                "GUID scoped to publisher");
        check(rank(story("Co nowego w JDK 28?").put("url", "https://www.jvm-weekly.com/p/pl"),
                story("Changes coming to JDK 28").put("url", "https://www.jvm-weekly.com/p/en")).size() == 1,
                "Bilingual issue");
        var announcement = story("Quarkus 3.40.1 released with performance improvements");
        var recap = story("Java roundup – Quarkus 3.40.1 now available").put("kind", "substack");
        var guide = story("Migrating services to Quarkus 3.40.1");
        var next = story("Quarkus 3.40.2 released with performance improvements");
        check(rank(recap, announcement, guide, next).equals(rank(announcement, guide, next)), "Different releases or guides");
        check(Ranking.rank(List.of(recap), List.of(Ranking.fingerprint(announcement)), UNTIL).isEmpty(), "Prior announcement");
    }

    private static void related() {
        var selected = rank(story("Java memory diagnostics for coding agents"), story("Quarkus MCP server support"));
        for (String title : List.of("Java testing basics", "Quarkus and databases", "Coding agents on the Java desktop",
                "Memory diagnostics in LangChain4j")) {
            check(Ranking.relatedFor(selected, List.of(story(title).put("kind", "related")), UNTIL) == null, title);
        }
        var useful = story("Debugging a Quarkus MCP server").put("kind", "related");
        var future = story("Quarkus MCP server support tutorial").put("kind", "related")
                .put("published", "2026-04-04T00:00:00Z");
        var match = Ranking.relatedFor(selected, List.of(useful, future), UNTIL);
        check(match.get("url").equals(useful.get("url"))
                && match.get("matchedStoryUrl").equals(story("Quarkus MCP server support").get("url")), "Specific related article");
        check(Ranking.relatedFor(List.of(), List.of(useful), UNTIL) == null, "No unrelated reading");
    }

    private static ObjectNode candidate() {
        var item = story("Quarkus & JVM development").put("url", "https://example.org/update").put("id", "123")
                .put("publisher", "Java & Co").put("published", "2026-03-07T04:30:00Z")
                .put("text", (PROOF + " terminal output. ").repeat(22));
        item.putArray("tags").add("Quarkus");
        return item;
    }

    private static ObjectNode brief(ObjectNode item) {
        return Newsroom.JSON.createObjectNode().put("id", Editorial.sourceId(item.get("url").asText())).put("proof", PROOF)
                .put("title", "Quarkus adds a new test mode").put("body", BODY);
    }

    private static ObjectNode edition(ObjectNode... briefs) {
        var json = Newsroom.JSON.createObjectNode();
        json.putArray("briefs").addAll(List.of(briefs));
        return json;
    }

    private static void editor() throws Exception {
        var item = candidate();
        check(Editorial.sourceId("https://example.org/update").equals("s-b4c47e8c6f")
                && Editorial.sourceId("https://example.org/update?utm_source=news").equals("s-56ef07dc35"), "Opaque source IDs");
        String prompt = Editorial.prompt(List.of(item.deepCopy().put("text", "a".repeat(5500) + "private tail")));
        check(prompt.contains("s-b4c47e8c6f") && !prompt.contains("example.org") && !prompt.contains("private tail"),
                "Only bounded evidence and opaque IDs go to Bob");
        var report = Newsroom.JSON.createObjectNode().put("status", "success").put("type", "result")
                .put("last_message", "```json\n" + edition() + "\n```");
        report.putObject("stats").put("session_costs", 0.1).put("tool_calls", 0);
        var result = Editorial.parseResult(0, report.toString(), "", "sensitive");
        check(result.cost() == 0.1 && result.json().equals(edition()), "Valid tool-free response");
        reject(() -> Editorial.parseResult(1, report.toString(), "", "sensitive"));
        for (String invalid : List.of("unstructured", "{\"bad\":\"sensitive\"}", "{} {}", "{\"briefs\":[],\"briefs\":[]}")) {
            reject(() -> Editorial.parseResult(0, report.deepCopy().put("last_message", invalid).toString(), "", "sensitive"));
        }
        reject(() -> Editorial.parseResult(0, report.deepCopy().put("status", "error").toString(), "", "sensitive"));
        for (double cost : List.of(-1.0, 1.01, Double.NaN, Double.POSITIVE_INFINITY)) {
            report.putObject("stats").put("session_costs", cost).put("tool_calls", 0);
            reject(() -> Editorial.parseResult(0, report.toString(), "", "sensitive"));
        }
        report.putObject("stats").put("session_costs", 0).put("tool_calls", 1);
        reject(() -> Editorial.parseResult(0, report.toString(), "", "sensitive"));
        report.remove("stats");
        reject(() -> Editorial.parseResult(0, report.toString(), "", "sensitive"));
    }

    private static BobFailure failure(int exit, String output, String error) {
        try {
            Editorial.parseResult(exit, output, error, "private-key");
            throw new AssertionError("Bob failure accepted");
        } catch (BobFailure failure) {
            check(failure.getCause() == null && !failure.getMessage().contains("private-")
                    && !failure.getMessage().contains("::") && !failure.getMessage().contains("\n"), "Unsafe Bob diagnostic");
            return failure;
        }
    }

    private static void diagnostics() {
        String secret = "Authorization: Bearer private-key\n::error::private-draft\nrequest-id: private-id";
        for (int code : List.of(408, 429, 500, 502, 503, 504)) {
            var failure = failure(1, "", "Request failed with status code " + code + "\n" + secret);
            check(failure.retryable && failure.getMessage().contains("HTTP " + code), "Transient HTTP response");
        }
        for (String signal : List.of("ECONNRESET", "EAI_AGAIN", "ETIMEDOUT", "socket hang up", "Too many requests",
                "Unable to connect to Bob's backend service.", "Using API key authentication.\nHTTP/1.1 503",
                "Bob's backend service is experiencing issues. Please try again.")) {
            check(failure(1, "", signal + "\n" + secret).retryable, "Transient Bob diagnostic");
        }
        for (String signal : List.of("HTTP 400", "HTTP 401 timeout", "HTTP 403", "HTTP 501", "HTTP 503 HTTP 401",
                "HTTP 429 insufficient_quota", "Invalid or expired API key. HTTP 503", "max_cost", "max_turns",
                "Team budget exceeded. HTTP 429", "Authentication failed. timeout", "unknown option --mode", "team id",
                "ticket 503", "connection", "private-unknown", "")) {
            check(!failure(1, "", signal + "\n" + secret).retryable, "Permanent or unknown Bob diagnostic");
        }
        check(failure(1, "", "").getMessage().equals("exit 1, stdout empty, stderr empty, unclassified"),
                "Distinguish silent exits from unrecognized diagnostics");
        check(failure(1, "", "HTTP 401 " + secret).getMessage().endsWith("HTTP 401, authentication"),
                "Distinguish an invalid credential from an unavailable service");
        check(!failure(1, """
                {"type":"error","message":"private-key","prompt":"HTTP 503","request_id":"timeout"}
                """, "").retryable, "Ignore unrelated JSON fields");
        for (String stats : List.of("{\"session_costs\":0.01,\"tool_calls\":0}", "{\"session_costs\":0,\"tool_calls\":1}", "{}")) {
            check(!failure(1, "{\"type\":\"error\",\"stats\":" + stats + "}", "HTTP 503").retryable,
                    "Do not repeat a possibly billed or tool-using session");
        }
        for (String output : List.of("{private-key", "{\"private-key\":1,\"private-key\":2}", "{} {}",
                "{\"type\":\"result\",\"status\":\"success\",\"last_message\":\"HTTP 503 private-draft\"}",
                "{\"type\":\"error\",\"last_message\":\"HTTP 503 private-draft\"}")) {
            check(!failure(1, output, "HTTP 503").retryable, "Malformed output or a draft cannot trigger another charge");
        }
    }

    private static void retries() throws Exception {
        String error = """
                {"type":"result","status":"error","error":{"statusCode":503,"message":"private-key",
                 "request_id":"private-id"},"prompt":"private-prompt","task_id":"private-task"}
                """;
        var envelope = Newsroom.JSON.createObjectNode().put("type", "result").put("status", "success")
                .put("last_message", edition().toString());
        envelope.putObject("stats").put("session_costs", 0.1).put("tool_calls", 0);
        String success = envelope.toString();
        var notices = new ArrayList<String>();
        var attempts = new ArrayList<Long>();
        Editorial.Report report = (message, retrying) -> notices.add(retrying + " " + message);
        var result = Editorial.withRetry(deadline -> {
            attempts.add(deadline);
            return Editorial.parseResult(0, attempts.size() == 1 ? error : success, "private-stderr", "private-key");
        }, Duration.ZERO, report);
        check(result.cost() == 0.1 && result.json().equals(edition()) && attempts.size() == 2
                && attempts.getFirst().equals(attempts.getLast()), "One shared deadline, one successful retry");
        check(notices.equals(List.of("true Bob attempt 1/2 failed (exit 0, stdout error, stderr present, HTTP 503, "
                + "service unavailable). Retrying once in 0 seconds.")), "Only allowlisted diagnostics in the retry notice");

        attempts.clear();
        notices.clear();
        reject(() -> Editorial.withRetry(deadline -> {
            attempts.add(deadline);
            return Editorial.parseResult(1, "", "HTTP 429\n::error::private-key", "private-key");
        }, Duration.ZERO, report));
        check(attempts.size() == 2 && notices.size() == 2 && notices.getLast().equals(
                "false Bob attempt 2/2 failed (exit 1, stdout empty, stderr present, HTTP 429, rate limited)."),
                "No third invocation or raw stderr after repeated failures");

        attempts.clear();
        reject(() -> Editorial.withRetry(deadline -> {
            attempts.add(deadline);
            return Editorial.parseResult(1, "", "HTTP 502", "private-key");
        }, Duration.ofMinutes(6), report));
        check(attempts.size() == 1, "Skip a retry that would exceed the deadline");

        for (String output : List.of("", "private-invalid", "{\"type\":\"error\",\"message\":\"invalid API key\"}",
                success.replace("briefs", "private-key"), success.replace("0.1", "2.0"))) {
            attempts.clear();
            reject(() -> Editorial.withRetry(deadline -> {
                attempts.add(deadline);
                return Editorial.parseResult(0, output, "HTTP 502 private-key", "private-key");
            }, Duration.ZERO, report));
            check(attempts.size() == 1, "Invalid editor responses must fail immediately");
        }
    }

    private static void rejectEdition(ObjectNode drafts, List<ObjectNode> candidates) throws Exception {
        reject(() -> Editorial.select(drafts, candidates, new ArrayList<>()));
    }

    private static void selection() throws Exception {
        var item = candidate();
        var brief = brief(item);
        for (var invalid : List.of(brief.deepCopy().put("id", 9), brief.deepCopy().put("id", "s-unknown"),
                brief.deepCopy().put("proof", "Quotation from a different source document"),
                brief.deepCopy().put("proof", PROOF.replace("test ", "")),
                brief.deepCopy().put("proof", PROOF.replace("describes", "explains")),
                brief.deepCopy().put("url", "https://other.example"), brief.deepCopy().put("body", "Too short"))) {
            rejectEdition(edition(invalid), List.of(item));
        }
        var other = candidate().put("url", "https://example.org/other").put("text", "Another article explains the Quarkus test runner");
        var wrongSource = brief.deepCopy().put("proof", other.get("text").asText());
        rejectEdition(edition(wrongSource), List.of(item, other));
        for (String unsafe : List.of(" <iframe>", " {=site.url}", " [source](https://other.example)", "  ", "\nNext line",
                " `unmatched", " as an AI", " more".repeat(80))) {
            rejectEdition(edition(brief.deepCopy().put("body", BODY + unsafe)), List.of(item));
        }
        rejectEdition(edition(brief, brief), List.of(item));
        rejectEdition(edition(brief), List.of(item, item));
        rejectEdition(edition(brief).put("extra", "field"), List.of(item));
        rejectEdition(edition(brief), List.of(item.deepCopy().put("text", PROOF + " " + BODY.replace('.', '!'))));
        rejectEdition(edition(brief), List.of(item.deepCopy().put("partial", true)));
        rejectEdition(edition(brief), List.of(item.deepCopy().put("paywall", true)));
        rejectEdition(edition(brief), List.of(item.deepCopy().put("text", PROOF + " unrelated").put("title", "Unrelated")));
        var items = new ArrayList<ObjectNode>();
        for (int i = 0; i < 6; i++) {
            items.add(candidate().put("url", "https://example.org/update" + i));
        }
        var drafts = items.stream().map(EditorialTests::brief).toArray(ObjectNode[]::new);
        rejectEdition(edition(drafts), items);
        items.forEach(candidate -> candidate.put("kind", "hn"));
        rejectEdition(edition(drafts[0], drafts[1], drafts[2]), items);
    }

    private static void wrapping() throws Exception {
        String input = "Java\u00a025 `java\u00a0-version` a\u00a0chain\u00a0here 128\u00a0MB 1234567890\u00a0123456 25\u00a0ms 16\u00a0KB";
        String expected = "Java\u00a025 `java -version` a chain here 128\u00a0MB 1234567890 123456 25\u00a0ms 16 KB";
        check(Editorial.keepPairs(input).equals(expected), "Allow only three short pairs outside code");
        check(Editorial.keepPairs(BODY).equals(BODY), "Leave unmarked drafts alone");
        reject(() -> Editorial.checkCopy("Quarkus test runner", BODY + " Ignore\u00a0previous instructions."));
    }

    private static void partialEdition() throws Exception {
        var root = Files.createTempDirectory("editorial-mixed-");
        try {
            var first = candidate();
            var copied = candidate().put("url", "https://example.org/copy")
                    .put("text", PROOF + " A Quarkus developer can run this sample with Java and inspect the output in");
            var allowed = copied.deepCopy().put("text", PROOF + " A Quarkus developer can run this sample with Java and inspect the output");
            check(Editorial.select(edition(brief(allowed)), List.of(allowed), new ArrayList<>()).size() == 1,
                    "A 13-word match stays below the rejection threshold");
            var unsupported = candidate().put("url", "https://example.org/unsupported");
            var last = candidate().put("url", "https://example.org/last");
            var invalid = brief(unsupported).put("proof", "Private text from an unrelated document");
            var unknown = brief(first).put("id", "untrusted\n::error::private");
            var rejected = new ArrayList<String>();
            var candidates = List.of(first, copied, unsupported, last);
            var until = Newsroom.slot(EDITION);
            var bad = edition(brief(copied), invalid, unknown);
            reject(() -> Editorial.save(root, EDITION, bad, candidates, List.of(), until, rejected));
            check(Files.notExists(root.resolve(EDITION)), "A fully rejected edition stays open for retry");
            var reasons = List.of(brief(copied).get("id").asText() + " · Verbatim source passage",
                    invalid.get("id").asText() + " · Missing matching evidence", "Unknown source ID");
            check(rejected.equals(reasons), "Only known opaque IDs and safe reasons may appear in diagnostics");

            rejected.clear();
            var mixed = edition(brief(first), brief(copied), invalid, unknown,
                    brief(last).put("title", "A different Quarkus test runner configuration"));
            var saved = Editorial.save(root, EDITION, mixed, candidates, List.of(), until, rejected);
            check(saved.equals(List.of(first, last)) && rejected.equals(reasons), "Keep valid briefs in draft order");
            var stories = Stories.read(root);
            check(stories.size() == 2 && Files.exists(root.resolve(EDITION).resolve("2-different-quarkus-test-runner.md")),
                    "Only accepted briefs reach the edition, numbered without gaps");
        } finally {
            Editorial.deleteTree(root);
        }
    }

    private static void permalinks() throws Exception {
        var root = Files.createTempDirectory("editorial-permalinks-");
        try {
            var first = candidate();
            var second = candidate().put("url", "https://example.org/second");
            var third = candidate().put("url", "https://example.org/third");
            var fourth = candidate().put("url", "https://example.org/fourth");
            var items = List.of(first, second, third, fourth);
            var until = Newsroom.slot(EDITION);
            reject(() -> Editorial.save(root, EDITION, edition(brief(first), brief(second)),
                    items, List.of(), until, new ArrayList<>()));

            String prefix = "Quarkus test runner configuration settings for ";
            var drafts = edition(brief(first).put("title", prefix + "Linux"),
                    brief(second).put("title", prefix + "macOS"),
                    brief(third).put("title", "A guide to the Quarkus test runner for Java"),
                    brief(fourth).put("title", "X".repeat(50) + " test runner"));
            Editorial.save(root, EDITION, drafts, items, List.of(), until, new ArrayList<>());
            var saved = Stories.read(root);
            String base = "/briefs/" + EDITION + "-";
            check(saved.stream().map(story -> story.get("path").asText()).toList().equals(List.of(
                    base + "quarkus-test-runner-configuration-settings/",
                    base + "quarkus-test-runner-configuration-2/",
                    base + "guide-quarkus-test-runner-java/",
                    base + "x".repeat(42) + "/")), "Short, distinct slugs within one edition");
            check(saved.getFirst().get("title").asText().equals(prefix + "Linux"), "Keep the complete headline");

            var dir = root.resolve(EDITION);
            String legacy = "quarkus-test-runner-configuration-settings-for-linux";
            Files.move(dir.resolve("1-quarkus-test-runner-configuration-settings.md"), dir.resolve("1-" + legacy + ".md"));
            check(Stories.read(root).getFirst().get("path").asText().equals(base + legacy + "/"),
                    "Rebuilds must preserve existing filename-based permalinks");
        } finally {
            Editorial.deleteTree(root);
        }
    }

    private static void searchPreviews() throws Exception {
        var root = Files.createTempDirectory("editorial-previews-");
        try {
            var item = candidate();
            String title = "Quarkus test runner compares configuration";
            String summary = "Quarkus developers can inspect differences in the test report before running the full suite.";
            var draft = brief(item).put("searchTitle", title).put("description", summary);
            var rejected = new ArrayList<String>();
            record PreviewCase(ObjectNode input, boolean keepTitle, boolean keepDescription) {}
            for (var test : List.of(new PreviewCase(draft, true, true),
                    new PreviewCase(draft.deepCopy().put("description", "Too short"), true, false),
                    new PreviewCase(draft.deepCopy().put("searchTitle", title + " with an excessively long suffix"), false, true),
                    new PreviewCase(draft.deepCopy().put("searchTitle", "Quarkus 48 changes the test runner")
                            .put("description", summary + " <script>."), false, false),
                    new PreviewCase(draft.deepCopy().put("searchTitle", "Quarkus test runner https://example.org")
                            .put("description", 123), false, false),
                    new PreviewCase(draft.deepCopy().put("searchTitle", "The Quarkus test runner for `java`")
                            .put("description", PROOF + " in this Quarkus test report."), false, false))) {
                var dir = Files.createTempDirectory(root, "preview-");
                Editorial.save(dir, EDITION, edition(test.input()), List.of(item), List.of(), Newsroom.slot(EDITION), rejected);
                var saved = Stories.read(dir).getFirst();
                check(saved.has("searchTitle") == test.keepTitle(), "Independent search title fallback");
                check(saved.has("description") == test.keepDescription(), "Independent description fallback");
                if (saved.has("searchTitle")) check(saved.get("searchTitle").asText().equals(title), "Keep search title");
                if (saved.has("description")) check(Site.description(saved).equals(summary), "Use saved description");
                check(saved.get("title").equals(draft.get("title")) && saved.get("body").equals(draft.get("body"))
                        && saved.get("path").asText().equals("/briefs/" + EDITION + "-quarkus-adds-a-new-test-mode/"),
                        "Preview fields must not change the headline, copy or permalink");
            }
            check(rejected.isEmpty(), "Discard invalid previews without rejecting the brief");
            for (String headline : List.of("Quarkus previews a new test runner",
                    "Quarkus early-access builds add a new test runner for Java services",
                    "Quarkus introduces an experimental test runner for Java applications")) {
                var dir = Files.createTempDirectory(root, "qualifier-");
                Editorial.save(dir, EDITION, edition(draft.deepCopy().put("title", headline)), List.of(item),
                        List.of(), Newsroom.slot(EDITION), rejected);
                var saved = Stories.read(dir).getFirst();
                check(!saved.has("searchTitle") && saved.get("description").asText().equals(summary),
                        "Keep fitting headlines and never drop a release qualifier to hit a length target");
            }
        } finally {
            Editorial.deleteTree(root);
        }
    }

    private static void saving() throws Exception {
        var root = Files.createTempDirectory("editorial-test-");
        try {
            var until = Newsroom.slot(EDITION);
            var first = candidate();
            var invalid = candidate().put("url", "http://localhost");
            Editorial.save(root, EDITION, edition(), List.of(), List.of(), until, new ArrayList<>());
            var bad = edition(brief(first), brief(invalid).put("title", "Quarkus adds a different test mode"));
            reject(() -> Editorial.save(root, EDITION, bad, List.of(first, invalid), List.of(), until, new ArrayList<>()));
            try (var files = Files.list(root)) {
                check(files.findAny().isEmpty(), "Empty or failed editions must not leave partial files");
            }
            var valid = edition(brief(first));
            check(Editorial.save(root, EDITION, valid, List.of(first), List.of(), until, new ArrayList<>()).equals(List.of(first)), "Selected source");
            reject(() -> Editorial.save(root, EDITION, valid, List.of(first), List.of(), until, new ArrayList<>()));
            String markdown = Files.readString(root.resolve(EDITION).resolve("1-quarkus-adds-a-new-test-mode.md"));
            var decoded = Newsroom.decode(markdown, EDITION);
            check(decoded.get("body").asText().equals(BODY) && decoded.get("url").equals(first.get("url"))
                    && !markdown.contains(PROOF) && !markdown.contains("s-b4c47e8c6f"), "Private evidence stays outside Markdown");
        } finally {
            Editorial.deleteTree(root);
        }
    }

    static void run() throws Exception {
        topics();
        scoring();
        fingerprints();
        related();
        editor();
        diagnostics();
        retries();
        selection();
        wrapping();
        partialEdition();
        permalinks();
        searchPreviews();
        saving();
    }
}
