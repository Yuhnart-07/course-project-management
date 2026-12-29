function close(except, restore = false) {
  for (const menu of document.querySelectorAll('.dropdown .menu:not([hidden])')) {
    if (except && menu.parentElement.contains(except)) continue
    menu.hidden = true
    const button = menu.previousElementSibling
    button.setAttribute('aria-expanded','false')
    if (restore) button.focus()
  }
}
document.addEventListener('click', e => {
  const button = e.target.closest('.dropdown > button[aria-expanded]')
  close(button)
  if (!button) return
  const menu = button.nextElementSibling
  menu.hidden = !menu.hidden
  button.setAttribute('aria-expanded',String(!menu.hidden))
})
document.addEventListener('focusin', e => close(e.target))
document.addEventListener('keydown', e => {
  if (e.key === 'Escape' && document.querySelector('.menu:not([hidden])')) {
    e.preventDefault()
    close(null,true)
  }
})
