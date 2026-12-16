import { readFileSync } from 'node:fs';
import { createHash } from 'node:crypto';
import { load } from 'cheerio';
import { XMLParser } from 'fast-xml-parser';
import { parse } from 'yaml';
import { download, publicUrl } from './fetch.mjs';

const registry = new URL('../config/sources.yml', import.meta.url);
const groups = { feeds: 'feed', substack: 'substack', related: 'related' };
const hash = value => createHash('sha256').update(value).digest('hex').slice(0, 24);
const array = value => value == null ? [] : [value].flat();
const text = value => String(value?.['#text'] ?? (typeof value === 'string' ? value : '')).trim();
const tidy = (s, max) => s.replace(/[\s\p{Cc}\p{Cf}]+/gu, ' ').trim().slice(0, max);
function label(html, max = 250) {
  const $ = load(html, {}, false);
  $('script,style,noscript,svg,[hidden]').remove();
  return tidy($.text(), max);
}
const mainThread = url => /(^|\.)the-main-thread\.com\.?$/.test(url.hostname);

function checkKeys(object, allowed) {
  if (!object || typeof object !== 'object' || Array.isArray(object) ||
      Object.keys(object).some(key => !allowed.includes(key))) {
    throw new Error('Expected source settings from ' + allowed.join(', '));
  }
}

export function sources(config = parse(readFileSync(registry, 'utf8'))) {
  checkKeys(config, [...Object.keys(groups), 'discovery']);
  const list = [];
  for (const [group, kind] of Object.entries(groups)) {
    const rows = config[group] ?? [];
    if (!Array.isArray(rows)) throw new Error(group + ' must be a YAML list');
    for (const row of rows) {
      const entry = typeof row === 'string' ? { url: row } : row;
      checkKeys(entry, ['url', 'enabled', 'weight', 'include', 'exclude']);
      if (entry.enabled === false) continue;
      const { enabled = true, weight = 1, include = [], exclude = [] } = entry;
      if (enabled !== true || !Number.isFinite(weight) || weight <= 0 ||
          [include, exclude].some(v => !Array.isArray(v) || v.some(w => typeof w !== 'string' || !w.trim()))) {
        throw new Error('Use a boolean enabled, a positive weight and lists of keywords for include/exclude');
      }
      const url = publicUrl(entry.url);
      if (kind === 'substack') {
        if (!/^\/(?:feed\/?)?$/.test(url.pathname)) throw new Error('Use a Substack homepage or /feed URL');
        url.pathname = '/feed';
        url.search = '';
      }
      if (kind !== 'related' && mainThread(url)) throw new Error('Put The Main Thread under related');
      if (list.some(source => source.url === url.href)) throw new Error('Duplicate source ' + url.href);
      list.push({ kind, url: url.href, weight, include, exclude });
    }
  }
  checkKeys(config.discovery ?? {}, ['hackernews']);
  const hn = config.discovery?.hackernews ?? {};
  checkKeys(hn, ['enabled']);
  if ('enabled' in hn && typeof hn.enabled !== 'boolean') throw new Error('Expected hackernews.enabled boolean');
  if (hn.enabled) list.push({ kind: 'hn', url: 'https://news.ycombinator.com/' });
  return list;
}

function article(html, { page = false, substack = false } = {}) {
  const $ = load(html);
  if ($('.paywall, .paywall-divider, [data-paywall], [itemprop="isAccessibleForFree"][content="false"]').length ||
      /"isAccessibleForFree"\s*:\s*"?false/i.test(html)) {
    return { text: '', partial: true, paywall: true };
  }
  $('script,style,svg,noscript,template,nav,header,footer,aside,form,iframe,audio,video,pre,button,[hidden],[aria-hidden=true],.subscribe-widget,.subscription-widget-wrap,.post-card').remove();
  $('[style]').filter((_, el) => /(?:display\s*:\s*none|visibility\s*:\s*hidden)/i.test(el.attribs.style)).remove();
  $('p,h1,h2,h3,h4,li,div,br').after(' ');
  let body = $('body');
  if (page) {
    for (const selector of ['[itemprop="articleBody"]', '.body.markup', '.post-content', 'article .prose', 'article', '#readme', 'main']) {
      if ($(selector).length) {
        body = $(selector).first();
        break;
      }
    }
  }
  // On sites without article markup, menus, video captions and calls to
  // subscribe must not make a short teaser look like a complete article.
  const fallback = page && body.is('body');
  const prose = tidy(fallback ? body.find('p').text() : body.text(), 250_000);
  if (/this (?:post|article) is for paid subscribers|upgrade to (?:paid to )?(?:keep|continue) reading|subscribe to (?:keep|continue) reading/i.test(prose)) {
    return { text: '', partial: true, paywall: true };
  }
  const cutoff = substack && /(?:read more|continue reading)\s*[.→…]*$/i.test(prose);
  return { text: prose.slice(0, 12_000), partial: cutoff || prose.length < 650 };
}

const parser = new XMLParser({ ignoreAttributes: false, parseTagValue: false, maxNestedTags: 50 });

// Parse dates first. A large publisher archive only needs HTML processing
// for the entries inside this edition's window.
export function parseFeed(xml, source, since, until) {
  if (Buffer.byteLength(xml) > 12_000_000 || /<!\s*(?:DOCTYPE|ENTITY)\b/i.test(xml)) throw new Error('Unsafe or oversized XML');
  let root;
  try {
    root = parser.parse(xml, true);
  } catch {
    throw new Error('Invalid XML');
  }
  const channel = root.rss?.channel ?? root.feed;
  const entries = array(channel?.item ?? channel?.entry);
  const publisher = label(text(channel?.title), 100);
  if (!publisher || !entries.length || entries.length > 1500) throw new Error('Expected an RSS or Atom feed with 1–1500 entries');
  const ids = new Set(), urls = new Set(), items = [];
  const { kind, weight = 1, include = [], exclude = [] } = source;
  for (const entry of entries) {
    const date = Date.parse(text(entry.pubDate ?? entry.published ?? entry.updated ?? entry['dc:date']));
    if (!Number.isFinite(date) || date <= since || date > until) continue;
    const links = array(entry.link);
    const audio = [...array(entry.enclosure), ...links.filter(l => l['@_rel'] === 'enclosure')];
    if (audio.some(link => /^audio\//i.test(link['@_type']))) continue;
    const link = links.find(l => !l['@_rel'] || l['@_rel'] === 'alternate');
    let url;
    try {
      url = publicUrl(link?.['@_href'] ?? text(link), source.url);
    } catch { continue; }
    if (kind !== 'related' && mainThread(url)) continue;
    const title = label(text(entry.title));
    const guid = text(entry.guid ?? entry.id) || url.href;
    const id = hash(url.hostname + '\n' + guid);
    if (!title || ids.has(id) || urls.has(url.href)) continue;
    const html = text(entry['content:encoded']) || text(entry.content) || text(entry.description) || text(entry.summary);
    const body = article(html, { substack: kind === 'substack' });
    const combined = (title + ' ' + body.text).toLowerCase();
    const matches = term => combined.includes(term.toLowerCase());
    if ((include.length && !include.some(matches)) || exclude.some(matches)) continue;
    ids.add(id);
    urls.add(url.href);
    items.push({ id, url: url.href, title, ...body, publisher, published: new Date(date).toISOString(), kind, weight });
  }
  return { publisher, count: entries.length, items };
}

export async function enrich(item, get = download) {
  if (!item.partial || item.paywall) return item;
  try {
    const { body, type, url } = await get(item.url, { limit: 3_000_000 });
    const destination = publicUrl(url);
    if (mainThread(destination) || !['text/html', 'application/xhtml+xml'].includes(type)) return item;
    const result = article(body, { page: true, substack: item.kind === 'substack' });
    const publisher = item.kind === 'hn' ? destination.hostname.replace(/^www\./, '') : item.publisher;
    return { ...item, url: destination.href, publisher, ...result };
  } catch {
    return item;
  }
}

// Algolia exposes at most the first 1,000 hits of a query. Split dense
// intervals into disjoint (start, end] windows before paginating each one.
export async function hackerNews(since, until, get = download) {
  const links = new Map();
  let total = 0;
  async function window(start, end) {
    const endpoint = new URL('https://hn.algolia.com/api/v1/search_by_date');
    endpoint.searchParams.set('tags', 'story');
    endpoint.searchParams.set('numericFilters', 'created_at_i>' + start + ',created_at_i<=' + end);
    endpoint.searchParams.set('hitsPerPage', '200');
    let pages = 1;
    for (let page = 0; page < pages; page++) {
      endpoint.searchParams.set('page', String(page));
      const data = await get(endpoint.href);
      let result;
      try { result = JSON.parse(data.body); } catch { throw new Error('Invalid HN response'); }
      const { hits, nbPages, nbHits } = result;
      if (!Array.isArray(hits) || !Number.isInteger(nbPages) || !Number.isInteger(nbHits)) throw new Error('Invalid HN results');
      if (page === 0 && (nbHits >= 1000 || nbPages > 5)) {
        if (end - start < 2) throw new Error('HN results exceed single-second limit');
        const mid = Math.floor((start + end) / 2);
        await window(start, mid);
        return window(mid, end);
      }
      if (!page) pages = nbPages;
      total += hits.length;
      for (const hit of hits) {
        if (!hit.title || !hit.objectID || !(hit.created_at_i > start && hit.created_at_i <= end)) continue;
        let url;
        try { url = publicUrl(hit.url); } catch { continue; }
        if (mainThread(url) || /(^|\.)news\.ycombinator\.com$/.test(url.hostname)) continue;
        const id = 'hn-' + hit.objectID;
        links.set(id, {
          id, url: url.href, title: tidy(hit.title, 250), publisher: url.hostname.replace(/^www\./, ''),
          published: new Date(hit.created_at_i * 1000).toISOString(), points: hit.points ?? 0,
          kind: 'hn', partial: true, text: ''
        });
      }
    }
  }
  const last = Math.floor(until / 1000);
  for (let start = Math.floor(since / 1000); start < last; start += 21600) {
    await window(start, Math.min(last, start + 21600));
  }
  return { publisher: 'Hacker News', count: total, items: [...links.values()] };
}

export async function collect({ since, until, hn = true, list = sources(), get = download, validate = false }) {
  const lo = Date.parse(since), hi = Date.parse(until);
  if (!Number.isFinite(lo) || !Number.isFinite(hi) || lo >= hi) throw new Error('Expected a valid collection interval');
  const results = [];
  const active = list.filter(s => hn || s.kind !== 'hn');
  // Limit parallel downloads even as the directory grows.
  for (let i = 0; i < active.length; i += 4) {
    const batch = await Promise.all(active.slice(i, i + 4).map(async source => {
      const { url, kind } = source;
      try {
        const feed = kind === 'hn' ? null : await get(url);
        const canonical = feed?.url ?? url;
        const { publisher, count, items } = feed
          ? parseFeed(feed.body, { ...source, url: canonical }, validate || kind === 'related' ? -Infinity : lo, hi)
          : await hackerNews(lo, hi, get);
        items.sort((a, b) => b.published.localeCompare(a.published));
        const latest = items[0];
        const report = {
          url, kind, canonical, publisher, count, eligible: items.length,
          complete: items.filter(item => !item.partial).length,
          latest: latest?.title, published: latest?.published
        };
        if (validate) {
          if (!latest) throw new Error('No dated, eligible public entries');
          if (hi - Date.parse(latest.published) > 60 * 86400_000) report.warning = 'Inactive for more than 60 days';
          const { rank } = await import('./rank.mjs');
          report.matches = rank(items, [], until).slice(0, 3).map(({ title, tags }) => ({ title, tags }));
        }
        return { report, items };
      } catch (error) {
        return { report: { kind, url, error: tidy(error.message, 160) }, items: [] };
      }
    }));
    results.push(...batch);
  }
  const reports = [], items = [], related = [], seen = new Set();
  for (const { report, items: entries } of results) {
    const fingerprint = entries.length ? hash(entries.map(item => item.id).sort().join(',')) : undefined;
    if (!report.error && (seen.has(report.canonical) || (validate && fingerprint && seen.has(fingerprint)))) {
      report.error = 'Duplicate publisher or feed alias';
    }
    reports.push(report);
    if (report.error) continue;
    seen.add(report.canonical);
    if (fingerprint) seen.add(fingerprint);
    (report.kind === 'related' ? related : items).push(...entries);
  }
  return { items, related, reports };
}

if (import.meta.main && process.argv.includes('--validate')) {
  const { reports } = await collect({
    since: new Date(Date.now() - 6 * 3600_000).toISOString(),
    until: new Date().toISOString(), validate: true
  });
  for (const report of reports) console.log(JSON.stringify(report));
  if (!reports.length || reports.some(r => r.error)) process.exitCode = 1;
}
