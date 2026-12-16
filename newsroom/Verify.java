import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;

/** Check the exported files against the original editions, including the Pages path prefix. */
final class Verify {
    private static void require(boolean valid, String message) {
        if (!valid) {
            throw new IllegalStateException(message);
        }
    }

    private static org.w3c.dom.Element xml(Path file, String root) throws Exception {
        var factory = DocumentBuilderFactory.newInstance();
        factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
        factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_DTD, "");
        factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_SCHEMA, "");
        var element = factory.newDocumentBuilder().parse(file.toFile()).getDocumentElement();
        require(element.getTagName().equals(root), "Unexpected XML root in " + file);
        return element;
    }

    private static String child(org.w3c.dom.Node element, String name) {
        for (var n = element.getFirstChild(); n != null; n = n.getNextSibling()) {
            if (n.getNodeName().equals(name)) {
                return n.getTextContent();
            }
        }
        throw new IllegalStateException("Missing " + name);
    }

    private static Document html(Path file) throws Exception {
        return Jsoup.parse(Files.readString(file));
    }

    private static Element one(Element parent, String selector) {
        var elements = parent.select(selector);
        require(elements.size() == 1, "Expected exactly one " + selector + ", found " + elements.size());
        return elements.first();
    }

    private static String relative(ObjectNode story) {
        return story.get("path").asText().substring(1);
    }

    private static void links(Document page, Path root, String file, String origin, String base) {
        one(page, "h1");
        one(page, "main#main");
        require(page.select("iframe, object, embed, base").isEmpty(), "Unexpected embedded content in " + file);
        require(one(page, "script").attr("src").equals(base + "search.js"), "Unexpected script in " + file);
        require(one(page, "#search-panel").attr("data-base").equals(base), "Bad search prefix in " + file);
        for (var element : page.getAllElements()) {
            for (var attribute : element.attributes()) {
                require(!attribute.getKey().startsWith("on"), "Event attribute in " + file);
            }
        }
        var location = URI.create(origin + base + file);
        for (var element : page.select("[href], [src]")) {
            String link = element.attr(element.hasAttr("href") ? "href" : "src");
            var url = location.resolve(link).normalize();
            if (!(origin.equals(url.getScheme() + "://" + url.getRawAuthority()))) {
                require("https".equals(url.getScheme()) && url.getHost() != null && url.getUserInfo() == null,
                        "Unsafe link in " + file);
                continue;
            }
            String path = url.getPath();
            require(path.startsWith(base), "Escaped Pages prefix in " + file + " at " + link);
            Path target = root.resolve(path.substring(base.length()) + (path.endsWith("/") ? "index.html" : "")).normalize();
            require(target.startsWith(root) && Files.isRegularFile(target), "Broken link in " + file + " at " + link);
            if (link.startsWith("#")) {
                require(page.getElementById(url.getFragment()) != null, "Broken fragment in " + file + " at " + link);
            }
        }
    }

    private static void listing(Document page, List<ObjectNode> stories, String base, boolean archive, int limit) {
        var groups = new LinkedHashMap<String, List<ObjectNode>>();
        for (var story : stories) {
            groups.computeIfAbsent(story.get("edition").asText(), ignored -> new ArrayList<>()).add(story);
        }
        var sections = page.select("main section");
        require(sections.size() == Math.min(limit, groups.size()), "Wrong number of editions on " + page.title());
        int index = 0;
        for (var entry : groups.entrySet()) {
            if (index >= limit) {
                break;
            }
            var section = sections.get(index);
            var expected = entry.getValue();
            boolean full = !archive && index == 0;
            require(section.id().equals("edition-" + entry.getKey()), "Wrong edition order on " + page.title());
            var articles = section.select("article");
            require(articles.size() == (full ? expected.size() : 0), "Unexpected edition layout on " + page.title());
            var links = section.select(full ? "article h3 a" : "li a");
            require(links.size() == expected.size(), "Missing or extra headline on " + page.title());
            for (int i = 0; i < expected.size(); i++) {
                var story = expected.get(i);
                require(links.get(i).attr("href").equals(base + relative(story))
                        && links.get(i).text().equals(story.get("title").asText()),
                        "Unexpected headline for " + relative(story));
                if (full) {
                    var article = articles.get(i);
                    byline(article, story);
                    require(one(article, "p").text().equals(story.get("body").asText().replace("`", "")),
                            "Wrong inline brief " + relative(story));
                    if (expected.size() > 1) {
                        var jumps = section.select("details a");
                        require(jumps.size() == expected.size() && !article.id().isEmpty()
                                && jumps.get(i).attr("href").equals("#" + article.id())
                                && jumps.get(i).text().equals(links.get(i).text()), "Wrong headline shortcut");
                    }
                }
            }
            index++;
        }
    }

    private static void byline(Element article, ObjectNode story) {
        var source = one(article, ".byline a");
        var date = one(article, ".byline time");
        require(source.attr("href").equals(story.get("url").asText())
                && source.text().contains(Site.credit(story).path("publisher").asText())
                && date.attr("datetime").equals(story.get("published").asText())
                && date.text().startsWith("On Hacker News ") == story.get("kind").asText().equals("hn"),
                "Wrong source for " + relative(story));
    }

    static void site(Path root, List<ObjectNode> stories, String origin, String base) throws Exception {
        String home = origin + base;
        var index = Newsroom.JSON.readTree(root.resolve("search-index.json").toFile());
        var credits = Newsroom.JSON.readTree(root.resolve("search-meta.json").toFile());
        var indexed = new HashMap<String, JsonNode>();
        for (var row : index) {
            indexed.put(row.path("url").asText(), row);
        }
        require(index.isObject() && index.size() == stories.size() && credits.isObject()
                && credits.size() == stories.size(), "Wrong search index size");

        var locations = xml(root.resolve("sitemap.xml"), "urlset").getElementsByTagName("loc");
        Set<String> sitemap = new HashSet<>();
        for (int i = 0; i < locations.getLength(); i++) {
            sitemap.add(locations.item(i).getTextContent());
        }
        require(sitemap.contains(home), "Missing root in sitemap " + home);
        var channel = xml(root.resolve("rss.xml"), "rss").getElementsByTagName("channel").item(0);
        require(child(channel, "link").equals(home), "Wrong RSS home");
        var entries = ((org.w3c.dom.Element) channel).getElementsByTagName("item");
        require(entries.getLength() == Math.min(40, stories.size()), "Wrong RSS length");

        var about = html(root.resolve("about/index.html"));
        one(about, "main #review");
        one(about, "main #daily-feeds");
        one(about, "main #drafting");
        one(about, "main #current-build");
        require(one(about, "main img.newsroom").attr("src").equals(base + "newsroom.svg"),
                "Missing newsroom illustration");
        var sources = html(root.resolve("sources/index.html"));
        one(sources, "main a[href='" + base + "about/#daily-feeds']");
        var daily = new HashSet<String>();
        for (var entry : sources.select("main li")) {
            if (one(entry, "span").text().endsWith(" · Daily")) daily.add(one(entry, "a").attr("href"));
        }
        var expectedDaily = new HashSet<String>();
        for (var source : Feeds.sources()) {
            if (DailyFeeds.enabled(source)) expectedDaily.add(source.get("url").asText());
        }
        require(daily.equals(expectedDaily), "Daily feed labels differ from the source directory");
        var front = html(root.resolve("index.html"));
        listing(front, stories, base, false, 6);
        listing(html(root.resolve("archive/index.html")), stories, base, true, Integer.MAX_VALUE);
        for (String tag : Newsroom.topics()) {
            String path = "topics/" + tag.toLowerCase(Locale.ROOT) + "/";
            var topic = html(root.resolve(path + "index.html"));
            var tagged = stories.stream().filter(s -> s.get("tags").valueStream()
                    .anyMatch(t -> t.asText().equals(tag))).toList();
            listing(topic, tagged, base, false, Integer.MAX_VALUE);
            var hint = one(front, "#search-panel [data-topic=" + tag + "]");
            require(tagged.isEmpty() ? !hint.hasAttr("href")
                    : hint.attr("href").equals(base + path) && hint.text().contains("· " + tagged.size() + " brief"),
                    "Wrong search count for " + tag);
            require(one(topic, "header [aria-current=page]").attr("href").equals(base + path),
                    "Missing active topic " + tag);
        }
        for (int i = 0; i < stories.size(); i++) {
            var story = stories.get(i);
            String link = home + relative(story);
            var row = indexed.get(link);
            require(sitemap.contains(link), "Missing permalink in sitemap " + link);
            require(row != null && story.get("tags").equals(row.get("tags"))
                    && story.get("title").equals(row.get("title")), "Wrong search record " + link);
            require(Site.credit(story).equals(credits.get(story.get("path").asText())), "Wrong search credit " + link);
            var page = html(root.resolve(relative(story) + "index.html"));
            one(page, "main .credit a[href='" + base + "about/#review']");
            require(one(page, "link[rel=canonical]").attr("href").equals(link), "Wrong canonical URL " + link);
            require(one(page, "main h1").text().equals(story.get("title").asText())
                    && one(page, "main .dateline").attr("href").equals(base + "archive/#edition-" + story.get("edition").asText()),
                    "Wrong headline or archive link " + link);
            byline(one(page, "main article"), story);
            require(one(page, "article .body p").text().equals(story.get("body").asText().replace("`", "")),
                    "Rendered text differs from Markdown " + link);
            if (i < entries.getLength()) {
                require(child(entries.item(i), "link").equals(link) && child(entries.item(i), "guid").equals(link),
                        "Wrong RSS link " + link);
            }
        }
        for (String asset : List.of("lunr.min.js", "brief-search.js", "search.js", "newsroom.svg")) {
            require(Files.isRegularFile(root.resolve(asset)), "Missing asset " + asset);
        }
        int pages = 0;
        int briefs = 0;
        try (var files = Files.walk(root)) {
            for (Path path : files.filter(p -> p.toString().endsWith(".html")).toList()) {
                String file = root.relativize(path).toString();
                links(html(path), root, file, origin, base);
                pages++;
                if (file.startsWith("briefs/")) {
                    briefs++;
                }
            }
        }
        require(briefs == stories.size(), "Stale brief output");
        System.out.printf("Verified %d pages and %d briefs at %s including links, topics, search, RSS and sitemap%n",
                pages, briefs, home);
    }
}
