const zones = {
  berlin: ['Europe/Berlin', 13],
  pacific: ['America/Los_Angeles', 17]
}

// 07:xx is outside the ambiguous hours on both sides of the Atlantic.
export function slot(id) {
  if (!/^\d{4}-\d{2}-\d{2}-(berlin|pacific)$/.test(id)) throw Error('Invalid edition name')
  const day = id.slice(0, 10)
  const [timeZone, minute] = zones[id.slice(11)]
  // Both cities have crossed any DST boundary by 16:00 UTC on this date.
  const at = new Date(day + 'T16:00:00Z')
  if (at.toISOString().slice(0, 10) !== day) throw Error('Invalid date')
  const offset = new Intl.DateTimeFormat('en', {timeZone, timeZoneName:'longOffset'})
    .formatToParts(at).find(p => p.type === 'timeZoneName').value.slice(3)
  return {id, until:new Date(day + 'T07:' + minute + ':00' + offset).toISOString()}
}

export function recent(count, now = new Date()) {
  const slots = []
  for (let d = 0; slots.length < count; d++) {
    const day = new Date(+now - d * 86400000).toISOString().slice(0,10)
    for (const zone of ['pacific','berlin']) {
      const current = slot(day + '-' + zone)
      if (Date.parse(current.until) <= +now) slots.unshift(current)
      if (slots.length === count) break
    }
  }
  return slots
}
