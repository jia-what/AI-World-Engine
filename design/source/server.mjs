// 本机出图：打开场景页，把渲染好的图片存到 source/out/。用法：node design/source/server.mjs
import fs from 'node:fs'
import http from 'node:http'
import path from 'node:path'
import { fileURLToPath } from 'node:url'

const root = path.dirname(fileURLToPath(import.meta.url))
fs.mkdirSync(path.join(root, 'out'), { recursive: true })
http.createServer((req, res) => {
  const url = req.url.split('?')[0]
  if (req.method === 'POST' && url.startsWith('/save/')) {
    const name = url.slice(6).replace(/[^A-Za-z0-9-]/g, ''), parts = []
    req.on('data', (d) => parts.push(d))
    req.on('end', () => { fs.writeFileSync(path.join(root, 'out', name + '.webp'), Buffer.concat(parts)); res.end('ok') })
    return
  }
  const file = url === '/' ? 'world.html' : /^\/[a-z-]+\.(js|html)$/.test(url) ? url.slice(1) : ''
  if (!file || !fs.existsSync(path.join(root, file))) { res.statusCode = 404; return res.end() }
  res.setHeader('Content-Type', file.endsWith('.js') ? 'text/javascript; charset=utf-8' : 'text/html; charset=utf-8')
  res.setHeader('Cache-Control', 'no-store')
  res.end(fs.readFileSync(path.join(root, file)))
}).listen(5196, '127.0.0.1', () => console.log('出图：http://127.0.0.1:5196'))
