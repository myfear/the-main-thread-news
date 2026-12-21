import java.io.IOException;
import java.io.StringReader;
import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.DateTimeException;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeFormatterBuilder;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.Executors;
import java.util.function.Function;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.jsoup.Jsoup;
import org.w3c.dom.Element;
import org.xml.sax.InputSource;
import org.xml.sax.helpers.DefaultHandler;

final class Feeds {
    private static final DateTimeFormatter UTC = new DateTimeFormatterBuilder().appendInstant(3).toFormatter();
    private static final DateTimeFormatter ISO = DateTimeFormatter.ISO_DATE_TIME.withZone(ZoneOffset.UTC);
    private static final DateTimeFormatter RSS_ZONE = DateTimeFormatter.ofPattern("[EEE, ]d MMM uuuu HH:mm:ss z", Locale.US);
    private static final Pattern BASIC_OFFSET = Pattern.compile("([+-]\\d\\d)(\\d\\d)$");
    private static final Pattern WHITESPACE = Pattern.compile("[\\s\\p{Z}\\p{Cc}\\p{Cf}]+");
    private static final Pattern PAID = Pattern.compile("(?i)\"isAccessibleForFree\"\\s*:\\s*\"?false");
    private static final Pattern PAYWALL = Pattern.compile("(?i)this (?:post|article) is for paid subscribers"
            + "|(?:upgrade to (?:paid to )?|subscribe to )(?:keep|continue) reading");
    private static final Pattern CUTOFF = Pattern.compile("(?i)(?:read more|continue reading)\\s*[.→…]*$");
    private static final Pattern HIDDEN = Pattern.compile("(?i)display\\s*:\\s*none|visibility\\s*:\\s*hidden");
    private static final Pattern UNSAFE_XML = Pattern.compile("(?i)<!\\s*(?:DOCTYPE|ENTITY)\\b");

    record Result(List<ObjectNode> items, List<ObjectNode> related, List<ObjectNode> reports) {}
    record Feed(String publisher, int count, List<ObjectNode> items) {}
    private record Collected(ObjectNode report, List<ObjectNode> items) {}

    private static ObjectNode object() {
        return Newsroom.JSON.createObjectNode();
    }

    private static String hash(String value) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest, 0, 12);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    private static boolean host(URI url, String domain) {
        return url.getHost().equals(domain) || url.getHost().endsWith("." + domain);
    }

    private static boolean mainThread(URI url) {
        return host(url, "the-main-thread.com");
    }

    private static void settings(JsonNode node, String... allowed) {
        Set<String> keys = Set.of(allowed);
        if (node == null || !node.isObject() || node.properties().stream().anyMatch(p -> !keys.contains(p.getKey()))) {
            throw new IllegalArgumentException("Expected source settings from " + String.join(", ", allowed));
        }
    }

    static List<ObjectNode> sources() throws IOException {
        return sources(Newsroom.YAML.readTree(Path.of("config/sources.yml").toFile()));
    }

    static List<ObjectNode> sources(JsonNode config) {
        settings(config, "feeds", "substack", "related", "discovery");
        var sources = new ArrayList<ObjectNode>();
        var seen = new HashSet<String>();
        for (String group : List.of("feeds", "substack", "related")) {
            if (!config.has(group)) continue;
            if (!config.get(group).isArray()) throw new IllegalArgumentException(group + " must be a YAML list");
            String kind = group.equals("feeds") ? "feed" : group;
            for (var row : config.get(group)) {
                JsonNode entry = row.isTextual() ? object().put("url", row.textValue()) : row;
                settings(entry, "url", "enabled", "weight", "include", "exclude", "rss2json", "name", "home", "type");
                if (entry.has("enabled")) {
                    if (!entry.get("enabled").isBoolean()) throw new IllegalArgumentException("Expected enabled boolean");
                    if (!entry.get("enabled").asBoolean()) continue;
                }
                double weight = entry.has("weight") ? entry.get("weight").doubleValue() : 1;
                if (!Double.isFinite(weight) || weight <= 0) throw new IllegalArgumentException("Expected positive weight");
                URI url = Fetch.publicUrl(entry.path("url").textValue());
                if (kind.equals("substack")) {
                    if (!url.getRawPath().matches("/(?:feed/?)?")) {
                        throw new IllegalArgumentException("Use a Substack homepage or /feed URL");
                    }
                    url = url.resolve("/feed");
                }
                if (!kind.equals("related") && mainThread(url)) {
                    throw new IllegalArgumentException("Put The Main Thread under related");
                }
                if (!seen.add(url.toString())) throw new IllegalArgumentException("Duplicate source " + url);
                var source = object().put("kind", kind).put("url", url.toString()).put("weight", weight);
                if (entry.has("name")) {
                    Editorial.plain(entry.get("name").textValue(), 1, 100);
                    source.set("name", entry.get("name"));
                }
                if (entry.has("home")) {
                    source.put("home", Fetch.publicUrl(entry.get("home").textValue()).toString());
                }
                if (entry.has("type") && (!kind.equals("feed")
                        || !List.of("Project", "Community", "Releases").contains(entry.get("type").asText()))) {
                    throw new IllegalArgumentException("Expected Project, Community or Releases for a feed");
                }
                String type = entry.path("type").asText(kind.equals("substack") ? "Newsletter" : "Project");
                if (type.equals("Releases") && (!source.has("name") || !source.has("home"))) {
                    throw new IllegalArgumentException("Release feeds need a project name and release page");
                }
                source.put("type", type);
                if (entry.has("rss2json")) {
                    if (!entry.get("rss2json").isBoolean() || !kind.equals("substack")
                            || !url.getHost().matches("[a-z0-9-]+\\.substack\\.com")) {
                        throw new IllegalArgumentException("rss2json requires a native Substack publication and a boolean");
                    }
                    source.put("rss2json", entry.get("rss2json").asBoolean());
                }
                for (String field : List.of("include", "exclude")) {
                    var values = source.putArray(field);
                    if (!entry.has(field)) continue;
                    var terms = entry.get(field);
                    if (!terms.isArray() || terms.valueStream().anyMatch(t -> !t.isTextual() || t.asText().isBlank())) {
                        throw new IllegalArgumentException("Use lists of keywords for include/exclude");
                    }
                    terms.forEach(values::add);
                }
                sources.add(source);
            }
        }
        JsonNode discovery = config.has("discovery") ? config.get("discovery") : object();
        settings(discovery, "hackernews");
        JsonNode hn = discovery.has("hackernews") ? discovery.get("hackernews") : object();
        settings(hn, "enabled");
        if (hn.has("enabled") && !hn.get("enabled").isBoolean()) {
            throw new IllegalArgumentException("Expected hackernews.enabled boolean");
        }
        if (hn.path("enabled").asBoolean()) {
            sources.add(object().put("kind", "hn").put("url", "https://news.ycombinator.com/"));
        }
        return sources;
    }

    private static String tidy(String text, int limit) {
        String clean = WHITESPACE.matcher(text).replaceAll(" ").strip();
        return clean.substring(0, Math.min(clean.length(), limit));
    }

    private static String label(String html, int limit) {
        var doc = Jsoup.parseBodyFragment(html);
        doc.select("script,style,noscript,svg,[hidden]").remove();
        return tidy(doc.body().text(), limit);
    }

    private static ObjectNode paywall() {
        return object().put("text", "").put("partial", true).put("paywall", true);
    }

    private static ObjectNode article(String html, boolean page, boolean substack) {
        var doc = Jsoup.parse(html);
        if (PAID.matcher(html).find() || doc.selectFirst(
                ".paywall,.paywall-divider,[data-paywall],[itemprop=isAccessibleForFree][content=false]") != null) {
            return paywall();
        }
        doc.select("script,style,svg,noscript,template,nav,header,footer,aside,form,iframe,audio,video,pre,button,"
                + "[hidden],[aria-hidden=true],.subscribe-widget,.subscription-widget-wrap,.post-card").remove();
        for (var el : doc.select("[style]")) {
            if (HIDDEN.matcher(el.attr("style")).find()) el.remove();
        }
        var body = doc.body();
        if (page) {
            for (String selector : List.of("[itemprop=articleBody]", ".body.markup", ".post-content",
                    "article .prose", "article", "#readme", "main")) {
                var match = doc.selectFirst(selector);
                if (match != null) {
                    body = match;
                    break;
                }
            }
        }
        // On unstructured pages only prose in paragraphs counts toward the minimum length.
        String prose = tidy(page && body == doc.body() ? body.select("p").text() : body.text(), 250_000);
        if (PAYWALL.matcher(prose).find()) return paywall();
        boolean partial = prose.length() < 650 || (substack && CUTOFF.matcher(prose).find());
        return object().put("text", prose.substring(0, Math.min(prose.length(), 12_000))).put("partial", partial);
    }

    private static Element channel(String xml) throws IOException {
        if (xml.getBytes(StandardCharsets.UTF_8).length > Fetch.FEED.limit() || UNSAFE_XML.matcher(xml).find()) {
            throw new IOException("Unsafe or oversized XML");
        }
        try {
            var factory = DocumentBuilderFactory.newDefaultInstance();
            factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
            factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_DTD, "");
            factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_SCHEMA, "");
            factory.setAttribute("jdk.xml.maxElementDepth", "50");
            // JDK 25 counts ordinary &lt; and &gt; in escaped HTML against both 100k limits.
            // The Quarkus feed contains ~290k such characters. Keep DTDs disabled and bound
            // the decoded characters separately from the 12 MB wire limit.
            factory.setAttribute("jdk.xml.maxGeneralEntitySizeLimit", "1000000");
            factory.setAttribute("jdk.xml.totalEntitySizeLimit", "1000000");
            var parser = factory.newDocumentBuilder();
            parser.setErrorHandler(new DefaultHandler());
            var root = parser.parse(new InputSource(new StringReader(xml))).getDocumentElement();
            return switch (root.getTagName()) {
                case "rss" -> children(root, "channel").getFirst();
                case "feed" -> root;
                default -> throw new IOException("Expected RSS or Atom");
            };
        } catch (Exception e) {
            throw new IOException("Invalid XML");
        }
    }

    private static List<Element> children(Element parent, String tag) {
        var matches = new ArrayList<Element>();
        for (var node = parent.getFirstChild(); node != null; node = node.getNextSibling()) {
            if (node instanceof Element el && el.getTagName().equals(tag)) matches.add(el);
        }
        return matches;
    }

    private static String text(Element entry, String... tags) {
        for (String tag : tags) {
            for (var element : children(entry, tag)) {
                String text = element.getTextContent().strip();
                if (!text.isEmpty()) return text;
            }
        }
        return "";
    }

    private static Instant published(String date) {
        try {
            if (date.length() == 10) return LocalDate.parse(date).atStartOfDay(ZoneOffset.UTC).toInstant();
            if (date.length() > 10 && date.charAt(10) == 'T') {
                return Instant.from(ISO.parse(BASIC_OFFSET.matcher(date).replaceFirst("$1:$2")));
            }
            try {
                return ZonedDateTime.parse(date, DateTimeFormatter.RFC_1123_DATE_TIME).toInstant();
            } catch (DateTimeParseException namedZone) {
                return ZonedDateTime.parse(date, RSS_ZONE).toInstant();
            }
        } catch (DateTimeException badDate) {
            return null;
        }
    }

    private static URI storyUrl(Element entry, URI base) {
        var links = children(entry, "link");
        var enclosures = children(entry, "enclosure");
        for (var link : links) {
            if (link.getAttribute("rel").equals("enclosure")) enclosures.add(link);
        }
        if (enclosures.stream().anyMatch(el -> el.getAttribute("type").toLowerCase(Locale.ROOT).startsWith("audio/"))) {
            return null;
        }
        for (var link : links) {
            String rel = link.getAttribute("rel");
            if (rel.isEmpty() || rel.equals("alternate")) {
                String href = link.hasAttribute("href") ? link.getAttribute("href") : link.getTextContent();
                try {
                    return Fetch.publicUrl(href, base);
                } catch (IllegalArgumentException ignored) {
                    return null;
                }
            }
        }
        return null;
    }

    private static boolean matches(String text, JsonNode terms) {
        return terms.valueStream().anyMatch(t -> text.contains(t.asText().toLowerCase(Locale.ROOT)));
    }

    static Feed parseFeed(String xml, ObjectNode source, Instant since, Instant until) throws IOException {
        Element channel = channel(xml);
        var entries = children(channel, channel.getTagName().equals("feed") ? "entry" : "item");
        String publisher = label(text(channel, "title"), 100);
        if (publisher.isEmpty() || entries.isEmpty() || entries.size() > 1500) {
            throw new IOException("Expected an RSS or Atom feed with 1–1500 entries");
        }
        publisher = source.path("name").asText(publisher);
        String kind = source.path("kind").asText();
        URI base = Fetch.publicUrl(source.path("url").asText());
        var ids = new HashSet<String>();
        var urls = new HashSet<URI>();
        var items = new ArrayList<ObjectNode>();
        for (var entry : entries) {
            // Skip the expensive HTML pass for entries outside this edition's window.
            Instant date = published(text(entry, "pubDate", "published", "updated", "dc:date"));
            if (date == null || !date.isAfter(since) || date.isAfter(until)) continue;
            URI url = storyUrl(entry, base);
            if (url == null || (!kind.equals("related") && mainThread(url))) continue;
            String title = label(text(entry, "title"), 250);
            String guid = text(entry, "guid", "id");
            String id = hash(url.getHost() + "\n" + (guid.isEmpty() ? url.toString() : guid));
            if (title.isEmpty() || ids.contains(id) || urls.contains(url)) continue;
            // GitHub often supplies just a version. Keep the project in scope for matching and deduplication.
            if (source.path("type").asText().equals("Releases")) {
                title = publisher + " release " + title;
            }
            String html = text(entry, "content:encoded", "content", "description", "summary");
            var item = article(html, false, kind.equals("substack"));
            String combined = (title + " " + item.path("text").asText()).toLowerCase(Locale.ROOT);
            var include = source.path("include");
            if ((!include.isEmpty() && !matches(combined, include)) || matches(combined, source.path("exclude"))) continue;
            ids.add(id);
            urls.add(url);
            items.add(item.put("id", id).put("url", url.toString()).put("title", title).put("publisher", publisher)
                    .put("published", UTC.format(date)).put("kind", kind).put("weight", source.path("weight").asDouble(1)));
        }
        return new Feed(publisher, entries.size(), items);
    }

    static ObjectNode enrich(ObjectNode item) {
        return enrich(item, Fetch::download);
    }

    static ObjectNode enrich(ObjectNode item, Fetch.Downloader get) {
        if (!item.path("partial").asBoolean() || item.path("paywall").asBoolean()) return item;
        try {
            var page = get.get(item.path("url").asText(), Fetch.ARTICLE);
            URI destination = Fetch.publicUrl(page.url().toString());
            if (mainThread(destination) || !Set.of("text/html", "application/xhtml+xml").contains(page.type())) {
                return item;
            }
            var result = item.deepCopy().put("url", destination.toString());
            String kind = item.path("kind").asText();
            if (kind.equals("hn")) result.put("publisher", destination.getHost().replaceFirst("^www\\.", ""));
            return result.setAll(article(page.body(), true, kind.equals("substack")));
        } catch (IOException | RuntimeException ignored) {
            return item;
        }
    }

    // Algolia caps results at 1,000. Split dense windows into disjoint (start, end] intervals.
    static Feed hackerNews(Instant since, Instant until, Fetch.Downloader get) throws IOException {
        var links = new LinkedHashMap<String, ObjectNode>();
        int total = 0;
        long last = until.getEpochSecond();
        for (long start = since.getEpochSecond(); start < last; start += 21_600) {
            total += window(start, Math.min(last, start + 21_600), links, get);
        }
        return new Feed("Hacker News", total, new ArrayList<>(links.values()));
    }

    private static int window(long start, long end, Map<String, ObjectNode> links, Fetch.Downloader get)
            throws IOException {
        String filters = "created_at_i>" + start + ",created_at_i<=" + end;
        String endpoint = "https://hn.algolia.com/api/v1/search_by_date?tags=story&numericFilters="
                + URLEncoder.encode(filters, StandardCharsets.UTF_8) + "&hitsPerPage=200&page=";
        int total = 0;
        int pages = 1;
        for (int page = 0; page < pages; page++) {
            var response = get.get(endpoint + page, Fetch.DISCOVERY);
            JsonNode data = Newsroom.JSON.readTree(response.body());
            var hits = data.path("hits");
            if (!hits.isArray() || !data.path("nbPages").isInt() || !data.path("nbHits").isInt()) {
                throw new IOException("Invalid HN results");
            }
            if (page == 0) {
                pages = data.get("nbPages").asInt();
                if (data.get("nbHits").asInt() >= 1000 || pages > 5) {
                    if (end - start < 2) throw new IOException("HN results exceed single-second limit");
                    long mid = start + (end - start) / 2;
                    return window(start, mid, links, get) + window(mid, end, links, get);
                }
            }
            total += hits.size();
            for (var hit : hits) {
                long time = hit.path("created_at_i").asLong();
                String title = hit.path("title").asText("");
                String key = hit.path("objectID").asText("");
                if (title.isBlank() || key.isBlank() || time <= start || time > end) continue;
                URI url;
                try {
                    url = Fetch.publicUrl(hit.path("url").textValue());
                } catch (IllegalArgumentException ignored) {
                    continue;
                }
                if (mainThread(url) || host(url, "news.ycombinator.com")) continue;
                String id = "hn-" + key;
                links.put(id, object().put("id", id).put("url", url.toString()).put("title", tidy(title, 250))
                        .put("publisher", url.getHost().replaceFirst("^www\\.", ""))
                        .put("published", UTC.format(Instant.ofEpochSecond(time))).put("points", hit.path("points").asInt())
                        .put("kind", "hn").put("partial", true).put("text", ""));
            }
        }
        return total;
    }

    /** At most four downloads at a time. Preserve registry order for deterministic alias resolution. */
    static <T, R> List<R> parallel(List<T> input, Function<T, R> job) throws Exception {
        try (var workers = Executors.newFixedThreadPool(4, Thread.ofVirtual().factory())) {
            var pending = input.stream().map(value -> workers.submit(() -> job.apply(value))).toList();
            var results = new ArrayList<R>();
            for (var task : pending) results.add(task.get());
            return results;
        }
    }

    @FunctionalInterface
    private interface FeedReader {
        Feed since(Instant start) throws IOException;
    }

    private static Collected read(ObjectNode source, Instant since, Instant until, boolean validate, Fetch.Downloader get,
            ObjectNode daily) {
        String url = source.get("url").asText();
        String kind = source.get("kind").asText();
        var report = object().put("url", url).put("kind", kind);
        try {
            String canonical = url;
            Feed feed;
            if (kind.equals("hn")) {
                feed = hackerNews(since, until, get);
            } else {
                FeedReader reader;
                if (daily != null && DailyFeeds.enabled(source)) {
                    report.put("via", "rss2json");
                    reader = start -> DailyFeeds.read(daily, source, start, until);
                } else {
                    var response = get.get(url, Fetch.FEED);
                    canonical = response.url().toString();
                    var resolved = source.deepCopy().put("url", canonical);
                    reader = start -> parseFeed(response.body(), resolved, start, until);
                }
                feed = reader.since(validate || kind.equals("related") ? Instant.MIN : since);
                if (!kind.equals("related")) {
                    // Reuse the response but keep older duplicate IDs and malformed entries out of edition selection.
                    Instant start = until.minus(Duration.ofDays(90));
                    try {
                        var sample = validate ? feed : reader.since(start);
                        report.set("sample", SourceDirectory.counts(sample.items(), start, until));
                    } catch (IOException e) {
                        report.put("warning", "Could not read the older entries for the source directory");
                    }
                    feed.items().forEach(item -> item.put("sourceFeed", url));
                }
            }
            var items = feed.items();
            items.sort(Comparator.comparing((ObjectNode i) -> i.get("published").asText()).reversed());
            report.put("canonical", canonical).put("publisher", feed.publisher()).put("count", feed.count())
                    .put("eligible", items.size()).put("complete", items.stream().filter(i -> !i.path("partial").asBoolean()).count());
            if (!items.isEmpty()) {
                var latest = items.getFirst();
                report.put("latest", latest.get("title").asText()).put("published", latest.get("published").asText());
            }
            if (validate) {
                if (items.isEmpty()) throw new IOException("No dated, eligible public entries");
                if (Instant.parse(report.get("published").asText()).isBefore(until.minus(Duration.ofDays(60)))) {
                    report.put("warning", "Inactive for more than 60 days");
                }
                var matches = report.putArray("matches");
                Ranking.rank(items, List.of(), until).stream().limit(3).forEach(item ->
                        matches.addObject().put("title", item.get("title").asText()).set("tags", item.get("tags")));
            }
            return new Collected(report, items);
        } catch (Exception e) {
            if (e instanceof Fetch.ChallengePage challenge && challenge.direct) {
                report.put("challengePage", true);
            }
            String error = e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
            return new Collected(report.put("error", tidy(error, 160)), List.of());
        }
    }

    static Result collect(Instant since, Instant until, boolean validate) throws Exception {
        var daily = "true".equals(System.getenv("USE_DAILY_FEEDS")) ? DailyFeeds.load() : null;
        return collect(since, until, validate, sources(), Fetch::download, daily);
    }

    static Result collect(Instant since, Instant until, boolean validate, List<ObjectNode> sources,
            Fetch.Downloader get) throws Exception {
        return collect(since, until, validate, sources, get, null);
    }

    static Result collect(Instant since, Instant until, boolean validate, List<ObjectNode> sources,
            Fetch.Downloader get, ObjectNode daily) throws Exception {
        if (!since.isBefore(until)) throw new IllegalArgumentException("Expected a valid collection interval");
        var collected = parallel(sources, source -> read(source, since, until, validate, get, daily));
        var result = new Result(new ArrayList<>(), new ArrayList<>(), new ArrayList<>());
        var seen = new HashSet<String>();
        for (var source : collected) {
            var report = source.report();
            result.reports.add(report);
            if (report.has("error")) continue;
            String canonical = report.get("canonical").asText();
            String fingerprint = validate && !source.items.isEmpty()
                    ? hash(source.items.stream().map(item -> item.get("id").asText()).sorted().collect(Collectors.joining(",")))
                    : null;
            if (seen.contains(canonical) || (fingerprint != null && seen.contains(fingerprint))) {
                report.put("error", "Duplicate publisher or feed alias");
                continue;
            }
            seen.add(canonical);
            if (fingerprint != null) seen.add(fingerprint);
            var target = report.get("kind").asText().equals("related") ? result.related : result.items;
            target.addAll(source.items);
        }
        return result;
    }

    static void summarize(List<ObjectNode> reports) throws IOException {
        long available = reports.stream().filter(r -> !r.has("error")).count();
        Plan.report("GITHUB_STEP_SUMMARY", "Checked " + available + " of " + reports.size() + " sources successfully.");
        for (var report : reports) {
            if (!report.has("error")) continue;
            // Use only the configured hostname and fixed text in workflow commands and Markdown.
            String host = URI.create(report.get("url").asText()).getHost();
            String reason = report.path("challengePage").asBoolean()
                    ? " (HTTP 403, challenge page)" : "";
            String message = "Skipped source " + host + reason;
            Plan.report("GITHUB_STEP_SUMMARY", "- " + message);
            System.err.println(("true".equals(System.getenv("GITHUB_ACTIONS")) ? "::warning::" : "") + message);
        }
    }

    static void validate(boolean saveSample) throws Exception {
        Instant until = Instant.now();
        var reports = collect(until.minus(Duration.ofHours(6)), until, true).reports;
        for (var report : reports) System.out.println(Newsroom.JSON.writeValueAsString(report));
        summarize(reports);
        if (reports.isEmpty() || reports.stream().anyMatch(report -> report.has("error"))) {
            throw new IOException("Feed validation failed");
        }
        if (saveSample) SourceDirectory.save(reports, until);
    }
}
