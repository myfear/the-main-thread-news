// Static presentation functions. Story detail pages receive their body from Roq.
const publication = 'The Main Thread News'
const newsletter = 'https://www.the-main-thread.com'
const entities = { '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }
const escape = value => String(value).replace(/[&<>"']/g, c => entities[c])
const inline = value => escape(value).replace(/`([^`\n]+)`/g, '<code>$1</code>')
const shortDate = new Intl.DateTimeFormat('en-US', { dateStyle: 'medium', timeZone: 'UTC' })
const fullDate = new Intl.DateTimeFormat('en-US', { dateStyle: 'full', timeZone: 'UTC' })
const topicPath = tag => `/topics/${encodeURIComponent(tag.toLowerCase())}/`
const editionId = edition => `edition-${encodeURIComponent(edition)}`
const morning = edition => edition.endsWith('-berlin') ? 'Berlin morning' : 'Pacific morning'
const icons = {
  search: '<circle cx="10.5" cy="10.5" r="7"/><path d="m16 16 6 6"/>',
  external: '<path d="M5 19 19 5M6 5h13v13"/>',
  arrow: '<path d="M2 12h19m-8-8 8 8-8 8"/>',
  sunrise: '<path d="M1 17h22M5 21h14M3 9l2 2m14 0 2-2M7 17a5 5 0 0 1 10 0M12 3v5M7 5l1 2m9-2-1 2"/>',
  rss: '<path d="M4 4c9 0 16 7 16 16M4 11a9 9 0 0 1 9 9"/><circle cx="5" cy="19" r="1.5" fill="currentColor"/>'
}
const icon = name => `<svg class="icon ${name}" aria-hidden="true" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">${icons[name]}</svg>`

function external(url, label, title) {
  const target = new URL(url)
  if (target.protocol !== 'https:' || target.username || target.password) throw Error('Expected public HTTPS link')
  const context = title ? `<span class="sr"> — ${inline(title)}</span>` : ''
  return `<a href="${escape(target.href)}">${escape(label)}${context}${icon('external')}</a>`
}

function editionLabel(edition) {
  const date = edition.slice(0, 10)
  return `<time datetime="${escape(date)}">${fullDate.format(new Date(date))}</time>
    <span>${icon('sunrise')}${morning(edition)}</span>`
}

function publisherName(story) {
  return publicationNames[new URL(story.url).hostname] || story.publisher
}

export function searchCredit(story) {
  const date = shortDate.format(new Date(story.edition.slice(0, 10)))
  return { publisher: publisherName(story), edition: `${date} · ${morning(story.edition)}` }
}

function byline(story) {
  return `<div class="byline source">
    ${external(story.url, 'Original at ' + publisherName(story), story.title)}
    <time datetime="${escape(story.published)}">${story.kind === 'hn' ? 'On Hacker News ' : ''}${shortDate.format(new Date(story.published))}</time>
  </div>`
}

function tags(story, local) {
  return `<div class="tags">${story.tags.map(tag => `<a href="${local(topicPath(tag))}">${escape(tag)}</a>`).join(' ')}</div>`
}

function related(stories) {
  const link = stories.find(s => s.related)?.related
  if (!link) return ''
  return `<aside class="related"><strong>From The Main Thread</strong> ${external(link.url, link.title)}</aside>`
}

function edition(articles, local, compact) {
  const id = articles[0].edition
  const heading = `<h2 class="dateline">${editionLabel(id)}</h2>`
  if (compact) {
    return `<section class="listing" id="${editionId(id)}">${heading}
      <ul>${articles.map(s => `<li><a href="${local(s.path)}">${inline(s.title)}</a>
        <span>${escape(publisherName(s))}</span></li>`).join('')}</ul></section>`
  }

  const storyId = s => escape(s.path.slice('/briefs/'.length, -1))
  const overview = articles.length < 2 ? '' : `<details class="headlines">
    <summary>${articles.length} headlines</summary>
    <ul>${articles.map(s => `<li><a href="#${storyId(s)}">${inline(s.title)}</a></li>`).join('')}</ul>
  </details>`
  const story = s => `<article id="${storyId(s)}">
    <h3${s.title.length > 80 ? ' class="long"' : ''}><a href="${local(s.path)}">${inline(s.title)}</a></h3>
    ${byline(s)}
    <p>${inline(s.body)}</p>${tags(s, local)}
  </article>`
  const firstRow = [2, 5].includes(articles.length) ? 2 : 1
  const row = (items, feature) => !items.length ? '' :
    `<div class="row cols-${items.length}${feature ? ' lead' : ''}">${items.map(story).join('')}</div>`
  return `<section class="edition" id="${editionId(id)}">
    <div class="edition-head">${heading}
      <div class="edition-tools">${overview}
        <a href="${local('/about/')}#review">Drafted with IBM Bob Shell</a>
      </div>
    </div>
    ${row(articles.slice(0, firstRow), true)}
    ${row(articles.slice(firstRow), false)}
    ${related(articles)}
  </section>`
}

function editions(page, stories, local) {
  const archive = page.type === 'archive'
  const filtered = page.type === 'topic' ? stories.filter(s => s.tags.includes(page.topic)) : stories
  const groups = Object.values(Object.groupBy(filtered, s => s.edition))
  const heading = page.type === 'home'
    ? `<h1 class="sr">${publication}</h1>`
    : `<h1 class="title">${archive ? 'Archive' : escape(page.topic)}</h1>`
  if (!groups.length) {
    const message = page.type === 'topic'
      ? `There are no ${escape(page.topic)} briefs yet. <a href="${local('/')}">See the latest edition</a>.`
      : `The first edition is in preparation. Follow the <a href="${local('/rss.xml')}">RSS feed</a> for new briefs.`
    return `${heading}<div class="prose empty"><h2>${page.type === 'home' ? 'Java, the JVM and applied AI' : 'No briefs yet'}</h2>
      <p>${message}</p><p><a href="${local('/sources/')}">Browse our sources</a></p></div>`
  }
  const visible = page.type === 'home' ? groups.slice(0, 6) : groups
  const news = visible.map((items, i) => edition(items, local, archive || i > 0)).join('\n')
  return `${heading}${news}${archive ? '' : `<a class="end-link" href="${local('/archive/')}">Browse the archive ${icon('arrow')}</a>`}`
}

function detail(s, local) {
  return `<article class="detail">
    <h1>${inline(s.title)}</h1>
    ${byline(s)}
    <div class="body"><!--BODY--></div>
    ${tags(s, local)}
    <p class="credit">By ${publication} · <a href="${local('/about/')}#review">Drafted with IBM Bob Shell</a></p>
    ${related([s])}
    <a class="dateline" href="${local('/archive/')}#${editionId(s.edition)}">${editionLabel(s.edition)}<strong>View edition ${icon('arrow')}</strong></a>
  </article>`
}

const publicationNames = {
  'quarkus.io': 'Quarkus',
  'docs.langchain4j.dev': 'LangChain4j',
  'inside.java': 'Inside Java',
  'foojay.io': 'Foojay',
  'blog.modelcontextprotocol.io': 'Model Context Protocol',
  'www.jvm-weekly.com': 'JVM Weekly',
  'javabulletin.substack.com': 'Engineering With Java',
  'artificialcode.substack.com': 'Artificial Code',
  'www.gorkem-ercan.com': 'The Software Maker',
  'generativeprogrammer.com': 'The Generative Programmer',
  'www.decodingai.com': 'Decoding AI Magazine',
  'adamtornhill.substack.com': 'Code for Humans and Machines',
  'wonderingaboutai.substack.com': 'Wondering About AI',
  'www.the-main-thread.com': 'The Main Thread',
  'hn.algolia.com': 'Hacker News',
  'news.ycombinator.com': 'Hacker News'
}

function directory(sources, local) {
  const kinds = { feed: 'Project and community feeds', substack: 'Substack publications', hn: 'Discovery', related: 'Related reading' }
  const listings = Object.entries(kinds).map(([kind, heading]) => {
    const rows = sources.filter(s => s.kind === kind && s.enabled !== false).map(s => {
      const host = new URL(s.url).hostname
      const label = s.publisher || publicationNames[host] || host.replace(/^www\./, '')
      return `<li>${external(s.url, label)}<span>${escape(host)}</span></li>`
    })
    return rows.length ? `<section><h2>${heading}</h2><ul>${rows.join('')}</ul></section>` : ''
  })
  return `<div class="directory"><h1 class="title">Sources</h1>
    <p>We check these sources twice a day. Each brief links to the original publisher.
      <a href="${local('/about/')}">How we select stories</a></p>
    ${listings.join('')}</div>`
}

const aboutTitle = 'How a story makes the morning edition'

function about(local) {
  const code = 'https://github.com/myfear/the-main-thread-news/blob/72f789fcdff68e774551977b7e4d29477ea41bd0/'
  const snippet = source => `<pre><code>${escape(source)}</code></pre>`
  return `<article class="prose">
    <h1 class="title">${aboutTitle}</h1>
    <p>In one of the ${external(code + 'tests/edition.test.mjs#L12-L15', 'tests for The Main Thread News')} you’ll find a brief with the headline “Quarkus adds a new test mode”.</p>
    <p>Change it to “Quarkus removes a test mode”. Leave the source article and the rest of the brief alone. All five tests in the file pass either way.</p>
    <p>Before you go looking for that test mode, the article and the brief are both test data. The test checks that we can save an edition to disk. But the function that accepts either headline also checks the briefs you read here.</p>
    <p id="review">Once IBM Bob Shell has drafted the briefs, the morning edition can go out without anyone approving each story.</p>
    <p>So how much of a morning edition can I check with code? And where does Quarkus come in if a Node.js program puts the edition together?</p>
    <p>Have a look at what the ${external(code + 'scripts/newsroom.mjs#L41-L61', 'morning job')} leaves behind. Each brief gets a Markdown file in <code>editions/</code>. The build uses it to prepare a page for Quarkus Roq. The next morning, Node.js reads the same file to find out what you’ve already seen.</p>

    <img class="newsroom" src="${local('/newsroom.svg')}" width="520" height="414"
      alt="GitHub Actions starts Node.js, which ranks feeds and Hacker News links. IBM Bob Shell drafts up to five briefs from at most 15 stories. Node.js checks the drafts against the original candidates and saves Markdown. Quarkus Roq builds the site for GitHub Pages. Saved fingerprints feed the next ranking.">

    <h2>Two mornings and a late feed</h2>
    <p>Twice a day, GitHub Actions runs <code>node scripts/newsroom.mjs</code> with Node.js 24. The cutoff for the Berlin edition is 7:13 a.m. The Pacific edition closes at 7:17 a.m. in Los Angeles. If the runner starts ten minutes late, ${external(code + 'scripts/slots.mjs#L7-L29', 'slots.mjs')} picks the most recent cutoff that’s already passed. An edition called <code>2026-03-07-berlin</code> therefore ends at 06:13 UTC, whenever the job actually starts that morning.</p>
    <p>Say a project publishes a release announcement at 7:10 in Berlin. At 7:13 the feed doesn’t have it. At 7:20 it does, with a publication time of 7:10. If the Pacific edition picked up only entries dated after the Berlin cutoff, it would miss the announcement, too.</p>
    <p>So each run starts looking twelve hours before the previous cutoff. The ${external(code + 'scripts/collect.mjs#L95-L196', 'collector')} reads the <a href="${local('/sources/')}">RSS and Atom feeds</a> with <code>fast-xml-parser</code> and queries the Hacker News (HN) search API by submission time. Both use the same interval. An item dated exactly at the start is out. One dated exactly at the cutoff is in.</p>
    <p>That overlap brings back quite a few stories you’ve already read. Early in <code>run()</code>, two checks take care of two different kinds of repetition.</p>
    ${snippet(`if (existsSync(join(root, id)))
  return console.log(id, 'already generated')
const history = readStories(root).map(s => s.fingerprint)`)}
    <p>If there’s already a directory for this edition, a retry ends right there. For a new edition, <code>readStories()</code> parses the YAML at the top of each brief. Its fingerprint includes a hash of the URL after stripping tracking parameters and a separate hash based on the feed entry’s identifier. The publisher can change the headline and the next run will recognize the entry by its ID.</p>

    <h2>How many stories is one release?</h2>
    <p>That ID won’t help when a newsletter picks up the release. Take the first two entries in the ${external(code + 'tests/rank.test.mjs#L99-L109', 'test with four Quarkus headlines')}. “Quarkus 3.40.1 released with performance improvements” comes from a project feed. “Java roundup – Quarkus 3.40.1 now available” comes from Substack and points to a different URL.</p>
    <p>Both headlines announce a release, so the program builds the same key for each, <code>quarkus:3.40.1</code>. If the dates are no more than seven days apart, it keeps the project feed’s entry. “Migrating services to Quarkus 3.40.1” mentions the same version without announcing it. The guide gets through, as does the announcement for 3.40.2. That leaves three stories.</p>
    <p>The ${external(code + 'config/topics.yml', 'topic rules')} give Java, the JVM, Quarkus and LangChain4j priority. They also pick up coding agents, MCP and agent skills across programming languages. “Skills” on its own could just as easily turn up in a job description, so the program looks for context like “Codex” in the headline or the first 650 characters of text.</p>
    <p>A Quarkus match in the headline contributes five points. Move the only mention into the opening paragraph and it contributes 3.25. The ${external(code + 'scripts/rank.mjs#L111-L119', 'scoring function')} applies the publisher’s weight and adds a freshness bonus that halves every 36 hours. Even a very popular Hacker News submission gets at most one extra point.</p>
    <p>If you look at ${external(code + 'scripts/newsroom.mjs#L19-L24', 'shortlist()')}, you’ll see two calls to <code>rank()</code>. A Hacker News submission starts out with a title and a link. Fetching every page just to find out whether it mentions Java would be a fairly expensive way of reading Hacker News.</p>
    <p>The first pass gets us down to at most 15 candidates. The program fetches missing text in batches of four. Cheerio strips navigation, scripts and even <code>pre</code> elements from the HTML. If the only mention of a configuration property is in a code block like the one above, Bob may never see it. The second pass ranks the surviving entries with their text, after dropping detected paywalls, incomplete previews and anything shorter than 650 characters.</p>

    <h2 id="drafting">What IBM Bob Shell gets to see</h2>
    <p>With an empty shortlist the program skips Bob altogether. Otherwise ${external(code + 'scripts/bob.mjs#L30-L45', 'bob.mjs')} starts one IBM Bob Shell process for the entire shortlist. Here’s how it builds the input for that call, with the lines wrapped to fit.</p>
    ${snippet(`const input = instructions +
  JSON.stringify(items.map(({
    url, title, text, publisher,
    kind, published
  }) => ({
    id: sourceId({ url }),
    title, publisher,
    kind, published,
    evidence: text.slice(0, 5500)
  })))`)}
    <p>Notice where <code>url</code> disappears. The test uses <code>https://example.org/update</code>. Take the first ten hexadecimal digits of its SHA-256 hash and put <code>s-</code> in front. You get <code>s-b4c47e8c6f</code>. That’s the value Bob has to send back.</p>
    <p>Add <code>?utm_source=news</code> to the URL and the ID changes to <code>s-56ef07dc35</code>. The URL fingerprint in the Markdown is <code>tMR-jG8qEQCeGJaU</code> in both cases. I can use the ID to look up exactly which candidate Bob chose on this run and the fingerprint to recognize the article again tomorrow.</p>
    <p>The workflow pins IBM Bob Shell to 2.1.0. Node starts <code>bob run</code> with <code>spawnSync()</code> and passes the prompt and candidates on standard input. It sets both the working directory and <code>HOME</code> to a temporary directory, disables tools, subagents and MCP, and sets a four-minute timeout. If the author explains a limitation after the first 5,500 characters, Bob can’t go back and look it up.</p>
    <p>The ${external(code + 'prompts/bob-news-editor.md', 'editorial prompt')} asks Bob to choose up to five stories, including at most two found through Hacker News. Each brief should tell you what changed and where it affects your code. If an API is in preview, say so. If somebody measured a speedup, tell me who ran the benchmark.</p>
    <p>There are two JSON documents to parse. The first is Bob Shell’s report on the run. The program checks for success, zero tool calls and a reported cost of at most one Bobcoin. Inside <code>last_message</code> is the second document with the <code>briefs</code> array. Each entry has exactly four fields, <code>id</code>, <code>title</code>, <code>body</code> and <code>proof</code>. The body is one English paragraph of 45 to 80 words.</p>
    <p>Try adding a fifth field called <code>url</code>. Even if you supply the correct URL, <code>select()</code> throws <code>Bad brief schema</code>. It already has the original candidates in memory. It looks up the ID and gets the link, publisher, date and tags from there. When you see “On Hacker News” next to a date, that’s when somebody submitted the link. The article itself can be considerably older.</p>

    <h2>Why “adds” and “removes” both pass</h2>
    <p>In our fictitious Quarkus announcement the sentence “Published evidence describes Quarkus test runner configuration terminal output” appears 22 times. That’s the entire article.</p>
    <p>The prompt asks for six to ten consecutive words that support the claim. The test puts the first seven in <code>proof</code>. Look at what the ${external(code + 'scripts/validate.mjs#L43-L52', 'validator')} actually checks.</p>
    ${snippet(`const source = normalize(item.text.slice(0, 5500))
if (typeof proof !== 'string' ||
    proof.length > 220 ||
    tokens(proof).length < 5 ||
    !source.includes(normalize(proof)))
  throw Error('Missing matching evidence')`)}
    <p>Five tokens are enough to pass this check. <code>normalize()</code> lowercases the text and separates runs of letters and digits with spaces. The same seven words occur in the same order, so <code>includes()</code> returns true. The headline hasn’t entered into it.</p>
    <p>The next check requires the headline and body together to share at least four distinct words of five or more characters with the source. We have five. “Quarkus”, “runner”, “configuration”, “terminal” and “output” all match whether the headline says “adds” or “removes”.</p>
    <p>You can try this without calling Bob. With Node.js 24 or newer and the ${external(code + 'README.md#run-locally', 'project dependencies installed')}, change “Quarkus adds a new test mode” to “Quarkus removes a test mode” in <code>tests/edition.test.mjs</code>. Run <code>node --test tests/edition.test.mjs</code> from the project directory.</p>
    <p>Now put “Quarkus adds a new test mode” in <code>proof</code> and run it again. You’ll get <code>Missing matching evidence</code>. The validator can tell you whether the passage occurs in the article. It can’t tell you whether it supports the headline.</p>

    <h2>Saving the whole edition</h2>
    <p>One failed check stops the whole edition. That includes an unknown source ID, a Markdown link in the body or 14 consecutive words copied from the source into the paragraph. An empty selection is fine. The last edition stays on the front page.</p>
    <p>Once the briefs pass, the program can add one related article from The Main Thread. My own articles never compete for one of the five places. The proof has served its purpose. What comes back from <code>select()</code> for each brief is <code>{item, title, body}</code>.</p>
    <p>Suppose the first file saves just fine and the second one fails. Remember the directory check at the start of the run? If the first file went straight into the edition directory, a retry would skip the whole edition.</p>
    <p>That’s why ${external(code + 'scripts/newsroom.mjs#L26-L39', 'saveEdition()')} writes into a temporary directory under <code>editions/</code>. Only after the last file has been written does <code>renameSync(staging, join(root, id))</code> give the directory its final name. The test deliberately gives the second brief an invalid URL and checks that the directory is empty after cleanup.</p>
    <p>With the original headline the file is called <code>2026-03-07-berlin/1-quarkus-adds-a-new-test-mode.md</code> under the test’s temporary directory. The first few lines of its YAML header show where the link and the date came from.</p>
    ${snippet(`---
title: Quarkus adds a new test mode
edition: 2026-03-07-berlin
publisher: Java & Co
published: 2026-03-07T04:30:00Z
url: https://example.org/update
kind: feed`)}
    <p>The tags and fingerprint follow, then the paragraph. The source date is 04:30 UTC. RSS uses the edition’s 06:13 UTC cutoff. You can see both dates in the same story without either clock being wrong.</p>

    <h2>Where Quarkus comes in</h2>
    <p>From here on I can build the paper as often as I like without calling Bob. With Node.js 24 or newer and JDK 25, run these commands in a fresh checkout of ${external('https://github.com/myfear/the-main-thread-news', 'The Main Thread News')}.</p>
    ${snippet(`npm ci --ignore-scripts
npm run build`)}
    <p>The first step inside <code>npm run build</code> is <code>npm run prepare-site</code>. For each saved brief, ${external(code + 'scripts/site.mjs#L64-L70', 'site.mjs')} writes a second Markdown file under <code>content/briefs/</code>. It already knows how to render the masthead, navigation and source credit in HTML. It leaves a marker where the paragraph belongs and splits the HTML there. The two halves go into the generated file’s front matter as <code>prefix</code> and <code>suffix</code>.</p>
    <p>That leaves three lines in the ${external(code + 'templates/layouts/brief.html', 'Qute layout for a brief')} after its front matter.</p>
    ${snippet(`{=page.data.getString('prefix').raw}
{#insert /}
{=page.data.getString('suffix').raw}`)}
    <p>We set <code>quarkus.qute.alt-expr-syntax=true</code> in <code>application.properties</code>, hence the equals signs. The two <code>raw</code> calls insert HTML directly. That puts the responsibility for escaping a publisher’s name like <code>Java &amp; Co</code> on the Node.js side. Roq renders the Markdown in between, turning a word in backticks into a <code>&lt;code&gt;</code> element.</p>
    <p>The Maven build runs Quarkus 3.40.1.2 with Roq 2.2.1 and exports the site to <code>target/roq/</code>. Open <code>target/roq/index.html</code> to inspect the generated markup, or look in <code>target/roq/briefs/</code> for the individual pages. The example from the test lives in a temporary directory and won’t turn up in your paper.</p>
    <p>The last step, <code>npm run check-site</code>, compares each rendered paragraph with its saved text after removing the backticks. It also checks local links, search, the sitemap and RSS. The ${external(code + '.github/workflows/newsroom.yml#L57-L88', 'morning workflow')} then commits the Markdown under <code>editions/</code> and uploads only <code>target/roq/</code> to GitHub Pages. When you open a brief, your browser gets a static HTML file.</p>

    <h2>What if I have to correct the headline?</h2>
    <p>For our test story, ${external(code + 'scripts/validate.mjs#L84-L96', 'readStories()')} drops the leading <code>1-</code> and the <code>.md</code> extension from the filename and puts the edition ID in front.</p>
    ${snippet('/briefs/2026-03-07-berlin-quarkus-adds-a-new-test-mode/')}
    <p>I can correct the title and paragraph in the Markdown, keep the filename and commit the change to <code>main</code>. Then I can select <strong>Rebuild existing editions only</strong> in GitHub Actions. Bob never gets called. The old URL takes you to the correction, and the RSS item keeps the same identifier.</p>
    <p>You can follow the <a href="${local('/rss.xml')}">news by RSS</a> or ${external(newsletter + '/subscribe', 'subscribe to The Main Thread')} for the longer articles.</p>
    <p>If I’m about to change the Quarkus version in my <code>pom.xml</code>, I’d like to know whether I can try a new test mode or have to fix a build that depends on the old one. That’s the difference between “adds” and “removes”. Click the publisher’s name on the brief and you can check it in the original.</p>
  </article>`
}

function searchPanel(base, local, topics, counts) {
  const examples = topics.filter(t => counts.get(t)).slice(0, 3)
  const hint = examples.length ? 'Try ' + new Intl.ListFormat('en', { type: 'disjunction' }).format(examples) + '.' : 'No briefs yet.'
  return `<section id="search-panel" role="search" aria-label="Search news" data-base="${escape(base)}" hidden>
    <label for="query">Search all briefs</label>
    <div class="field">${icon('search')}<input id="query" type="search" maxlength="120" autocomplete="off" placeholder="Topic, publisher or keyword">
      <button id="close" aria-label="Close search">Close</button></div>
    ${topics.map(tag => {
      const count = counts.get(tag) || 0
      if (!count) return `<p data-topic="${escape(tag)}" hidden>No briefs tagged ${escape(tag)} yet.</p>`
      return `<a class="topic-match" data-topic="${escape(tag)}" href="${local(topicPath(tag))}" hidden>${escape(tag)} · ${count} ${count === 1 ? 'brief' : 'briefs'} <span>View topic</span>${icon('arrow')}</a>`
    }).join('')}
    <p id="status" role="status">${escape(hint)}</p>
    <div class="recovery" hidden><button type="button" id="retry">Try again</button><a href="${local('/archive/')}">Browse the archive</a></div>
    <ul id="results"></ul>
    <details id="partial" hidden><summary></summary><ul></ul></details>
  </section>`
}

export function topicCounts(stories) {
  const counts = new Map()
  for (const story of stories) {
    for (const tag of new Set(story.tags)) counts.set(tag, (counts.get(tag) || 0) + 1)
  }
  return counts
}

export function render({ page, stories, sources, topics, counts = topicCounts(stories), base = '/', origin = 'https://news.the-main-thread.com' }) {
  const local = path => escape(base + path.slice(1))
  const nav = (path, label) => `<a href="${local(path)}"${page.path === path ? ' aria-current="page"' : ''}>${escape(label)}</a>`
  const headings = {
    home: publication, story: page.story?.title, topic: page.topic, archive: 'Archive',
    sources: 'Sources', about: aboutTitle, 404: 'Page not found'
  }
  const title = page.type === 'home' ? publication : `${headings[page.type]} | ${publication}`
  const description = page.type === 'about'
    ? 'Follow a brief through Node.js, IBM Bob Shell, Markdown and Quarkus Roq to GitHub Pages, and see why two opposite headlines can pass the same checks.'
    : page.story?.body || 'Short technical briefs on Java, Quarkus and applied AI, with morning editions in Berlin and on the US West Coast.'
  const body = () => {
    switch (page.type) {
      case 'home': case 'archive': case 'topic': return editions(page, stories, local)
      case 'story': return detail(page.story, local)
      case 'sources': return directory(sources, local)
      case 'about': return about(local)
      case '404': return `<div class="prose"><h1 class="title">Page not found</h1><p>Try the <a href="${local('/')}">latest edition</a> or <a href="${local('/archive/')}">browse the archive</a>.</p></div>`
      default: throw Error('Unknown page type')
    }
  }
  return `<!doctype html>
<html lang="en">
<head>
  <meta charset="utf-8">
  <meta name="viewport" content="width=device-width, initial-scale=1">
  <title>${escape(title.replaceAll('`',''))}</title>
  <meta name="description" content="${escape(description.replaceAll('`',''))}">
  ${page.type === '404' ? '<meta name="robots" content="noindex">' : `<link rel="canonical" href="${escape(new URL(base + page.path.slice(1), origin).href)}">`}
  <link rel="alternate" type="application/rss+xml" title="${publication}" href="${local('/rss.xml')}">
  <link rel="icon" href="${local('/thread.svg')}" type="image/svg+xml">
  <link rel="preload" href="${local('/fonts/newsreader-normal.woff2')}" as="font" type="font/woff2" crossorigin>
  <link rel="stylesheet" href="${local('/news.css')}">
  <script type="module" src="${local('/search.js')}"></script>
</head>
<body>
  <a class="skip" href="#main">Skip to content</a>
  <header>
    <div class="tools">
      <a class="mark" href="${local('/')}" aria-label="Front page"><img src="${local('/thread.svg')}" alt="" width="34" height="31"></a>
      <nav aria-label="Publication">${nav('/archive/', 'Archive')}${nav('/sources/', 'Sources')}${nav('/about/', 'About')}</nav>
      <button id="open" aria-label="Search" aria-controls="search-panel" aria-expanded="false" hidden>${icon('search')}<span>Search</span></button>
      <a class="subscribe" href="${newsletter}/subscribe" aria-label="Subscribe to The Main Thread newsletter">Subscribe${icon('external')}</a>
    </div>
    <a class="masthead" href="${local('/')}">The Main Thread <i>News</i></a>
    <nav class="topics" aria-label="Topics">${nav('/', 'Latest')}${topics.map(tag => nav(topicPath(tag), tag)).join('')}</nav>
  </header>
  ${searchPanel(base, local, topics, counts)}
  <main id="main">${body()}</main>
  <footer>
    <a class="imprint" href="${local('/')}">The Main Thread <i>News</i></a>
    <nav aria-label="Footer">${nav('/archive/', 'Archive')}${nav('/sources/', 'Sources')}${nav('/about/', 'About')}
      <a href="${local('/rss.xml')}">${icon('rss')} RSS</a>
    </nav>
    <p>Briefs drafted with IBM Bob Shell. <a href="${local('/about/')}">Our editorial process</a></p>
    <p>Longer reads at ${external(newsletter, 'The Main Thread')}</p>
  </footer>
</body>
</html>`
}
