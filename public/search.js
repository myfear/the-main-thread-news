import { createSearch } from './brief-search.js'

const panel = document.getElementById('search-panel')
const base = panel.dataset.base
const main = document.querySelector('main')
const toggle = document.getElementById('open')
const input = document.getElementById('query')
const status = document.getElementById('status')
const hint = status.textContent
const results = document.getElementById('results')
const partial = document.getElementById('partial')
const more = partial.querySelector('ul')
const recovery = panel.querySelector('.recovery')
const topics = panel.querySelectorAll('[data-topic]')
const current = document.querySelectorAll('[aria-current="page"]')
let pending
let request = 0

async function json(path) {
  const response = await fetch(base + path, { signal: AbortSignal.timeout(15000) })
  if (!response.ok) throw Error('Search data unavailable')
  return response.json()
}

// The bundled Lunr distribution is a classic script. Load it only for a real query.
function library() {
  if (window.lunr) return Promise.resolve()
  return new Promise((resolve, reject) => {
    const script = document.createElement('script')
    const timer = setTimeout(() => {
      script.remove()
      reject(Error('Search library timed out'))
    }, 15000)
    script.onload = script.onerror = () => {
      clearTimeout(timer)
      script.remove()
      if (window.lunr) resolve()
      else reject(Error('Search library unavailable'))
    }
    script.src = base + 'lunr.min.js'
    document.head.append(script)
  })
}

async function load() {
  const [index, credits] = await Promise.all([
    json('search-index.json'), json('search-meta.json'), library()
  ])
  const docs = new Map()
  for (const row of Object.values(index)) {
    // Only canonical local briefs may become result links, even at a Pages project path.
    const path = new URL(row.url, location.href).pathname
    const match = path.match(/\/briefs\/([a-z0-9-]+)(?:\/(?:index\.html)?)?$/)
    if (!match) continue
    const key = '/briefs/' + match[1] + '/'
    if (!credits[key]) throw Error('Search data is out of sync')
    docs.set(key, {
      url: base + key.slice(1), title: row.title, tags: row.tags,
      text: row.content || row.summary, publisher: credits[key].publisher, edition: credits[key].edition
    })
  }
  return createSearch(window.lunr, [...docs.values()], Array.from(topics, item => item.dataset.topic))
}

function list(container, hits) {
  const fragment = document.createDocumentFragment()
  for (const hit of hits) {
    const item = document.createElement('li')
    const link = document.createElement('a')
    link.href = hit.url
    link.textContent = hit.title
    const credit = document.createElement('span')
    credit.textContent = [hit.publisher, hit.edition].join(' · ')
    item.append(link, credit)
    if (hit.excerpt) {
      const excerpt = document.createElement('p')
      excerpt.textContent = hit.excerpt
      item.append(excerpt)
    }
    fragment.append(item)
  }
  container.append(fragment)
}

async function search(saved) {
  const id = ++request
  const query = input.value.trim().toLowerCase()
  results.replaceChildren()
  more.replaceChildren()
  partial.hidden = recovery.hidden = true
  partial.open = false
  for (const item of topics) item.hidden = item.dataset.topic.toLowerCase() !== query
  if (!/[\p{L}\p{N}]/u.test(query)) {
    status.textContent = hint
    return
  }
  status.textContent = 'Searching…'
  try {
    pending ??= load().catch(error => {
      pending = undefined
      throw error
    })
    const find = await pending
    if (id !== request) return
    const hits = find(query)
    const n = hits.matches.length
    const extra = hits.partial.length
    status.textContent = extra
      ? (n ? n + (n === 1 ? ' brief matches' : ' briefs match') : 'No briefs match') +
        ' all terms. ' + extra + ' partial ' + (extra === 1 ? 'match.' : 'matches.')
      : n ? n + (n === 1 ? ' matching brief' : ' matching briefs') : 'No matches. Try another keyword or publisher.'
    list(results, hits.matches)
    if (extra) {
      partial.hidden = false
      partial.querySelector('summary').textContent = 'Partial matches (' + extra + ')'
      partial.open = saved?.expanded ?? !n
      list(more, hits.partial)
    }
    if (saved?.href) {
      await document.fonts.ready
      if (id !== request) return
      const link = [...panel.querySelectorAll('a')].find(a => a.href === saved.href)
      if (link) {
        link.focus({ preventScroll: true })
        window.scrollTo(0, saved.scroll)
      }
    }
  } catch {
    if (id !== request) return
    status.textContent = 'Search could not load.'
    recovery.hidden = false
  }
}

function show(open, saved) {
  panel.hidden = !open
  main.hidden = open
  toggle.setAttribute('aria-expanded', String(open))
  document.querySelector('.skip').href = open ? '#query' : '#main'
  for (const link of current) {
    if (open) link.removeAttribute('aria-current')
    else link.setAttribute('aria-current', 'page')
  }
  if (open) {
    if (saved) input.value = saved.query
    input.focus()
    input.select()
    search(saved)
  } else {
    request++
    history.replaceState({ ...history.state, newsSearch: null }, '')
    toggle.focus()
  }
}

// Save only this history entry. Back can rebuild the list even without the page cache.
panel.addEventListener('click', event => {
  const link = event.target.closest('a')
  if (!link) return
  const newsSearch = { query: input.value, href: link.href, expanded: partial.open, scroll: window.scrollY }
  history.replaceState({ ...history.state, newsSearch }, '')
})
input.addEventListener('input', () => search())
toggle.addEventListener('click', () => show(panel.hidden))
document.getElementById('retry').addEventListener('click', () => {
  input.focus()
  search()
})
document.getElementById('close').addEventListener('click', () => show(false))
document.addEventListener('keydown', event => {
  if (!event.defaultPrevented && event.key === 'Escape' && !panel.hidden) {
    event.preventDefault()
    show(false)
  }
})
toggle.hidden = false
if (history.state?.newsSearch) show(true, history.state.newsSearch)
