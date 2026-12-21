import java.io.IOException;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

/** Only feed-level totals enter the public sample. Publication history comes from saved briefs. */
final class SourceDirectory {
    private static final Path FILE = Path.of("config/source-sample.json");
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("d MMM uuuu", Locale.US)
            .withZone(ZoneOffset.UTC);

    static ObjectNode counts(List<ObjectNode> entries, Instant start, Instant until) {
        var result = Newsroom.JSON.createObjectNode();
        var counts = result.putObject("topics");
        int total = 0;
        int matched = 0;
        for (var entry : entries) {
            var date = Instant.parse(entry.get("published").asText());
            if (!date.isAfter(start) || date.isAfter(until)) continue;
            total++;
            var candidate = Ranking.classify(entry, until, false);
            if (candidate == null) continue;
            matched++;
            for (var tag : candidate.get("tags")) {
                String name = tag.asText();
                counts.put(name, counts.path(name).asInt() + 1);
            }
        }
        return result.put("entries", total).put("matched", matched);
    }

    static void save(List<ObjectNode> reports, Instant until) throws IOException {
        save(FILE, reports, until);
    }

    static void save(Path file, List<ObjectNode> reports, Instant until) throws IOException {
        // Replaying a historical edition must not roll the directory back.
        if (Files.exists(file)) {
            var previous = Newsroom.JSON.readTree(file.toFile());
            if (Instant.parse(previous.get("until").asText()).isAfter(until)) return;
        }
        var sample = Newsroom.JSON.createObjectNode().put("until", until.toString());
        var feeds = sample.putObject("feeds");
        for (var report : reports) {
            if (report.has("sample") && !report.has("error")) {
                feeds.set(report.get("url").asText(), report.get("sample"));
            }
        }
        if (feeds.isEmpty()) return;
        var temp = Files.createTempFile(file.getParent(), ".sample-", ".json");
        try {
            Files.writeString(temp, Newsroom.JSON.writerWithDefaultPrettyPrinter().writeValueAsString(sample) + "\n");
            Files.move(temp, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(temp);
        }
    }

    static JsonNode sample() throws IOException {
        return Newsroom.JSON.readTree(FILE.toFile());
    }

    static boolean from(ObjectNode story, ObjectNode source) {
        if (!story.get("kind").equals(source.get("kind"))) return false;
        if (story.has("sourceFeed")) return story.get("sourceFeed").equals(source.get("url"));
        // Earlier briefs predate feed attribution. Never match different release projects by github.com.
        if (source.path("type").asText().equals("Releases")) return false;
        return URI.create(story.get("url").asText()).getHost().equals(URI.create(source.get("url").asText()).getHost());
    }

    static void prepare(ObjectNode page, List<ObjectNode> stories) throws IOException {
        var sample = sample();
        var rows = page.putArray("directory");
        page.put("sampleDate", DATE.format(Instant.parse(sample.get("until").asText())));
        page.put("columns", Newsroom.topics().size() + 3);
        page.put("briefs", stories.size());
        for (var source : Feeds.sources()) {
            String url = source.get("url").asText();
            var uri = URI.create(url);
            String host = uri.getHost();
            String label = source.path("name").asText(Site.publisherName(host));
            String kind = source.get("kind").asText();
            if (kind.equals("hn")) {
                page.put("discovery", url).put("discovered",
                        stories.stream().filter(s -> s.get("kind").asText().equals("hn")).count());
                continue;
            }
            if (kind.equals("related")) {
                page.withArray("reading").addObject().put("label", label).put("url", url);
                continue;
            }
            String type = source.get("type").asText();
            var row = rows.addObject().put("type", type).put("host", host.replaceFirst("^www\\.", ""))
                    .put("label", type.equals("Releases") ? label + " Releases" : label)
                    .put("url", url).put("home", source.path("home").asText(uri.resolve("/").toString()))
                    .put("daily", DailyFeeds.enabled(source));
            var stats = sample.path("feeds").path(url);
            if (stats.isObject()) {
                row.put("matched", stats.get("matched").asInt()).put("entries", stats.get("entries").asInt());
            }
            var cells = row.putArray("cells");
            for (String topic : Newsroom.topics()) {
                cells.addObject().put("topic", topic).put("total", stats.path("topics").path(topic).asInt());
            }
            var published = stories.stream().filter(s -> from(s, source)).toList();
            row.put("published", published.size());
            if (!published.isEmpty()) row.set("latest", Site.headline(published.getFirst()));
        }
    }
}
