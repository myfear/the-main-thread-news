import { mkdirSync, writeFileSync, readFileSync, existsSync, unlinkSync, copyFileSync } from 'node:fs'
import { dirname } from 'node:path'
import { stringify } from 'yaml'
import { render, searchCredit, topicCounts } from './views.mjs'
import { sources } from './collect.mjs'
import { topics } from './rank.mjs'
import { readStories } from './validate.mjs'

const brand = 'The Main Thread News'
const xml = s => s.replaceAll('&','&amp;').replaceAll('<','&lt;').replaceAll('>','&gt;').replaceAll('{','&#123;')
export const origin = new URL(process.env.SITE_URL || 'http://localhost:8000').origin
export const base = '/' + (process.env.QUARKUS_HTTP_ROOT_PATH || '/').split('/').filter(Boolean).map(s=>s+'/').join('')
export function storiesForBuild() {
  const pilot = process.argv.includes('--pilot')
  if (pilot && process.env.GITHUB_ACTIONS) throw Error('CI cannot render a pilot')
  return readStories(pilot ? '.pilot/editions' : 'editions')
}

export function rss(stories, home) {
  const entries = stories.slice(0,40).map(s=>{
    const url = xml(home + s.path.slice(1))
    return '<item><title>' + xml(s.title) + '</title><link>' + url + '</link><guid>' + url +
      '</guid><pubDate>' + new Date(s.date).toUTCString() + '</pubDate><description>' +
      xml(s.body.replaceAll('`','') + ' — ' + s.publisher + ' · ' + s.url) +
      '</description>' + s.tags.map(t=>'<category>'+xml(t)+'</category>').join('') + '</item>'
  }).join('\n')
  return '<?xml version="1.0" encoding="UTF-8"?>\n<rss version="2.0"><channel><title>' + brand +
    '</title><link>' + xml(home) + '</link><description>Java, Quarkus and applied AI for developers. Drafted with IBM Bob Shell.</description><language>en</language>\n' +
    entries + '\n</channel></rss>'
}

function write(path, data, body) {
  mkdirSync(dirname(path),{recursive:true})
  const header = data ? '---\n' + stringify(data,{lineWidth:0}) + '---\n' : ''
  writeFileSync(path,header+body+'\n')
}

export function prepare(stories) {
  const registry = sources()
  // Only prune generated inputs from a previous build, never editorial files.
  const manifest = 'target/generated-pages.json'
  const generated = new Set()
  const page = (file,data,body) => {
    generated.add(file)
    write('content/' + file,data,body)
  }
  copyFileSync('node_modules/lunr/lunr.min.js','public/lunr.min.js')
  const common = {stories, sources:registry, topics, counts:topicCounts(stories), base, origin}
  const sections = [
    {type:'home',path:'/',title:brand}, {type:'archive',path:'/archive/',title:'Archive'},
    {type:'sources',path:'/sources/',title:'Sources'}, {type:'about',path:'/about/',title:'About'},
    {type:'404',path:'/404.html',title:'Page not found'},
    ...topics.map(topic=>({type:'topic',topic,path:'/topics/'+topic.toLowerCase()+'/',title:topic}))
  ]
  for (const section of sections) {
    const {type,title,path} = section
    const name = type==='home' ? 'index' : path.slice(1,-1)
    const file = type==='404' ? '404.html' : name+'.html'
    // Roq parses HTML as Qute. Encode any opening braces in third-party labels.
    const html = render({...common,page:section}).replaceAll('{','&#123;')
    page(file,{layout:'shell',title,name:brand,author:brand,search:false,link:type==='home'?'/':path.slice(1),
      ...(type==='404'?{'no-index-all':true}:{})}, html)
  }
  for (const story of stories) {
    const [prefix,suffix] = render({...common,page:{type:'story',story,path:story.path}}).split('<!--BODY-->')
    if (!suffix) throw Error('Missing story layout')
    const link = story.path.slice(1)
    page(link.slice(0,-1)+'.md',{layout:'brief',title:story.title,link,author:brand,date:story.date.slice(0,19).replace('T',' ')+' +0000',
      tags:story.tags,description:story.body.replaceAll('`',''),prefix,suffix},'\n'+story.body)
  }
  // Roq indexes the title, text and tags. Keep edition credits out of the searchable prose.
  page('search-meta.json',null,JSON.stringify(Object.fromEntries(stories.map(s => [s.path, searchCredit(s)]))))
  page('search-index.json',null,'{#include fm/search-index.json /}')
  page('sitemap.xml',null,'{#include fm/sitemap.xml /}')
  page('rss.xml',null,rss(stories,origin+base))
  if (existsSync(manifest)) for (const old of JSON.parse(readFileSync(manifest,'utf8'))) {
    if (!generated.has(old) && /^(?:briefs|topics)\/[a-z0-9-]+\.(?:md|html)$/.test(old)
      && existsSync('content/'+old)) unlinkSync('content/'+old)
  }
  write(manifest,null,JSON.stringify([...generated]))
  console.log('Prepared',stories.length,'briefs at',origin+base)
}

if (import.meta.main) prepare(storiesForBuild())
