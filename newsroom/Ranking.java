import java.io.IOException;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.URI;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.text.Normalizer;
import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.MatchResult;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

final class Ranking {
    private static final long HOUR = 3_600_000L;
    private static final Pattern JAVA_SCRIPT = Pattern.compile("\\bjava[\\s-]+script\\b");
    private static final Pattern VERSION_PREFIX = Pattern.compile("\\b(java|openjdk|jdk|jep)(?=\\d)");
    private static final Pattern SEPARATORS = Pattern.compile("[^\\p{L}\\d]+");
    private static final Pattern NUMBERS = Pattern.compile("\\d+(?:\\.\\d+)*");
    private static final Pattern RELEASE = Pattern.compile(
            "\\b(release[ds]?|releasing|announc(?:ing|ed)|available|ships?|lands?|wydan\\w*|premiera|what.s new)\\b");
    private static final Pattern VERSION = Pattern.compile(
            "\\b(quarkus|langchain4j|openjdk|jdk|java|graalvm|spring ai)[\\s-]*v?"
                    + "(\\d+(?:\\.\\d+)*(?:[-.](?:cr|rc|beta|alpha|m)\\.?\\d+)?)\\b");
    private static final Pattern ISSUE = Pattern.compile("#\\s*(\\d{2,})\\b");
    private static final Pattern JDK = Pattern.compile("\\b(?:java|openjdk|jdk)\\s*(\\d{2})\\b");
    private static final Set<String> FILLER = Set.of(
            "the this that and its for how what new with from about using show ask are now developer developers guide".split(" "));
    private static final Set<String> GENERIC_TERMS = hashedWords("java jdk openjdk jvm ai llm llms agent agents agentic coding");
    private static final Set<String> COMMON_TERMS = hashedWords("can when your you their use build run call into before after not than why");

    private record Rule(String tag, double weight, List<String> direct, List<String> ambiguous, List<String> context) {
        boolean matches(String text, String lead) {
            return direct.stream().anyMatch(text::contains)
                    || (ambiguous.stream().anyMatch(text::contains) && context.stream().anyMatch(lead::contains));
        }
    }

    private static final List<Rule> RULES = new ArrayList<>();
    private static final List<String> EXCLUDED;
    private static final List<String> RELATED_HOSTS = new ArrayList<>();

    static {
        try {
            var topics = Newsroom.YAML.readTree(Path.of("config/topics.yml").toFile());
            EXCLUDED = phrases(topics.path("excludeHeadlines"));
            for (var entry : topics.path("topics").properties()) {
                var rule = entry.getValue();
                double weight = rule.path("weight").doubleValue();
                if (!Double.isFinite(weight) || weight <= 0) {
                    throw new IllegalArgumentException("Invalid weight for " + entry.getKey());
                }
                boolean ambiguous = rule.has("ambiguous");
                RULES.add(new Rule(entry.getKey(), weight, phrases(rule.path("terms")),
                        ambiguous ? phrases(rule.path("ambiguous")) : List.of(),
                        ambiguous ? phrases(rule.path("context")) : List.of()));
            }
            if (RULES.isEmpty()) {
                throw new IllegalArgumentException("Expected topic rules in topics.yml");
            }
            var registry = Newsroom.YAML.readTree(Path.of("config/sources.yml").toFile());
            for (var source : registry.path("related")) {
                if (source.path("enabled").asBoolean(true)) {
                    RELATED_HOSTS.add(host(URI.create(source.isTextual() ? source.asText() : source.path("url").asText())));
                }
            }
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot read topic or source configuration", e);
        }
    }

    static List<String> topics() {
        return RULES.stream().map(Rule::tag).toList();
    }

    private static String words(String text) {
        String normalized = Normalizer.normalize(text, Normalizer.Form.NFKC).toLowerCase(Locale.ROOT);
        normalized = JAVA_SCRIPT.matcher(normalized).replaceAll("javascript");
        normalized = VERSION_PREFIX.matcher(normalized).replaceAll("$1 ");
        return SEPARATORS.matcher(normalized).replaceAll(" ").trim();
    }

    private static List<String> phrases(JsonNode terms) {
        if (!terms.isArray() || terms.isEmpty()) {
            throw new IllegalArgumentException("Expected a non-empty list of keywords in topics.yml");
        }
        var result = new ArrayList<String>();
        for (var term : terms) {
            String phrase = words(term.asText());
            if (!term.isTextual() || phrase.isEmpty()) {
                throw new IllegalArgumentException("Expected a keyword in topics.yml");
            }
            result.add(" " + phrase + " ");
        }
        return result;
    }

    static byte[] sha256(String value) {
        try {
            return MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    private static String digest(String value) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(sha256(value)).substring(0, 16);
    }

    private static Set<String> hashedWords(String words) {
        return Pattern.compile(" ").splitAsStream(words).map(Ranking::digest).collect(Collectors.toSet());
    }

    private static String host(URI uri) {
        return uri.getHost().toLowerCase(Locale.ROOT).replaceFirst("^www\\.", "");
    }

    // Keep the original URLSearchParams form encoding, including stable ordering for repeated keys.
    private record Parameter(String key, String value) {
        String encode() {
            return URLEncoder.encode(key, StandardCharsets.UTF_8) + "=" + URLEncoder.encode(value, StandardCharsets.UTF_8);
        }
    }

    private static String canonical(URI uri) {
        String path = uri.getRawPath().replaceFirst("/+$", "");
        var query = new ArrayList<Parameter>();
        if (uri.getRawQuery() != null) {
            for (String part : uri.getRawQuery().split("&")) {
                if (part.isEmpty()) {
                    continue;
                }
                String[] pair = part.split("=", 2);
                String key = URLDecoder.decode(pair[0], StandardCharsets.UTF_8);
                if (key.matches("(?i)utm_.+|fbclid|gclid|mc_cid|mc_eid|ref_src")
                        || (path.startsWith("/p/") && key.matches("(?i)publication_id|post_id_tracking|triedRedirect|r"))) {
                    continue;
                }
                query.add(new Parameter(key, pair.length == 2 ? URLDecoder.decode(pair[1], StandardCharsets.UTF_8) : ""));
            }
        }
        query.sort(Comparator.comparing(Parameter::key));
        String port = uri.getPort() < 0 || uri.getPort() == 443 ? "" : ":" + uri.getPort();
        return "https://" + host(uri) + port + (path.isEmpty() ? "/" : path)
                + (query.isEmpty() ? "" : "?" + query.stream().map(Parameter::encode).collect(Collectors.joining("&")));
    }

    // Persist only small hashes and a timestamp. The same hashes must match older editions.
    static ObjectNode fingerprint(ObjectNode item) {
        URI uri = URI.create(URI.create(item.path("url").asText()).toASCIIString());
        String host = host(uri);
        String title = item.path("title").asText();
        String normalized = words(title);
        var key = Newsroom.JSON.createObjectNode().put("url", digest(canonical(uri)));
        if (!item.path("id").asText("").isEmpty()) {
            key.put("id", digest(host + ":" + item.get("id").asText()));
        }
        key.put("title", digest(normalized));
        String numbers = NUMBERS.matcher(title).results().map(MatchResult::group).collect(Collectors.joining(":"));
        if (!numbers.isEmpty()) {
            key.put("numbers", digest(numbers));
        }
        var terms = key.putArray("terms");
        Pattern.compile(" ").splitAsStream(normalized).filter(w -> w.length() >= 3 && !FILLER.contains(w))
                .distinct().limit(16).map(Ranking::digest).forEach(terms::add);
        var anchors = key.putArray("anchors");
        String lower = title.toLowerCase(Locale.ROOT);
        var version = VERSION.matcher(lower);
        if (RELEASE.matcher(lower).find() && version.find()) {
            var project = version.group(1).replaceFirst("^(java|openjdk)$", "jdk");
            anchors.add(digest(project + ":" + version.group(2)));
        }
        if (host.equals("jvm-weekly.com")) {
            var issue = ISSUE.matcher(lower);
            var jdk = JDK.matcher(lower);
            if (issue.find()) {
                anchors.add(digest("jvm-weekly:" + issue.group(1)));
            } else if (jdk.find()) {
                anchors.add(digest("jvm-weekly:jdk:" + jdk.group(1)));
            }
        }
        return key.put("published", Instant.parse(item.path("published").asText()).toEpochMilli());
    }

    private static List<String> shared(JsonNode a, JsonNode b) {
        return a.valueStream().filter(term -> b.valueStream().anyMatch(term::equals)).map(JsonNode::asText).toList();
    }

    private static boolean overlaps(ObjectNode a, ObjectNode b) {
        if (a.path("url").equals(b.path("url")) || (a.has("id") && a.get("id").equals(b.get("id")))) {
            return true;
        }
        if (Math.abs(a.path("published").asLong() - b.path("published").asLong()) > 7 * 24 * HOUR) {
            return false;
        }
        if (a.path("title").equals(b.path("title")) || !shared(a.path("anchors"), b.path("anchors")).isEmpty()) {
            return true;
        }
        if (a.has("numbers") && b.has("numbers") && !a.get("numbers").equals(b.get("numbers"))) {
            return false;
        }
        int count = shared(a.path("terms"), b.path("terms")).size();
        return count >= 4 && count >= 0.8 * Math.max(a.path("terms").size(), b.path("terms").size());
    }

    private static ObjectNode classify(ObjectNode item, Instant until, boolean related) {
        String kind = item.path("kind").asText();
        if (item.path("title").asText("").isBlank() || item.path("paywall").asBoolean()
                || item.path("podcast").asBoolean() || (!related && kind.equals("related"))) {
            return null;
        }
        Instant published;
        URI uri;
        try {
            published = Instant.parse(item.path("published").asText());
            uri = URI.create(item.path("url").asText());
        } catch (IllegalArgumentException | DateTimeParseException e) {
            return null;
        }
        if (published.isAfter(until) || !"https".equalsIgnoreCase(uri.getScheme())
                || uri.getUserInfo() != null || uri.getHost() == null) {
            return null;
        }
        String host = host(uri);
        if (!related && RELATED_HOSTS.stream().anyMatch(h -> host.equals(h) || host.endsWith("." + h))) {
            return null;
        }
        String headline = " " + words(item.get("title").asText()) + " ";
        if (EXCLUDED.stream().anyMatch(headline::contains)) {
            return null;
        }
        String text = item.path("text").asText("");
        String lead = headline + words(text.substring(0, Math.min(650, text.length()))) + " ";
        var tags = Newsroom.JSON.createArrayNode();
        double best = 0;
        for (var rule : RULES) {
            if (rule.matches(lead, lead)) {
                tags.add(rule.tag());
                best = Math.max(best, rule.weight() * (rule.matches(headline, lead) ? 1 : 0.65));
            }
        }
        if (tags.isEmpty()) {
            return null;
        }
        double freshness = Math.pow(2, (published.toEpochMilli() - until.toEpochMilli()) / (36.0 * HOUR));
        double points = Math.max(0, item.path("points").asDouble());
        double engagement = kind.equals("hn") ? Math.min(1, Math.log1p(points) / Math.log(2) / 9) : 0;
        double relevance = best + Math.min(1, (tags.size() - 1) * 0.5);
        double score = relevance * item.path("weight").asDouble(1) + freshness + engagement;
        var candidate = item.deepCopy();
        candidate.set("tags", tags);
        return candidate.put("score", new BigDecimal(score).setScale(3, RoundingMode.HALF_UP).doubleValue());
    }

    private static final Comparator<ObjectNode> ORDER = Comparator
            .comparingDouble((ObjectNode item) -> item.path("score").asDouble()).reversed()
            .thenComparing(item -> Instant.parse(item.path("published").asText()), Comparator.reverseOrder())
            .thenComparing(item -> item.path("url").asText());

    private static int priority(ObjectNode item) {
        return switch (item.path("kind").asText()) {
            case "feed" -> 0;
            case "substack" -> 1;
            default -> 2;
        };
    }

    static List<ObjectNode> rank(List<ObjectNode> items, List<ObjectNode> history, Instant until) {
        var candidates = new ArrayList<ObjectNode>();
        for (var item : items) {
            var candidate = classify(item, until, false);
            if (candidate != null) {
                candidates.add(candidate);
            }
        }
        // Prefer a publisher's feed to a popular referral for the same story.
        candidates.sort(Comparator.comparingInt(Ranking::priority).thenComparing(ORDER));
        var seen = new ArrayList<>(history);
        var unique = new ArrayList<ObjectNode>();
        for (var item : candidates) {
            var key = fingerprint(item);
            if (seen.stream().noneMatch(old -> overlaps(key, old))) {
                seen.add(key);
                unique.add(item);
            }
        }
        unique.sort(ORDER);
        var shortlist = new LinkedHashSet<ObjectNode>();
        unique.stream().filter(item -> !item.path("kind").asText().equals("hn")).limit(5).forEach(shortlist::add);
        for (var item : unique) {
            if (shortlist.size() == 15) {
                break;
            }
            shortlist.add(item);
        }
        return shortlist.stream().sorted(ORDER).toList();
    }

    static ObjectNode relatedFor(List<ObjectNode> selected, List<ObjectNode> related, Instant until) {
        ObjectNode best = null;
        var keys = selected.stream().map(Ranking::fingerprint).toList();
        for (var raw : related) {
            var article = classify(raw, until, true);
            if (article == null) {
                continue;
            }
            var key = fingerprint(article);
            for (int i = 0; i < selected.size(); i++) {
                var story = selected.get(i);
                var other = keys.get(i);
                int tags = shared(article.path("tags"), story.path("tags")).size();
                if (tags == 0 || overlaps(key, other)) {
                    continue;
                }
                var common = shared(key.path("terms"), other.path("terms")).stream()
                        .filter(term -> !COMMON_TERMS.contains(term)).toList();
                if (common.size() < 2 || common.stream().allMatch(GENERIC_TERMS::contains)) {
                    continue;
                }
                var match = article.deepCopy().put("score", common.size() + tags)
                        .put("matchedStoryUrl", story.path("url").asText());
                if (best == null || ORDER.compare(match, best) < 0) {
                    best = match;
                }
            }
        }
        return best;
    }
}
