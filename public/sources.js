const directory = document.querySelector('.directory')
const types = [...directory.querySelectorAll('.types button')]
const rows = [...directory.querySelectorAll('tbody')]
const headings = directory.querySelectorAll('th[data-topic]')
const select = directory.querySelector('select')
const clear = directory.querySelector('.clear')
const empty = directory.querySelector('.no-matches')
let type = ''
let topic = ''

function show() {
  const matching = rows.filter(row => !topic ||
    Array.from(row.querySelectorAll('.match')).some(cell => cell.dataset.topic === topic))
  for (const button of types) {
    const key = button.dataset.type
    button.setAttribute('aria-pressed', key === type)
    button.querySelector('b').textContent = matching.filter(row => !key || row.dataset.type === key).length
  }
  for (const heading of headings) {
    heading.querySelector('button').setAttribute('aria-pressed', heading.dataset.topic === topic)
  }
  for (const cell of directory.querySelectorAll('[data-topic]')) {
    cell.classList.toggle('active', cell.dataset.topic === topic)
  }
  let count = 0
  for (const row of rows) {
    row.hidden = !matching.includes(row) || (type !== '' && row.dataset.type !== type)
    if (!row.hidden) count++
  }
  select.value = topic
  clear.hidden = !type && !topic
  empty.hidden = count > 0
  directory.querySelector('[role=status]').textContent =
    `${count} ${count === 1 ? 'source' : 'sources'}` + (topic ? ' · ' + topic : '')
}

for (const button of types) {
  button.addEventListener('click', () => {
    type = button.dataset.type
    show()
  })
}
for (const heading of headings) {
  const button = heading.querySelector('button')
  button.disabled = false
  button.addEventListener('click', () => {
    topic = topic === heading.dataset.topic ? '' : heading.dataset.topic
    show()
  })
}
select.addEventListener('change', () => {
  topic = select.value
  show()
})
function reset() {
  type = topic = ''
  show()
  types[0].focus()
}
clear.addEventListener('click', reset)
empty.querySelector('button').addEventListener('click', reset)

// The static table includes every detail. Only collapse rows when their controls work.
for (const button of directory.querySelectorAll('[aria-controls]')) {
  const panel = document.getElementById(button.getAttribute('aria-controls'))
  function toggle() {
    panel.hidden = !panel.hidden
    button.setAttribute('aria-expanded', !panel.hidden)
  }
  button.addEventListener('click', toggle)
  button.disabled = false
  toggle()
}
show()
directory.querySelector('.types').hidden = false
directory.querySelector('.assist').hidden = false
