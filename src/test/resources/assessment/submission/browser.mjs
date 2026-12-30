import {chromium} from 'playwright-core'
import assert from 'node:assert/strict'
import {mkdir} from 'node:fs/promises'

const [base, project, zip] = process.argv.slice(2)
const browser = await chromium.launch({channel: process.env.UI_BROWSER || (process.platform === 'win32' ? 'msedge' : 'chrome')})
try {
  const page = await browser.newPage()
  page.setDefaultTimeout(10000)
  const errors = []
  page.on('pageerror', error => errors.push(error.message))
  await page.goto(base + '/test-submission-session')
  const path = base + '/projects/' + project + '/submissions'
  await page.goto(path)
  const form = page.locator('[data-submission-form]').first()
  await mkdir('target/submission-browser', {recursive:true})
  for (const width of [390,767,768,1023,1024,1279,1280]) {
    await page.setViewportSize({width,height:900})
    await form.waitFor()
    assert.ok(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth + 1))
    await page.screenshot({path:'target/submission-browser/ui07-' + width + '.png'})
  }
  await form.getByLabel('Tệp báo cáo').setInputFiles(zip)
  await form.getByLabel('Mô tả').fill('Kiểm tra biên nhận')
  await form.getByRole('button',{name:'Nộp bài'}).focus()
  // Drop only the acknowledgement after the servlet has processed the upload.
  await page.evaluate(() => {
    const realFetch = window.fetch.bind(window)
    window.fetch = async (...args) => {
      const response = await realFetch(...args)
      if (args[1]?.method === 'POST') {
        window.fetch = realFetch
        document.body.dataset.testPostStatus = String(response.status)
        throw new TypeError('Simulated lost response')
      }
      return response
    }
  })
  await page.keyboard.press('Enter')
  const error = form.locator('[data-submission-error]')
  await error.waitFor({state:'visible'})
  assert.ok(await error.evaluate(el => el === document.activeElement))
  assert.equal(await page.locator('body').getAttribute('data-test-post-status'),'200')
  await form.getByRole('button',{name:'Nộp bài'}).focus()
  await page.keyboard.press('Enter')
  await page.waitForURL('**/submissions?received=*')
  assert.match(await page.locator('main').innerText(), /Đã tiếp nhận phiên bản 1/)
  assert.deepEqual(errors,[])
} finally {
  await browser.close()
}
