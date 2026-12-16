import { parseArgs } from 'node:util'
import { existsSync, mkdirSync, mkdtempSync, readFileSync, renameSync, writeFileSync, rmSync, appendFileSync } from 'node:fs'
import { join } from 'node:path'
import { collect, enrich } from './collect.mjs'
import { rank, relatedFor } from './rank.mjs'
import { edit } from './bob.mjs'
import { recent, slot } from './slots.mjs'
import { markdown, select, readStories } from './validate.mjs'

const options = { pilot:{type:'boolean'}, replay:{type:'string'}, edition:{type:'string'}, 'key-file':{type:'string'} }

function key(path) {
  if (!path) return process.env.BOB_API_KEY
  const secret = JSON.parse(readFileSync(path,'utf8'))
  if (!(Date.parse(secret.expiresAt)>Date.now())) throw Error('News key expired')
  return secret.apikey
}

export async function shortlist(items,history,until,extract=enrich) {
  const ranked = rank(items,history,until)
  const full = []
  for (let i=0; i<ranked.length; i+=4) full.push(...await Promise.all(ranked.slice(i,i+4).map(x=>extract(x))))
  return rank(full.filter(x=>!x.partial && !x.paywall && x.text.length>=650),history,until)
}

export function saveEdition(root, id, selected, related) {
  if (!selected.length) return
  mkdirSync(root, {recursive:true})
  const staging = mkdtempSync(join(root, '.staging-'))
  try {
    selected.forEach((brief,i)=>{
      const words = brief.title.normalize('NFKD').toLowerCase().replace(/[^a-z0-9]+/g,'-').replace(/^-|-$/g,'')
      const slug = words.length <= 68 ? words : words.slice(0,69).replace(/-[^-]*$/, '').slice(0,68)
      if (!slug) throw Error('Invalid slug')
      writeFileSync(join(staging,(i+1) + '-' + slug + '.md'),markdown(brief,id,related?.matchedStoryUrl === brief.item.url ? related : null))
    })
    renameSync(staging, join(root,id))
  } finally { rmSync(staging,{recursive:true,force:true}) }
}

async function run({id,until}, args) {
  const root = args.pilot ? '.pilot/editions' : 'editions'
  if (existsSync(join(root,id))) return console.log(id, 'already generated')
  const history = readStories(root).map(s=>s.fingerprint)
  // Pilot windows are disjoint. In production, allow 12h of overlap for late feeds.
  const prior = recent(2,new Date(until))[0].until
  const since = new Date(Date.parse(prior) - (args.pilot ? 0 : 12*3600000)).toISOString()
  const {items,related,reports} = await collect({since,until})
  const failures = reports.filter(r=>r.error)
  console.log(id, reports.length-failures.length, 'sources available,', items.length, 'items')
  for (const r of failures) console.warn('Skipped source:',new URL(r.url).hostname)
  if (!reports.some(r=>r.kind!=='related' && !r.error)) throw Error('No primary sources available')
  const candidates = await shortlist(items,history,until)
  const result = candidates.length ? edit(candidates,key(args['key-file'])) : {json:{briefs:[]},cost:0}
  if (args.pilot) {
    mkdirSync('.pilot/review',{recursive:true})
    writeFileSync('.pilot/review/' + id + '-draft.json',JSON.stringify(result,(name,v)=>name==='proof'?undefined:v,2),{mode:0o600})
  }
  const selected = select(result.json,candidates)
  const extra = relatedFor(selected.map(s=>s.item),related,until)
  saveEdition(root,id,selected,extra)
  const status = [id, candidates.length + ' candidates', selected.length + ' briefs', result.cost + ' Bobcoins',
    failures.length + ' failed sources'].join(' · ')
  console.log(status)
  if (args.pilot) {
    mkdirSync('.pilot/review',{recursive:true})
    writeFileSync('.pilot/review/' + id + '.json',JSON.stringify({since,until,status,
      sources:reports.map(({url,count,error})=>({url,count,error})),
      selected:selected.map(({item})=>({url:item.url,title:item.title,score:item.score}))},null,2),{mode:0o600})
  }
  if (process.env.GITHUB_STEP_SUMMARY) appendFileSync(process.env.GITHUB_STEP_SUMMARY,status+'\n')
  if (process.env.GITHUB_OUTPUT) appendFileSync(process.env.GITHUB_OUTPUT,'changed=' + Boolean(selected.length) + '\n')
}

if (import.meta.main) {
  const {values:args} = parseArgs({options})
  if (args.replay && (!args.pilot || args.edition || !/^[1-6]$/.test(args.replay))) throw Error('Use --pilot --replay 1..6')
  if (args.pilot && process.env.GITHUB_ACTIONS) throw Error('Pilots run locally only')
  const slots = args.edition ? [slot(args.edition)] : recent(Number(args.replay || 1))
  for (const s of slots) {
    if (Date.parse(s.until) > Date.now()) throw Error('Future edition')
    await run(s,args)
  }
}
