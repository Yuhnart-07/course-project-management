for (const form of document.querySelectorAll('[data-submission-form]')) {
  const error = form.querySelector('[data-submission-error]')
  const status = form.querySelector('[data-submission-status]')
  const fields = ['file', 'description', 'repositoryUrl']
  let inFlight = false

  function resetState() {
    inFlight = false
    form.removeAttribute('aria-busy')
    form.querySelectorAll('[data-pending]').forEach(button => {
      delete button.dataset.pending
      button.removeAttribute('aria-disabled')
    })
    status.textContent = ''
  }

  window.addEventListener('pageshow', event => {
    if (event.persisted) resetState()
  })

  function showError(message) {
    error.textContent = message
    error.hidden = false
    error.focus()
  }

  form.addEventListener('submit', async event => {
    event.preventDefault()
    if (inFlight) return

    const body = new FormData(form)
    const milestone = body.get('milestoneId')
    for (const field of fields) {
      const id = field + '-' + milestone
      body.set(field, body.get(id))
      body.delete(id)
    }
    inFlight = true
    form.setAttribute('aria-busy', 'true')
    error.hidden = true
    status.textContent = 'Đang gửi bài…'

    try {
      const response = await fetch(form.action, {
        method: 'POST',
        credentials: 'same-origin',
        headers: { [form.dataset.csrfHeader]: form.dataset.csrfToken },
        body,
        redirect: 'error'
      })
      if (response.status === 403 || response.status === 404) {
        document.querySelector('main').replaceChildren()
        window.location.replace(form.action)
        return
      }
      if (response.status === 413) {
        showError('Tệp hoặc yêu cầu vượt giới hạn. Hãy chọn lại tệp PDF hoặc ZIP tối đa 20 MiB.')
        return
      }
      const result = response.headers.get('Content-Type')?.includes('application/json')
        ? await response.json() : null
      if (response.ok && result?.submissionId) {
        const url = new URL(form.action)
        url.searchParams.set('received', result.submissionId)
        window.location.replace(url)
        return
      }
      showError(result?.message ?? 'Chưa xác nhận được bài nộp. Hãy kiểm tra lịch sử trước khi thử lại.')
    } catch {
      showError('Chưa nhận được phản hồi. Bạn có thể gửi lại cùng dữ liệu để kiểm tra kết quả.')
    } finally {
      resetState()
    }
  })
}
