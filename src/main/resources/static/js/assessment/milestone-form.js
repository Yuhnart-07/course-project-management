// Progressive enhancement for UC-028/UC-029 (allowLate) and UC-064 (ON_TIME / LATE_WINDOW).
// Server always re-validates every rule regardless of client UI state.

function syncMilestoneForm() {
  const form = document.querySelector('[data-milestone-form]')
  if (!form) return
  const toggle = form.querySelector('[data-allow-late-toggle]')
  const group = form.querySelector('[data-closes-at-group]')
  const input = group?.querySelector('input')
  if (!toggle || !group) return
  const update = () => {
    const enabled = toggle.checked
    group.hidden = !enabled
    if (input) input.disabled = !enabled
  }
  toggle.addEventListener('change', update)
  update()
}

function syncExtensionForm() {
  const form = document.querySelector('[data-extension-form]')
  if (!form) return
  const dueGroup = form.querySelector('[data-due-after-group]')
  const dueInput = dueGroup?.querySelector('input')
  const resolveGroup = form.querySelector('[data-resolve-exception-group]')
  const resolveCheckbox = resolveGroup?.querySelector('input[type="checkbox"]')
  const projectSelect = form.querySelector('select[name="projectId"]')
  const kindRadios = form.querySelectorAll('input[name="kind"]')
  const update = () => {
    const selected = form.querySelector('input[name="kind"]:checked')?.value || 'ON_TIME'
    const isOnTime = selected === 'ON_TIME'
    const canConfirm = isOnTime && resolveGroup?.dataset.projectId === projectSelect?.value
    if (dueGroup) dueGroup.hidden = !isOnTime
    if (dueInput) dueInput.disabled = !isOnTime
    if (resolveGroup) resolveGroup.hidden = !canConfirm
    if (resolveCheckbox && !canConfirm) resolveCheckbox.checked = false
  }
  kindRadios.forEach(r => r.addEventListener('change', update))
  projectSelect?.addEventListener('change', update)
  update()
}

syncMilestoneForm()
syncExtensionForm()
