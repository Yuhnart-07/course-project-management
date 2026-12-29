export function show(dialog, opener) {
  dialog.addEventListener('close', () => opener.focus(), {once:true})
  dialog.showModal()
}
document.addEventListener('click', e => {
  const button = e.target.closest('[data-modal]')
  if (button) show(document.getElementById(button.dataset.modal),button)
  if (e.target.closest('[data-close]')) e.target.closest('dialog').close()
})
document.addEventListener('keydown', e => {
  const dialog = e.target.closest('dialog[open]')
  if (!dialog || e.key !== 'Tab') return
  const items = [...dialog.querySelectorAll('a[href],button,input,select,textarea,[tabindex]')]
    .filter(el => el.tabIndex >= 0 && !el.matches(':disabled') && el.getClientRects().length)
  const from = e.shiftKey ? items[0] : items.at(-1)
  if (e.target === from || !items.includes(e.target)) {
    e.preventDefault()
    ;(e.shiftKey ? items.at(-1) : items[0])?.focus()
  }
})
