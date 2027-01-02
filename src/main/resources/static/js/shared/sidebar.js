const narrow = matchMedia('(max-width:1023px)')
function toggle(open, restoreFocus = true) {
  const nav = document.querySelector('.sidebar')
  const trigger = document.querySelector('[data-open-nav]')
  if (!nav || !trigger) return
  nav.classList.toggle('open', open)
  document.querySelector('.workspace').inert = open
  trigger.setAttribute('aria-expanded', String(open))
  if (open) nav.querySelector('[data-close-nav]').focus()
  else if (restoreFocus && narrow.matches) trigger.focus()
}
document.addEventListener('click', e => {
  if (e.target.closest('[data-open-nav]')) toggle(true)
  if (e.target.closest('[data-close-nav]')) toggle(false)
})
document.addEventListener('keydown', e => {
  if (e.key === 'Escape' && document.querySelector('.sidebar.open')) toggle(false)
})
narrow.addEventListener('change', () => toggle(false, false))
document.addEventListener('change', e => {
  if (e.target.matches('[data-class-picker]')) location.assign(e.target.value)
})
