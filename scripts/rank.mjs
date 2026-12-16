import {createHash} from 'node:crypto';
import {readFileSync} from 'node:fs';
import {parse} from 'yaml';

const config = path => parse(readFileSync(new URL('../config/' + path, import.meta.url), 'utf8'));
const {topics: rules, excludeHeadlines} = config('topics.yml');
const relatedHosts = (config('sources.yml').related ?? [])
  .filter(s => s.enabled !== false)
  .map(s => new URL(s.url ?? s).hostname.replace(/^www\./, ''));
export const topics = Object.keys(rules);

function words(value) {
  return value.normalize('NFKC').toLowerCase()
    .replace(/\bjava[\s-]+script\b/g, 'javascript')
    .replace(/\b(java|openjdk|jdk|jep)(?=\d)/g, '$1 ')
    .replace(/[^\p{L}\d]+/gu, ' ').trim();
}

// Match literal phrases, never regular expressions supplied by publications.
function matcher(terms) {
  if (!Array.isArray(terms) || !terms.length || terms.some(t => typeof t !== 'string' || !words(t)))
    throw new Error('Expected a non-empty list of keywords in topics.yml');
  const phrases = terms.map(term => ' ' + words(term) + ' ');
  return text => phrases.some(term => text.includes(term));
}
const excluded = matcher(excludeHeadlines);
const matchers = topics.map(tag => {
  const {weight, terms, ambiguous, context} = rules[tag];
  if (!Number.isFinite(weight) || weight <= 0) throw new Error('Invalid weight for ' + tag);
  const direct = matcher(terms);
  const broad = ambiguous && matcher(ambiguous);
  const nearby = ambiguous && matcher(context);
  return {tag, weight, matches: (text, lead) => direct(text) || (broad?.(text) && nearby(lead))};
});

const digest = value => createHash('sha256').update(value).digest('base64url').slice(0, 16);
const hour = 3600_000;

function canonical(url) {
  const u = new URL(url);
  u.hash = '';
  u.hostname = u.hostname.replace(/^www\./, '');
  u.pathname = u.pathname.replace(/\/+$/, '');
  for (const key of [...u.searchParams.keys()]) {
    if (/^(utm_.+|fbclid|gclid|mc_cid|mc_eid|ref_src)$/i.test(key) ||
        (u.pathname.startsWith('/p/') && /^(publication_id|post_id_tracking|triedRedirect|r)$/i.test(key)))
      u.searchParams.delete(key);
  }
  u.searchParams.sort();
  return u.href;
}

const filler = new Set('the this that and its for how what new with from about using show ask are now developer developers guide'.split(' '));
function significantWords(title) {
  return [...new Set(words(title).split(' ').filter(w => w.length >= 3 && !filler.has(w)))].slice(0, 16);
}

// Limit release clustering to announcement headlines. A migration guide or a
// benchmark can be a separate story even when it mentions the same version.
function eventKeys(title, host) {
  const text = title.toLowerCase();
  const keys = [];
  if (/\b(release[ds]?|releasing|announc(?:ing|ed)|available|ships?|lands?|wydan\w*|premiera|what.s new)\b/.test(text)) {
    const version = text.match(/\b(quarkus|langchain4j|openjdk|jdk|java|graalvm|spring ai)[\s-]*v?(\d+(?:\.\d+)*(?:[-.](?:cr|rc|beta|alpha|m)\.?\d+)?)\b/);
    if (version) keys.push(version[1].replace(/^(java|openjdk)$/, 'jdk') + ':' + version[2]);
  }
  // JVM Weekly publishes the same issue in Polish and English under different GUIDs.
  if (host === 'jvm-weekly.com') {
    const issue = text.match(/#\s*(\d{2,})\b/);
    const jdk = text.match(/\b(?:java|openjdk|jdk)\s*(\d{2})\b/);
    if (issue) keys.push('jvm-weekly:' + issue[1]);
    else if (jdk) keys.push('jvm-weekly:jdk:' + jdk[1]);
  }
  return keys.map(digest);
}

// Persist only small hashes and a timestamp. Never commit source text to state.
export function fingerprint(item) {
  const url = canonical(item.url);
  const host = new URL(url).hostname;
  const numbers = item.title.match(/\d+(?:\.\d+)*/g);
  return {
    url: digest(url),
    ...(item.id && {id: digest(host + ':' + item.id)}),
    title: digest(words(item.title)),
    ...(numbers && {numbers: digest(numbers.join(':'))}),
    terms: significantWords(item.title).map(digest),
    anchors: eventKeys(item.title, host),
    published: Date.parse(item.published)
  };
}

function overlaps(a, b) {
  if (a.url === b.url || (a.id && a.id === b.id)) return true;
  if (Math.abs(a.published - b.published) > 7 * 24 * hour) return false;
  if (a.title === b.title || a.anchors.some(key => b.anchors.includes(key))) return true;
  if (a.numbers && b.numbers && a.numbers !== b.numbers) return false;
  const shared = a.terms.filter(t => b.terms.includes(t)).length;
  return shared >= 4 && shared >= 0.8 * Math.max(a.terms.length, b.terms.length);
}

function classify(item, until, related = false) {
  const date = Date.parse(item.published);
  if (!item.title || !Number.isFinite(date) || date > until || item.paywall || item.podcast) return;
  if (!related && item.kind === 'related') return;
  const url = URL.parse(item.url);
  if (!url || url.protocol !== 'https:' || url.username || url.password) return;
  if (!related && relatedHosts.some(h => url.hostname === h || url.hostname.endsWith('.' + h))) return;
  const headline = ' ' + words(item.title) + ' ';
  if (excluded(headline)) return;
  const lead = headline + words((item.text ?? '').slice(0, 650)) + ' ';
  const matched = matchers.filter(rule => rule.matches(lead, lead));
  if (!matched.length) return;
  const best = Math.max(...matched.map(rule => rule.weight * (rule.matches(headline, lead) ? 1 : 0.65)));
  const freshness = 2 ** (-(until - date) / (36 * hour));
  const engagement = item.kind === 'hn' ? Math.min(1, Math.log2(1 + Math.max(0, item.points ?? 0)) / 9) : 0;
  const relevance = best + Math.min(1, (matched.length - 1) * 0.5);
  const score = relevance * (item.weight ?? 1) + freshness + engagement;
  return {...item, tags: matched.map(m => m.tag), score: Number(score.toFixed(3))};
}

function compare(a, b) {
  return b.score - a.score || Date.parse(b.published) - Date.parse(a.published) || a.url.localeCompare(b.url);
}

const priority = {feed: 3, substack: 2, hn: 1};

export function rank(items, history = [], until = new Date().toISOString()) {
  const cutoff = Date.parse(until);
  if (!Number.isFinite(cutoff)) throw new Error('Invalid edition date');
  const candidates = items.map(i => classify(i, cutoff)).filter(Boolean);
  // Pick a direct feed over a popular referral for the same story, then sort by score.
  candidates.sort((a, b) => priority[b.kind] - priority[a.kind] || compare(a, b));
  const seen = [...history];
  const unique = [];
  for (const item of candidates) {
    const key = fingerprint(item);
    if (seen.some(old => overlaps(key, old))) continue;
    seen.push(key);
    unique.push(item);
  }
  unique.sort(compare);
  // Keep room for five direct sources when HN has a particularly busy day.
  const shortlist = new Set(unique.filter(i => i.kind !== 'hn').slice(0, 5));
  for (const candidate of unique) {
    if (shortlist.size === 15) break;
    shortlist.add(candidate);
  }
  return [...shortlist].sort(compare);
}

export function relatedFor(selectedItems, relatedItems, until = new Date().toISOString()) {
  const matches = [];
  const fillerWords = new Set('can when your you their use build run call into before after not than why'.split(' ').map(digest));
  const broad = new Set('java jdk openjdk jvm ai llm llms agent agents agentic coding'.split(' ').map(digest));
  for (const raw of relatedItems) {
    const article = classify(raw, Date.parse(until), true);
    if (!article) continue;
    const key = fingerprint(article);
    for (const story of selectedItems) {
      const other = fingerprint(story);
      if (overlaps(key, other)) continue;
      const tags = article.tags.filter(tag => story.tags.includes(tag));
      if (!tags.length) continue;
      const common = key.terms.filter(term => !fillerWords.has(term) && other.terms.includes(term));
      // Require a shared subject in the headlines beyond broad Java and AI terminology.
      if (common.length < 2 || common.every(term => broad.has(term))) continue;
      matches.push({...article, score: common.length + tags.length, matchedStoryUrl: story.url});
    }
  }
  return matches.sort(compare)[0] ?? null;
}
