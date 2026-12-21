import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.net.InetAddress;
import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import com.fasterxml.jackson.databind.node.ObjectNode;
import org.apache.hc.core5.http.ContentType;
import org.apache.hc.core5.http.io.entity.InputStreamEntity;
import org.apache.hc.core5.http.message.BasicClassicHttpResponse;

/** Offline fixtures. A request to an actual publisher is never required here. */
final class FeedTests {
    private static final Instant START = Instant.parse("2026-12-10T00:00:00Z");
    private static final Instant END = Instant.parse("2026-12-11T00:00:00Z");
    private static final String FULL = "<p>Java virtual threads and server throughput. </p>".repeat(22);
    private static final String FEED = "https://letters.example/feed";
    private static final ObjectNode SOURCE = Newsroom.JSON.createObjectNode().put("kind", "substack").put("url", FEED);

    @FunctionalInterface
    private interface Attempt {
        void run() throws Exception;
    }

    private static void reject(Attempt attempt) throws Exception {
        try {
            attempt.run();
        } catch (IllegalArgumentException | IOException expected) {
            return;
        }
        throw new AssertionError("Invalid input accepted");
    }

    private static void check(boolean ok, String message) {
        if (!ok) throw new AssertionError(message);
    }

    private static String rss(String items) {
        return "<rss><channel><title>Letters &amp; Notes</title>" + items + "</channel></rss>";
    }

    private static String item(String url, String html, String extra, String date) {
        return "<item><title><![CDATA[Java &amp; JVM <script>bad</script>]]></title><link>" + url
                + "</link><pubDate>" + date + "</pubDate><content:encoded><![CDATA[" + html
                + "]]></content:encoded>" + extra + "</item>";
    }

    private static void registry() throws Exception {
        var config = Newsroom.YAML.readTree("""
                feeds:
                  - https://inside.java/feed.xml
                substack:
                  - https://a.substack.com/
                  - https://letters.example/feed/
                  - url: https://b.example
                    include: [JVM]
                    exclude: [jobs]
                    weight: 1.4
                  - url: https://disabled.example
                    enabled: false
                discovery:
                  hackernews:
                    enabled: true
                """);
        var list = Feeds.sources(config);
        check(list.stream().map(s -> s.get("url").asText()).toList().equals(List.of("https://inside.java/feed.xml",
                "https://a.substack.com/feed", FEED, "https://b.example/feed", "https://news.ycombinator.com/")), "Sources");
        var feed = Feeds.parseFeed(rss(item("/1", FULL, "", END.toString()) + item("/2", "jobs", "", END.toString())),
                list.get(3), START, END);
        check(feed.items().size() == 1 && feed.items().getFirst().get("weight").asDouble() == 1.4, "Source filters");
        for (String invalid : List.of("substack: [https://a.example, https://a.example/feed]",
                "substack: [https://a.example/p/post]", "feeds: [{url: https://a.example, include: JVM}]",
                "substack: [https://www.the-main-thread.com]", "feed: [https://a.example]", "discovery: {hackernews: true}",
                "feeds: [{url: https://a.example, weight: -1}]", "feeds: [{url: https://a.example, enabled: 1}]")) {
            reject(() -> Feeds.sources(Newsroom.YAML.readTree(invalid)));
        }
    }

    private static void transport() throws Exception {
        for (String url : List.of("http://letters.example", "https://u:pw@letters.example", "https://letters.example:8080",
                "https://localhost./", "https://0177.1/", "https://[::1]", "https://[::ffff:10.0.0.1]",
                "https://169.254.169.254/", "https://0xC0A80001/", "https://test.internal/", "https://127.0.0.1.",
                "https://host.local/", "https://redd.it/post", "https://[2001:db8::1]/", "https://[2002::1]/")) {
            reject(() -> Fetch.publicUrl(url));
        }
        for (String ip : List.of("fc00::1", "100.64.10.1", "192.0.2.1", "224.1.2.3", "172.20.1.2", "198.19.1.1")) {
            check(!Fetch.publicAddress(InetAddress.ofLiteral(ip)), "Accepted " + ip);
        }
        for (String ip : List.of("2606:4700:3030::6815:1759", "8.8.8.8", "100.128.1.1")) {
            check(Fetch.publicAddress(InetAddress.ofLiteral(ip)), "Rejected " + ip);
        }
        reject(() -> Fetch.checked(new InetAddress[] {InetAddress.ofLiteral("8.8.8.8"), InetAddress.ofLiteral("10.2.3.4")}));
        check(Fetch.publicUrl("https://Letters.example:443/feed#part").toString().equals(FEED), "URL normalization");
        for (String location : List.of("https://10.2.3.4", "/loop", "http://letters.example/")) {
            reject(() -> Fetch.download(FEED, Fetch.FEED, request -> {
                var response = new BasicClassicHttpResponse(302);
                response.addHeader("Location", location);
                return response;
            }));
        }
        Fetch.Request stream = request -> {
            var response = new BasicClassicHttpResponse(200);
            response.setEntity(new InputStreamEntity(new ByteArrayInputStream("abcd".getBytes(StandardCharsets.UTF_8)),
                    ContentType.TEXT_HTML));
            return response;
        };
        reject(() -> Fetch.download(FEED, new Fetch.Resource(3, "text/html"), stream));
        check(Fetch.download(FEED, new Fetch.Resource(4, "text/html"), stream).body().equals("abcd"), "Exact download limit");

        var calls = new AtomicInteger();
        try {
            Fetch.download(FEED, Fetch.FEED, request -> {
                var accept = request.getFirstHeader("Accept").getValue();
                check(accept.contains("application/rss+xml") && accept.contains("application/atom+xml"), "Feed media types");
                if (calls.incrementAndGet() == 1) {
                    var redirect = new BasicClassicHttpResponse(302);
                    redirect.addHeader("Location", "https://publisher.example/rss?private=123");
                    return redirect;
                }
                var denied = new BasicClassicHttpResponse(403);
                denied.addHeader("cf-mitigated", "challenge");
                return denied;
            });
            throw new AssertionError("Denied feed accepted");
        } catch (Fetch.ChallengePage expected) {
            check(!expected.direct && calls.get() == 2 && expected.getMessage().equals(
                    "HTTP 403 on publisher.example after 1 redirects (challenge page)"), "Safe denial report");
        }
    }

    private static void daily() throws Exception {
        var day = LocalDate.parse("2026-12-10");
        DailyFeeds.checkDay(day, END.minusSeconds(1));
        reject(() -> DailyFeeds.checkDay(day, END));
        var source = Feeds.sources(Newsroom.YAML.readTree(
                "substack: [{url: https://letters.substack.com, rss2json: true}]")).getFirst();
        check(DailyFeeds.enabled(source), "Daily feed opt-in");
        reject(() -> Feeds.sources(Newsroom.YAML.readTree("substack: [{url: https://letters.example, rss2json: true}]")));
        String url = source.get("url").asText();
        check(DailyFeeds.request(url, "test").equals("https://api.rss2json.com/v1/api.json?"
                + "rss_url=https%3A%2F%2Fletters.substack.com%2Ffeed&format=xml&count=20&api_key=test"), "Fixed relay");
        reject(() -> DailyFeeds.request("https://letters.substack.com.example/feed", "test"));
        reject(() -> Fetch.download(url, Fetch.FEED, request -> {
            check(request.getAuthority().getHostName().equals("letters.substack.com"), "Followed a credentialed redirect");
            var response = new BasicClassicHttpResponse(302);
            response.addHeader("Location", "https://other.example/feed");
            return response;
        }, false));
        String feed = rss(item("/p/public", FULL, "", END.toString()));
        check(DailyFeeds.verify(source, feed, END).items().size() == 1, "Original publisher URL");
        reject(() -> DailyFeeds.verify(source, rss(item("https://other.example/p/story", FULL, "", END.toString())), END));
        String atom = """
                <feed xmlns="http://www.w3.org/2005/Atom"><title>Letters</title>
                <entry><title>Java threads</title><link href="https://letters.substack.com/p/original"/>
                <id>original</id><published>2026-12-09T01:00:00Z</published><content type="html">Java</content></entry>
                <entry><title>Future</title><link href="/p/future"/><published>2026-12-12T00:00:00Z</published></entry>
                <entry><title>Old</title><link href="/p/old"/><published>2026-12-08T00:00:00Z</published></entry>
                </feed>
                """;
        var stored = Newsroom.JSON.createObjectNode().put(url, atom);
        Fetch.Downloader offline = (address, resource) -> { throw new AssertionError("Unexpected network request"); };
        var cached = Feeds.collect(START, END, false, List.of(source), offline, stored);
        check(cached.reports().getFirst().path("sample").path("entries").asInt() == 2,
                "The daily sample sees older entries without admitting future ones");
        check(cached.items().size() == 1 && cached.items().getFirst().get("url").asText()
                .equals("https://letters.substack.com/p/original") && cached.items().getFirst().path("publisher").asText()
                .equals("Letters") && cached.reports().getFirst().path("canonical").asText().equals(url),
                "Late arrival, original link, publisher and cutoff");
        var invalidHistory = stored.deepCopy().put(url, atom.replace("/p/old", "https://other.example/old"));
        var isolated = Feeds.collect(START, END, false, List.of(source), offline, invalidHistory);
        check(isolated.items().size() == 1 && !isolated.reports().getFirst().has("sample"),
                "A bad link outside the edition window only affects the directory sample");
        var reused = Feeds.collect(START, END, true, List.of(source), offline, stored);
        check(reused.reports().getFirst().path("via").asText().equals("rss2json")
                && reused.items().size() == 2, "Validation reuses all available history");
        var missing = Feeds.collect(START, END, false, List.of(source), offline, Newsroom.JSON.createObjectNode());
        check(missing.reports().getFirst().has("error") && missing.items().isEmpty(), "Cache miss is isolated");
        var mixed = Feeds.collect(START, END, false, List.of(source, SOURCE), (address, resource) -> {
            check(address.equals(FEED), "A daily feed was fetched directly");
            return new Fetch.Page(URI.create(address), "application/rss+xml", feed);
        }, stored);
        check(mixed.items().size() == 2 && !mixed.reports().getLast().has("via"), "Other sources stay direct");
        var snapshot = Newsroom.JSON.createObjectNode().put("fetched", END.toString());
        snapshot.putObject("feeds").put(url, feed);
        byte[] key = new byte[32];
        byte[] data = DailyFeeds.encrypt(snapshot, key);
        check(DailyFeeds.decrypt(data, key, END).equals(snapshot), "Authenticated daily snapshot");
        reject(() -> DailyFeeds.decrypt(data, key, END.plusSeconds(27 * 3600)));
        data[data.length - 1] ^= 1;
        try {
            DailyFeeds.decrypt(data, key, END);
            throw new AssertionError("Tampered snapshot accepted");
        } catch (javax.crypto.AEADBadTagException expected) {
            // Untrusted cache entries must fail authentication.
        }
    }

    private static void comparison() {
        var sample = new CompareFeeds.Sample();
        String valid = rss(item("/one", FULL, "", END.toString()));
        sample.headers(403, "text/html; charset=UTF-8", "challenge");
        sample.parse(valid, SOURCE, END);
        check(sample.media.equals("text/html") && sample.result.equals("challenge page"), "Challenge takes precedence");
        sample.headers(403, "text/html", "");
        check(sample.result.equals("HTTP error"), "Ordinary denial");
        sample.headers(200, "application/xml", "");
        sample.parse("<html/>", SOURCE, END);
        check(sample.result.equals("invalid feed"), "A successful status alone does not establish a feed");
        sample.parse(valid, SOURCE, END);
        check(sample.result.equals("1 eligible"), "Use the normal feed parser for both clients");
        var unsafe = new CompareFeeds.Sample();
        unsafe.headers(200, "text/html|untrusted", "");
        check(unsafe.media.equals("-"), "Untrusted media type in summary");
    }

    private static void feeds() throws Exception {
        String guid = "<guid isPermaLink=\"false\">007</guid>";
        String html = "<script>Injected</script><p style='display: none'>Invisible</p><p>JVM &amp; Java</p>" + FULL;
        String xml = rss(item("/p/story", html, guid, "Fri, 11 Dec 2026 00:00:00 +0000")
                + item("/p/copy", FULL, guid, END.toString())
                + item("/p/audio", FULL, "<enclosure type='audio/mpeg'/>", END.toString())
                + item("http://public.example/p/bad", FULL, "", END.toString())
                + item("/p/new", FULL, "", "2026-12-12") + item("/p/boundary", FULL, "", START.toString()));
        var feed = Feeds.parseFeed(xml, SOURCE, START, END);
        check(feed.count() == 6 && feed.items().size() == 1 && feed.publisher().equals("Letters & Notes"), "RSS entries");
        var story = feed.items().getFirst();
        check(story.get("url").asText().equals("https://letters.example/p/story")
                && story.get("title").asText().equals("Java & JVM") && !story.path("partial").asBoolean()
                && story.get("text").asText().startsWith("JVM & Java Java virtual"), "RSS content");
        for (String invalid : List.of("<!DOCTYPE rss SYSTEM 'x'>" + xml, "<rss><channel>",
                "<rss>" + "<item>".repeat(55) + "</item>".repeat(55) + "</rss>")) {
            reject(() -> Feeds.parseFeed(invalid, SOURCE, START, END));
        }
        String archive = "<item><description>" + "&lt;p&gt;Java&lt;/p&gt;".repeat(25_001) + "</description></item>";
        check(Feeds.parseFeed(rss(archive + item("/today", FULL, "", END.toString())), SOURCE, START, END)
                .items().size() == 1, "Escaped HTML in large feeds must not suppress a new entry");
        String atom = """
                <feed xmlns="http://www.w3.org/2005/Atom"><title>Java</title><entry>
                <title>JDK 28</title><id>urn:abc</id><link rel="self" href="/feed"/>
                <link rel="alternate" href="/post"/><published>2026-12-11T01:00:00+01:00</published>
                <updated>2027-01-01</updated><summary type="html">&lt;p&gt;Short story&lt;/p&gt;</summary>
                </entry></feed>
                """;
        var post = Feeds.parseFeed(atom, SOURCE, START, END).items().getFirst();
        check(post.get("text").asText().equals("Short story") && post.get("partial").asBoolean()
                && post.get("url").asText().equals("https://letters.example/post"), "Atom alternate");
        var teaser = Feeds.parseFeed(rss(item("/p", FULL + "<a>Read more</a>", "", END.toString())),
                SOURCE, START, END).items().getFirst();
        check(teaser.get("partial").asBoolean(), "Substack cutoff");
        var complete = Feeds.enrich(teaser, (url, resource) -> new Fetch.Page(URI.create(url), "text/html",
                "<nav>Noise</nav><article>" + FULL + "</article>"));
        check(!complete.get("partial").asBoolean() && !complete.get("text").asText().contains("Noise"), "Enrichment");
        var paid = Feeds.enrich(teaser, (url, resource) -> new Fetch.Page(URI.create(url), "text/html",
                "<script>{\"isAccessibleForFree\":false}</script>" + FULL));
        check(paid.get("paywall").asBoolean() && paid.get("text").asText().isEmpty(), "Paid preview");
        Feeds.enrich(paid, (url, resource) -> { throw new AssertionError("Retried paid preview"); });
        check(Feeds.enrich(teaser, (url, resource) -> { throw new IOException("HTTP 403"); }) == teaser, "Unavailable page");
    }

    private static void discovery() throws Exception {
        var calls = new ArrayList<String>();
        var news = Feeds.hackerNews(Instant.EPOCH, Instant.ofEpochSecond(10), (url, resource) -> {
            String query = URLDecoder.decode(url, StandardCharsets.UTF_8);
            calls.add(query.substring(query.indexOf('>') + 1, query.indexOf("&hits")) + ":" + query.charAt(query.length() - 1));
            boolean first = calls.size() == 1;
            boolean left = query.contains("<=5");
            var data = Newsroom.JSON.createObjectNode().put("nbPages", first ? 5 : left ? 2 : 1)
                    .put("nbHits", first ? 1000 : 2);
            var hits = data.putArray("hits");
            if (!first) {
                int id = left ? (query.endsWith("1") ? 1 : 5) : 10;
                hits.addObject().put("objectID", "" + id).put("title", "JDK 28").put("created_at_i", id)
                        .put("url", "https://jdk.example/" + id);
                if (!left) hits.addObject().put("objectID", "9").put("created_at_i", 9).put("title", "Java").putNull("url");
            }
            return new Fetch.Page(URI.create(url), "application/json", data.toString());
        });
        check(calls.equals(List.of("0,created_at_i<=10:0", "0,created_at_i<=5:0", "0,created_at_i<=5:1",
                "5,created_at_i<=10:0")), "HN windows");
        check(news.items().stream().map(i -> i.get("id").asText()).toList().equals(List.of("hn-5", "hn-1", "hn-10")),
                "HN disjoint boundaries");
    }

    private static void collection() throws Exception {
        var list = Feeds.sources(Newsroom.YAML.readTree("""
                substack: [https://a.example, https://alias.example, https://broken.example]
                related: [https://www.the-main-thread.com/feed]
                """));
        var result = Feeds.collect(START, END, false, list, (url, resource) -> {
            if (url.contains("broken")) throw new IOException("HTTP 503");
            boolean related = url.contains("the-main-thread");
            return new Fetch.Page(URI.create(related ? url : "https://a.example/feed"), "application/rss+xml",
                    rss(item("/p/story", FULL, "", (related ? START : END).toString())));
        });
        check(result.items().size() == 1 && result.related().size() == 1, "Related reading and aliases");
        check(result.reports().get(1).get("error").asText().contains("Duplicate")
                && result.reports().get(2).get("error").asText().equals("HTTP 503"), "Source failure isolation");

        var blocked = Feeds.collect(START, END, true, list.subList(0, 3), (url, resource) -> {
            if (url.contains("alias")) throw new Fetch.ChallengePage(URI.create(url), 1);
            return Fetch.download(url, resource, request -> {
                var response = new BasicClassicHttpResponse(403);
                if (!url.contains("broken")) response.addHeader("cf-mitigated", "challenge");
                return response;
            });
        });
        check(blocked.items().isEmpty() && blocked.reports().stream().allMatch(r -> r.has("error")),
                "Refused requests never supply stories");
        check(blocked.reports().getFirst().path("challengePage").asBoolean()
                && !blocked.reports().get(1).has("challengePage")
                && !blocked.reports().get(2).has("challengePage"), "Only direct challenge pages are flagged");

        String old = rss(item("https://publisher.example/1", FULL, "", "2025-11-11T00:00:00+0000")
                + item("https://publisher.example/2", FULL, "", "11 Dec 2025 00:00:00 UTC"));
        var validation = Feeds.collect(START, END, true, list.subList(0, 2),
                (url, resource) -> new Fetch.Page(URI.create(url), "application/rss+xml", old));
        var report = validation.reports().getFirst();
        check(report.path("complete").asInt() == 2 && report.has("warning") && !report.path("matches").isEmpty(),
                "Validation checks all entries for inactive publishers and sample topic matches");
        check(validation.reports().get(1).path("error").asText().contains("Duplicate"), "Same GUIDs at different feed URLs");

        var fifth = new CountDownLatch(1);
        var active = new AtomicInteger();
        var input = List.of(1, 2, 3, 4, 5, 6);
        var results = Feeds.parallel(input, i -> {
            check(active.incrementAndGet() <= 4, "Exceeded download concurrency");
            try {
                if (i == 1) check(fifth.await(3, TimeUnit.SECONDS), "Stalled behind slow source");
                if (i == 5) fifth.countDown();
                return i;
            } catch (InterruptedException e) {
                throw new AssertionError(e);
            } finally {
                active.decrementAndGet();
            }
        });
        check(results.equals(input), "Registry order");
    }

    private static void directory() throws Exception {
        var releases = Feeds.sources(Newsroom.YAML.readTree("""
                feeds:
                  - url: https://github.com/modelcontextprotocol/java-sdk/releases.atom
                    name: MCP Java SDK
                    type: Releases
                    home: https://github.com/modelcontextprotocol/java-sdk/releases
                  - url: https://github.com/langchain4j/langchain4j/releases.atom
                    name: LangChain4j
                    type: Releases
                    home: https://github.com/langchain4j/langchain4j/releases
                """));
        reject(() -> Feeds.sources(Newsroom.YAML.readTree("feeds: [{url: https://a.example, type: Releases}]")));
        reject(() -> Feeds.sources(Newsroom.YAML.readTree("feeds: [{url: https://a.example, home: 'file:///tmp'}]")));
        String atom = """
                <feed xmlns="http://www.w3.org/2005/Atom"><title>Release notes</title>
                <entry><title>v2.1.0</title><link href="/latest"/><updated>2026-12-11T00:00:00Z</updated></entry>
                <entry><title>v2.0.0</title><link href="/prior"/><updated>2026-12-10T00:00:00Z</updated></entry>
                <entry><title>v1.0.0</title><link href="/old"/><updated>2026-09-12T00:00:00Z</updated></entry>
                </feed>
                """;
        var result = Feeds.collect(START, END, false, releases, (url, resource) ->
                new Fetch.Page(URI.create(url), "application/atom+xml", atom));
        var stats = result.reports().getFirst().get("sample");
        check(stats.path("entries").asInt() == 2 && stats.path("matched").asInt() == 2
                && stats.path("topics").path("MCP").asInt() == 2 && stats.path("topics").path("Java").asInt() == 2,
                "Count every matching topic but each feed entry only once, within 90 days");
        var first = result.items().getFirst();
        check(result.items().size() == 2 && first.get("title").asText().equals("MCP Java SDK release v2.1.0")
                && result.items().getLast().path("publisher").asText().equals("LangChain4j"),
                "Only current releases qualify for the edition, with project names");
        check(SourceDirectory.from(first, releases.getFirst()) && !SourceDirectory.from(first, releases.getLast()),
                "Two GitHub feeds must not share briefs");
        check(!SourceDirectory.from(first.deepCopy().put("kind", "hn"), releases.getFirst()),
                "Hacker News discovery stays separate");
        var root = Files.createTempDirectory("news-source-test-");
        try {
            var file = root.resolve("sample.json");
            var reports = result.reports();
            reports.getLast().put("error", "Unavailable");
            SourceDirectory.save(file, reports, END);
            var saved = Newsroom.JSON.readTree(file.toFile());
            check(saved.path("feeds").size() == 1
                    && saved.path("feeds").path(releases.getFirst().get("url").asText()).equals(stats)
                    && !saved.toString().contains("v2.1.0"), "Persist only aggregate counts for available feeds");
            SourceDirectory.save(file, reports, START);
            check(saved.equals(Newsroom.JSON.readTree(file.toFile())), "Historical editions preserve newer counts");
        } finally {
            Editorial.deleteTree(root);
        }
    }

    static void run() throws Exception {
        registry();
        directory();
        transport();
        daily();
        comparison();
        feeds();
        discovery();
        collection();
    }
}
