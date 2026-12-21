import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.format.DateTimeFormatterBuilder;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;

import com.fasterxml.jackson.databind.node.ObjectNode;

/** Published Markdown is both the source for Roq and the next edition's history. */
final class Stories {
    static ObjectNode decode(String text, String edition) throws Exception {
        int split = text.indexOf("\n---\n\n", 4);
        if (!text.startsWith("---\n") || split < 0 || !text.endsWith("\n")) {
            throw new IllegalArgumentException("Malformed brief");
        }
        var meta = (ObjectNode) Newsroom.YAML.readTree(text.substring(4, split));
        String body = text.substring(split + 6, text.length() - 1);
        Editorial.checkCopy(meta.path("title").textValue(), body);
        if (meta.has("searchTitle")) {
            Editorial.plain(meta.get("searchTitle").textValue(), 12, 75);
        }
        if (meta.has("description")) {
            Editorial.plain(meta.get("description").textValue(), 40, 180);
        }
        Editorial.plain(meta.path("publisher").textValue(), 1, 160);
        Instant cutoff = Newsroom.slot(edition);
        var tags = meta.path("tags");
        if (!edition.equals(meta.path("edition").textValue())
                || Instant.parse(meta.path("published").asText()).isAfter(cutoff)
                || !List.of("hn", "feed", "substack").contains(meta.path("kind").asText())
                || !tags.isArray() || tags.isEmpty()
                || !meta.path("fingerprint").path("url").asText().matches("[A-Za-z0-9_-]{16}")) {
            throw new IllegalArgumentException("Invalid source or edition metadata");
        }
        for (var tag : tags) {
            if (!Newsroom.topics().contains(tag.asText())) {
                throw new IllegalArgumentException("Unknown topic");
            }
        }
        Fetch.publicUrl(meta.path("url").textValue());
        if (meta.has("related")) {
            Fetch.publicUrl(meta.get("related").path("url").textValue());
            Editorial.plain(meta.get("related").path("title").textValue(), 1, 350);
        }
        String date = new DateTimeFormatterBuilder().appendInstant(3).toFormatter().format(cutoff);
        return meta.put("date", date).put("body", body);
    }

    static List<ObjectNode> read(Path root) throws Exception {
        var stories = new ArrayList<ObjectNode>();
        if (Files.notExists(root)) {
            return stories;
        }
        var urls = new HashSet<String>();
        var paths = new HashSet<String>();
        try (var directories = Files.list(root)) {
            for (var dir : directories.sorted(Comparator.reverseOrder()).toList()) {
                String id = dir.getFileName().toString();
                if (id.startsWith(".")) {
                    continue;
                }
                Newsroom.slot(id);
                if (Files.isSymbolicLink(dir)) {
                    throw new IllegalArgumentException("Invalid edition directory " + id);
                }
                int hn = 0;
                int related = 0;
                var positions = new HashSet<Character>();
                try (var files = Files.list(dir)) {
                    for (var file : files.sorted().toList()) {
                        String name = file.getFileName().toString();
                        if (!name.endsWith(".md")) {
                            continue;
                        }
                        if (Files.isSymbolicLink(file) || !name.matches("[1-5]-[a-z0-9-]+\\.md")
                                || !positions.add(name.charAt(0))) {
                            throw new IllegalArgumentException("Invalid filename or repeated position " + file);
                        }
                        ObjectNode story;
                        try {
                            story = decode(Files.readString(file), id);
                        } catch (Exception failure) {
                            throw new IllegalArgumentException("Invalid brief " + file, failure);
                        }
                        String path = "/briefs/" + id + "-" + name.substring(2, name.length() - 3) + "/";
                        if (!urls.add(story.get("fingerprint").get("url").asText()) || !paths.add(path)
                                || ("hn".equals(story.get("kind").asText()) && ++hn > 2)
                                || (story.has("related") && ++related > 1)) {
                            throw new IllegalArgumentException("Duplicate story or exceeded edition limits " + file);
                        }
                        stories.add(story.put("path", path));
                    }
                }
            }
        }
        return stories;
    }
}
