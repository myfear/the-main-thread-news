import assert from 'node:assert/strict'
import { test } from 'node:test'
import { load } from 'cheerio'
import { render, searchCredit } from '../scripts/views.mjs'

const base = '/the-main-thread-news/'
const home = { type: 'home', path: '/' }
const java = { type: 'topic', path: '/topics/java/', topic: 'Java' }
const archive = { type: 'archive', path: '/archive/' }
const pacific = '2026-03-07-pacific'
const berlin = '2026-03-07-berlin'
const topics = ['Java', 'MCP', 'Agents', 'Skills']

function brief(edition, slug, title, tags) {
  return {
    edition, title, tags, path: `/briefs/${edition}-${slug}/`,
    kind: 'feed', published: '2026-03-06T23:15:00Z', publisher: 'JVM & Co',
    url: `https://news.example/articles/${slug}/`, body: `Read the report on ${slug}.`
  }
}

const feed = {
  ...brief(pacific, 'thread-dumps', 'Thread dumps include lock details', ['Java']),
  url: 'https://foojay.io/today/thread-dumps/', publisher: 'foojay.io - Friends Of OpenJDK'
}
const discovery = {
  ...brief(pacific, 'proxy', 'A proxy for MCP clients', ['MCP', 'Agents']),
  kind: 'hn', url: 'https://tools.example/proxy/?lang=en&version=2', publisher: 'Tools & Co'
}
const stories = [
  feed, discovery,
  brief(pacific, 'java-client', 'A new Java client', ['Java', 'MCP']),
  brief(berlin, 'streams', 'Stream API updates', ['Java']),
  brief(berlin, 'gateway', 'Gateway changes', ['MCP'])
]

function view(page, items = stories, prefix = base) {
  const html = render({ page, stories: items, topics, base: prefix })
  return load(html.replace('<!--BODY-->', '<p>Rendered article body</p>'))
}

const links = selection => selection.toArray().map(el => el.attribs.href)
const permalink = story => base + story.path.slice(1)

test('Substack feed links, bylines and search use the same publication names', () => {
  const entries = [
    ['artificialcode.substack.com', 'Artificial Code'],
    ['www.gorkem-ercan.com', 'The Software Maker'],
    ['generativeprogrammer.com', 'The Generative Programmer'],
    ['www.decodingai.com', 'Decoding AI Magazine'],
    ['adamtornhill.substack.com', 'Code for Humans and Machines'],
    ['wonderingaboutai.substack.com', 'Wondering About AI']
  ]
  const sources = entries.map(([host]) => ({ kind: 'substack', url: `https://${host}/feed` }))
  const $ = load(render({ page: { type: 'sources', path: '/sources/' }, sources, stories: [], topics }))
  for (const [host, name] of entries) {
    assert.equal($(`main a[href="https://${host}/feed"]`).text(), name)
    const story = { ...feed, url: `https://${host}/p/example`, publisher: host }
    assert.equal(searchCredit(story).publisher, name)
    assert.ok(view(home, [story])('main .byline a').text().startsWith('Original at ' + name + ' — '))
  }
})

test('topic results filter each edition while search counts cover the full publication', () => {
  const $ = view(java)
  assert.deepEqual(links($('main article h3 a, main .listing li a')), stories.filter(s => s.tags.includes('Java')).map(permalink))
  assert.deepEqual($('main section').toArray().map(el => $(el).find('article').length), [2, 0])
  const summaries = $('main details:has(a[href^="#"]) summary')
  assert.equal(summaries.length, 1)
  assert.match(summaries.text(), /\b2\b/)
  for (const [topic, count] of [['Java', 3], ['MCP', 3], ['Agents', 1]]) {
    const match = $(`[role="search"] a[data-topic="${topic}"]`)
    assert.equal(match.attr('href'), base + 'topics/' + topic.toLowerCase() + '/')
    assert.match(match.text(), new RegExp(`\\b${count}\\b`))
  }
  const empty = $('[role="search"] [data-topic="Skills"]')
  assert.equal(empty.is('a'), false)
  assert.equal(empty.text(), 'No briefs tagged Skills yet.')
})

test('the newest edition stays in full, with five earlier editions on the front page', () => {
  const older = Array.from({ length: 5 }, (_, i) =>
    brief(`2026-03-0${6 - i}-berlin`, 'build', 'Build ' + i, ['Java']))
  const all = [...stories, ...older]
  const $ = view(home, all)
  assert.equal($('main .edition').length, 1)
  assert.deepEqual(links($('main h3 a')), stories.slice(0, 3).map(permalink))
  assert.equal($('main .listing').length, 5)
  assert.deepEqual(links($('main .listing li a')), all.slice(3, -1).map(permalink))
  assert.equal($('main .listing li span').first().text(), 'JVM & Co')
  assert.ok(!$('main').text().includes(stories[3].body))
  assert.equal(view(java, all)('main .listing').length, 6)
  assert.equal(view(archive, all)('main .listing').length, 7)
  assert.equal(view(home, [feed])('main .listing, main details').length, 0)
  assert.equal(view(home, [])('main section').length, 0)
  const filtered = view(java, [discovery, stories[3]])
  assert.equal(filtered('main h3 a').attr('href'), permalink(stories[3]))
})

test('edition shortcuts land on unique inline stories and survive topic filtering', () => {
  const shortcuts = new Map()
  for (const page of [home, java]) {
    const $ = view(page)
    const jumps = $('main details a[href^="#"]')
    assert.equal(jumps.length, page === home ? 3 : 2)
    for (const jump of jumps) {
      const fragment = $(jump).attr('href')
      assert.match(fragment, /^#[a-z0-9-]+$/)
      const target = $(`[id="${fragment.slice(1)}"]`)
      assert.equal(target.length, 1)
      assert.equal(target.closest('section')[0], $(jump).closest('section')[0])
      const headline = target.find('h3 a')
      assert.equal(headline.text(), $(jump).text())
      const url = headline.attr('href')
      if (page === home) shortcuts.set(url, fragment)
      else assert.equal(fragment, shortcuts.get(url))
    }
  }
  assert.deepEqual([...shortcuts.keys()], stories.slice(0, 3).map(permalink))
})

test('original links identify the brief even when a publisher appears twice', () => {
  const second = { ...stories[2], url: 'https://foojay.io/today/client/', title: 'Using `List<String>`' }
  const $ = view(home, [feed, second])
  const originals = $('main .byline a')
  assert.deepEqual(links(originals), [feed.url, second.url])
  assert.deepEqual(originals.toArray().map(el => $(el).text()), [
    'Original at Foojay — ' + feed.title, 'Original at Foojay — Using List<String>'
  ])
  for (const link of originals) assert.equal($(link).clone().find('.sr').remove().end().text(), 'Original at Foojay')
})

test('publisher and source date precede the summary on editions and permanent pages', () => {
  for (const story of [feed, discovery]) {
    for (const page of [home, { type: 'story', story, path: story.path }]) {
      const $ = view(page, [story])
      const article = $('main article')
      const source = article.find(`a[href="${story.url}"]`)
      assert.equal(source.length, 1)
      assert.match(source.text(), story === feed ? /Foojay/ : /Tools & Co/)
      const date = article.find(`time[datetime="${story.published}"]`)
      assert.match(date.text(), /Mar 6, 2026/)
      if (story.kind === 'hn') assert.match(date.text(), /Hacker News/)
      else assert.doesNotMatch(date.text(), /Hacker News/)
      const text = article.text()
      const body = text.indexOf(page === home ? story.body : 'Rendered article body')
      assert.equal(article.find('h1, h3').first().text(), story.title)
      assert.ok(text.indexOf(story.title) < text.indexOf(source.text()))
      assert.ok(text.indexOf(source.text()) < body && text.indexOf(date.text()) < body)
      assert.match($('main time[datetime="2026-03-07"]').text(), /March 7, 2026/)
    }
  }
})

test('local navigation respects both root and project deployments', () => {
  for (const prefix of ['/', base]) {
    const $ = view(java, stories, prefix)
    assert.equal($('header [aria-current="page"]').attr('href'), prefix + 'topics/java/')
    assert.equal($('[role="search"]').attr('data-base'), prefix)
    assert.ok(links($('[role="search"] a')).includes(prefix + 'archive/'))
    assert.ok(links($('main article a')).includes(prefix + 'topics/mcp/'))
    assert.equal($('main article h3 a').first().attr('href'), prefix + feed.path.slice(1))
    const about = view({ type: 'about', path: '/about/' }, stories, prefix)
    for (const page of [home, java, { type: 'story', story: feed, path: feed.path }]) {
      const doc = view(page, stories, prefix)
      const draftLink = doc(`main a[href^="${prefix}about/#"]`)
      assert.equal(draftLink.length, 1)
      const disclosure = about('#' + draftLink.attr('href').split('#')[1])
      assert.match(disclosure.text(), /without anyone approving each story/)
    }
  }
})

test('headlines, inline code and publisher names remain text when they contain markup', () => {
  const story = {
    ...discovery, title: 'Using <em> & "quotes"', publisher: 'A & B <strong>Press</strong>',
    body: 'Render `List<String>` & <b>tags</b> literally.'
  }
  const $ = view(home, [story, feed])
  assert.equal($('main h3 a').first().text(), story.title)
  assert.equal($('main details a').first().text(), story.title)
  assert.equal($('main article code').text(), 'List<String>')
  assert.equal($('main article p').first().text(), story.body.replaceAll('`', ''))
  assert.ok($('main article').first().text().includes(story.publisher))
})

test('archive groups compact permalink rows by edition and detail links select the right group', () => {
  const $ = view(archive)
  assert.equal($('main article, main details').length, 0)
  assert.equal($('main section').length, 2)
  assert.match($('main li').first().text(), /Foojay/)
  for (const story of stories) {
    const detail = view({ type: 'story', story, path: story.path })
    const url = detail(`main a[href^="${base}archive/#"]`).attr('href')
    const group = $('#' + url.split('#')[1])
    assert.match(group.find('h2').text(), story.edition === pacific ? /Pacific/ : /Berlin/)
    assert.deepEqual(links(group.find('li a')), stories.filter(s => s.edition === story.edition).map(permalink))
    assert.ok(!group.text().includes(story.body))
  }
})
