import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Arrays;
import java.util.HexFormat;

import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;

import com.fasterxml.jackson.databind.node.ObjectNode;

/** Only the daily refresh job contacts rss2json. Other jobs can read the authenticated snapshot. */
final class DailyFeeds {
    static final Path FILE = Path.of("target", "daily-feeds.bin");
    private static final String ENDPOINT = "https://api.rss2json.com/v1/api.json";
    private static final int NONCE_BYTES = 12;

    static boolean enabled(ObjectNode source) {
        return source.path("rss2json").asBoolean();
    }

    private static String required(String name) {
        String value = System.getenv(name);
        if (value == null || value.isBlank()) throw new IllegalStateException("Missing " + name);
        return value;
    }

    static byte[] encrypt(ObjectNode snapshot, byte[] key) throws GeneralSecurityException, IOException {
        byte[] iv = new byte[NONCE_BYTES];
        new SecureRandom().nextBytes(iv);
        var cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.ENCRYPT_MODE, new SecretKeySpec(key, "AES"), new GCMParameterSpec(128, iv));
        byte[] encrypted = cipher.doFinal(Newsroom.JSON.writeValueAsBytes(snapshot));
        byte[] data = Arrays.copyOf(iv, iv.length + encrypted.length);
        System.arraycopy(encrypted, 0, data, iv.length, encrypted.length);
        return data;
    }

    static ObjectNode decrypt(byte[] data, byte[] key, Instant now) throws GeneralSecurityException, IOException {
        if (data.length < NONCE_BYTES + 16) throw new IOException("Incomplete feed snapshot");
        var cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.DECRYPT_MODE, new SecretKeySpec(key, "AES"), new GCMParameterSpec(128, data, 0, NONCE_BYTES));
        var snapshot = (ObjectNode) Newsroom.JSON.readTree(cipher.doFinal(data, NONCE_BYTES, data.length - NONCE_BYTES));
        Instant fetched = Instant.parse(snapshot.path("fetched").asText());
        if (fetched.isAfter(now) || fetched.isBefore(now.minus(Duration.ofHours(26)))) {
            throw new IOException("Expired feed snapshot");
        }
        return snapshot;
    }

    private static byte[] cacheKey() {
        String secret = required("NEWS_FEED_CACHE_KEY").strip();
        if (!secret.matches("[0-9a-fA-F]{64}")) throw new IllegalStateException("Invalid snapshot key");
        return HexFormat.of().parseHex(secret);
    }

    static ObjectNode load() {
        try {
            if (Files.size(FILE) > 20L * Fetch.FEED.limit() * 2) throw new IOException("Oversized snapshot");
            var snapshot = decrypt(Files.readAllBytes(FILE), cacheKey(), Instant.now());
            if (!(snapshot.get("feeds") instanceof ObjectNode contents)) throw new IOException("Missing feeds");
            String status = "Using daily feeds fetched at " + Instant.parse(snapshot.path("fetched").asText());
            Plan.report("GITHUB_STEP_SUMMARY", status);
            System.out.println(status);
            return contents;
        } catch (IOException | GeneralSecurityException | RuntimeException e) {
            // A cache miss or authentication failure must never initiate another refresh.
            System.err.println("::warning::Daily snapshot is missing, invalid or expired.");
            return Newsroom.JSON.createObjectNode();
        }
    }

    static Feeds.Feed read(ObjectNode snapshot, ObjectNode source, Instant since, Instant until) throws IOException {
        String xml = snapshot.path(source.get("url").asText()).textValue();
        if (xml == null) throw new IOException("Missing daily feed");
        // Allow a day of upstream caching plus a day between refreshes, including a DST change.
        Instant earliest = until.minus(Duration.ofHours(50));
        return parse(source, xml, since.isBefore(earliest) ? since : earliest, until);
    }

    static String request(String url, String key) {
        if (!url.matches("https://[a-z0-9-]+\\.substack\\.com/feed") || !key.matches("[A-Za-z0-9_-]+")) {
            throw new IllegalArgumentException("Invalid rss2json configuration");
        }
        return ENDPOINT + "?rss_url=" + URLEncoder.encode(url, StandardCharsets.UTF_8)
                + "&format=xml&count=20&api_key=" + key;
    }

    private static Feeds.Feed parse(ObjectNode source, String xml, Instant since, Instant until) throws IOException {
        var feed = Feeds.parseFeed(xml, source, since, until);
        String host = URI.create(source.get("url").asText()).getHost();
        if (feed.items().stream()
                .anyMatch(item -> !host.equals(URI.create(item.get("url").asText()).getHost()))) {
            throw new IOException("Unexpected publisher link");
        }
        return feed;
    }

    static Feeds.Feed verify(ObjectNode source, String xml, Instant now) throws IOException {
        var feed = parse(source, xml, Instant.MIN, now);
        if (feed.items().isEmpty()) throw new IOException("Missing publisher entries");
        return feed;
    }

    static void checkDay(LocalDate day, Instant now) {
        if (!LocalDate.ofInstant(now, ZoneOffset.UTC).equals(day)) {
            throw new IllegalArgumentException("The reserved UTC day has ended");
        }
    }

    static void refresh() throws Exception {
        LocalDate day = LocalDate.parse(required("FEED_DAY"));
        var sources = Feeds.sources().stream().filter(DailyFeeds::enabled).toList();
        if (sources.isEmpty() || sources.size() > 20) throw new IllegalStateException("Expected 1–20 daily feeds");
        String apiKey = required("RSS2JSON_API_KEY");
        byte[] encryptionKey = cacheKey();
        var now = Instant.now();
        var snapshot = Newsroom.JSON.createObjectNode().put("fetched", now.toString());
        var feeds = snapshot.putObject("feeds");
        for (var source : sources) {
            checkDay(day, Instant.now());
            String url = source.get("url").asText();
            String host = URI.create(url).getHost();
            String result;
            try {
                // A credential-bearing URL must never be followed, logged, cached or passed to the editor.
                var response = Fetch.download(request(url, apiKey), Fetch.FEED, false);
                if (response.body().contains(apiKey)) throw new IOException("Credential in response");
                var feed = verify(source, response.body(), now);
                feeds.put(url, response.body());
                long complete = feed.items().stream().filter(i -> !i.path("partial").asBoolean()).count();
                result = feed.items().size() + " eligible, " + complete + " complete";
            } catch (Exception e) {
                // HTTP libraries and parsers may include the URL or body in their exceptions.
                String message = e.getMessage();
                result = message != null && message.matches("HTTP [0-9]{3}") ? message : "unusable response";
                System.err.println("::error::Daily feed failed for " + host + " (" + result + ")");
            }
            String line = "- " + host + " · " + result;
            System.out.println(line);
            Plan.report("GITHUB_STEP_SUMMARY", line);
        }
        Files.createDirectories(FILE.getParent());
        Files.write(FILE, encrypt(snapshot, encryptionKey), StandardOpenOption.CREATE_NEW);
        Plan.output("saved", true);
        if (feeds.size() != sources.size()) throw new IOException("Daily feed coverage incomplete");
    }
}
