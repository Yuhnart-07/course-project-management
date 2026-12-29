import {createServer} from 'node:http'
import {readFile} from 'node:fs/promises'
import {extname} from 'node:path'

const types = {'.html':'text/html;charset=utf-8','.js':'text/javascript;charset=utf-8',
  '.woff2':'font/woff2','.svg':'image/svg+xml','.css':'text/css'}
const files = new Map([['/','design-system/preview.html'],['/preview.html','design-system/preview.html'],
  ['/assets/preview.js','design-system/assets/preview.js'],
  ['/css/app.css','target/generated-resources/static/css/app.css']])
for (const name of ['fonts/latin.woff2','fonts/latin-ext.woff2','fonts/vietnamese.woff2','icons/solid.woff2',
  'images/brand/logo.svg', ...'main sidebar dropdown modal confirm toast form table'.split(' ').map(n=>'js/shared/'+n+'.js')])
  files.set('/'+name,'src/main/resources/static/'+name)

export function preview() {
  return createServer(async (req,res) => {
    const file = files.get(req.url.split('?')[0])
    if (req.method !== 'GET' || !file) return res.writeHead(404).end()
    try {
      const body = await readFile(file)
      res.writeHead(200,{'Content-Type':types[extname(file)],'Cache-Control':'no-store',
        'Content-Security-Policy':"default-src 'self'; form-action 'none'; base-uri 'none'; frame-ancestors 'none'"})
      res.end(body)
    } catch {
      res.writeHead(404).end('Missing resource. Run npm run build:css')
    }
  })
}
if (import.meta.main) preview().listen(4173,'127.0.0.1',()=>console.log('http://127.0.0.1:4173/ · Ctrl+C'))
