// Load the Roq search data and Lunr on first use. All links point back to this site.
(() => {
  const panel = document.getElementById('search-panel')
  const base = panel.dataset.base
  const main = document.querySelector('main')
  const toggle = document.getElementById('open')
  const input = document.getElementById('query')
  const status = document.getElementById('status')
  const results = document.getElementById('results')
  let pending

  function library() {
    if (window.lunr) return Promise.resolve()
    return new Promise((resolve, reject) => {
      const script = document.createElement('script')
      script.onload = resolve
      script.onerror = reject
      script.src = base + 'lunr.min.js'
      document.head.append(script)
    })
  }

  async function load() {
    const [response] = await Promise.all([fetch(base + 'search-index.json'), library()])
    if (!response.ok) throw Error()
    const rows = Object.values(await response.json())
    const docs = new Map()
    for (const row of rows) {
      // Only include pages with canonical brief paths, regardless of site origin.
      const path = new URL(row.url, location.href).pathname
      const match = path.match(/\/briefs\/([a-z0-9-]+)(?:\/(?:index\.html)?)?$/)
      if (!match) continue
      const url = base + 'briefs/' + match[1] + '/'
      docs.set(url, {
        url,
        title: row.title,
        text: [row.summary, row.content, docs.get(url)?.text].join(' ')
      })
    }
    const index = window.lunr(function () {
      this.ref('url')
      this.field('title', { boost: 6 })
      this.field('text')
      for (const doc of docs.values()) this.add(doc)
    })
    return { docs, index }
  }

  async function search() {
    const raw = input.value
    const query = raw.toLowerCase().match(/[\p{L}\d]+/gu)
    results.replaceChildren()
    if (!query) {
      status.textContent = 'Try Java, MCP or Quarkus.'
      return
    }
    status.textContent = 'Searching…'
    try {
      pending ||= load()
      const { docs, index } = await pending
      if (panel.hidden || input.value !== raw) return
      const hits = index.query(q => {
        for (const word of query) {
          q.term(word)
          q.term(word, { wildcard: window.lunr.Query.wildcard.TRAILING, usePipeline: false })
        }
      })
      status.textContent = hits.length
        ? hits.length + (hits.length === 1 ? ' brief' : ' briefs')
        : 'No briefs found. Try a different keyword.'
      const list = document.createDocumentFragment()
      for (const { ref } of hits) {
        const link = document.createElement('a')
        link.href = ref
        link.textContent = docs.get(ref).title
        const item = document.createElement('li')
        item.append(link)
        list.append(item)
      }
      results.replaceChildren(list)
    } catch {
      pending = undefined
      status.textContent = 'Search could not load. Try again or browse the archive.'
    }
  }

  function show(open) {
    panel.hidden = !open
    main.hidden = open
    toggle.setAttribute('aria-expanded', String(open))
    document.querySelector('.skip').href = open ? '#query' : '#main'
    if (open) {
      input.focus()
      input.select()
      search()
    } else {
      toggle.focus()
    }
  }
  input.addEventListener('input', search)
  toggle.addEventListener('click', () => show(panel.hidden))
  document.getElementById('close').addEventListener('click', () => show(false))
  document.addEventListener('keydown', event => {
    if (event.key === 'Escape' && !panel.hidden) {
      event.preventDefault()
      show(false)
    }
  })
  toggle.hidden = false
})()
