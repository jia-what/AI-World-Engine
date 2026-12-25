// 在本机打开样稿。用法：node design/preview.mjs，然后访问 http://127.0.0.1:5195
// 样稿原本放在设计画布上，这里用一段很小的脚本代替画布的运行环境，只用于预览。
import fs from 'node:fs'
import http from 'node:http'
import path from 'node:path'
import { fileURLToPath } from 'node:url'

const here = path.dirname(fileURLToPath(import.meta.url))
const PAGES = [['Blend', '闯关地图', '完整流程：地图、进店对话、小结、走路过图、总览'], ['Prep', '预习页', '单词、句型、小知识、热身题'], ['Grow', '新增情景演示', '新情景怎样落到地图上'], ['Walk', '走路过图', '单独看转场'], ['Enter', '进店对话', '单独看进店和对话']]
const TYPES = { '.webp': 'image/webp', '.mp4': 'video/mp4' }

const runtime = `
class DCLogic{constructor(p){this.props=p;this.state={}}setState(s){Object.assign(this.state,s);draw()}}
const get=(o,p)=>{p=p.trim();if(p==='true')return true;if(p==='false')return false;return p.split('.').reduce((a,k)=>a?.[k],o)};let fns=[];
function block(h,tag,at){const re=new RegExp('<'+tag+' |</'+tag+'>','g');re.lastIndex=at;let d=0,m;while(m=re.exec(h)){d+=m[0][1]==='/'?-1:1;if(!d)return m.index}}
function ex(h,s){const a=h.search(/<sc-(for|if) /);if(a<0)return h.replace(/ (disabled)="\\{\\{([^}]+)\\}\\}"/g,(_,k,p)=>get(s,p)?' disabled':'').replace(/ (on[A-Z]\\w+|ref)="\\{\\{([^}]+)\\}\\}"/g,(_,e,p)=>{fns.push(get(s,p));return ' data-'+e.toLowerCase()+'="'+(fns.length-1)+'"'}).replace(/\\{\\{([^}]+)\\}\\}/g,(_,p)=>get(s,p));
const tag=h.slice(a+1).match(/^sc-\\w+/)[0],e=h.indexOf('>',a)+1,t=h.slice(a,e),z=block(h,tag,a),b=h.slice(e,z);let mid;if(tag==='sc-if')mid=get(s,t.match(/value="\\{\\{([^}]+)/)[1])?ex(b,s):'';else{const as=t.match(/as="(\\w+)"/)[1];mid=get(s,t.match(/list="\\{\\{([^}]+)/)[1]).map(i=>ex(b,{...s,[as]:i})).join('')}
return ex(h.slice(0,a),s)+mid+ex(h.slice(z+tag.length+3),s)}
let app,first=true;const films={};
function draw(){fns=[];const m=document.querySelector('.map')?.scrollLeft,had=document.activeElement?.className==='field';root.innerHTML=ex(tpl.innerHTML.replace(/&amp;/g,'&'),app.renderVals());root.querySelectorAll('video').forEach(v=>{const k=v.getAttribute('src'),o=films[k];if(o){o.dataset.ref=v.dataset.ref;v.replaceWith(o)}else films[k]=v});root.querySelectorAll('[data-ref]').forEach(e=>fns[e.dataset.ref](e));for(const k of ['click','wheel','input','keydown'])root.querySelectorAll('[data-on'+k+']').forEach(e=>e.addEventListener(k,v=>fns[e.dataset['on'+k]](v)));if(had)document.querySelector('.field')?.focus();if(first){first=false;app.componentDidMount?.()}else if(m!=null)document.querySelector('.map').scrollLeft=m}
`

function picture(req, res, name) {
  const file = Object.keys(TYPES).map((ext) => path.join(here, 'pictures', name + ext)).find((f) => fs.existsSync(f))
  if (!file) { res.statusCode = 404; return res.end() }
  const data = fs.readFileSync(file), range = /bytes=(\d+)-(\d*)/.exec(req.headers.range || '')
  res.setHeader('Content-Type', TYPES[path.extname(file)])
  res.setHeader('Accept-Ranges', 'bytes')
  if (!range) return res.end(data)
  const from = +range[1], to = range[2] ? Math.min(+range[2], data.length - 1) : data.length - 1
  if (from > to) { res.statusCode = 416; return res.end() }
  res.statusCode = 206
  res.setHeader('Content-Range', `bytes ${from}-${to}/${data.length}`)
  res.end(data.subarray(from, to + 1))
}

function page(name) {
  const src = fs.readFileSync(path.join(here, 'pages', name + '.dc.html'), 'utf8')
  const head = src.match(/<helmet>([\s\S]*?)<\/helmet>/)[1], body = src.match(/<\/helmet>([\s\S]*?)<\/x-dc>/)[1], logic = src.match(/<script type="text\/x-dc"[^>]*>([\s\S]*?)<\/script>/)[1]
  return `<!doctype html><html lang="zh-CN"><meta name="viewport" content="width=device-width,initial-scale=1">${head}<body><div id="root"></div><script type="text/html" id="tpl">${body}</script><script>${runtime}${logic};app=new Component({});draw()</script></body></html>`
}

const home = `<!doctype html><html lang="zh-CN"><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><title>界面样稿</title><style>body{max-width:640px;margin:48px auto;padding:0 20px;font:16px/1.7 system-ui,'Microsoft YaHei',sans-serif;color:#2b1f18}li{margin:10px 0}a{color:#2c6690;font-weight:700}</style><h1>界面样稿</h1><ul>${PAGES.map(([f, n, t]) => `<li><a href="/${f}">${n}</a><br>${t}</li>`).join('')}</ul></html>`

http.createServer((req, res) => {
  const [, first, second = ''] = req.url.split('?')[0].split('/')
  if (first === '_blob') return picture(req, res, second.replace(/[^a-zA-Z0-9-]/g, ''))
  res.setHeader('Content-Type', 'text/html; charset=utf-8')
  res.setHeader('Cache-Control', 'no-store')
  if (!first) return res.end(home)
  if (!PAGES.some(([f]) => f === first)) { res.statusCode = 404; return res.end() }
  res.end(page(first))
}).listen(5195, '127.0.0.1', () => console.log('样稿：http://127.0.0.1:5195'))
