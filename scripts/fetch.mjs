import { lookup } from 'node:dns';
import { get } from 'node:https';
import { isIP } from 'node:net';
import ipaddr from 'ipaddr.js';

export function publicAddress(address) {
  const ip = ipaddr.parse(address);
  return ip.range() === 'unicast' && (ip.kind() === 'ipv4' || ip.match(ipaddr.parse('2000::'), 3));
}

// URL parsing canonicalizes numeric host aliases before we check them.
// Node skips lookup entirely for IP literals, so those need checking here.
export function publicUrl(raw, base) {
  if (typeof raw !== 'string' || !raw.trim() || raw.length > 2048) throw new Error('Invalid URL');
  const url = new URL(raw, base);
  const host = url.hostname.replace(/^\[|\]$|\.$/g, '');
  if (url.protocol !== 'https:' || url.username || url.password || url.port ||
      (isIP(host) ? !publicAddress(host) : !host.includes('.') ||
        /(?:^|\.)(localhost|local|internal|home\.arpa|onion|reddit\.com|redd\.it)$/i.test(host))) {
    throw new Error('Expected a public HTTPS URL with no credentials or custom port');
  }
  url.hash = '';
  return url;
}

// Validate the actual answers used by the socket, including after redirects.
// A separate check before a second DNS lookup would allow DNS rebinding.
function lookupPublic(host, options, done) {
  lookup(host, { all: true }, (error, answers) => {
    if (error) return done(error);
    if (!answers.length || !answers.every(({ address }) => publicAddress(address))) {
      return done(new Error('Host resolves to a non-public address'));
    }
    if (options.all) return done(null, answers);
    done(null, answers[0].address, answers[0].family);
  });
}

function request(url, signal) {
  return new Promise((resolve, reject) => {
    get(url, {
      signal, agent: false, lookup: lookupPublic,
      headers: {
        'User-Agent': 'MainThreadNews/1.0 (+https://github.com/myfear/the-main-thread-news)',
        'Accept-Encoding': 'identity'
      }
    }, resolve).on('error', reject);
  });
}

export async function download(raw, { limit = 12_000_000, requestFn = request } = {}) {
  const signal = AbortSignal.timeout(15_000);
  let url = publicUrl(raw);
  for (let hop = 0; hop <= 4; hop++) {
    const res = await requestFn(url, signal);
    const { statusCode, headers } = res;
    try {
      if ([301, 302, 303, 307, 308].includes(statusCode)) {
        url = publicUrl(headers.location, url);
        continue;
      }
      if (statusCode !== 200) throw new Error('HTTP ' + statusCode);
      if (headers['content-encoding'] && headers['content-encoding'] !== 'identity') {
        throw new Error('Unsupported content encoding');
      }
      const chunks = [];
      let size = 0;
      if (Number(headers['content-length']) > limit) throw new Error('Response too large');
      for await (const chunk of res) {
        size += chunk.length;
        if (size > limit) throw new Error('Response too large');
        chunks.push(chunk);
      }
      return {
        url: url.href,
        type: (headers['content-type'] ?? '').split(';')[0].trim().toLowerCase(),
        body: Buffer.concat(chunks).toString('utf8')
      };
    } finally {
      res.destroy();
    }
  }
  throw new Error('Too many redirects');
}
