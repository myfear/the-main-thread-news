import assert from 'node:assert/strict'
import { test } from 'node:test'
import lunr from '../public/lunr.min.js'
import { createSearch } from '../public/brief-search.js'

function brief(slug, title, text, tags = ['Java'], publisher = 'Daily Tech') {
  return {
    url: '/briefs/2026-03-07-berlin-' + slug + '/', title, text, tags,
    publisher, edition: 'Mar 7, 2026 · Berlin morning'
  }
}

test('headlines rank above tags, publishers and body mentions, preserving display metadata', () => {
  const headline = brief('tools', 'MCP adds tool discovery', 'MCP tools now carry a version.', ['Agents'])
  const topic = brief('client', 'A new client library', 'The release supports tool calls.', ['Java', 'MCP'])
  const publisher = brief('blog', 'A new blog', 'Read about new releases.', ['Agents'], 'MCP Blog')
  const body = brief('server', 'A new server library', 'The service exposes an MCP endpoint.')
  const search = createSearch(lunr, [body, publisher, topic, headline])
  assert.deepEqual(search('mCp'), {
    matches: [headline, topic, publisher, { ...body, excerpt: body.text }], partial: []
  })
  assert.equal(body.excerpt, undefined)
})

test('publisher names match alone or alongside terms in other fields, even with missing credits', () => {
  const article = brief('runtime', 'The latest runtime', 'A new release.', ['Java'], 'Foojay')
  const other = brief('tools', 'Tool discovery', 'The release supports tool calls.', ['Agents'], 'Foojay')
  const uncredited = brief('build', 'A new build', 'The release improves startup.')
  delete uncredited.publisher
  const search = createSearch(lunr, [uncredited, other, article])
  assert.deepEqual(new Set(search('FOOJAY').matches), new Set([article, other]))
  for (const query of ['Java Foojay', 'Foojay Java', 'java fooj']) {
    const { matches, partial } = search(query)
    assert.deepEqual(matches, [article])
    assert.deepEqual(new Set(partial), new Set([other, uncredited]))
  }
})

test('all terms can span fields, and numbers are exact even at the end of a query', () => {
  const stable = brief('stable', 'A new JDK build', 'The runtime supports 25.0.4.1.')
  const early = brief('early', 'JDK 28 early access', 'The compiler now verifies classes.')
  const issue = brief('bug', 'JDK issue 250 fixed', 'More tests cover startup.')
  const search = createSearch(lunr, [early, issue, stable])
  const { matches, partial } = search('JDK 25')
  assert.deepEqual(matches, [stable])
  assert.deepEqual(new Set(partial), new Set([early, issue]))
  assert.deepEqual(search('25').matches, [{ ...stable, excerpt: stable.text }])
})

test('only the final word gets prefix matching and known topics stay exact', () => {
  const java = brief('tools', 'Java tooling', 'Extensions can publish events.', ['Quarkus'])
  const js = brief('scripts', 'JavaScript tooling', 'A QuarkusX client receives the events.', ['Agents'])
  const search = createSearch(lunr, [java, js], ['Java'])
  assert.deepEqual(search('Java').matches, [java])
  assert.deepEqual(search('Quarkus').matches, [java])
  assert.deepEqual(search('java too'), { matches: [java], partial: [js] })
  assert.deepEqual(search('jav tooling').matches, [])
  assert.deepEqual(search('missing too').matches, [])
})

test('body excerpts preserve capitalization and whole words around a prefix hit', () => {
  const text = 'The new version of the server uses an updated set of clients for LangChain4j. ' +
    'The release includes several examples that show how to configure a model in your application.'
  const doc = brief('clients', 'Updated model clients', text)
  const search = createSearch(lunr, [doc])
  assert.equal(search('langch').matches[0].excerpt,
    '… server uses an updated set of clients for LangChain4j. The release includes several examples that show how to configure a model …')
})

test('plain text queries handle Unicode, query syntax, punctuation and empty indexes', () => {
  const doc = brief('tokyo', 'Café in 東京', 'A local meetup takes place next week.')
  const search = createSearch(lunr, [doc])
  assert.deepEqual(search('+"CAFE\u0301":東京*').matches, [doc])
  for (const raw of ['', ' \t ', ':+-!*^~()🤖', '__proto__ constructor']) {
    assert.deepEqual(search(raw), { matches: [], partial: [] })
  }
  assert.deepEqual(createSearch(lunr, [])('Java'), { matches: [], partial: [] })
})
