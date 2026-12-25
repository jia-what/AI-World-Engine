// 重新生成 pages/ 里的样稿。用法：node design/build.mjs
import fs from 'node:fs'
import os from 'node:os'
import path from 'node:path'
import { execFileSync } from 'node:child_process'
import { fileURLToPath } from 'node:url'

const here = path.dirname(fileURLToPath(import.meta.url))
const source = path.join(here, 'source'), pages = path.join(here, 'pages')
const migrations = path.join(here, '../backend/src/main/resources/db/migrations')

// 图片直接用文件名引用，由 preview.mjs 从 pictures/ 里读取
const names = Object.fromEntries(fs.readdirSync(path.join(here, 'pictures')).map((f) => path.parse(f).name).map((n) => [n, n]))
const temp = fs.mkdtempSync(path.join(os.tmpdir(), 'design-')), ids = path.join(temp, 'names.json')
fs.writeFileSync(ids, JSON.stringify(names))

const run = (file, ...rest) => execFileSync(process.execPath, [path.join(source, file), pages, ids, ...rest], { stdio: 'inherit' })
const map = path.join(source, 'build-map.mjs')
run('build-enter.mjs', map) // 进店对话
run('build-wind.mjs', map, path.join(source, 'walk-nodes.json')) // 走路过图
run('build-map.mjs') // 新增情景演示
run('build-quest.mjs', migrations) // 闯关地图、预习页，要用到前面几页
fs.rmSync(temp, { recursive: true })
console.log('已生成：' + fs.readdirSync(pages).join('、'))
