import {chromium} from 'playwright-core'
import {preview} from './serve.mjs'
import assert from 'node:assert/strict'
import {existsSync,readFileSync,writeFileSync,mkdirSync} from 'node:fs'
import {once} from 'node:events'

const server=preview().listen(0,'127.0.0.1')
await once(server,'listening')
const root='http://127.0.0.1:'+server.address().port
const browser=await chromium.launch({channel:process.env.UI_BROWSER || 'chrome',headless:true})
const page=await browser.newPage()
page.setDefaultTimeout(3500)
const errors=[], metrics=[]
page.on('pageerror',e=>errors.push(String(e)))
page.on('console',m=>{if(m.type()==='error') errors.push(m.location().url+' '+m.text())})
page.on('request',r=>{if(!r.url().startsWith(root+'/') || r.method()!=='GET') errors.push(r.url())})
page.on('response',r=>{if(r.status()!==200) errors.push(r.url())})
const dir='target/ui-evidence'
mkdirSync(dir,{recursive:true})
const loc=s=>page.locator(s)
const key=k=>page.keyboard.press(k)
const focus=s=>loc(s).evaluate(e=>e===document.activeElement)
async function capture(name,width,height){
  await page.setViewportSize({width,height})
  await loc('h1').waitFor()
  const m=await page.evaluate(async()=>{
    await document.fonts.ready
    const style=(s,k)=>document.querySelector(s)?getComputedStyle(document.querySelector(s))[k]:null
    return {width:innerWidth,height:innerHeight,overflow:[document.documentElement,...document.querySelectorAll('.workspace,main,.card')].filter(e=>e.scrollWidth>e.clientWidth+1).map(e=>e.className),
      background:style('body','backgroundColor'),navColor:style('.sidebar','backgroundColor'),
      card:style('.card','backgroundColor'),radius:style('.card','borderRadius'),gap:style('.stats','gap'),
      title:style('h1','fontSize'),font:style('body','fontFamily'),fonts:[...document.fonts].filter(f=>f.status==='loaded').map(f=>f.family),
      sidebar:document.querySelector('.sidebar')?.offsetWidth,bar:document.querySelector('.navbar')?.offsetHeight,
      main:document.querySelector('main')?.offsetWidth,cell:style('td','fontSize'),padding:style('.content','paddingLeft')}
  })
  metrics.push({name,...m})
  assert.equal(m.title,'24px',name)
  assert.equal(m.background,'rgb(243, 244, 247)')
  if(m.card){
    assert.equal(m.card,'rgb(255, 255, 255)')
    assert.equal(m.radius,'12px')
  }
  if(m.gap) assert.equal(m.gap,'16px')
  assert(m.fonts.includes('Inter'))
  assert.deepEqual(m.overflow,[],name+' '+width)
  if(m.bar){
    assert.equal(m.navColor,'rgb(255, 255, 255)')
    assert.equal(m.bar,56)
    assert.equal(m.sidebar,width>=1024?240:0)
    assert(m.main<=1400)
    assert.equal(m.padding,width>=1280?'24px':'16px')
  }
  if(m.cell) assert.equal(m.cell,'13.5px')
  await page.screenshot({path:dir+'/'+name+'-'+width+'.png'})
}
try {
  for(const url of ['/.env','/pom.xml','/target/','/db/seed/manifest.json','/assets/not.js'])
    assert.equal((await fetch(root+url)).status,404)
  assert.equal((await fetch(root+'/',{method:'POST'})).status,404)
  const sizes=[[1440,900],[1280,800],[1279,800],[1024,768],[1023,768],[768,1024],[767,920],[414,896],[390,844],[1920,1080]]
  for(const name of ['list','detail','review','form','auth','dashboard']){
    await page.goto(root+'/preview.html?sample='+name+'#'+name)
    for(const [w,h] of sizes) await capture(name,w,h)
  }
  await page.goto(root+'/')
  await loc('.account button').focus()
  await key('Enter')
  assert(await loc('.menu').isVisible())
  await key('Escape')
  assert(await focus('.account button'))
  await loc('#tab0').focus()
  await key('ArrowRight')
  assert(await loc('#panel1').isVisible())
  await key('ArrowLeft')
  await loc('[aria-label="Trang sau"]').click()
  await loc('input[type=search]').fill('không khớp')
  await loc('#clear').click()
  await loc('#sort').selectOption({index:1})
  await loc('#dataset').selectOption({index:1})
  assert.equal(await loc('tbody tr').count(),1)
  await loc('[data-row]').focus()
  await key('Enter')
  await key('Shift+Tab')
  assert(await focus('dialog [data-close].btn'))
  await key('Tab')
  await key('Escape')
  await page.waitForSelector('[data-row]:focus')
  await loc('#course').selectOption({index:1})
  assert.equal(await loc('tbody').count(),0)
  await page.setViewportSize({width:390,height:844})
  await loc('[data-open-nav]').click()
  await key('Escape')
  assert(await focus('[data-open-nav]'))
  await loc('[data-open-nav]').click()
  await page.setViewportSize({width:1280,height:800})
  await page.waitForSelector('.workspace:not([inert])')
  await page.goto(root+'/#review')
  assert.equal(await loc('td input[aria-label]').count(),6)
  await page.setViewportSize({width:390,height:844})
  await loc('.scroll').focus()
  await key('ArrowRight')
  assert(await loc('.scroll').evaluate(el=>el.scrollLeft>0 && el.scrollWidth>el.clientWidth))
  await page.setViewportSize({width:1280,height:800})
  await page.evaluate(()=>{
    window.actions=[]
    document.addEventListener('submit',e=>{
      if(!e.defaultPrevented) window.actions.push([...new FormData(e.target,e.submitter)])
    },true)
  })
  await loc('[data-confirm]').click()
  await key('Escape')
  await page.waitForSelector('[data-confirm]:focus')
  assert.equal(await page.evaluate(()=>actions.length),0)
  await loc('[data-confirm]').click()
  await loc('[data-accept]').click()
  await page.waitForFunction(()=>actions.length===1)
  const [values]=await page.evaluate(()=>actions)
  assert(values.some(([k,v])=>k==='action'&&v==='final'))
  assert(values.some(([k,v])=>k==='version'&&v==='1'))
  await loc('#scenario').selectOption({index:1})
  assert.equal(await loc('td input[aria-label]').count(),9)
  for(const index of [2,3]){
    await loc('#scenario').selectOption({index})
    assert(await loc(':invalid').count()>0)
  }
  await page.goto(root+'/#auth')
  for(const index of [0,1,2]){
    await loc('#scenario').selectOption({index})
    assert.equal(await loc('input:enabled').count(),0)
    assert(await loc('[role=alert]').isVisible())
  }
  await page.goto(root+'/#dashboard')
  await loc('#course').selectOption({index:1})
  assert.match(await loc('#view').textContent(),/chưa mở/)
  await loc('#course').selectOption({index:2})
  assert.match(await loc('#view').textContent(),/Chưa tham gia/)
  await page.goto(root+'/#detail')
  for(let index=0;index<7;index++){
    await loc('#scenario').selectOption({index})
    await loc('#tab1').click()
    if(index===1) assert.equal(await loc('#panel1 strong').count(),2)
  }
  for(const name of ['auth','lecturer','advisor','combined','student','office','history','list','detail','review']){
    const path='target/ui-'+name+'.html'
    if(!existsSync(path)) continue
    const html=readFileSync(path,'utf8')
    await page.route(root+'/fixture',r=>r.fulfill({contentType:'text/html;charset=utf-8',body:html.startsWith('<!')?html:'<!doctype html>'+html}))
    await page.goto(root+'/fixture')
    await page.evaluate(()=>document.querySelector('.workspace')?.scrollTo(0,0))
    for(const [w,h] of sizes) await capture('mvc-'+name,w,h)
    if(name==='review') assert.equal(await loc('td input[aria-label]').count(),6)
    if(name==='list'){
      await loc('[data-modal]').click()
      assert(await loc('dialog').isVisible())
      await key('Escape')
      await page.waitForSelector('[data-modal]:focus')
    }
    if(name==='detail'){
      await loc('#tab0').focus()
      await key('ArrowRight')
      assert(await loc('#panel1').isVisible())
    }
    if(name==='lecturer'){
      await loc('td .dropdown button').click()
      await key('Escape')
      assert(await focus('td .dropdown button'))
      await loc('input[type=file]').setInputFiles({name:'mau.pdf',mimeType:'application/pdf',buffer:Buffer.from('123')})
      assert.match(await loc('output').textContent(),/mau.pdf · 3 byte/)
    }
    await page.unroute(root+'/fixture')
  }
  if (process.env.UI_CHECK_08 === '1') {
    for (const name of ['login-normal','login-expired','semester-form','semester-error','semester-list']) {
      const path='target/ui-08/'+name+'.html'
      assert(existsSync(path),'Run LoginTemplateTest and SemesterExampleTest first: '+path)
      const html=readFileSync(path,'utf8')
      assert(!html.includes('name="_csrf"'))
      await page.route(root+'/fixture',r=>r.fulfill({contentType:'text/html;charset=utf-8',body:html}))
      await page.goto(root+'/fixture')
      for (const [w,h] of sizes) await capture('mvc-'+name,w,h)
      if (name==='login-normal') {
        await loc('#username').focus()
        await key('Tab')
        assert(await focus('#password'))
        await key('Tab')
        assert(await focus('button[type=submit]'))
      }
      if (name==='semester-error') {
        await loc('[data-errors] a').focus()
        await key('Enter')
        assert(await focus('#startsOn'))
      }
      if (name==='semester-list') {
        assert.equal(await loc('td').count(),5)
        assert.equal(await loc('td').first().textContent(),'M'.repeat(30))
      }
      await page.unroute(root+'/fixture')
    }
  }
  assert.deepEqual(errors,[])
  console.log(browser.version(),metrics.length,'viewport checks OK')
} finally {
  console.log(errors.slice(0,4))
  writeFileSync(dir+'/metrics.json',JSON.stringify({metrics,errors},null,2))
  await browser.close()
  server.close()
}
