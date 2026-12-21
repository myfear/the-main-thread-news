const button = document.querySelector('.copy-link')
const label = button.querySelector('span')
const fallback = document.querySelector('.manual-copy')
const link = fallback.querySelector('input')
let timer

function reset() {
  button.classList.remove('copied')
  label.textContent = 'Copy link'
}

button.hidden = false
button.addEventListener('click', async () => {
  try {
    await navigator.clipboard.writeText(link.value)
  } catch {
    clearTimeout(timer)
    reset()
    fallback.hidden = false
    link.focus()
    link.select()
    return
  }
  fallback.hidden = true
  button.classList.add('copied')
  label.textContent = 'Copied'
  clearTimeout(timer)
  timer = setTimeout(reset, 2000)
})
