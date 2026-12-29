document.addEventListener('click', e => {
  if (e.target.closest('[data-dismiss]')) e.target.closest('[role=status]').remove()
})
