// Keep the archive deep link for new tabs, modified clicks and readers without JS.
const article = document.querySelector('.detail')
const edition = article.querySelector('.edition-link')
const issue = document.querySelector('.issue')
const close = issue.querySelector('button')

function showIssue(open) {
  article.hidden = open
  issue.hidden = !open
  if (open) {
    close.focus({ preventScroll: true })
    window.scrollTo(0, 0)
  } else {
    edition.focus()
  }
}

edition.addEventListener('click', event => {
  if (event.button || event.metaKey || event.ctrlKey || event.shiftKey || event.altKey) return
  event.preventDefault()
  showIssue(true)
})
close.addEventListener('click', () => showIssue(false))
issue.addEventListener('keydown', event => {
  if (event.key === 'Escape') {
    event.preventDefault()
    showIssue(false)
  }
})
