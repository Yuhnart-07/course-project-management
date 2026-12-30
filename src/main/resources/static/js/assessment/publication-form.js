// Đếm ký tự Unicode cho lý do trả lại, điều khiển confirm-dialog cho Công bố/Trả lại và chống kẹt bfcache.
function countCodePoints(text) {
  return Array.from(text ?? '').length
}

function initPublicationForms() {
  const publishForm = document.getElementById('publication-publish-form')
  const publishDialog = document.getElementById('confirm-publish')
  const publishTrigger = document.querySelector('[data-publish-trigger]')
  const publishAccept = publishDialog ? publishDialog.querySelector('[data-accept]') : null

  const returnForm = document.getElementById('publication-return-form')
  const returnDialog = document.getElementById('confirm-return')
  const returnTrigger = document.querySelector('[data-return-trigger]')
  const returnAccept = returnDialog ? returnDialog.querySelector('[data-accept]') : null
  const reasonInput = document.getElementById('return-reason')
  const reasonCount = document.getElementById('return-reason-count')

  const updateCount = (preserveServerInvalid) => {
    if (!reasonInput) return
    const len = countCodePoints(reasonInput.value)
    if (reasonCount) {
      reasonCount.textContent = `${len} / 2.000`
    }
    if (!preserveServerInvalid) {
      const invalid = reasonInput.value.trim().length === 0 || len > 2000
      reasonInput.setAttribute('aria-invalid', invalid ? 'true' : 'false')
    }
  }

  if (reasonInput) {
    updateCount(true)
    reasonInput.addEventListener('input', () => updateCount(false))
  }

  if (publishForm && publishTrigger) {
    publishForm.addEventListener('submit', (e) => {
      if (e.defaultPrevented) return
      publishForm.setAttribute('aria-busy', 'true')
      publishTrigger.disabled = true
    })
  }

  if (returnTrigger && returnDialog && returnAccept && returnForm && reasonInput) {
    returnTrigger.addEventListener('click', () => {
      const len = countCodePoints(reasonInput.value)
      if (reasonInput.value.trim().length === 0 || len > 2000) {
        reasonInput.setAttribute('aria-invalid', 'true')
        reasonInput.focus()
        return
      }
      if (typeof returnDialog.showModal === 'function') {
        returnDialog.showModal()
      } else {
        returnForm.submit()
      }
    })
    returnAccept.addEventListener('click', () => {
      returnAccept.disabled = true
      returnTrigger.disabled = true
      returnDialog.close('accept')
      returnForm.submit()
    })
  }

  window.addEventListener('pageshow', (event) => {
    if (event.persisted) {
      if (publishForm) publishForm.removeAttribute('aria-busy')
      if (publishTrigger) publishTrigger.disabled = false
      if (publishAccept) publishAccept.disabled = false
      if (returnTrigger) returnTrigger.disabled = false
      if (returnAccept) returnAccept.disabled = false
    }
  })
}

if (document.readyState === 'loading') {
  document.addEventListener('DOMContentLoaded', initPublicationForms)
} else {
  initPublicationForms()
}
