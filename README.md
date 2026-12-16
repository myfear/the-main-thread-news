# The Main Thread News

A twice-daily technical newspaper about Java, the JVM, Quarkus and applied AI. GitHub Actions collects public articles. IBM Bob Shell drafts short English briefs. [Quarkus Roq](https://iamroq.dev/docs/) renders the Markdown to static HTML for GitHub Pages.

The [source directory](config/sources.yml) combines project blogs, Hacker News and technical newsletters. JVM Weekly and Engineering With Java cover the Java ecosystem. Publications such as Artificial Code, The Software Maker and The Generative Programmer contribute field reports on LangChain4j, MCP and coding agents. The Main Thread appears only as related reading. Reddit is deferred to a separate project.

## Read an edition

The front page shows the latest edition in full, followed by headlines and publishers from up to five earlier editions. Each topic page leads with its newest matching edition and lists all earlier matches. Select a headline to open the permanent brief. Use the publisher link beneath the headline of a full brief to read the original. On a phone, expand the headline count to jump to a brief in the latest edition.

Search checks headlines, publisher names, tags and article text. Try `Foojay` to find briefs from that publisher. Enter a topic such as `Java` to see its count and a link to all tagged briefs. A query such as `Java Foojay` lists briefs matching both terms first. Expand **Partial matches** for results containing just one term. Use Back to return to the selected result.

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

A positive weight multiplies relevance. The optional filters match case-insensitive substrings of title or text. Any include term qualifies, any exclude term vetoes. Site-wide [topic rules](config/topics.yml) use whole words and context to distinguish Java from JavaScript and agent skills from ordinary job skills.

**Check live feeds** runs when the registry changes. Inspect the Actions log for the resolved feed, publisher, latest title and date, usable excerpts, duplicate aliases, example matches and inactivity warnings. A successful merge to main makes the publication eligible on the next run and updates the Sources page on the next build. Use a pull request to review validation before merging. Direct edits on main take effect immediately.

## Run locally

Use Node.js 24 or newer, JDK 25, and a POSIX shell. Set `JAVA_HOME` to the JDK. Maven is provided by the wrapper.

```sh
npm ci --ignore-scripts
npm test
npm run feeds
npm run build
python3 -m http.server 8000 --bind 127.0.0.1 --directory target/roq
```

Open [localhost](http://localhost:8000/). The build uses [Quarkus](https://quarkus.io/guides/) 3.40.1.2 with Roq 2.2.1, Qute, the sitemap and Lunr extensions. It checks permalinks, static assets, headings, Markdown output, site navigation, RSS, sitemap and search. An empty checkout shows a first-edition notice. The validation workflow also exercises a synthetic story at the GitHub project path.

### Private editorial review

Install [IBM Bob Shell](https://www.npmjs.com/package/@ibm/bob) 2.1.0 and place a dedicated IBM Bob key file outside this checkout. Only run Bob if you accept its license and the cost of each invocation. The runner passes `--accept-license`, caps each invocation at one Bobcoin and disables tools, subagents and MCP.

```sh
npm install --global @ibm/bob@2.1.0
npm run edition -- --pilot --replay 6 --key-file /path/outside/repository/news.json
npm run preview
python3 -m http.server 8000 --bind 127.0.0.1 --directory target/roq
```

A replay uses the most recent six completed windows and today's available feed history. For a live pilot, omit `--replay 6` and run each morning in Berlin and Los Angeles for three days. Supply `--edition YYYY-MM-DD-berlin` or `--edition YYYY-MM-DD-pacific` to select a past slot. The key file contains `apikey` and `expiresAt`. An environment variable named `BOB_API_KEY` is also supported.

Review the original links, dates, wording, version numbers, omissions, duplication, paywalls, tags and cost. Private editions and review reports live under `.pilot/`. CI refuses pilot mode. Never upload a pilot build. Never commit `.pilot/`, `target/`, generated `content/` or credentials. Public builds load only reviewed or automatically validated Markdown under `editions/`.

## How an edition works

1. [Collect](scripts/collect.mjs) polls public HTTPS feeds and [HN Algolia](https://hn.algolia.com/api) in paginated time slices. HN dates are submission dates. The collector checks redirects and DNS addresses, limits response sizes and rejects XML declarations that can expand external entities. An unavailable source is skipped. When all primary sources fail, the run stops.
2. [Rank](scripts/rank.mjs) weights topic matches, freshness and HN points, then clusters links, identifiers, similar headlines and selected release and bilingual issue markers. Published fingerprints live in each brief's front matter. The shortlist holds at most 15 candidates. A short excerpt needs sufficient accessible article text. Detected paid previews and audio enclosures are excluded.
3. [Edit](prompts/bob-news-editor.md) sends plain text from the shortlist to Bob in a temporary workspace. Each item gets an opaque ID. A returned proof passage must occur in that article. [Validation](scripts/validate.mjs) also checks vocabulary overlap, copied passages, safe Markdown, source IDs, 45–80 words, a maximum of five briefs and at most two HN links. The script supplies all source URLs and dates. These checks cannot guarantee factual accuracy.
4. [Save](scripts/newsroom.mjs) writes one original Markdown file per brief. One strongly matching newsletter link can accompany the matching story. An empty selection produces no edition. A completed slot is idempotent. Production overlaps the prior window by 12 hours for late arrivals.
5. [Build](scripts/site.mjs) prepares Roq input. Each brief has a permanent URL under `/briefs/`. The front page shows six editions, with older stories in `/archive/`, topic pages under `/topics/`, `/sources/`, `/about/`, `/rss.xml` and `/sitemap.xml`. Search loads the Roq index from `/search-index.json` and publisher and edition labels from `/search-meta.json` on demand. No runtime application server is required.

## Operate on GitHub

- Set the Actions secret `BOB_API_KEY` in the repository. Rotate it before expiry. No GitHub App key is required.
- Select **GitHub Actions** as the Pages source. Keep repository variable `NEWS_ENABLED` at `false` until the pilot is approved. To start publication, set it to `true` and run **Morning editions** on main or wait for the next scheduled slot.
- [The schedule](.github/workflows/newsroom.yml) runs daily at 07:13 Europe/Berlin and 07:17 America/Los_Angeles, including weekends. GitHub uses [local time zones](https://docs.github.com/en/actions/reference/workflows-and-actions/events-that-trigger-workflows#schedule). Delivery can be delayed. No secrets go to pull request checks.
- The build checks the site before committing Markdown. A failed edit or build leaves the current site in place. The same run deploys only `target/roq` through the `github-pages` environment. To recover after a successful commit but failed deployment, use **Rebuild existing editions only**. Manual text corrections should preserve the filename to keep links stable.
- To pause, set `NEWS_ENABLED` to `false`. This stops new runs from editing or deploying. The last successful site stays online.

### Custom domain

Set `news.the-main-thread.com` in **Settings → Pages** before adding the DNS record. Create only a `news` CNAME pointing to `myfear.github.io.`. Leave the apex and `www` records in place. Once GitHub validates DNS and issues the certificate, enable HTTPS and rebuild to refresh canonical links and RSS. Follow [GitHub's custom domain guide](https://docs.github.com/en/pages/configuring-a-custom-domain-for-your-github-pages-site/managing-a-custom-domain-for-your-github-pages-site). The workflow takes the origin and base path from GitHub Pages.

The locally hosted Newsreader and Libre Franklin fonts include their OFL licenses in [public/fonts](public/fonts).
