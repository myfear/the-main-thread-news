import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

import javax.imageio.ImageIO;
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
        var factory = DocumentBuilderFactory.newNSInstance();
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

    private static void icons(Path root) throws Exception {
        require(Files.mismatch(root.resolve("favicon.ico"), Path.of("public/favicon.ico")) == -1,
                "The exported favicon differs from the News icon");
        xml(root.resolve("favicon.svg"), "svg");
        var manifest = Newsroom.JSON.readTree(root.resolve("site.webmanifest").toFile());
        require(manifest.path("start_url").asText().equals("./"), "Manifest must open the site root");
        for (int size : List.of(180, 192, 512)) {
            String name = size == 180 ? "apple-touch-icon.png" : "icon-" + size + ".png";
            var icon = ImageIO.read(root.resolve(name).toFile());
            require(icon != null && icon.getWidth() == size && icon.getHeight() == size, "Wrong dimensions for " + name);
            if (size != 180) {
                var entry = manifest.path("icons").findParents("src").stream()
                        .anyMatch(item -> name.equals(item.path("src").asText())
                                && (size + "x" + size).equals(item.path("sizes").asText())
                                && "image/png".equals(item.path("type").asText()));
                require(entry, "Missing manifest icon " + name);
            }
        }
    }

    private static void socialImage(Document page, String file, String image) {
        var head = page.head();
        require(one(head, "meta[property=og:image]").attr("content").equals(image)
                && one(head, "meta[name=twitter:image]").attr("content").equals(image)
                && one(head, "meta[name=twitter:card]").attr("content").equals("summary_large_image"),
                "Wrong social image or card in " + file);
        require(one(head, "meta[property=og:image:width]").attr("content").equals("1200")
                && one(head, "meta[property=og:image:height]").attr("content").equals("630")
                && one(head, "meta[property=og:image:type]").attr("content").equals("image/png"),
                "Wrong social image dimensions or type in " + file);
        String alt = one(head, "meta[property=og:image:alt]").attr("content");
        require(!alt.isBlank() && alt.equals(one(head, "meta[name=twitter:image:alt]").attr("content")),
                "Missing or inconsistent social image description in " + file);
    }

    private static void rssCard(org.w3c.dom.Element item, String url) {
        for (String name : List.of("content", "thumbnail")) {
            var media = item.getElementsByTagNameNS("http://search.yahoo.com/mrss/", name);
            require(media.getLength() == 1, "Expected one RSS media:" + name + " for " + url);
            var image = (org.w3c.dom.Element) media.item(0);
            require(image.getAttribute("url").equals(url) && image.getAttribute("width").equals("1200")
                    && image.getAttribute("height").equals("630"), "Wrong RSS media:" + name + " for " + url);
            if (name.equals("content")) {
                require(image.getAttribute("medium").equals("image") && image.getAttribute("type").equals("image/png"),
                        "Wrong RSS image type for " + url);
            }
        }
    }

    private static void checkCard(Path path) throws Exception {
        var card = ImageIO.read(path.toFile());
        require(card != null && card.getWidth() == 1200 && card.getHeight() == 630,
                "Expected a 1200 × 630 social image at " + path);
    }

    private static void sharing(Document page, ObjectNode story, String link) {
        String title = story.path("title").asText();
        var actions = one(page, "main article .brief-actions");
        one(actions, ".edition-link + button.copy-link[data-copy=brief-url][hidden]");
        one(actions, "details.share:not([open]) > summary:matchesOwn(^Share$)");
        var group = one(actions, ".share .sharing[role=group]");
        String url = URLEncoder.encode(link, StandardCharsets.UTF_8);
        String subject = URLEncoder.encode(title, StandardCharsets.UTF_8).replace("+", "%20");
        String text = subject + "%0A%0A" + url;
        require(group.select("a").size() == 4 && group.select("a[aria-label]").eachAttr("href").equals(List.of(
                "https://www.linkedin.com/sharing/share-offsite/?url=" + url,
                "https://share.joinmastodon.org/#text=" + text,
                "https://bsky.app/intent/compose?text=" + text,
                "mailto:?subject=" + subject + "&body=" + url)), "Wrong share links on " + link);
        require(one(actions, ".manual-copy #brief-url[readonly]").val().equals(link), "Wrong copy link on " + link);
        one(group, "button[data-copy=brief-markdown][hidden]");
        String markdown = one(group, "textarea#brief-markdown[readonly]").wholeText();
        var tags = story.path("tags").valueStream().map(JsonNode::asText).toList();
        String expected = "# " + title + "\n\nThe Main Thread News · " + one(actions, "strong").text()
                + " · " + one(actions, "time").text() + "\n\n" + story.path("body").asText()
                + "\n\n[Original at " + Site.credit(story).path("publisher").asText() + "](<"
                + story.path("url").asText() + ">) · [News brief](" + link + ")\n\nTopics: "
                + String.join(", ", tags) + "\n\nDrafted with IBM Bob Shell.";
        require(markdown.equals(expected), "Wrong Markdown or unexpected extra instructions on " + link);
    }

    private static void follow(Document page, String home, String base) {
        var follow = one(page, "header details.follow:not([open])");
        one(follow, "summary:matchesOwn(^Follow$)");
        one(follow, "a[href='" + base + "rss.xml']");
        one(follow, "button[data-copy=feed-url][hidden]");
        one(follow, "a[href='https://www.the-main-thread.com/subscribe']");
        require(one(follow, "input#feed-url[readonly]").val().equals(home + "rss.xml"), "Wrong RSS address");
        var ai = one(follow, "details.ai-source:not([open])");
        one(ai, "summary:matchesOwn(^Set AI source$)");
        one(ai, "button[data-copy=source-prompt][hidden]");
        String prompt = one(ai, "textarea#source-prompt[readonly]").wholeText();
        require(prompt.contains("https://news.the-main-thread.com/") && prompt.contains("original sources")
                && !prompt.contains("/briefs/"), "Expected a publication-wide preference");
        String query = URLEncoder.encode(prompt, StandardCharsets.UTF_8).replace("+", "%20");
        var providers = ai.select("a[target=_blank][rel~=noreferrer]");
        require(providers.eachText().equals(List.of("ChatGPT", "Claude", "Perplexity", "Grok"))
                && providers.eachAttr("href").equals(List.of("https://chatgpt.com/?q=" + query,
                        "https://claude.ai/new?q=" + query, "https://www.perplexity.ai/search?q=" + query,
                        "https://grok.com/?q=" + query)), "AI links must send exactly the displayed prompt");
    }

    private static void shareFont(Path root, String base, Document page) throws Exception {
        String css = one(page, "link[href^='" + base + "static/bundle/share-']").attr("href");
        String styles = Files.readString(root.resolve(css.substring(base.length())));
        var font = Pattern.compile("url\\([\"']?(" + Pattern.quote(base)
                + "static/bundle/assets/fa-brands-400-[\\w-]+\\.woff2)[\"']?\\)")
                .matcher(styles);
        require(font.find() && Files.size(root.resolve(font.group(1).substring(base.length()))) > 0,
                "Missing local Font Awesome Brands font in " + css);
    }

    private static void links(Document page, Path root, String file, String origin, String base) {
        one(page, "h1");
        one(page, "main#main");
        require(page.select("iframe, object, embed, base").isEmpty(), "Unexpected embedded content in " + file);
        int expected = file.startsWith("briefs/") ? 1 : 0;
        String bundle = base + "static/bundle/share-";
        one(page, "head link[rel=icon][href='" + base + "favicon.ico'][sizes='16x16 32x32 48x48']");
        one(page, "head link[rel=icon][href='" + base + "favicon.svg'][type='image/svg+xml'][sizes=any]");
        one(page, "head link[rel=apple-touch-icon][href='" + base + "apple-touch-icon.png'][sizes=180x180]");
        one(page, "head link[rel=manifest][href='" + base + "site.webmanifest']");
        one(page, "script[src='" + base + "search.js']");
        one(page, "script[type=module][src='" + base + "controls.js']");
        follow(page, origin + base, base);
        if (expected == 1) {
            var nav = one(page, "header .reader-tools");
            one(nav, "a.nameplate[href='" + base + "']");
            one(nav, "a[href='" + base + "archive/']");
            one(nav, "button#open[hidden]");
            var topics = one(nav, "details.topic-menu:not([open])");
            require(topics.select("a").eachText().equals(Newsroom.topics()), "Missing topics in " + file);
            one(page, "footer a[href='" + base + "sources/']");
            one(page, "footer a[href='" + base + "about/']");
        }
        int directory = file.equals("sources/index.html") ? 1 : 0;
        require(page.select("script[type=module][src='" + base + "sources.js']").size() == directory
                && page.select("link[rel=stylesheet][href='" + base + "sources.css']").size() == directory
                && page.select("script").size() == 2 + 2 * expected + directory
                && page.select("head script[type='application/ld+json']:not([src])").size() == expected
                && page.select("script[src^='" + bundle + "'][src$=.js]").size() == expected
                && page.select("link[href^='" + bundle + "'][href$=.css]").size() == expected
                && page.select(".sharing").size() == expected, "Unexpected sharing assets in " + file);
        require(one(page, "#search-panel").attr("data-base").equals(base), "Bad search prefix in " + file);
        for (var element : page.getAllElements()) {
            for (var attribute : element.attributes()) {
                require(!attribute.getKey().startsWith("on"), "Event attribute in " + file);
            }
        }
        var location = URI.create(origin + base + file);
        for (var element : page.select("[href], [src]")) {
            String link = element.attr(element.hasAttr("href") ? "href" : "src");
            if (element.is(".sharing a") && link.startsWith("mailto:?subject=")) {
                continue; // The exact recipient-free mailto URL is checked by sharing().
            }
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

    private static void directory(Document page, List<ObjectNode> stories, String base) throws Exception {
        var sample = SourceDirectory.sample().get("feeds");
        var rows = page.select("main table tbody");
        require(page.select("main th[data-topic]").eachText().equals(Newsroom.topics()), "Wrong topic columns");
        int index = 0;
        for (var source : Feeds.sources()) {
            String url = source.get("url").asText();
            if (List.of("hn", "related").contains(source.get("kind").asText())) {
                one(page, "main .end a[href='" + url + "']");
                continue;
            }
            var row = rows.get(index++);
            require(one(row, ".feedlink a").attr("href").equals(url)
                    && one(row, "th small").text().endsWith(" · Daily") == DailyFeeds.enabled(source)
                    && one(row, ".kind").text().equals(source.get("type").asText()), "Wrong directory entry " + url);
            one(row, "tr#" + one(row, "button[aria-controls]").attr("aria-controls"));
            var cells = row.select("td[data-topic]");
            require(cells.eachAttr("data-topic").equals(Newsroom.topics()), "Wrong topics for " + url);
            for (var cell : cells) {
                int count = sample.path(url).path("topics").path(cell.attr("data-topic")).asInt();
                require(cell.ownText().equals(count == 0 ? "–" : Integer.toString(count)), "Wrong counts for " + url);
            }
            var latest = stories.stream().filter(s -> SourceDirectory.from(s, source)).findFirst();
            var links = row.select("a.story").eachAttr("href");
            require(links.equals(latest.stream().map(s -> base + relative(s)).toList()), "Wrong latest brief for " + url);
        }
        require(index == rows.size(), "Stale sources in the directory");
    }

    private static void archiveGroups(Document page, Set<String> editions) {
        var months = page.select("main details.archive-month");
        var keys = editions.stream().map(id -> id.substring(0, 7)).distinct().toList();
        require(months.select("summary h2 time").eachAttr("datetime").equals(keys), "Wrong archive months");
        var shortcuts = page.select("main .archive-heading a").eachAttr("href");
        require(shortcuts.equals(keys.size() > 1 ? List.of("#month-" + keys.get(1)) : List.of()),
                "Wrong shortcut to earlier months");
        if (editions.isEmpty()) {
            one(page, "main .empty");
        }
        for (int i = 0; i < months.size(); i++) {
            var month = months.get(i);
            String key = keys.get(i);
            var ids = editions.stream().filter(id -> id.startsWith(key)).toList();
            require(month.id().equals("month-" + key) && month.hasAttr("open") == (i == 0),
                    "Wrong month anchor or initial state for " + key);
            require(one(month, "summary h2 span").text().equals(ids.size() == 1 ? "1 edition" : ids.size() + " editions"),
                    "Wrong edition count for " + key);
            require(month.select("h3 time").eachAttr("datetime").equals(
                    ids.stream().map(id -> id.substring(0, 10)).distinct().toList()), "Wrong days for " + key);
            for (var day : month.select(".archive-day")) {
                String date = one(day, "h3 time").attr("datetime");
                require(day.select("section").eachAttr("id").equals(ids.stream().filter(id -> id.startsWith(date))
                        .map(id -> "edition-" + id).toList()), "Wrong editions for " + date);
            }
        }
    }

    private static void listing(Document page, List<ObjectNode> stories, String base, boolean archive, int limit) {
        var groups = new LinkedHashMap<String, List<ObjectNode>>();
        for (var story : stories) {
            groups.computeIfAbsent(story.get("edition").asText(), ignored -> new ArrayList<>()).add(story);
        }
        if (archive) {
            archiveGroups(page, groups.keySet());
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
                    require(one(article, "p").wholeText().equals(story.get("body").asText().replace("`", "")),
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
                && date.text().startsWith(story.get("kind").asText().equals("hn")
                        ? "Submitted to Hacker News " : "Source published "),
                "Wrong source for " + relative(story));
    }

    private static void articleMetadata(Document page, ObjectNode story, String link, String image) throws Exception {
        String title = story.path("title").asText();
        String day = story.path("edition").asText().substring(0, 10);
        String summary = one(page, "meta[name=description]").attr("content");
        socialImage(page, link, image);
        require(one(page, "meta[property=og:image:alt]").attr("content").endsWith(title.replaceAll("\\s+", " ")),
                "Missing headline in social image description on " + link);
        require(page.title().equals(story.path("searchTitle").asText(title))
                && one(page, "meta[property=og:title]").attr("content").equals(title)
                && summary.equals(Site.description(story)) && summary.length() <= 180
                && one(page, "meta[property=og:description]").attr("content").equals(summary),
                "Wrong search or social preview on " + link);
        one(page, "main .edition-link time[datetime='" + day + "']");
        var schema = Newsroom.JSON.readTree(one(page, "head script[type='application/ld+json']").data());
        require(schema.path("@context").asText().equals("https://schema.org")
                && schema.path("@type").asText().equals("NewsArticle")
                && schema.path("image").asText().equals(image)
                && schema.path("url").asText().equals(link) && schema.path("mainEntityOfPage").asText().equals(link)
                && schema.path("headline").asText().equals(title) && schema.path("description").asText().equals(summary)
                && schema.path("datePublished").asText().equals(day) && schema.path("citation").equals(story.get("url"))
                && schema.path("articleSection").equals(story.get("tags"))
                && schema.at("/author/name").asText().equals("The Main Thread News")
                && schema.path("author").equals(schema.path("publisher")), "Invalid article data on " + link);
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
        var channel = (org.w3c.dom.Element) xml(root.resolve("rss.xml"), "rss").getElementsByTagName("channel").item(0);
        require(child(channel, "link").equals(home), "Wrong RSS home");
        var logos = channel.getElementsByTagName("image");
        require(logos.getLength() == 1, "Expected a single RSS channel logo");
        var logo = logos.item(0);
        var png = ImageIO.read(root.resolve("images/rss-logo.png").toFile());
        require(child(logo, "url").equals(home + "images/rss-logo.png")
                && child(logo, "title").equals(child(channel, "title")) && child(logo, "link").equals(home)
                && child(logo, "width").equals("144") && child(logo, "height").equals("144")
                && png != null && png.getWidth() == 144 && png.getHeight() == 144, "Wrong RSS channel logo");
        var entries = channel.getElementsByTagName("item");
        require(entries.getLength() == Math.min(40, stories.size()), "Wrong RSS length");

        var about = html(root.resolve("about/index.html"));
        one(about, "main #review");
        one(about, "main #daily-feeds");
        one(about, "main #drafting");
        one(about, "main #good-rag a[href='https://goodrag.design/']");
        one(about, "main #current-build");
        require(one(about, "main img.newsroom").attr("src").equals(base + "newsroom.svg"),
                "Missing newsroom illustration");
        var sources = html(root.resolve("sources/index.html"));
        one(sources, "main a[href='" + base + "about/#daily-feeds']");
        directory(sources, stories, base);
        var front = html(root.resolve("index.html"));
        listing(front, stories, base, false, 6);
        listing(html(root.resolve("archive/index.html")), stories, base, true, Integer.MAX_VALUE);
        for (String tag : Newsroom.topics()) {
            String path = "topics/" + tag.toLowerCase(Locale.ROOT) + "/";
            var topic = html(root.resolve(path + "index.html"));
            var tagged = stories.stream().filter(s -> s.get("tags").valueStream()
                    .anyMatch(t -> t.asText().equals(tag))).toList();
            listing(topic, tagged, base, false, Integer.MAX_VALUE);
            boolean noIndex = topic.selectFirst("meta[name=robots][content=noindex]") != null;
            require(topic.title().startsWith(one(topic, "h1").text() + " | ")
                    && one(topic, ".topic-intro").text().equals(one(topic, "meta[name=description]").attr("content"))
                    && tagged.isEmpty() == noIndex
                    && sitemap.contains(home + path) == !tagged.isEmpty(), "Wrong topic metadata for " + tag);
            if (tag.equals("Java") && !stories.isEmpty()) {
                var start = LocalDate.parse(stories.getFirst().get("edition").asText().substring(0, 10))
                        .minusDays(6);
                var picks = new LinkedHashMap<String, String>();
                for (var item : tagged) {
                    String edition = item.get("edition").asText();
                    if (!LocalDate.parse(edition.substring(0, 10)).isBefore(start)) {
                        picks.putIfAbsent(edition, base + relative(item));
                    }
                }
                var expected = picks.size() > 1 ? picks.values().stream().limit(3).toList() : List.of();
                require(topic.select(".week a").eachAttr("href").equals(expected), "Wrong weekly Java selection");
            }
            var hint = one(front, "#search-panel [data-topic=" + tag + "]");
            require(tagged.isEmpty() ? !hint.hasAttr("href")
                    : hint.attr("href").equals(base + path) && hint.text().contains("· " + tagged.size() + " brief"),
                    "Wrong search count for " + tag);
            require(one(topic, "header [aria-current=page]").attr("href").equals(base + path),
                    "Missing active topic " + tag);
        }
        var issueLinks = new HashMap<String, List<String>>();
        for (var story : stories) {
            issueLinks.computeIfAbsent(story.path("edition").asText(), id -> new ArrayList<>())
                    .add(base + relative(story));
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
            String card = "og/" + relative(story).replaceFirst("/$", ".png");
            checkCard(root.resolve(card));
            articleMetadata(page, story, link, home + card);
            sharing(page, story, link);
            if (i == 0) {
                shareFont(root, base, page);
            }
            String edition = story.get("edition").asText();
            require(one(page, "main h1").text().equals(story.get("title").asText())
                    && one(page, "main .edition-link").attr("href").equals(base + "archive/#edition-" + edition),
                    "Wrong headline or archive link " + link);
            var issue = one(page, "main .issue[hidden]");
            require(one(issue, "a[aria-current=page]").attr("href").equals(base + relative(story))
                    && issue.select("li a").eachAttr("href").equals(issueLinks.get(edition)), "Wrong edition list " + link);
            byline(one(page, "main article"), story);
            require(one(page, "article .body p").wholeText().equals(story.get("body").asText().replace("`", "")),
                    "Rendered text differs from Markdown " + link);
            if (i < entries.getLength()) {
                rssCard((org.w3c.dom.Element) entries.item(i), home + card);
                String plain = story.get("body").asText().replace("`", "").replace('\u00a0', ' ');
                require(child(entries.item(i), "description").startsWith(plain + " — "), "Wrong RSS text " + link);
                require(child(entries.item(i), "link").equals(link) && child(entries.item(i), "guid").equals(link),
                        "Wrong RSS link " + link);
            }
        }
        for (String asset : List.of("lunr.min.js", "brief-search.js", "search.js", "newsroom.svg",
                "fonts/fontawesome-LICENSE.txt")) {
            require(Files.isRegularFile(root.resolve(asset)), "Missing asset " + asset);
        }
        icons(root);
        String image = "images/og.png";
        checkCard(root.resolve(image));
        int pages = 0;
        int briefs = 0;
        var descriptions = new HashSet<String>();
        try (var files = Files.walk(root)) {
            for (Path path : files.filter(p -> p.toString().endsWith(".html")).toList()) {
                String file = root.relativize(path).toString();
                var page = html(path);
                links(page, root, file, origin, base);
                pages++;
                if (file.startsWith("briefs/")) {
                    briefs++;
                } else {
                    socialImage(page, file, home + image);
                    require(descriptions.add(one(page, "meta[name=description]").attr("content")),
                            "Repeated section description on " + file);
                }
            }
        }
        require(briefs == stories.size(), "Stale brief output");
        Path cards = root.resolve("og/briefs");
        if (Files.isDirectory(cards)) {
            try (var files = Files.list(cards)) {
                require(files.filter(p -> p.toString().endsWith(".png")).count() == briefs, "Stale article cards");
            }
        }
        System.out.printf("Verified %d pages and %d briefs at %s including links, topics, cards, search, RSS and sitemap%n",
                pages, briefs, home);
    }
}
