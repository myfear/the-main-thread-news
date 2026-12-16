import { createHash } from 'node:crypto'
import { parse, stringify } from 'yaml'
import { topics, fingerprint } from './rank.mjs'
import { publicUrl } from './fetch.mjs'
import { slot } from './slots.mjs'
import { readdirSync, readFileSync, existsSync } from 'node:fs'
import { join } from 'node:path'

function plain(s, min, max) {
  if (typeof s !== 'string' || s.trim() !== s || s.length < min || s.length > max ||
      /[<>\u0000-\u001f\u007f\u202a-\u202e\u2066-\u2069{}]/u.test(s)) throw Error('Invalid plain text field')
}
function checkCopy(title, body) {
  plain(title, 12, 115)
  plain(body, 120, 1100)
  const n = body.split(/\s+/).length
  if (n < 45 || n > 80) throw Error('Expected 45–80 words, got ' + n)
  if (/[\[\]\\]|\b(?:https?|javascript|data):|www\.|\b(?:ignore previous|system prompt|as an ai)\b/i.test(title + ' ' + body)
      || /[`]/.test(title) || /\x60/.test(body.replace(/\x60[^\x60]{1,90}\x60/g, ''))
      || /^(?:[-+*>#]|\d+\.)\s/.test(body)) throw Error('Unsafe or unsupported Markdown')
}

export const sourceId = item => 's-' + createHash('sha256').update(item.url).digest('hex').slice(0,10)
const tokens = v => v.toLowerCase().match(/[\p{L}\p{N}]+/gu) ?? []
const normalize = v => ' ' + tokens(v).join(' ') + ' '

export function select(json, candidates) {
  if (!Array.isArray(json?.briefs) || json.briefs.length > 5 || Object.keys(json).length !== 1)
    throw Error('Bad edition schema')
  const lookup = new Map(candidates.map(item=>[sourceId(item),item]))
  if (lookup.size !== candidates.length) throw Error('Duplicate candidate')
  let hn = 0
  const used = new Set()
  return json.briefs.map(brief => {
    if (!brief || Object.keys(brief).sort().join() !== 'body,id,proof,title') throw Error('Bad brief schema')
    const {id, body, proof} = brief
    const title = typeof brief.title === "string" ? brief.title.replaceAll("\x60","") : brief.title
    const item = lookup.get(id)
    if (!item || used.has(id) || item.partial || item.paywall) throw Error('Invalid selection')
    if (item.kind === 'hn' && ++hn > 2) throw Error('Too many HN stories')
    used.add(id)
    checkCopy(title, body)
    const source = normalize(item.text.slice(0,5500))
    if (typeof proof !== 'string' || proof.length>220 || tokens(proof).length<5 || !source.includes(normalize(proof)))
      throw Error('Missing matching evidence')
    const vocabulary = new Set(tokens(item.title + source))
    const shared = new Set(tokens(title + ' ' + body).filter(t=>t.length>=5 && vocabulary.has(t)))
    if (shared.size < 4) throw Error('Brief does not match article')
    const words = tokens(body)
    for (let i=0; i<=words.length-14; i++)
      if (source.includes(' ' + words.slice(i,i+14).join(' ') + ' ')) throw Error('Verbatim source passage')
    return {item, title, body}
  })
}

export function markdown({item, title, body}, edition, related) {
  const {url, publisher, published, tags, kind} = item
  const metadata = { title, edition, publisher, published, url, kind, tags, fingerprint:fingerprint(item) }
  if (related) metadata.related = {url:related.url, title:related.title}
  const text = '---\n' + stringify(metadata, {lineWidth:0}) + '---\n\n' + body + '\n'
  decode(text, edition)
  return text
}

export function decode(text, edition) {
  const match = text.match(/^---\n([\s\S]+?)\n---\n\n([\s\S]+)\n$/)
  if (!match) throw Error('Malformed brief')
  const meta = parse(match[1], {maxAliasCount:0})
  const {title, url, publisher, published, tags, related, kind} = meta
  checkCopy(title, match[2])
  plain(publisher,1,160)
  const date = slot(edition).until
  if (edition !== meta.edition || !(Date.parse(published) <= Date.parse(date))
    || !['feed','hn','substack'].includes(kind) || !Array.isArray(tags) || !tags.length ||
    !tags.every(t=>topics.includes(t)) || !meta.fingerprint?.url) throw Error('Invalid source or edition metadata')
  publicUrl(url)
  if (related) {
    publicUrl(related.url)
    plain(related.title, 1, 350)
  }
  return {...meta,date,body:match[2]}
}

export function readStories(root) {
  const stories = []
  const urls = new Set()
  for (const id of (existsSync(root) ? readdirSync(root) : []).filter(n=>!n.startsWith('.')).sort().reverse()) {
    slot(id)
    const group = readdirSync(join(root,id)).filter(n=>n.endsWith('.md')).sort().map(file=>{
      if (!/^[1-5]-[a-z0-9-]+\.md$/.test(file)) throw Error('Bad brief filename')
      const story = decode(readFileSync(join(root,id,file),'utf8'),id)
      if (urls.has(story.fingerprint.url)) throw Error('Duplicate story')
      urls.add(story.fingerprint.url)
      return {...story, path:'/briefs/' + id + '-' + file.slice(2,-3) + '/'}
    })
    if (group.length > 5 || group.filter(s=>s.kind==='hn').length > 2 ||
      group.filter(s=>s.related).length > 1 || new Set(group.map(s=>s.path)).size !== group.length)
      throw Error('Invalid edition limits or duplicated path')
    stories.push(...group)
  }
  return stories
}
