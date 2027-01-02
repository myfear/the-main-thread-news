// The publication and brief menus are native disclosures, including without JavaScript.
const menus = document.querySelectorAll('.topic-menu, .follow, .ai-source, .share')
let resetCopy = () => {}

for (const button of document.querySelectorAll('[data-copy]')) {
  const field = document.getElementById(button.dataset.copy)
  const manual = field.closest('.manual-copy')
  const label = button.querySelector('span')
  const original = label.textContent
  const promptStatus = button.closest('.preference')?.querySelector('[role=status]')
  button.hidden = false
  label.setAttribute('aria-live', 'polite')
  button.addEventListener('click', async () => {
    resetCopy()
    let timer
    function reset(menu) {
      if (menu && !menu.contains(button)) return
      clearTimeout(timer)
      button.classList.remove('copied')
      label.textContent = original
      if (manual) manual.hidden = true
      if (promptStatus) promptStatus.textContent = ''
      resetCopy = () => {}
    }
    resetCopy = reset
    try {
      await navigator.clipboard.writeText(field.value)
      if (resetCopy !== reset) return
      button.classList.add('copied')
      label.textContent = 'Copied'
      timer = setTimeout(reset, 2000)
    } catch {
      if (resetCopy !== reset) return
      if (manual) manual.hidden = false
      if (promptStatus) promptStatus.textContent = 'Copy the selected prompt manually.'
      field.focus()
      field.select()
    }
  })
}

for (const menu of menus) {
  menu.addEventListener('toggle', () => {
    if (!menu.open) {
      for (const nested of menu.querySelectorAll('details[open]')) nested.open = false
      resetCopy(menu)
    }
  })
}
document.addEventListener('click', event => {
  for (const menu of menus) {
    if (menu.open && !menu.contains(event.target)) menu.open = false
  }
  if (!event.target.closest('[data-copy], .manual-copy, .preference')) resetCopy()
})
document.addEventListener('keydown', event => {
  if (event.key !== 'Escape' || event.defaultPrevented) return
  const manual = document.querySelector('.manual-copy:not([hidden])')
  if (manual) {
    event.preventDefault()
    const field = manual.querySelector('input, textarea')
    resetCopy()
    document.querySelector('[data-copy="' + field.id + '"]').focus()
    return
  }
  // Close the innermost open disclosure first.
  const menu = Array.from(menus).findLast(item => item.open)
  if (menu) {
    event.preventDefault()
    menu.open = false
    menu.querySelector('summary').focus()
  }
})
