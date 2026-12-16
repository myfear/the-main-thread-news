import assert from 'node:assert/strict'
import { readFileSync } from 'node:fs'
import { test } from 'node:test'
import { load } from 'cheerio'
import { XMLValidator } from 'fast-xml-parser'
import { fingerprint, topics } from '../scripts/rank.mjs'
import { sourceId } from '../scripts/validate.mjs'
import { render } from '../scripts/views.mjs'

function article(base = '/') {
  const page = { type: 'about', path: '/about/' }
  return load(render({ page, base, topics, stories: [] }))('main article')
}

test('the newsroom diagram resolves at both site roots before the first edition', () => {
  for (const base of ['/', '/the-main-thread-news/']) {
    const diagram = article(base).find('img')
    assert.equal(diagram.length, 1)
    assert.equal(diagram.attr('src'), base + 'newsroom.svg')
    assert.match(diagram.attr('alt'), /IBM Bob Shell/)
    const asset = new URL('../public/' + diagram.attr('src').slice(base.length), import.meta.url)
    assert.equal(XMLValidator.validate(readFileSync(asset, 'utf8')), true)
  }
})

test('the article shows the actual source IDs, shared URL fingerprint and Qute layout', () => {
  const item = { url: 'https://example.org/update', title: 'Quarkus & JVM development', published: '2026-03-07T04:30:00Z' }
  const tracked = { ...item, url: item.url + '?utm_source=news' }
  const text = article().text()
  assert.notEqual(sourceId(item), sourceId(tracked))
  assert.equal(fingerprint(item).url, fingerprint(tracked).url)
  for (const value of [sourceId(item), sourceId(tracked), fingerprint(item).url]) {
    assert.ok(text.includes(value), 'Missing example value ' + value)
  }
  const layout = readFileSync(new URL('../templates/layouts/brief.html', import.meta.url), 'utf8')
  assert.ok(text.includes(layout.split('---\n').at(-1).trim()))
})
