// Tính tổng điểm dự kiến bằng số nguyên (tránh sai số IEEE-754), cảnh báo thay đổi chưa lưu nháp và chống kẹt bfcache.
const SCALE_SCORE = 100
const SCALE_WEIGHT = 10000

function parseScaled(raw, scale) {
  const s = (raw ?? '').trim()
  if (!/^\d+(\.\d+)?$/.test(s)) return null
  const [intPart, fracPart = ''] = s.split('.')
  const digits = String(Math.round(Math.log10(scale)))
  const padded = (fracPart + '0'.repeat(Number(digits))).slice(0, Number(digits))
  return BigInt(intPart) * BigInt(scale) + BigInt(padded)
}

function isStrictScore(raw) {
  const s = (raw ?? '').trim()
  if (s === '') return true
  if (!/^\d{1,2}(\.\d{1,2})?$/.test(s)) return false
  const val = Number(s)
  return val >= 0 && val <= 10
}

function formatHalfUpTwoDecimals(weightedSumScaled) {
  // weightedSumScaled = score*100 * weight*10000 = total * 10^8
  // Want rounded (total * 100), so divide by 10^6 with HALF_UP.
  const divisor = 1000000n
  const half = 500000n
  const rounded = (weightedSumScaled + half) / divisor
  const whole = rounded / 100n
  const frac = String(rounded % 100n).padStart(2, '0')
  return `${whole}.${frac}`
}

function initGradingForm() {
  const draftForm = document.querySelector('[data-grading-draft-form]')
  if (!draftForm) return

  let dirty = false
  const finalizeTrigger = document.querySelector('[data-finalize-trigger]')
  const unsavedWarning = document.getElementById('unsaved-warning')
  const finalizeDialog = document.getElementById('confirm-finalize')
  const finalizeForm = document.getElementById('grading-finalize-form')
  const finalizeAccept = document.querySelector('[data-finalize-accept]')
  const saveBtn = draftForm.querySelector('[data-save-draft-btn]')

  const updateRowTotals = (preserveServerInvalid = false) => {
    for (const row of draftForm.querySelectorAll('tbody tr[data-student-id]')) {
      const inputs = row.querySelectorAll('input[data-score-input]')
      let sum = 0n
      let complete = inputs.length > 0
      for (const input of inputs) {
        const raw = input.value.trim()
        const valid = isStrictScore(raw)
        if (!preserveServerInvalid) {
          input.setAttribute('aria-invalid', valid ? 'false' : 'true')
        }
        if (raw === '' || !valid) {
          complete = false
          continue
        }
        const score = parseScaled(raw, SCALE_SCORE)
        const weight = parseScaled(input.dataset.weight, SCALE_WEIGHT)
        if (score === null || weight === null) {
          complete = false
          continue
        }
        sum += score * weight
      }
      const totalCell = row.querySelector('[data-weighted-total]')
      if (totalCell) {
        totalCell.textContent = complete ? formatHalfUpTwoDecimals(sum) : '—'
      }
    }
  }

  const markDirty = () => {
    dirty = true
    if (unsavedWarning) unsavedWarning.hidden = false
    if (finalizeTrigger) finalizeTrigger.disabled = true
  }

  draftForm.addEventListener('input', (e) => {
    if (e.target.matches('input[data-score-input], textarea')) {
      markDirty()
      if (e.target.matches('input[data-score-input]')) {
        const valid = isStrictScore(e.target.value.trim())
        e.target.setAttribute('aria-invalid', valid ? 'false' : 'true')
        updateRowTotals(true)
      }
    }
  })

  draftForm.addEventListener('change', (e) => {
    if (e.target.matches('input[type="checkbox"]')) {
      markDirty()
    }
  })

  draftForm.addEventListener('submit', () => {
    dirty = false
    if (saveBtn) {
      saveBtn.disabled = true
      draftForm.setAttribute('aria-busy', 'true')
    }
  })

  if (finalizeAccept && finalizeForm && finalizeDialog) {
    finalizeAccept.addEventListener('click', () => {
      if (dirty) {
        finalizeDialog.close()
        if (unsavedWarning) unsavedWarning.hidden = false
        return
      }
      finalizeAccept.disabled = true
      finalizeDialog.close('accept')
      finalizeForm.submit()
    })
  }

  window.addEventListener('pageshow', (event) => {
    if (event.persisted) {
      draftForm.removeAttribute('aria-busy')
      if (saveBtn) saveBtn.disabled = false
      if (finalizeAccept) finalizeAccept.disabled = false
    }
  })

  updateRowTotals(true)
}

if (document.readyState === 'loading') {
  document.addEventListener('DOMContentLoaded', initGradingForm)
} else {
  initGradingForm()
}
