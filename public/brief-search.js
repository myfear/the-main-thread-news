const words = text => text.normalize().toLowerCase().match(/[\p{L}\p{N}][\p{L}\p{N}\p{M}]*/gu) ?? []

// Find the first body hit on demand, without storing positions for every token.
function excerpt(text, metadata) {
  const parts = text.trim().split(/\s+/)
  const at = parts.findIndex(part => words(part).some(word => metadata[word]?.text))
  const start = Math.max(0, at - 8)
  const end = at + 13
  return (start ? '… ' : '') + parts.slice(start, end).join(' ') + (end < parts.length ? ' …' : '')
}

export function createSearch(lunr, docs, topicNames = []) {
  const byUrl = new Map(docs.map(doc => [doc.url, doc]))
  const topics = new Set(topicNames.flatMap(words))
  const index = lunr(function () {
    // Keep technical names and versions intact and use the same tokens on both sides.
    this.pipeline.reset()
    this.searchPipeline.reset()
    this.ref('url')
    this.field('title', { boost: 8 })
    this.field('tags', { boost: 3 })
    this.field('publisher', { boost: 2 })
    this.field('text')
    for (const doc of docs) {
      const tags = doc.tags.flatMap(words)
      for (const tag of tags) topics.add(tag)
      this.add({
        url: doc.url, title: words(doc.title), tags,
        publisher: words(doc.publisher ?? ''), text: words(doc.text)
      })
    }
  })

  return raw => {
    const result = { matches: [], partial: [] }
    const terms = words(raw)
    const last = terms.at(-1)
    if (!last) return result
    // Only complete the last word. Java must not expand to JavaScript, or 25 to 250.
    const prefix = !topics.has(last) && /\p{L}/u.test(last) ? terms.pop() : null
    const hits = index.query(q => {
      q.term(terms)
      if (prefix) q.term(prefix, { wildcard: lunr.Query.wildcard.TRAILING })
    })
    for (const { ref, matchData: { metadata } } of hits) {
      const complete = terms.every(word => metadata[word]) &&
        (!prefix || Object.keys(metadata).some(word => word.startsWith(prefix)))
      const fields = Object.values(metadata)
      const bodyOnly = !fields.some(hit => hit.title) && fields.some(hit => hit.text)
      const doc = byUrl.get(ref)
      const group = complete ? result.matches : result.partial
      group.push(bodyOnly ? { ...doc, excerpt: excerpt(doc.text, metadata) } : doc)
    }
    return result
  }
}
