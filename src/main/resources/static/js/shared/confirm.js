import {show} from './modal.js'
let approved
document.addEventListener('submit', e => {
  const button = e.submitter
  if (e.target.matches('[aria-busy=true]')) {
    e.preventDefault()
    return
  }
  if (e.defaultPrevented || !button?.dataset.confirm || approved === button) return
  e.preventDefault()
  const dialog = document.getElementById(button.dataset.confirm)
  if (!dialog || dialog.open) return
  dialog.returnValue = ''
  dialog.addEventListener('close', () => {
    if (dialog.returnValue !== 'accept' || !button.isConnected) return
    approved = button
    try { button.form.requestSubmit(button) } finally { approved = null }
  }, {once:true})
  show(dialog,button)
},true)
document.addEventListener('click', e => {
  if (e.target.closest('[data-accept]')) e.target.closest('dialog').close('accept')
})
