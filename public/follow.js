const follow = document.querySelector('.follow')
const address = document.getElementById('feed-url')
const copy = document.getElementById('copy-feed')
const status = follow.querySelector('[role=status]')

copy.hidden = false
address.addEventListener('click', () => address.select())
copy.addEventListener('click', async () => {
  try {
    await navigator.clipboard.writeText(address.value)
    status.textContent = 'Feed URL copied'
  } catch {
    address.focus()
    address.select()
    status.textContent = 'Copy the selected feed address manually.'
  }
})

follow.addEventListener('toggle', () => { status.textContent = '' })
document.addEventListener('click', event => {
  if (!follow.contains(event.target)) follow.open = false
})
document.addEventListener('focusin', event => {
  if (!follow.contains(event.target)) follow.open = false
})
document.addEventListener('keydown', event => {
  if (event.key === 'Escape' && follow.open) {
    event.preventDefault()
    follow.open = false
    follow.querySelector('summary').focus()
  }
})
