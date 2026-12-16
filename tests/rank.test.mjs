import test from 'node:test';
import assert from 'node:assert/strict';
import {fingerprint, rank, relatedFor, topics} from '../scripts/rank.mjs';

const until = '2026-03-26T14:00:00Z';
const story = (title, overrides = {}) => ({
  kind: 'feed', publisher: 'Example', title, url: 'https://example.com/' + encodeURIComponent(title),
  text: '', published: '2026-03-26T13:00:00Z', ...overrides
});
const shortlist = (...items) => rank(items, [], until);

test('topics match whole words and contextual phrases across punctuation and case', () => {
  assert.deepEqual(topics, ['Java', 'Quarkus', 'LangChain4j', 'Agents', 'MCP', 'Skills']);
  for (const [title, tags] of [
    ['JDK28 changes', ['Java']],
    ['Jakarta EE and GraalVM', ['Java']],
    ['Spring AI adds tool calling', ['Java']],
    ['OpenJDK ships JEP 999', ['Java']],
    ['SmallRye with Java and LangChain4j', ['Java', 'Quarkus', 'LangChain4j']],
    ['Model Context Protocol', ['MCP']],
    ['An MCP gateway for coding agents', ['Agents', 'MCP']],
    ['A2A for LLM orchestration', ['Agents']],
    ['SKILL.md validation for agent harnesses', ['Agents', 'Skills']],
    ['IBM Bob and agentic workflows', ['Agents']],
  ]) {
    assert.deepEqual(shortlist(story(title))[0]?.tags, tags, title);
  }
  assert.deepEqual(shortlist(story('A new release', {text: 'This fixes a Quarkus crash.'}))[0].tags, ['Quarkus']);
});

test('filter noisy references, paywalls, podcasts, future posts and related-only domains', () => {
  const noise = [
    'Advanced JavaScript skills', 'Java-Script debates', 'Teaching job skills',
    'Travel agents and insurance agents', 'MCP marketing conference', 'Island of Java',
    'Sponsored by Java', 'Hiring a Quarkus engineer', 'JDK podcast', 'Coupon for IBM Bob',
    'Free JavaFX giveaway', 'A trip through the Java Sea'
  ].map(title => story(title, {kind: 'hn', points: 999}));
  assert.deepEqual(shortlist(...noise,
    story('Java', {url: 'http://example.org/thread'}),
    story('Java', {url: 'https://name:secret@example.com/insecure'}),
    story('Quarkus', {paywall: true}),
    story('Java', {podcast: true}),
    story('JVM', {kind: 'related'}),
    story('JVM', {kind: 'hn', url: 'https://www.the-main-thread.com/p/some-story'}),
    story('JDK', {kind: 'hn', url: 'https://the-main-thread.com/p/another'}),
    story('Java', {published: '2026-03-26T14:00:01Z'}),
    story('JDK', {published: 'invalid'})), []);
  assert.equal(shortlist(story('JVM', {kind: 'hn', partial: true})).length, 1);
});

test('ranking favors Java, uses bounded engagement and recency, respects weighting and limits', () => {
  const java = story('Project Loom');
  const popular = story('MCP clients', {kind: 'hn', points: 12345});
  const old = story('OpenJDK internals', {published: '2026-03-24T05:10:00Z'});
  const recent = story('Coding agents', {kind: 'hn', points: 5});
  const ranked = shortlist(recent, old, popular, java);
  assert.deepEqual(ranked.map(i => i.title), [java.title, old.title, popular.title, recent.title]);
  assert.equal(shortlist(java, {...popular, weight: 2})[0].title, popular.title);
  const items = Array.from({length: 50}, (_, i) => story('Quarkus tips ' + i));
  assert.equal(shortlist(...items).length, 15);
  assert.deepEqual(shortlist(...items), shortlist(...items.reverse()));
  assert.throws(() => rank(items, [], 'invalid'), /edition date/);
});

test('pick original publisher over popular HN link, preserve significant query parameters', () => {
  const original = story('JDK internals', {url: 'https://example.com/path?a=1&b=2'});
  const hn = story('New Java release', {
    kind: 'hn', points: 1000, url: 'https://www.example.com/path/?b=2&utm_campaign=hello&a=1#heading'
  });
  const distinct = story('JVM bytecode', {url: 'https://example.com/path?a=1&b=3'});
  assert.deepEqual(shortlist(hn, original, distinct).map(i => i.url).sort(), [original.url, distinct.url]);
  const history = [fingerprint(original)];
  assert.deepEqual(rank([hn], history, until), []);
});

test('a burst of popular Hacker News links leaves room for direct sources', () => {
  const hn = Array.from({length: 30}, (_, i) =>
    story('New Java API for MCP agents ' + i, {kind: 'hn', points: 999}));
  const direct = Array.from({length: 5}, (_, i) => story('MCP clients ' + i));
  const ranked = shortlist(...hn, ...direct);
  assert.equal(ranked.length, 15);
  assert.equal(ranked.filter(i => i.kind === 'feed').length, 5);
  assert.equal(ranked.filter(i => i.kind === 'hn').length, 10);
});

test('fingerprints recognize a stable source GUID and reworded headlines without storing copy', () => {
  const item = story('Inside the Quarkus scheduler and virtual threads', {
    id: 'secret-guid', text: 'Article excerpt '.repeat(60)
  });
  const history = [fingerprint(item)];
  assert.doesNotMatch(JSON.stringify(history), /example.com|secret-guid|Quarkus|Article excerpt/);
  const renamed = story('An update for Java developers', {id: item.id});
  const mirror = story('Inside Quarkus scheduler with virtual threads', {url: 'https://other.example/jvm'});
  assert.deepEqual(rank([renamed, mirror], history, until), []);
  const unrelated = {...renamed, url: 'https://another.example/abc'};
  assert.equal(rank([unrelated], history, until).length, 1);
});

test('cluster multilingual issues and release coverage, retain distinct versions and follow-ups', () => {
  const issue = (title, id) => story(title, {kind: 'substack', id, url: 'https://www.jvm-weekly.com/p/' + id});
  assert.equal(shortlist(issue('Co nowego w JDK 28?', 'pl'), issue('Changes coming to JDK 28', 'en')).length, 1);
  const release = story('Quarkus 3.40.1 released with performance improvements');
  const recap = story('Java roundup – Quarkus 3.40.1 now available', {kind: 'substack'});
  const guide = story('Migrating services to Quarkus 3.40.1');
  const next = story('Quarkus 3.40.2 released with performance improvements');
  assert.deepEqual(shortlist(recap, release, guide, next).map(i => i.title).sort(),
    [release.title, guide.title, next.title].sort());
  assert.deepEqual(rank([recap], [fingerprint(release)], until), []);
});

test('select at most one related article, requiring more than a generic Java match', () => {
  const selected = shortlist(story('Java memory diagnostics'), story('Quarkus MCP server support'));
  const related = (title, overrides = {}) => story(title, {kind: 'related', ...overrides});
  const generic = related('Java testing basics');
  const useful = related('Debugging a Quarkus MCP server');
  const future = related('Quarkus MCP server support tutorial', {published: '2026-04-04T00:00:00Z'});
  assert.equal(relatedFor(selected, [generic, future], until), null);
  const match = relatedFor(selected, [generic, useful, future], until);
  assert.equal(match.url, useful.url);
  assert.equal(match.matchedStoryUrl, selected.find(s => s.title.includes('Quarkus')).url);
  assert.equal(relatedFor([], [useful], until), null);
});

test('related reading needs shared tags and two useful headline terms, one specific', () => {
  const selected = shortlist(story('Java memory diagnostics for coding agents'), story('Quarkus MCP server support'));
  const related = title => story(title, {kind: 'related'});
  assert.equal(relatedFor(selected, [related('Quarkus and databases')], until), null);
  assert.equal(relatedFor(selected, [related('Coding agents on the Java desktop')], until), null);
  assert.equal(relatedFor(selected, [related('Memory diagnostics in LangChain4j')], until), null);
  const useful = related('Java memory allocation');
  assert.equal(relatedFor(selected, [useful], until)?.url, useful.url);
});
