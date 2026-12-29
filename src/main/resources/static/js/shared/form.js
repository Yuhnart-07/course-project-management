function reset(form) {
  form.removeAttribute('aria-busy')
  form.querySelectorAll('[data-pending]').forEach(button => {
    button.removeAttribute('aria-disabled')
    delete button.dataset.pending
  })
}
document.addEventListener('submit', e => {
  const form = e.target
  if (form.matches('[aria-busy=true]')) e.preventDefault()
  if (e.defaultPrevented || form.method !== 'post') return
  form.setAttribute('aria-busy','true')
  if (e.submitter) {
    e.submitter.dataset.pending = ''
    e.submitter.setAttribute('aria-disabled','true')
  }
  queueMicrotask(() => { if (e.defaultPrevented) reset(form) })
},true)
window.addEventListener('pageshow', () => document.querySelectorAll('form[aria-busy=true]').forEach(reset))
document.addEventListener('reset', e => {
  reset(e.target)
  e.target.querySelectorAll('.field output').forEach(out => { out.textContent = '' })
})
document.querySelector('[data-errors]')?.focus()
document.addEventListener('change', e => {
  if (!e.target.matches('input[type=file]')) return
  const file = e.target.files[0]
  const out = e.target.closest('.field')?.querySelector('output')
  if (out) out.textContent = file ? file.name + ' · ' + file.size.toLocaleString('vi-VN') + ' byte' : ''
})
