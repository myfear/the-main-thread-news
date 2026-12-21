//JAVA 25
//SOURCES Newsroom.java FeedTests.java EditorialTests.java CompareFeeds.java

import java.nio.file.Files;
import java.time.DateTimeException;
import java.time.Instant;
import java.util.List;

/** Fast offline checks. The extra fixture is permitted only in the isolated validation checkout. */
public class Checks {
    static void check(boolean ok, String message) {
        if (!ok) {
            throw new AssertionError(message);
        }
    }

    private static void plan() {
        check(Newsroom.slot("2026-03-08-pacific").equals(Instant.parse("2026-03-08T14:17:00Z")), "US spring");
        check(Newsroom.slot("2026-03-08-berlin").equals(Instant.parse("2026-03-08T06:13:00Z")), "EU winter");
        check(Newsroom.slot("2026-03-29-berlin").equals(Instant.parse("2026-03-29T05:13:00Z")), "EU spring");
        check(Newsroom.slot("2026-11-01-pacific").equals(Instant.parse("2026-11-01T15:17:00Z")), "US winter");
        Instant now = Instant.parse("2026-03-29T05:13:00Z");
        var latest = Plan.resolve("", now);
        check(latest.id().equals("2026-03-29-berlin"), "Inclusive edition cutoff");
        check(latest.previous().id().equals("2026-03-28-pacific"), "Previous edition");
        check(Plan.resolve("", now.minusMillis(1)).equals(latest.previous()), "Before cutoff");
        for (String id : List.of("2026-03-29-pacific", "2026-02-31-berlin", "../../editions", "2026-01-01-other")) {
            try {
                Plan.resolve(id, now);
                throw new AssertionError("Invalid or future edition accepted");
            } catch (IllegalArgumentException | DateTimeException expected) {
                // Refuse malformed dispatch inputs before using them as paths.
            }
        }
        System.out.println("Edition planning passed");
    }

    private static void fixture() throws Exception {
        if (!"Validate newsroom".equals(System.getenv("GITHUB_WORKFLOW"))) {
            throw new IllegalStateException("Only for the validation checkout");
        }
        String id = "2025-01-01-berlin";
        if (Files.exists(Newsroom.PUBLIC.resolve(id))) {
            throw new IllegalStateException("Fixture would overlap a real edition");
        }
        String title = "Check search and Markdown rendering in a sample Java brief";
        String proof = "Search and Markdown rendering in Java";
        String body = "This synthetic brief lets the offline test check the Java topic index, the morning edition "
                + "and the archive. Open the permanent link and look for the word `java` in an inline code element. "
                + "A separate check verifies that the RSS item and sitemap point to the same page.";
        var item = Newsroom.JSON.createObjectNode().put("id", "fixture").put("kind", "feed").put("title", title)
                .put("url", "https://example.org/fixture").put("publisher", "Sample & Co")
                .put("published", "2024-12-31T23:00:00Z").put("text", proof);
        item.putArray("tags").add("Java");
        var response = Newsroom.JSON.createObjectNode();
        response.putArray("briefs").addObject().put("id", Editorial.sourceId(item.get("url").asText()))
                .put("body", body).put("title", title).put("proof", proof);
        Editorial.save(Newsroom.PUBLIC, id, response, List.of(item), List.of(), Newsroom.slot(id));
        System.out.println("Created synthetic edition " + id);
    }

    private static void searchPreview() {
        String lead = "Library 2.4.1 adds a new `configure()` method for Java clients.";
        var brief = Newsroom.JSON.createObjectNode().put("title", "Java clients gain a configuration method")
                .put("body", lead + " Other clients are unchanged.");
        check(Site.description(brief).equals(lead.replace("`", "")), "Use the intact opening sentence");
        brief.put("body", "A long sentence with " + "many words ".repeat(20) + "and an important condition.");
        check(Site.description(brief).equals(brief.get("title").asText()), "Never truncate a condition");
        brief.put("description", "A custom summary takes precedence over the generated description.");
        check(Site.description(brief).equals(brief.get("description").asText()), "Use the saved summary");
    }

    public static void main(String[] args) throws Exception {
        plan();
        searchPreview();
        FeedTests.run();
        System.out.println("Source registry, transport, feed parsing, discovery and concurrency passed");
        EditorialTests.run();
        System.out.println("Ranking, deduplication, editor responses, validation and atomic saves passed");
        var stories = Stories.read(Newsroom.PUBLIC);
        for (var story : stories) {
            check(Ranking.fingerprint(story).get("url").equals(story.get("fingerprint").get("url")),
                    "Stored URL fingerprint drift for " + story.get("path"));
        }
        System.out.println("Checked saved Markdown and URL fingerprints for " + stories.size() + " briefs");
        if (args.length == 1 && args[0].equals("--fixture")) {
            fixture();
        } else if (args.length != 0) {
            throw new IllegalArgumentException("Expected no arguments or --fixture");
        }
    }
}
