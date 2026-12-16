import assert from 'node:assert/strict';
import test from 'node:test';
import { Readable } from 'node:stream';
import { parse } from 'yaml';
import { collect, enrich, hackerNews, parseFeed, sources } from '../scripts/collect.mjs';
import { download, publicAddress, publicUrl } from '../scripts/fetch.mjs';

const since = '2026-12-10T00:00:00Z', until = '2026-12-11T00:00:00Z';
const lo = Date.parse(since), hi = Date.parse(until);
const source = { kind: 'substack', url: 'https://letters.example/feed' };
const rss = items => '<rss version="2.0"><channel><title>Letters &amp; Notes</title>' + items + '</channel></rss>';
function item(url = '/p/story', body = 'Short description', extra = '', date = until) {
  return '<item><title><![CDATA[Java &amp; JVM <script>bad</script>]]></title><link>' + url + '</link>' +
    '<pubDate>' + date + '</pubDate><content:encoded><![CDATA[' + body + ']]></content:encoded>' + extra + '</item>';
}
const full = '<p>Java virtual threads and server throughput. </p>'.repeat(22);

test('one-line and detailed Substack entries work alongside custom domains, Atom and disabled feeds', () => {
  const config = parse([
    'feeds:', '  - https://inside.java/feed.xml', 'substack:',
    '  - https://a.substack.com/',
    '  - https://letters.example/feed/',
    '  - url: https://b.example',
    '    include: [JVM]', '    exclude: [jobs]', '    weight: 1.4',
    '  - url: https://disabled.example',
    '    enabled: false'
  ].join('\n'));
  const all = sources(config);
  assert.deepEqual(all.map(s => s.url), [
    'https://inside.java/feed.xml', 'https://a.substack.com/feed', 'https://letters.example/feed', 'https://b.example/feed'
  ]);
  assert.equal(parseFeed(rss(item()), all[3], lo, hi).items[0].weight, 1.4);
  assert.equal(parseFeed(rss(item('/p/story', 'JVM jobs')), all[3], lo, hi).items.length, 0);
  assert.throws(() => sources({ substack: ['https://a.example', 'https://a.example/feed'] }), /Duplicate/);
  assert.throws(() => sources({ substack: ['https://a.example/p/post'] }), /homepage/);
  assert.throws(() => sources({ feeds: [{ url: source.url, include: 'JVM' }] }), /lists/);
  assert.throws(() => sources({ substack: ['https://www.the-main-thread.com'] }), /related/);
  assert.throws(() => sources({ feed: [source.url] }), /settings/);
});

test('rejects credentials, insecure redirects and private addresses, including mapped IP literals', async () => {
  for (const raw of ['http://letters.example', 'https://u:pw@letters.example', 'https://letters.example:8080',
    'https://localhost./', 'https://0177.1/', 'https://[::1]', 'https://[::ffff:10.0.0.1]',
    'https://169.254.169.254/', 'https://0xC0A80001/', 'https://test.internal/']) {
    assert.throws(() => publicUrl(raw), /HTTPS/);
  }
  assert.equal(publicAddress('fc00::1'), false);
  assert.equal(publicAddress('100.64.10.1'), false);
  assert.equal(publicAddress('2606:4700:3030::6815:1759'), true);
  assert.equal(publicAddress('8.8.8.8'), true);
  const redirect = location => Object.assign(Readable.from([]), { statusCode: 302, headers: { location } });
  await assert.rejects(download(source.url, { requestFn: () => redirect('https://10.2.3.4') }), /HTTPS/);
  await assert.rejects(download(source.url, { requestFn: () => redirect('/loop') }), /redirects/);
  await assert.rejects(download(source.url, {
    limit: 3,
    requestFn: () => Object.assign(Readable.from([Buffer.from('ab'), Buffer.from('cd')]), { statusCode: 200, headers: {} })
  }), /large/);
});

test('RSS sanitizes CDATA, rejects entities and bad links, bounds dates, skips audio and deduplicates GUIDs', () => {
  const guid = '<guid isPermaLink="false">007</guid>';
  const content = '<script>Injected</script><p style="display: none">Invisible</p><p>JVM &amp; Java</p>' + full;
  const xml = rss(item('/p/story', content, guid) + item('/p/copy', full, guid) +
    item('/p/audio', full, '<enclosure type="audio/mpeg"/>') + item('http://public.example/p/bad') +
    item('/p/new', full, '', '2026-12-12') + item('/p/boundary', full, '', since));
  const result = parseFeed(xml, source, lo, hi);
  assert.equal(result.count, 6);
  assert.equal(result.publisher, 'Letters & Notes');
  assert.equal(result.items.length, 1);
  const [story] = result.items;
  assert.equal(story.url, 'https://letters.example/p/story');
  assert.equal(story.title, 'Java & JVM');
  assert.match(story.text, /^JVM & Java Java virtual/);
  assert.equal(story.partial, false);
  assert.throws(() => parseFeed('<!DOCTYPE rss SYSTEM "x">' + xml, source, lo, hi), /Unsafe/);
  assert.throws(() => parseFeed('<rss><channel>', source, lo, hi), /Invalid XML/);
});

test('Atom prefers the HTML alternate over the self link and uses published before updated', () => {
  const xml = '<feed xmlns="http://www.w3.org/2005/Atom"><title>Java</title><entry>' +
    '<title>JDK 28</title><id>urn:abc</id><link rel="self" href="/feed"/>' +
    '<link rel="alternate" href="/post"/><published>' + until + '</published><updated>2027-01-01</updated>' +
    '<summary type="html">&lt;p&gt;Short story&lt;/p&gt;</summary></entry></feed>';
  const [story] = parseFeed(xml, { ...source, kind: 'feed' }, lo, hi).items;
  assert.equal(story.text, 'Short story');
  assert.equal(story.partial, true);
  assert.equal(story.url, 'https://letters.example/post');
});

test('only an accessible article can upgrade an excerpt and paid content never becomes evidence', async () => {
  const [story] = parseFeed(rss(item('/p/story', full + '<a href="/p/story">Read more</a>')), source, lo, hi).items;
  assert.equal(story.partial, true);
  const get = body => async url => ({ url, type: 'text/html', body });
  const result = await enrich(story, get('<nav>Noise</nav><article>' + full + '</article>'));
  assert.equal(result.partial, false);
  assert.doesNotMatch(result.text, /Noise/);
  const paid = await enrich(story, get('<script>{"isAccessibleForFree":false}</script>' + full));
  assert.equal(paid.paywall, true);
  assert.equal(paid.text, '');
  assert.equal(await enrich(paid, () => { throw new Error('No retry'); }), paid);
  assert.equal((await enrich(story, get('<main>Excerpt</main>'))).partial, true);
  assert.equal((await enrich(story, async () => { throw new Error('HTTP 403'); })).partial, true);
});

test('discovery bisects dense HN windows and reads each page without losing the boundary', async () => {
  const calls = [];
  const get = async url => {
    const params = new URL(url).searchParams;
    const window = params.get('numericFilters');
    const page = Number(params.get('page'));
    calls.push([window, page]);
    const hit = created_at_i => ({ objectID: String(created_at_i), points: 2, title: 'JDK 28', created_at_i, url: 'https://jdk.example/' + created_at_i });
    const data = calls.length === 1 ? { nbPages: 5, nbHits: 1000, hits: [] }
      : window.includes('<=5') ? { nbPages: 2, nbHits: 2, hits: [hit(page ? 1 : 5)] }
      : { nbPages: 1, nbHits: 2, hits: [hit(10), { ...hit(9), url: null }] };
    return { body: JSON.stringify(data) };
  };
  const result = await hackerNews(0, 10000, get);
  assert.deepEqual(calls, [
    ['created_at_i>0,created_at_i<=10', 0], ['created_at_i>0,created_at_i<=5', 0],
    ['created_at_i>0,created_at_i<=5', 1], ['created_at_i>5,created_at_i<=10', 0]
  ]);
  assert.deepEqual(result.items.map(x => x.id), ['hn-5', 'hn-1', 'hn-10']);
  assert.ok(result.items.every(x => x.partial && x.publisher === 'jdk.example'));
});

test('isolates failed and redirected duplicate feeds while keeping older related reading separate', async () => {
  const list = sources({
    substack: ['https://a.example', 'https://alias.example', 'https://broken.example'],
    related: ['https://www.the-main-thread.com/feed']
  });
  const get = async url => {
    if (url.includes('broken')) throw new Error('HTTP 503');
    if (url.includes('the-main-thread')) return { url, body: rss(item('/p/older', full, '', since)) };
    return { url: 'https://a.example/feed', body: rss(item()) };
  };
  const { items, related, reports } = await collect({ since, until, list, get });
  assert.equal(items.length, 1);
  assert.equal(related.length, 1);
  assert.equal(related[0].kind, 'related');
  assert.match(reports[1].error, /Duplicate/);
  assert.equal(reports[2].error, 'HTTP 503');
});
