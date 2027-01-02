# The Main Thread News

A twice-daily technical newspaper about Java, the JVM, Quarkus and applied AI. GitHub Actions runs a Java 25 newsroom with [JBang](https://www.jbang.dev/). IBM Bob Shell drafts short English briefs. [Quarkus Roq](https://iamroq.dev/docs/) renders the Markdown to static HTML for GitHub Pages.

The [source registry](config/sources.yml) combines project and community blogs, GitHub releases and technical newsletters. New additions include the Spring Blog, Apache Camel, the IntelliJ IDEA Blog, Gunnar Morling and release notes from the MCP Java SDK and LangChain4j. Hacker News helps discover stories. The Main Thread appears only as related reading.

## Read an edition

Open **Follow** and select **News via RSS** to read the [News feed](https://news.the-main-thread.com/rss.xml). Use **Copy feed URL** to add it to a feed reader. **Longer articles by email** opens [The Main Thread subscription](https://www.the-main-thread.com/subscribe).

To ask an assistant to consult the publication, open **Follow** and expand **Set AI source**. Review the prompt, then select **Copy prompt** or choose ChatGPT, Claude, Perplexity or Grok. Choosing a service opens it in a new tab with the displayed prompt in the URL. If the prompt doesn't appear, paste it into the chat. The service controls whether it remembers the preference. The site stores no AI preference.

The RSS channel uses a [144 × 144 version of the four-thread logo](public/images/rss-logo.png). Each item links to its article card through `media:content` and `media:thumbnail`. Readers that skip images still get the full text and source.

The front page shows the latest edition in full, followed by headlines and publishers from up to five earlier editions. Each topic page leads with its newest matching edition and lists all earlier matches. Select a headline to open the permanent brief. Use the publisher link beneath the headline of a full brief to read the original. On a phone, expand the headline count to jump to a brief in the latest edition.

On a brief, select the dated Berlin or Pacific edition to see its headlines. **Close** or Escape returns to the brief. Without JavaScript, the edition link takes you to the matching section of the [archive](https://news.the-main-thread.com/archive/). The archive opens with the latest month. **Earlier months** skips to older issues when available. Select a month to show or hide its daily headlines.

The [Java page](https://news.the-main-thread.com/topics/java/) highlights up to three recent editions, one lead per edition. It shows the selection when at least two editions cover Java in the seven days ending with the latest issue.

Search checks headlines, publisher names, tags and article text. Try `Foojay` to find briefs from that publisher. Enter a topic such as `Java` to see its count and a link to all tagged briefs. A query such as `Java Foojay` lists briefs matching both terms first. Expand **Partial matches** for results containing just one term. Use Back to return to the selected result.

## Browse sources

On [Sources](https://news.the-main-thread.com/sources/), choose a publication type and select a topic heading to narrow the list. On phones, use the topic menu. Expand a publication to visit its site, see how often we check it and open its latest News brief when available. **Feed** opens the publisher’s RSS or Atom feed. With JavaScript disabled, the full directory stays open.

The [directory](newsroom/SourceDirectory.java) counts available entries from the 90 days ending at the sample cutoff. Each entry counts once per matching topic. Publishers retain different amounts of history. A dash means there was no recorded match. Expand the row to distinguish an unavailable sample from a feed with zero matches.

Published editions update [the saved counts](config/source-sample.json) using the same downloads and daily snapshots as the collector. Only the cutoff, public feed URLs and aggregate counts go into that file. The workflow saves it with the editions so rebuilds work offline. Replaying an older edition keeps the newer sample. The 90-day window applies only to this directory. New briefs record their source feed so separate projects on GitHub have distinct histories.

## Add a publication

Edit [config/sources.yml](config/sources.yml) on GitHub. Under `substack`, add a line with a public homepage, including the scheme. Both custom domains and native Substack domains work.

```yaml
substack:
  - https://www.jvm-weekly.com
  - https://javabulletin.substack.com
  - https://newsletter.pragmaticengineer.com
```

The last line is an example. The collector adds [Substack's public /feed suffix](https://support.substack.com/hc/en-us/articles/360038239391-Is-there-an-RSS-feed-for-my-publication) and accepts a direct feed URL too. Put other RSS or Atom URLs under `feeds`. To pause or fine-tune one entry, replace its line with a mapping.

```yaml
  - url: https://newsletter.pragmaticengineer.com
    enabled: true
    weight: 0.9
    include: [JVM, "coding agents"]
    exclude: [sponsored]
```

Use `home` for the publication page and `name` for a custom publisher label. Under `feeds`, the default type is `Project`. Set `type: Community` for independent publishers or `type: Releases` for a release feed. Releases require both `home` and `name`. Java adds the project name to release titles before applying topic rules and checking for duplicates. Substack publications appear as newsletters.

A positive weight multiplies relevance. The optional filters match case-insensitive substrings of title or text. Any include term qualifies, any exclude term vetoes. Site-wide [topic rules](config/topics.yml) use whole words and context to distinguish Java from JavaScript and agent skills from ordinary job skills.

**Check live feeds** runs when the registry changes. Inspect the Actions log for the resolved feed, publisher, latest title and date, usable excerpts, duplicate aliases, example matches and inactivity warnings. A successful merge to main makes the publication eligible on the next run and updates the Sources page on the next build. Use a pull request to review validation before merging. Direct edits on main take effect immediately.

### Refresh four Substack feeds once a day

The four publications marked `rss2json: true` use a daily snapshot on `main`. All other sources stay direct. [Refresh daily feeds](.github/workflows/daily-feeds.yml) runs at 05:15 Europe/Berlin and makes one [rss2json Atom request](https://rss2json.com/docs) per opted-in feed. The free account refreshes its own copy daily. Both editions look back 50 hours for these feeds to allow for both cache intervals and daylight saving time. The edition cutoff and duplicate checks still apply.

The first refresh run on `main` reserves the UTC day. A manual run can take that slot. Later dispatches and retries make no provider requests, even if the first run failed. The cache holds only encrypted data. Both editions and **Check live feeds** on `main` can read the newest available snapshot for up to 26 hours. A missing, invalid or expired snapshot fails validation. Edition collection reports unavailable sources and continues with the remaining publishers. Local checks, pull requests and the manual client comparison use direct public URLs without either secret.

### Compare feed clients on GitHub

Open **Actions → Compare Java and curl feeds → Run workflow** on `main`. The [diagnostic](.github/workflows/diagnose-feeds.yml) checks enabled `*.substack.com` feeds alongside JVM Weekly as a control. Each pair uses one runner, the same validated public IP address, HTTP/1.1 and matching request headers. The clients alternate who goes first. Neither follows redirects or retries a challenge. Run `jbang newsroom/CompareFeeds.java` with curl 8.4 or newer for a local comparison.

Read the job summary for each HTTP status, media type and eligible entry count. Both clients use the newsroom feed parser. A challenge page means the publisher's network returned a challenge in place of RSS. A successful diagnostic means both clients received responses. **Check live feeds** still fails on any unavailable source.

## Run locally

Use JDK 25, [JBang](https://www.jbang.dev/download/) and a POSIX shell. Set `JAVA_HOME` to the JDK. CI uses JBang 0.143.0. The Maven wrapper is included. The first run downloads dependencies. Building saved editions needs neither an editor key nor Node.js.

```sh
jbang newsroom/Checks.java
jbang newsroom/Newsroom.java prepare
./mvnw --batch-mode verify
jbang newsroom/Newsroom.java verify
jwebserver -b 127.0.0.1 -p 8000 -d "$PWD/target/roq"
```

Open [localhost](http://localhost:8000/). The [Qute layouts](templates/layouts) and [partials](templates/partials) render the structured front matter prepared by Java. [Quarkus](https://quarkus.io/guides/) 3.40.1.2 and Roq 2.2.1 export the site to `target/roq/`. The [verifier](newsroom/Verify.java) compares the exported pages with the saved Markdown and checks navigation, bylines, links, search, RSS and the sitemap. With no editions, the home page shows a first-edition notice.

Each topic has a heading and description in [topics.yml](config/topics.yml). Empty topics remain available in the navigation. They carry `noindex` and stay out of the sitemap until their first brief.

The [tab icon](public/favicon.svg) uses the four threads from the masthead. The ICO fallback contains 16, 32 and 48 pixel versions. The Apple touch icon (180 pixels) and [manifest icons](public/site.webmanifest) (192 and 512 pixels) use square corners so the device can apply its own mask. All icons ship with the static site.

Bob proposes a search title and description in the same call that drafts each new brief. Java keeps the full headline when it fits 30–60 characters. Otherwise it can save a shorter or more specific `searchTitle` in that range. A proposed `description` must be 70–160 characters and add detail beyond the headline. Java checks each field separately, including numbers, shared vocabulary and copied passages. A rejected suggestion leaves the brief eligible for publication.

Rebuilds read the saved Markdown. Existing overrides still accept `searchTitle` (12–75 characters) and `description` (40–180 characters). Without an override, the page title uses the headline and the description uses the complete opening sentence if it fits, then the headline. The Java topic picks can use the search title. Article headings, URLs, social titles and RSS titles use the original headline.

New briefs use `/briefs/YYYY-MM-DD-region-slug/`. The newsroom limits the headline slug to 42 characters, including any numeric suffix needed to distinguish briefs in the same edition. Rebuilds use the saved Markdown filename, so editing a headline leaves its URL unchanged. Keep published filenames intact.

[Roq OG Card](https://iamroq.dev/docs/) renders one 1200 × 630 PNG per brief at `/og/briefs/<slug>.png` during the build. The [SVG template](templates/og-card/brief.svg) combines the masthead, headline, first topic and edition date. RSS, Open Graph, X and `NewsArticle` JSON-LD share the same image URL. The [layout](templates/layouts/shell.html) keeps the [shared masthead image](public/images/og.png) for other pages. Cards appear only in previews.

[Java](newsroom/ArticleCards.java) wraps the headline and converts the lettering to SVG outlines so the build needs no installed fonts. The [build fonts](newsroom/fonts) are fixed instances of the site's [Newsreader](public/fonts/newsreader-OFL.txt) (regular 650 and italic 710, optical size 56) and [Libre Franklin](public/fonts/libre-franklin-OFL.txt) (655). The browser still uses WOFF2.

The verifier checks the channel logo, card dimensions and matching image URLs. It also checks each brief's publisher, full headline, source, permanent URL and edition date in structured data. The edition cutoff is a scheduling time. Only the day is used for publication.

Use **Copy link** to copy the permanent URL. Open **Share** and select **Copy as Markdown** for the headline, edition, brief with inline code, original source, permanent URL, topics and drafting credit. Both actions keep AI preferences separate. If clipboard access fails, the page selects the text for manual copying. The [sharing links](templates/partials/share.html) for LinkedIn, Mastodon, Bluesky and email work without JavaScript, as do the topic, RSS, newsletter and assistant links.

To test a project URL, export `SITE_URL=https://myfear.github.io` and `QUARKUS_HTTP_ROOT_PATH=/the-main-thread-news` before all three build steps. The [validation workflow](.github/workflows/validate.yml) uses this path and adds a synthetic story in its isolated checkout.

### Check the newsroom

- Run `jbang newsroom/Plan.java` to see the latest cutoff. Pass an ID such as `2026-12-16-berlin` to check a particular edition. Run `GITHUB_EVENT_NAME=schedule jbang newsroom/Plan.java` to preview automatic catch-up. Planning reads the clock and the edition directory without contacting any publisher or editor.
- Run `jbang newsroom/Checks.java` for offline tests of the planner, collector, ranking, editor output, retry decisions, log safety, atomic saves and saved URL fingerprints.
- Run `jbang newsroom/Newsroom.java feeds` to check the live sources without calling Bob. Add `--save-sample` to replace the saved directory counts after a successful check, then repeat the build steps.
- After `prepare`, optionally run `node --test tests/brief-search.test.mjs` with Node.js 24 or newer to exercise browser search locally. It uses the same Lunr 2.3.9 file that JBang extracts from the pinned Maven artifact. There is no npm install for site builds or tests.

### Private editorial review

Only drafting requires [IBM Bob Shell 2.2.0](https://www.npmjs.com/package/@ibm/bob/v/2.2.0) and Node.js 24. Keep the dedicated key file outside this checkout. Only run Bob if you accept its license and the cost of each invocation. The editor passes `--accept-license`, limits each invocation to one Bobcoin and disables tools, subagents and MCP. Both attempts share a six-minute deadline per edition. A retry can incur a second charge.

```sh
npm install --global --ignore-scripts @ibm/bob@2.2.0
jbang newsroom/Newsroom.java pilot --replay 6 --key-file /path/outside/repository/news.json
jbang newsroom/Newsroom.java prepare --pilot
./mvnw --batch-mode verify
jbang newsroom/Newsroom.java verify --pilot
jwebserver -b 127.0.0.1 -p 8000 -d "$PWD/target/roq"
```

A replay uses the most recent six completed windows and today's available feed history. For a live pilot, omit `--replay 6` and run each morning in Berlin and Los Angeles for three days. Supply `--edition YYYY-MM-DD-berlin` or `--edition YYYY-MM-DD-pacific` to select a past slot. The key file contains `apikey` and an ISO 8601 `expiresAt` timestamp. An environment variable named `BOB_API_KEY` is also supported.

Review the original links, dates, wording, version numbers, omissions, duplication, paywalls, tags and cost. Private editions and review reports live under `.pilot/`. CI refuses pilot mode. Never upload a pilot build. Never commit `.pilot/`, `target/`, generated `content/` or credentials. Public builds load only reviewed or automatically validated Markdown under `editions/`.

## How an edition works

The [editorial prompt](prompts/bob-news-editor.md) adapts one [Good Rag](https://goodrag.design/) rule for responsive text. Bob can mark a pair such as `Java 25` or `128 MB` with the JSON escape `\u00a0`. The newsroom keeps at most three pairs of up to 16 characters each in the Markdown body. It restores ordinary spaces in inline code, RSS and generated search descriptions. The browser wraps paragraphs with `text-wrap: pretty`. This requires no skill installation, network lookup or extra Bob call.

1. [Plan](newsroom/Plan.java) checks the latest cutoff for each region on scheduled runs. Manual runs select a single edition. If all selected editions already exist, the workflow stops before restoring dependencies, collecting sources or calling Bob. Production includes the 12 hours before each preceding cutoff to catch late feeds.
2. [Collect](newsroom/Feeds.java) reads RSS, Atom and [HN Algolia](https://hn.algolia.com/api) with four concurrent workers. HN dates are submission dates. The [HTTP client](newsroom/Fetch.java) checks public HTTPS addresses at connection time and after redirects. It limits response sizes and download time. The parser rejects DTDs and entity declarations. If every primary source fails, the run stops.
3. [Rank](newsroom/Ranking.java) combines topic weights, freshness and HN points. Fingerprints in each brief identify repeated links, releases and translated issues. The first pass selects up to 15 articles for enrichment. The second drops incomplete and paid previews. Only the runner's private temporary file holds the shortlist between steps.
4. [Edit](newsroom/Editorial.java) gives Bob the [prompt](prompts/bob-news-editor.md), opaque IDs and plain text in a temporary workspace. Java checks the proof passage, vocabulary overlap, copied text, safe Markdown, source IDs, 45–80 words, a maximum of five briefs and at most two HN links. Java supplies URLs and dates. These checks cannot guarantee factual accuracy.
5. [Save](newsroom/Editorial.java) keeps the briefs that pass validation in their original order. For example, if one body repeats 14 consecutive words from its source, Java drops that brief and keeps checking the others. Java writes the accepted briefs into a temporary directory, then renames it. One matching story can include a related newsletter article.
6. [Prepare](newsroom/Site.java) supplies Qute with edition groups, topic counts, labels and article data. The front page shows six editions. Each story has a permanent URL under `/briefs/`. Older stories appear in `/archive/` and on topic pages. Browser search loads `/search-index.json` and `/search-meta.json` on demand.

## Operate on GitHub

Project-owned workflow code uses Java and Bash. Two exceptions allow vendor JavaScript. GitHub's commit-pinned actions provide checkout, tool setup, caching and Pages deployment. The [Bob action](.github/actions/bob/action.yml) sets up Node.js 24 and checks the IBM distribution's SHA-512 digest only for a nonempty shortlist. Only the drafting step receives `BOB_API_KEY`. The site serves browser JavaScript as static files. Any additional workflow JavaScript requires explicit approval.

- Set the Actions secret `BOB_API_KEY` in the repository. Rotate it before expiry. No GitHub App key is required.
- Set `RSS2JSON_API_KEY` and `NEWS_FEED_CACHE_KEY` as separate repository Actions secrets. Use a random 32-byte key encoded as 64 hexadecimal characters for the cache. Only the refresh step receives the provider key. Rotating the cache key makes old snapshots unreadable until the next refresh.
- Select **GitHub Actions** as the Pages source. Keep repository variable `NEWS_ENABLED` at `false` until the pilot is approved. To start publication, set it to `true` and run **Morning editions** on main or wait for the next scheduled slot.
- [Morning editions](.github/workflows/newsroom.yml) checks daily at 07:13 and 08:13 Europe/Berlin and at 07:17 and 08:17 America/Los_Angeles. GitHub uses [local time zones](https://docs.github.com/en/actions/reference/workflows-and-actions/events-that-trigger-workflows#schedule) and can delay or drop scheduled runs. The second check in each region keeps the original cutoff. Pull request checks receive no Bob key.
- The build checks the site before committing Markdown. A failed build leaves the current site in place. The same run deploys only `target/roq` through the `github-pages` environment. If `main` advances, stale jobs stop. After a successful commit and failed deployment, dispatch a **new** run on `main` with **Rebuild existing editions only**. This skips collection and Bob. Manual text corrections should preserve the filename to keep links stable.
- To pause, set `NEWS_ENABLED` to `false`. This stops new runs from editing or deploying. The last successful site stays online.

### Recover a missed edition

Check **Draft and validate briefs** and the job summary. Each failure shows the attempt number and a short reason. When Bob exits with an error, the newsroom also reports the exit code, the response format, whether stderr was present and any HTTP status it recognized. It omits raw output, request IDs, credentials, drafts and proof passages. An `unclassified` failure means Bob gave no recognized reason.

For HTTP 408, 429, 500, 502, 503 or 504 and recognized temporary network, rate limit or service errors, the newsroom waits five seconds and retries once with the same shortlist. If Bob returns session statistics with the error, a retry requires zero cost and zero tool calls.

Authentication errors, exhausted budgets, configuration errors, cost or turn limits, unknown failures and invalid drafts stop drafting without an immediate retry. For an authentication error, check the expiry of `BOB_API_KEY`. For a quota error, check the account balance.

When Bob returns a draft, the workflow reports that attempt's cost in Bobcoins even if validation fails. Each rejected brief gets a warning with the reason and the opaque source ID when Java recognizes it.

If every proposed brief fails validation, the workflow leaves the edition open for retry. An invalid response structure, duplicate source IDs or an edition that exceeds the story limits also stops publication. If some briefs pass and the edition passes its checks, the saved edition is complete. A retry won't fill in the dropped stories.

Each scheduled run checks the two most recent cutoffs, oldest first. For example, if the Berlin run starts after the Pacific cutoff, it prepares any missing Berlin briefs before collecting Pacific stories. Pacific can then exclude links already used in Berlin. The workflow builds the site once. If one edition fails, the other can still publish and the run reports the failure.

An edition directory marks a completed cutoff. A successful collection with no candidates or a successful edit with no briefs saves only a `.empty` file in that directory. The site stays unchanged for that slot and later checks skip it. A failed slot remains eligible for retry, which can incur another editor charge.

To recover an older gap, open **Actions → Morning editions → Run workflow** on `main`. Enter the exact edition ID, such as `2026-12-17-berlin`, and leave **Rebuild existing editions only** unchecked. A blank ID selects only the most recent cutoff.

### Custom domain

Set `news.the-main-thread.com` in **Settings → Pages** before adding the DNS record. Create only a `news` CNAME pointing to `myfear.github.io.`. Leave the apex and `www` records in place. Once GitHub validates DNS and issues the certificate, enable HTTPS and rebuild to refresh canonical links and RSS. Follow [GitHub's custom domain guide](https://docs.github.com/en/pages/configuring-a-custom-domain-for-your-github-pages-site/managing-a-custom-domain-for-your-github-pages-site). The workflow takes the origin and base path from GitHub Pages.

The locally hosted Newsreader and Libre Franklin fonts include their OFL licenses in [public/fonts](public/fonts).
Quarkus Web Bundler builds the [sharing controls](web/share) from the Font Awesome Free 7.3.1 Maven dependency. Only brief pages load the local Brands font. Its [license](public/fonts/fontawesome-LICENSE.txt) ships with the site. No CDN or social network scripts are involved.
