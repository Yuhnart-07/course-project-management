for (const form of document.querySelectorAll('[data-topic-form]')) {
  const topic = form.querySelector('select[name=topic]')
  const proposal = form.querySelector('[data-proposal]')
  function syncProposal() {
    proposal.hidden = topic.value !== '' && topic.value !== 'unavailable'
  }
  topic.addEventListener('change', syncProposal)
  window.addEventListener('pageshow', syncProposal)
  syncProposal()
}
