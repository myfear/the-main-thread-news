import assert from 'node:assert/strict'
import { test } from 'node:test'
import { mkdtempSync, readdirSync, rmSync } from 'node:fs'
import { tmpdir } from 'node:os'
import { join } from 'node:path'
import { parseResult } from '../scripts/bob.mjs'
import { recent, slot } from '../scripts/slots.mjs'
import { readStories, select, sourceId } from '../scripts/validate.mjs'
import { saveEdition, shortlist } from '../scripts/newsroom.mjs'
import { rss } from '../scripts/site.mjs'

const item = {id:'123',kind:'feed',title:'Quarkus & JVM development',tags:['Quarkus'],text:'Published evidence describes Quarkus test runner configuration terminal output. '.repeat(22),
  published:'2026-03-07T04:30:00Z',url:'https://example.org/update',publisher:'Java & Co'}
const edition = '2026-03-07-berlin'
const brief = {id:sourceId(item),proof:'Published evidence describes Quarkus test runner configuration',title:'Quarkus adds a new test mode',body:'A Quarkus developer can run this sample with `java` and inspect the output in a terminal. The test runner checks the application against its configuration and lists the differences in the report. That gives the developer a place to start before rerunning a longer integration test suite.'}

test('wall clock edition times follow different US and EU DST transitions',()=>{
  assert.equal(slot('2026-03-08-pacific').until,'2026-03-08T14:17:00.000Z')
  assert.equal(slot('2026-03-08-berlin').until,'2026-03-08T06:13:00.000Z')
  assert.equal(slot('2026-03-29-berlin').until,'2026-03-29T05:13:00.000Z')
  assert.equal(slot('2026-11-01-pacific').until,'2026-11-01T15:17:00.000Z')
  assert.deepEqual(recent(2,new Date('2026-03-29T05:13:00Z')).map(s=>s.id),['2026-03-28-pacific','2026-03-29-berlin'])
  assert.throws(()=>slot('2026-02-31-berlin'))
})

test('only successful, tool-free Bob results within budget are accepted',()=>{
  const result = {status:'success',type:'result',stats:{session_costs:0.1,tool_calls:0},last_message:'{"briefs":[]}'}
  const parse = (changes,status=0)=>parseResult({stdout:JSON.stringify({...result,...changes}),stderr:'',status},'sensitive')
  assert.deepEqual(parse({}).json,{briefs:[]})
  for (const changes of [{status:'error'},{stats:{session_costs:1.2,tool_calls:0}},{stats:{session_costs:0,tool_calls:1}},
    {last_message:'{"bad":"sensitive"}'},{last_message:'unstructured'}]) assert.throws(()=>parse(changes))
  assert.throws(()=>parse({},1))
})

test('validate IDs, limits, original prose, links, Qute and Markdown injection',()=>{
  for (const change of [{id:9},{proof:'Quotation from a different source document'},{url:'https://other.example'}, {body:'Too short'}, {body:brief.body+' <iframe>'},
    {body:brief.body+' {=site.url}'}, {body:brief.body+' [source](https://other.example)'}, {body:brief.body+' '.repeat(2)}])
    assert.throws(()=>select({briefs:[{...brief,...change}]},[item]))
  assert.throws(()=>select({briefs:[brief,brief]},[item]))
  assert.throws(()=>select({briefs:[brief]},[{...item,text:brief.proof + ' ' + brief.body.replaceAll('.','!')}]))
  assert.throws(()=>select({briefs:[brief]},[{...item,partial:true}]))
  const links=[1,2,3].map(n=>({...item,url:item.url+n,kind:'hn'}))
  assert.throws(()=>select({briefs:links.map(link=>({...brief,id:sourceId(link)}))},links),/Too many HN/)
  assert.throws(()=>select({briefs:[brief]},[{...item,text:brief.proof+' unrelated',title:'Unrelated'}]),/does not match/)
})

test('inaccessible previews are excluded after enrichment',async()=>{
  const raw = [{...item,partial:true}]
  assert.deepEqual(await shortlist(raw,[],item.published,async x=>x),[])
  assert.equal((await shortlist(raw,[],item.published,async x=>({...x,partial:false}))).length,1)
})

test('each edition is atomic, retry-safe, and renders publisher URLs from metadata',t=>{
  const root = mkdtempSync(join(tmpdir(),'news-test-'))
  t.after(()=>rmSync(root,{recursive:true,force:true}))
  const accepted = select({briefs:[brief]},[item])
  saveEdition(root,edition,[])
  assert.deepEqual(readdirSync(root),[])
  assert.throws(()=>saveEdition(root,edition,[...accepted,{...accepted[0],item:{...item,url:'http://localhost'}}]))
  assert.deepEqual(readdirSync(root),[])
  saveEdition(root,edition,accepted)
  assert.throws(()=>saveEdition(root,edition,accepted))
  const stories = readStories(root)
  assert.equal(stories[0].url,item.url)
  assert.equal(stories[0].body,brief.body)
  assert.match(rss(stories,'https://example.org/'),/Java &amp; Co/)
})
