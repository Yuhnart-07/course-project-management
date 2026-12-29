function select(tab) {
  const tabs = tab.closest('[role=tablist]').querySelectorAll('[role=tab]')
  for (const item of tabs) {
    item.tabIndex = item === tab ? 0 : -1
    item.setAttribute('aria-selected',String(item === tab))
    document.getElementById(item.getAttribute('aria-controls')).hidden = item !== tab
  }
  tab.focus()
}
document.addEventListener('click', e => {
  const tab = e.target.closest('[role=tab]')
  if (tab) select(tab)
})
document.addEventListener('keydown', e => {
  if (e.target.matches('[role=tab]')) {
    const tabs = [...e.target.closest('[role=tablist]').querySelectorAll('[role=tab]')]
    const index = tabs.indexOf(e.target)
    const next = {ArrowRight:index+1,ArrowLeft:index-1,Home:0,End:tabs.length-1}[e.key]
    if (next !== undefined) {
      e.preventDefault()
      tabs[(next+tabs.length)%tabs.length].click()
    }
  }
  if (e.target.matches('.scroll') && ['ArrowLeft','ArrowRight'].includes(e.key)) {
    e.preventDefault()
    e.target.scrollBy(e.key === 'ArrowRight' ? 100 : -100,0)
  }
})
