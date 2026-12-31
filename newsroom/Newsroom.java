//JAVA 25
//SOURCES Plan.java Stories.java Fetch.java Feeds.java DailyFeeds.java Ranking.java Editorial.java BobFailure.java ArticleCards.java SourceDirectory.java Site.java Verify.java
//DEPS com.fasterxml.jackson.dataformat:jackson-dataformat-yaml:2.22.2
//DEPS org.jsoup:jsoup:1.23.2
//DEPS org.apache.httpcomponents.client5:httpclient5:5.6.5
//DEPS org.slf4j:slf4j-nop:1.7.36
//DEPS org.mvnpm:lunr:2.3.9

import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermissions;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import com.fasterxml.jackson.core.StreamReadFeature;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.fasterxml.jackson.dataformat.yaml.YAMLFactory;
import com.fasterxml.jackson.dataformat.yaml.YAMLGenerator;
import org.yaml.snakeyaml.LoaderOptions;

/** The checkout supplies the registry, editorial policy and public editions. */
public class Newsroom {
    static final ObjectMapper JSON = new ObjectMapper()
            .enable(DeserializationFeature.FAIL_ON_READING_DUP_TREE_KEY);
    static final ObjectMapper YAML = yaml();
    static final Path PUBLIC = Path.of("editions");
    static final Path PILOT = Path.of(".pilot", "editions");

    private static ObjectMapper yaml() {
        var limits = new LoaderOptions();
        limits.setMaxAliasesForCollections(0);
        return new ObjectMapper(YAMLFactory.builder().loaderOptions(limits)
                .enable(StreamReadFeature.STRICT_DUPLICATE_DETECTION)
                .disable(YAMLGenerator.Feature.WRITE_DOC_START_MARKER)
                .disable(YAMLGenerator.Feature.SPLIT_LINES).build())
                .enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS);
    }

    static String base() {
        String path = System.getenv().getOrDefault("QUARKUS_HTTP_ROOT_PATH", "/");
        if (path.isEmpty() || path.equals("/")) {
            return "/";
        }
        if (!path.matches("/[A-Za-z0-9_-]+(?:/[A-Za-z0-9_-]+)*/?")) {
            throw new IllegalArgumentException("Invalid Pages base path");
        }
        return path.endsWith("/") ? path : path + "/";
    }

    static String origin() {
        URI url = URI.create(System.getenv().getOrDefault("SITE_URL", "http://localhost:8000"));
        if (url.getHost() == null || url.getUserInfo() != null
                || !List.of("http", "https").contains(url.getScheme())) {
            throw new IllegalArgumentException("Invalid site origin");
        }
        return url.getScheme() + "://" + url.getRawAuthority();
    }

    static Instant slot(String id) {
        return Plan.slot(id).until();
    }

    static List<String> topics() {
        return Ranking.topics();
    }

    static ObjectNode decode(String text, String edition) throws Exception {
        return Stories.decode(text, edition);
    }

    static List<ObjectNode> shortlist(List<ObjectNode> items, List<ObjectNode> history, Instant until) throws Exception {
        var ranked = Ranking.rank(items, history, until);
        var full = Feeds.parallel(ranked, Feeds::enrich).stream()
                .filter(item -> !item.path("partial").asBoolean() && !item.path("paywall").asBoolean()
                        && item.path("text").asText().length() >= 650)
                .toList();
        return Ranking.rank(full, history, until);
    }

    record Batch(String edition, Instant since, List<ObjectNode> candidates, List<ObjectNode> related,
            List<ObjectNode> reports) {
        long failures() {
            return reports.stream().filter(r -> r.hasNonNull("error")).count();
        }
    }

    private static Batch collect(Plan plan, boolean pilot) throws Exception {
        var history = Stories.read(pilot ? PILOT : PUBLIC).stream()
                .map(item -> (ObjectNode) item.get("fingerprint")).toList();
        Instant since = plan.previous().until().minus(Duration.ofHours(pilot ? 0 : 12));
        long start = System.nanoTime();
        var result = Feeds.collect(since, plan.until(), false);
        long collected = System.nanoTime();
        Feeds.summarize(result.reports());
        if (result.reports().stream().noneMatch(r -> !r.path("kind").asText().equals("related")
                && !r.hasNonNull("error"))) {
            throw new IllegalStateException("No primary sources available");
        }
        var candidates = shortlist(result.items(), history, plan.until());
        System.out.printf("%s collected %d items in %d ms, shortlisted %d in %d ms%n",
                plan.id(), result.items().size(), (collected - start) / 1_000_000, candidates.size(),
                (System.nanoTime() - collected) / 1_000_000);
        return new Batch(plan.id(), since, candidates, result.related(), result.reports());
    }

    private static Path spool() {
        String temp = System.getenv("RUNNER_TEMP");
        return Path.of(temp == null ? "target" : temp, "news-shortlist.json");
    }

    static void privateFile(Path path, JsonNode data) throws Exception {
        Files.createDirectories(path.getParent());
        Files.createFile(path, PosixFilePermissions.asFileAttribute(PosixFilePermissions.fromString("rw-------")));
        JSON.writeValue(path.toFile(), data);
    }

    static void stage(Batch batch) throws Exception {
        boolean ready = !batch.candidates().isEmpty();
        if (ready) {
            var data = JSON.createObjectNode().put("edition", batch.edition()).put("since", batch.since().toString());
            data.set("candidates", JSON.valueToTree(batch.candidates()));
            data.set("related", JSON.valueToTree(batch.related()));
            data.set("reports", JSON.valueToTree(batch.reports()));
            privateFile(spool(), data);
        } else {
            Plan.report("GITHUB_STEP_SUMMARY", batch.edition() + " · no eligible candidates");
        }
        Plan.output("ready", ready);
    }

    private static List<ObjectNode> items(JsonNode data, String key) {
        if (!data.path(key).isArray()) {
            throw new IllegalArgumentException("Missing list " + key);
        }
        var values = new ArrayList<ObjectNode>();
        data.get(key).forEach(item -> values.add((ObjectNode) item));
        return values;
    }

    private static Batch consume(Plan plan) throws Exception {
        Path path = spool();
        JsonNode data;
        try {
            data = JSON.readTree(path.toFile());
        } finally {
            Files.deleteIfExists(path);
        }
        var candidates = items(data, "candidates");
        if (!plan.id().equals(data.path("edition").asText()) || candidates.isEmpty() || candidates.size() > 15) {
            throw new IllegalStateException("Wrong edition or invalid shortlist");
        }
        return new Batch(plan.id(), Instant.parse(data.path("since").asText()), candidates,
                items(data, "related"), items(data, "reports"));
    }

    private static void edit(Batch batch, boolean pilot, String key) throws Exception {
        String id = batch.edition();
        Path root = pilot ? PILOT : PUBLIC;
        if (Files.exists(root.resolve(id))) {
            throw new IllegalStateException("Edition already exists");
        }
        Editorial.Result draft;
        if (batch.candidates().isEmpty()) {
            var empty = JSON.createObjectNode();
            empty.putArray("briefs");
            draft = new Editorial.Result(empty, 0);
        } else {
            long start = System.nanoTime();
            draft = Editorial.edit(batch.candidates(), key, (message, retrying) -> {
                String line = id + " · " + message;
                Plan.report("GITHUB_STEP_SUMMARY", line);
                if (retrying) {
                    System.err.println(("true".equals(System.getenv("GITHUB_ACTIONS")) ? "::warning::" : "") + line);
                }
            });
            System.out.println("Editor completed in " + (System.nanoTime() - start) / 1_000_000 + " ms");
        }
        var rejected = new ArrayList<String>();
        List<ObjectNode> selected;
        try {
            selected = Editorial.save(root, id, draft.json(), batch.candidates(), batch.related(), slot(id), rejected);
        } catch (Exception failure) {
            String cost = id + " · validation or save failed · " + draft.cost() + " Bobcoins";
            System.err.println(cost);
            Plan.report("GITHUB_STEP_SUMMARY", cost);
            throw failure;
        } finally {
            for (String reason : rejected) {
                String warning = id + " · rejected brief · " + reason;
                System.err.println(("true".equals(System.getenv("GITHUB_ACTIONS")) ? "::warning::" : "") + warning);
                Plan.report("GITHUB_STEP_SUMMARY", "- " + warning);
            }
        }
        String status = "%s · %d candidates · %d briefs · %d rejected · %s Bobcoins · %d failed sources"
                .formatted(id, batch.candidates().size(), selected.size(), rejected.size(), draft.cost(), batch.failures());
        System.out.println(status);
        if (pilot) {
            Path review = Path.of(".pilot", "review");
            var cleaned = JSON.createObjectNode();
            var accepted = cleaned.putArray("briefs");
            var ids = selected.stream().map(item -> Editorial.sourceId(item.get("url").asText())).toList();
            for (var brief : draft.json().path("briefs")) {
                if (ids.contains(brief.path("id").asText())) {
                    var copy = ((ObjectNode) brief).deepCopy();
                    copy.remove("proof");
                    accepted.add(copy);
                }
            }
            ObjectNode report = JSON.createObjectNode().put("status", status).put("since", batch.since().toString())
                    .put("until", slot(id).toString());
            report.set("sources", JSON.valueToTree(batch.reports()));
            report.set("selected", JSON.valueToTree(selected.stream()
                    .map(item -> item.deepCopy().retain("url", "title", "score")).toList()));
            ObjectNode copy = JSON.createObjectNode().put("cost", draft.cost());
            copy.set("json", cleaned);
            for (var entry : java.util.Map.of(id + "-draft.json", copy, id + ".json", report).entrySet()) {
                Path file = review.resolve(entry.getKey());
                Files.deleteIfExists(file);
                privateFile(file, entry.getValue());
            }
        } else {
            if (!selected.isEmpty()) SourceDirectory.save(batch.reports(), slot(id));
            Plan.report("GITHUB_STEP_SUMMARY", status);
            Plan.output("changed", !selected.isEmpty());
        }
    }

    static void localOnly() {
        if (System.getenv("GITHUB_ACTIONS") != null) {
            throw new IllegalArgumentException("Pilots run locally only");
        }
    }

    private static void pilot(String[] args) throws Exception {
        localOnly();
        String key = System.getenv("BOB_API_KEY");
        String edition = "";
        int replay = 1;
        var seen = new java.util.HashSet<String>();
        for (int i = 1; i < args.length; i += 2) {
            if (i + 1 == args.length || !seen.add(args[i])) {
                throw new IllegalArgumentException("Missing value or repeated flag");
            }
            String value = args[i + 1];
            switch (args[i]) {
                case "--edition" -> edition = value;
                case "--replay" -> replay = Integer.parseInt(value);
                case "--key-file" -> {
                    var file = JSON.readTree(Path.of(value).toFile());
                    if (!Instant.parse(file.path("expiresAt").asText()).isAfter(Instant.now())) {
                        throw new IllegalArgumentException("News key expired");
                    }
                    key = file.path("apikey").textValue();
                }
                default -> throw new IllegalArgumentException("Unknown pilot flag");
            }
        }
        if (replay < 1 || replay > 6 || (seen.contains("--replay") && seen.contains("--edition"))) {
            throw new IllegalArgumentException("Use --edition or --replay 1..6");
        }
        var plans = new ArrayList<Plan>();
        plans.add(Plan.resolve(edition, Instant.now()));
        while (plans.size() < replay) {
            plans.addFirst(plans.getFirst().previous());
        }
        for (var plan : plans) {
            if (!Files.exists(PILOT.resolve(plan.id()))) {
                edit(collect(plan, true), true, key);
            }
        }
    }

    public static void main(String[] args) throws Exception {
        String command = args.length == 0 ? "" : args[0];
        switch (command) {
            case "collect", "edit" -> {
                if (args.length != 2 || args[1].isBlank()) {
                    throw new IllegalArgumentException("Pass the resolved edition ID");
                }
                var plan = Plan.resolve(args[1], Instant.now());
                if (Files.exists(PUBLIC.resolve(plan.id()))) {
                    System.out.println(plan.id() + " already generated");
                    Plan.output(command.equals("collect") ? "ready" : "changed", false);
                } else if (command.equals("collect")) {
                    stage(collect(plan, false));
                } else {
                    edit(consume(plan), false, System.getenv("BOB_API_KEY"));
                }
            }
            case "pilot" -> pilot(args);
            case "refresh-daily" -> DailyFeeds.refresh();
            case "feeds" -> {
                if (args.length > 2 || (args.length == 2 && !args[1].equals("--save-sample"))) {
                    throw new IllegalArgumentException("Expected feeds or feeds --save-sample");
                }
                Feeds.validate(args.length == 2);
            }
            case "prepare", "verify" -> {
                boolean pilot = args.length == 2 && args[1].equals("--pilot");
                if (pilot) {
                    localOnly();
                } else if (args.length != 1) {
                    throw new IllegalArgumentException("Unexpected option");
                }
                var stories = Stories.read(pilot ? PILOT : PUBLIC);
                if (command.equals("prepare")) {
                    Site.prepare(stories);
                } else {
                    Verify.site(Path.of("target", "roq"), stories, origin(), base());
                }
            }
            default -> throw new IllegalArgumentException("Expected collect, edit, pilot, feeds, prepare or verify");
        }
    }
}
