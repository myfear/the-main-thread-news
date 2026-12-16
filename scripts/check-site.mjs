import assert from 'node:assert/strict'
import { existsSync, readFileSync, readdirSync } from 'node:fs'
import { join } from 'node:path'
import { load } from 'cheerio'
import { XMLParser, XMLValidator } from 'fast-xml-parser'
import { base, origin, storiesForBuild } from './site.mjs'
import { searchCredit } from './views.mjs'

const root = 'target/roq'
const read = file => readFileSync(join(root,file),'utf8')
const home = origin + base
const stories = storiesForBuild()
const index = JSON.parse(read('search-index.json'))
const indexed = new Map(Object.values(index).map(row=>[new URL(row.url).pathname,row]))
const credits = JSON.parse(read('search-meta.json'))
assert.equal(Object.keys(credits).length,stories.length)
const xml = file => {
  const raw = read(file)
  assert.equal(XMLValidator.validate(raw),true,'Invalid ' + file)
  return new XMLParser({parseTagValue:false}).parse(raw)
}
const locations = new Set([xml('sitemap.xml').urlset.url].flat().map(x=>x.loc))
assert(locations.has(home),'Expected root in sitemap: ' + home)
const channel = xml('rss.xml').rss.channel
assert.equal(channel.link,home)
const entries = [channel.item ?? []].flat()
assert.equal(entries.length,Math.min(40,stories.length))
const front = load(read('index.html'))
const visible = Object.entries(Object.groupBy(stories, s => s.edition)).slice(0, 6)
assert.equal(front('main section').length, visible.length)
for (const [i, [edition, items]] of visible.entries()) {
  const group = front('main section').eq(i)
  assert.equal(group.attr('id'), 'edition-' + edition)
  assert.equal(group.find('article').length, i === 0 ? items.length : 0)
  const links = group.find(i === 0 ? 'h3 a' : 'li a')
  assert.deepEqual(links.toArray().map(el => el.attribs.href), items.map(s => base + s.path.slice(1)))
}
for (const [i,story] of stories.entries()) {
  const path = story.path.slice(1)
  assert(locations.has(home + path),'Missing permalink in sitemap')
  assert(indexed.has(base + path),'Missing brief in search index')
  assert.deepEqual(indexed.get(base + path).tags,story.tags)
  assert.deepEqual(credits[story.path],searchCredit(story))
  assert.equal(load(read(path+'index.html'))('article .body p').text().trim(),story.body.replaceAll('`',''))
  if (i<40) assert.equal(entries[i].link,home+path)
}
const pages = readdirSync(root,{recursive:true}).filter(p=>p.endsWith('.html'))
for (const file of pages) {
  const $ = load(read(file))
  assert.equal($('h1').length,1,'Missing or duplicate heading in '+file)
  assert.equal($('script:not([src]), iframe, object, embed, [onload], [onclick]').length,0)
  for (const el of $('[src], [href]')) {
    const link = $(el).attr('href') || $(el).attr('src')
    const url = new URL(link,home + file)
    if (url.origin !== origin) {
      assert.equal(url.protocol,'https:')
      continue
    }
    assert(url.pathname.startsWith(base),'Path escapes Pages prefix: '+link)
    const target = url.pathname.slice(base.length) + (url.pathname.endsWith('/')?'index.html':'')
    assert(existsSync(join(root,target)), 'Missing '+link+' referenced from '+file)
  }
}
assert(existsSync(join(root,'lunr.min.js')))
assert(existsSync(join(root,'brief-search.js')))
assert.equal(pages.filter(p=>p.startsWith('briefs/')).length,stories.length,'Stale brief output')
console.log('Verified',pages.length,'pages including',stories.length,'briefs, RSS, internal links, search and sitemap')
