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
const icons = {
  search: '<circle cx="10.5" cy="10.5" r="7"/><path d="m16 16 6 6"/>',
  external: '<path d="M5 19 19 5M6 5h13v13"/>',
  arrow: '<path d="M2 12h19m-8-8 8 8-8 8"/>',
  sunrise: '<path d="M1 17h22M5 21h14M3 9l2 2m14 0 2-2M7 17a5 5 0 0 1 10 0M12 3v5M7 5l1 2m9-2-1 2"/>',
  rss: '<path d="M4 4c9 0 16 7 16 16M4 11a9 9 0 0 1 9 9"/><circle cx="5" cy="19" r="1.5" fill="currentColor"/>'
}
const icon = name => `<svg class="icon ${name}" aria-hidden="true" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">${icons[name]}</svg>`

function external(url, label) {
  const target = new URL(url)
  if (target.protocol !== 'https:' || target.username || target.password) throw Error('Expected public HTTPS link')
  return `<a href="${escape(target.href)}">${escape(label)}${icon('external')}</a>`
}

function editionLabel(edition) {
  const date = edition.slice(0, 10)
  const region = edition.endsWith('-berlin') ? 'Berlin' : 'Pacific'
  return `<time datetime="${escape(date)}">${fullDate.format(new Date(date))}</time>
    <span>${icon('sunrise')}${region} morning</span>`
}

function byline(story, local) {
  return `<div class="byline">
    <span class="source">${external(story.url, story.publisher)}
      <time datetime="${escape(story.published)}">${story.kind === 'hn' ? 'On Hacker News ' : ''}${shortDate.format(new Date(story.published))}</time>
    </span>
    <span class="tags">${story.tags.map(tag => `<a href="${local(topicPath(tag))}">${escape(tag)}</a>`).join(' ')}</span>
  </div>`
}

function related(stories) {
  const link = stories.find(s => s.related)?.related
  if (!link) return ''
  return `<aside class="related"><strong>From The Main Thread</strong> ${external(link.url, link.title)}</aside>`
}

function edition(articles, local, { compact, lead }) {
  const id = articles[0].edition
  const heading = `<h2 class="dateline">${editionLabel(id)}</h2>`
  if (compact) {
    return `<section class="listing" id="${editionId(id)}">${heading}
      <ul>${articles.map(s => `<li><a href="${local(s.path)}">${inline(s.title)}</a>
        <span>${escape(s.publisher)}</span></li>`).join('')}</ul></section>`
  }

  const story = s => `<article>
    <h3${s.title.length > 80 ? ' class="long"' : ''}><a href="${local(s.path)}">${inline(s.title)}</a></h3>
    <p>${inline(s.body)}</p>${byline(s, local)}
  </article>`
  const firstRow = [2, 5].includes(articles.length) ? 2 : 1
  const row = (items, feature) => !items.length ? '' :
    `<div class="row cols-${items.length}${feature ? ' lead' : ''}">${items.map(story).join('')}</div>`
  return `<section class="edition" id="${editionId(id)}">${heading}
    ${row(articles.slice(0, firstRow), lead)}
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
  const news = visible.map((items, i) => edition(items, local, { lead: i === 0, compact: archive || i >= 6 })).join('\n')
  return `${heading}${news}${archive ? '' : `<a class="end-link" href="${local('/archive/')}">Browse the archive ${icon('arrow')}</a>`}`
}

function detail(s, local) {
  return `<article class="detail">
    <h1>${inline(s.title)}</h1>
    <p class="credit">By ${publication} · <a href="${local('/about/')}">Drafted with IBM Bob Shell</a></p>
    <div class="body"><!--BODY--></div>
    ${byline(s, local)}${related([s])}
    <a class="dateline" href="${local('/archive/')}#${editionId(s.edition)}" aria-label="Find this edition in the archive">${editionLabel(s.edition)}</a>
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

function about(local) {
  return `<article class="prose">
    <h1 class="title">About the news</h1>
    <p>What changed, and what does it mean for the code you write? The Main Thread News covers the JVM, Quarkus and practical uses of AI in software development.</p>
    <h2>Two morning editions</h2>
    <p>We check for stories in the morning in Berlin and again in the morning on the US West Coast. An edition contains up to five briefs. If nothing qualifies, the last edition stays on the front page.</p>
    <h2>How we select stories</h2>
    <p>We look for technical changes in <a href="${local('/sources/')}">project blogs, community feeds and newsletters</a>. Keyword rules give priority to Java and the JVM. We also follow agent tools, MCP and skills across languages.</p>
    <p>Hacker News helps us find original articles. Up to two of those links can make an edition. For these stories we show the date the link appeared on Hacker News. An article may be older.</p>
    <p>When a piece from The Main Thread offers useful background, it appears separately as related reading.</p>
    <h2>Where Bob comes in</h2>
    <p>IBM Bob Shell drafts English briefs from the available source text. Automated checks validate the format and attach the source link and date. Generated summaries can miss details. Follow the publisher link to check exact versions, limitations and examples.</p>
    <h2>Follow the publication</h2>
    <p>Get the briefs by <a href="${local('/rss.xml')}">RSS</a>. For longer articles, ${external(newsletter + '/subscribe', 'subscribe to The Main Thread')}.</p>
  </article>`
}

function searchPanel(base) {
  return `<section id="search-panel" role="search" aria-label="Search news" data-base="${escape(base)}" hidden>
    <label for="query">Search all briefs</label>
    <div class="field">${icon('search')}<input id="query" type="search" maxlength="120" autocomplete="off" placeholder="Search by topic or keyword">
      <button id="close" aria-label="Close search">Close</button></div>
    <p id="status" role="status"></p><ul id="results"></ul>
  </section>`
}

export function render({ page, stories, sources, topics, base = '/', origin = 'https://news.the-main-thread.com' }) {
  const local = path => escape(base + path.slice(1))
  const nav = (path, label) => `<a href="${local(path)}"${page.path === path ? ' aria-current="page"' : ''}>${escape(label)}</a>`
  const headings = {
    home: publication, story: page.story?.title, topic: page.topic, archive: 'Archive',
    sources: 'Sources', about: 'About', 404: 'Page not found'
  }
  const title = page.type === 'home' ? publication : `${headings[page.type]} | ${publication}`
  const description = page.story?.body || 'Short technical briefs on Java, Quarkus and applied AI, with morning editions in Berlin and on the US West Coast.'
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
  <script defer src="${local('/search.js')}"></script>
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
  ${searchPanel(base)}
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
