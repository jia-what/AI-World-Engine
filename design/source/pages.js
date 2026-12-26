// Scenes and things for review, words, corrections, practices, analysis and profile.
import * as T from 'three'
import * as E from './engine.js'
import { K, rnd, reseed, group, mesh, many, box, cyl, ball, plate, sweep, cloth, treeShape, shrub, rockGeo, terrace, crate, pot, bench, lantern, fence, facing, grass, blooms, ivy, BUSH, GREEN, OLIVE, DEEP } from './kit.js'
import { places } from './places.js'
import { shot } from './world.js'
import { lens } from './inn.js'
import { rooms, parts } from './rooms.js'
import { aloft } from './journey.js'
const { shell, lamp, globe, counter, shelf, books, bottles, jars, clock, picture, scenery, rug, drapes, vase, palm, trunkcase, papers, board, light } = parts
const { noise, smooth, mix } = E, V = (x, y, z) => new T.Vector3(x, y, z), P2 = (l) => l.map((p) => new T.Vector2(...p))
const Z = -4.4, GOLD = '#d9a441', INK = '#3f3a38', STEEL = '#c9ccc8'
const vary = (c, k = 0.12) => mix(c, rnd() < 0.5 ? '#ffffff' : '#2a1d18', rnd() * k)
const stroke = (pts, r, c, kind = K.WOOD) => mesh(sweep(pts, () => r, { seg: 10, steps: 30 }), c, kind)
const lathe = (pts, c, kind, x = 0, y = 0, z = 0, n = 44) => mesh(new T.LatheGeometry(P2(pts), n), c, kind, x, y, z)
const across = (r, w, c, kind, x, y, z, n = 40) => { const m = mesh(new T.CylinderGeometry(r, r, w, n), c, kind, x, y, z); m.rotation.z = Math.PI / 2; return m }
const facingUs = (r, d, c, kind, x, y, z, n = 40) => { const m = mesh(new T.CylinderGeometry(r, r, d, n), c, kind, x, y, z); m.rotation.x = Math.PI / 2; return m }
const hoop = (R, r, c, kind, x, y, z) => mesh(new T.TorusGeometry(R, r, 12, 50), c, kind, x, y, z)

// ---- rooms, seen through the same camera as the others
Object.assign(rooms, {
  baggage() {
    shell({ wall: '#cfe0dc', panel: '#5d8c94', trim: '#3d6570', tiles: ['#efe6d2', '#d9cdb4'], beam: null, ceil: '#f3efe4', wins: [[0, 1.5, 3.6, 1.35, false, 4, 2]], frame: '#4e6a74' })
    // The hatches the belt comes out of and goes back into
    for (const q of [-1, 1]) group(() => {
      box(0, 0, 0, 2.3, 2.0, 0.5, '#2c6690', K.METAL, 0.06); box(0, 0.42, 0.2, 1.9, 1.3, 0.12, '#22303a', K.PLASTER, 0.02); for (let i = 0; i < 9; i++) { const s = box(-0.84 + i * 0.21, 0.44, 0.3 + 0.02 * (i % 2), 0.2, 1.24, 0.025, vary('#4d5a62', 0.1), K.CLOTH, 0.01); s.rotation.z = (rnd() - 0.5) * 0.03 }
      for (let i = 0; i < 9; i++) { const s = plate([[-0.13, 0], [0, 0], [0.13, 0.2], [0, 0.2]], 0.02, i % 2 ? '#3f3a38' : '#f2c23c', K.METAL, -0.96 + i * 0.24, 1.78, 0.26, 0); s.castShadow = false }
      box(0, 0, 0.6, 2.2, 0.4, 0.9, '#7f9ba3', K.METAL); box(0, 0.4, 0.6, 2.1, 0.05, 0.8, '#3f3a38', K.CLOTH, 0.02); for (const x of [-0.9, 0.9]) facingUs(0.09, 0.05, q > 0 ? '#c9452d' : '#5f8f3f', K.GLASS, x, 2.16, 0.12)
      trunkcase(q * -0.35, 0.45, 0.62, 0.86, 0.6, 0.34, q > 0 ? '#e3b04c' : '#c9503c', 0.08)
    }, q * 3.1, 0, Z + 0.4)
    group(() => { box(0, 0, 0, 0.92, 0.92, 0.1, '#2c6690', K.METAL, 0.06); group(() => { box(0, 0, 0, 0.5, 0.34, 0.05, '#fff7e2', K.PLASTER, 0.05); stroke([[-0.12, 0.33, 0], [-0.11, 0.45, 0], [0.11, 0.45, 0], [0.12, 0.33, 0]], 0.028, '#fff7e2', K.PLASTER); for (const x of [-0.14, 0.14]) box(x, 0.01, 0.03, 0.03, 0.32, 0.02, '#2c6690', K.PLASTER, 0.004) }, 0, 0.24, 0.06); for (const x of [-0.3, 0.3]) stroke([[x, 0.9, 0], [x, 1.5, 0]], 0.018, INK, K.METAL) }, -1.2, 2.2, -2.6)
    clock(1.25, 3.18, 0.3, '#4e6a74')
    // Trolley, columns, plants
    group(() => { box(0, 0.16, 0, 1.0, 0.05, 0.6, STEEL, K.METAL); for (const x of [-0.45, 0.45]) { stroke([[x, 0.18, -0.28], [x, 1.0, -0.36]], 0.024, STEEL, K.METAL); for (const z of [-0.24, 0.24]) { const w = across(0.07, 0.05, INK, K.CLOTH, x, 0.08, z); w.castShadow = true } } stroke([[-0.45, 1.0, -0.36], [0, 1.04, -0.37], [0.45, 1.0, -0.36]], 0.034, '#c9452d', K.CLOTH); trunkcase(0, 0.21, 0, 0.9, 0.52, 0.4, '#3f7d78'); trunkcase(0.04, 0.74, 0, 0.62, 0.34, 0.34, '#a8743f', 0.12) }, 2.95, 0, -1.6, -0.35)
    for (const x of [-3.95, 3.95]) { cyl(x, 0, -2.0, 0.26, 0.28, 3.72, '#f3e9d2', K.PLASTER, 40); for (const y of [0, 3.5]) cyl(x, y, -2.0, 0.36, 0.36, 0.2, '#5d8c94', K.PLASTER, 40) }
    palm(-3.0, -1.7, 1.1, '#e4cfa4'); globe(-2.3, 3.1, -1.6, 0.18); globe(2.3, 3.1, -1.6, 0.18)
  },
  greenhouse() {
    shell({ wall: '#e9efe0', side: '#d5e4d2', panel: '#8d9f6a', trim: '#5f7d4c', tiles: ['#d9a27a', '#c78a62'], beam: '#e9efe0', ceil: '#cfe6dc', wins: [[-2.75, 0.98, 2.5, 1.75, true, 3, 3], [0, 0.98, 2.5, 1.75, true, 3, 3], [2.75, 0.98, 2.5, 1.75, true, 3, 3]], frame: '#f4f3e6', skirt: 0.9 })
    for (const [x, w] of [[-3.1, 2.3], [3.1, 2.3]]) group(() => { box(0, 0.66, 0, w, 0.08, 0.8, '#b07a4c'); box(0, 0.2, 0, w - 0.1, 0.06, 0.7, '#a06a40'); for (const a of [-1, 1]) for (const b of [-0.32, 0.32]) box(a * (w / 2 - 0.07), 0, b, 0.09, 0.66, 0.09, '#8c5a38'); for (let i = 0; i < 4; i++) { const m = [0.66, 0.5, 0.7, 0.55][i]; group(() => pot(0, 0, m, i + (x > 0 ? 1 : 0)), -w / 2 + 0.34 + i * 0.54, 0.74, -0.05 + (i % 2) * 0.16) } for (let i = 0; i < 6; i++) { cyl(-w / 2 + 0.3 + i * 0.34, 0.26, 0, 0.09, 0.07, 0.16, vary('#c0714c', 0.14), K.TILE) } }, x, 0, -3.0)
    // Hanging baskets and climbing leaves
    for (const [x, z, k] of [[-3.5, -1.0, 0], [-1.25, -2.6, 1], [1.25, -2.6, 0], [3.5, -1.0, 1]]) group(() => { for (const a of [0, 2.09, 4.19]) stroke([[Math.cos(a) * 0.26, 0, Math.sin(a) * 0.26], [0, 1.1, 0]], 0.012, '#8a7350', K.CLOTH); lathe([[0.001, -0.24], [0.18, -0.18], [0.3, 0], [0.27, 0.02], [0.001, 0]], '#a87840', K.CLOTH); shrub(BUSH[k], 0, -0.06, 0, 0.44, x) }, x, 2.62, z)
    for (const x of [-1.38, 1.38]) ivy(x - 0.2, x + 0.2, 0.9, 3.7, Z + 0.3, 260, GREEN, 1.6); for (const x of [-4.2, 4.2]) ivy(x - 0.22, x + 0.22, 0.9, 3.7, Z + 0.3, 260, OLIVE, 1.6); ivy(-4.3, 4.3, 3.3, 3.75, Z + 0.3, 520, GREEN, 1.4)
    // Sacks and spare pots on the floor; the page puts the watering can there
    group(() => { mesh(sweep([[0, 0, 0], [0, 0.28, 0], [0.03, 0.56, 0]], (t) => [0.3 - 0.05 * t, 0.22 - 0.04 * t], { seg: 30, steps: 14, disp: (q) => 0.02 * Math.sin(q * 5) }), '#d5b47c', K.CLOTH); ball(0.02, 0.57, 0, 0.22, '#5b4030', K.CLOTH, [1.05, 0.35, 0.8]) }, -2.5, 0, -1.5); for (let i = 0; i < 4; i++) cyl(-1.75, i * 0.09, -1.75, 0.17, 0.13, 0.2, vary('#c0714c', 0.12), K.TILE)
    palm(-3.75, -0.9, 1.15, '#c0714c'); palm(3.75, -0.9, 1.15, '#c0714c')
  },
  study() {
    shell({ wall: '#7b9a8a', panel: '#8c5a38', trim: '#5e3a26', floor: '#96623c', beam: null, ceil: '#efe3c8', wins: [[0, 1.3, 2.9, 1.1, true, 4, 2]], frame: '#f4e6c6' })
    drapes(0, 1.1, 3.0, 2.35, '#c9843c', 0.46)
    for (const q of [-1, 1]) { for (const y of [1.45, 2.1, 2.72]) shelf(q * 3.05, y, 2.0, '#6a4229'); books(q * 3.05 - 0.92, q * 3.05 + 0.4, 1.51, Z + 0.3); vase(q * 3.05 + 0.68, 1.51, Z + 0.3, '#c9503c', 0.72); books(q * 3.05 - 0.4, q * 3.05 + 0.92, 2.16, Z + 0.3); books(q * 3.05 - 0.92, q * 3.05 + 0.1, 2.78, Z + 0.3) }
    group(() => { cyl(0, 0, 0, 0.09, 0.12, 0.05, '#5e3a26'); ball(0, 0.3, 0, 0.19, '#58a9c4', K.PLASTER); hoop(0.22, 0.013, GOLD, K.METAL, 0, 0.3, 0) }, -3.6, 2.16, Z + 0.32)
    // The desk reaches up to the picture's edge; the typewriter is put on it by the page
    box(0, 0.68, 0.9, 11, 0.1, 3.9, '#b9793f', K.WOOD, 0.03); for (let i = 0; i < 6; i++) box(0, 0.782, -0.8 + i * 0.64, 11, 0.004, 0.018, '#8a5430', K.WOOD, 0.001); box(0, 0.784, 1.0, 4.6, 0.012, 1.9, '#3f6d5a', K.CLOTH, 0.004); for (const z of [0.1, 1.9]) box(0, 0.79, z, 4.5, 0.01, 0.03, GOLD, K.METAL, 0.002)
    group(() => { cyl(0, 0, 0, 0.17, 0.21, 0.05, GOLD, K.METAL); cyl(0, 0.04, 0, 0.022, 0.022, 0.5, GOLD, K.METAL); const s = mesh(sweep([[-0.32, 0.6, 0], [0, 0.63, 0], [0.32, 0.6, 0]], () => [0.13, 0.12], { seg: 24 }), '#3f7d5e', K.METAL); s.castShadow = false; s.userData.emit = 0.15; light([-2.75, 1.36, -0.3, 1.1, '#ffd98c']) }, -2.75, 0.78, -0.35, 0.15)
    group(() => { for (const [i, c] of [[0, '#2c6690'], [1, '#c9503c'], [2, '#e3b04c']]) { const b = box(0, i * 0.085, 0, 0.6 - i * 0.03, 0.08, 0.42, c, K.CLOTH, 0.012); b.rotation.y = i * 0.14 - 0.1; const p = box(0.014, i * 0.085 + 0.012, 0.008, 0.58 - i * 0.03, 0.056, 0.42, '#f6efdd', K.PLASTER, 0.004); p.rotation.y = i * 0.14 - 0.1 } lathe([[0.001, 0], [0.09, 0], [0.12, 0.05], [0.12, 0.2], [0.1, 0.2], [0.001, 0.06]], '#fbf6ea', K.PLASTER, 0, 0.256, 0); hoop(0.055, 0.016, '#fbf6ea', K.PLASTER, 0.14, 0.36, 0) }, 2.7, 0.78, -0.3)
    group(() => { cyl(0, 0, 0, 0.11, 0.1, 0.24, '#4b8580', K.PLASTER); for (const [a, c] of [[-0.05, '#e3b04c'], [0.0, '#c9452d'], [0.05, '#2c6690'], [0.02, '#5f8f3f']]) stroke([[a, 0.05, 0], [a * 2.6, 0.46, -0.03]], 0.017, c) }, 2.08, 0.78, -0.5); papers(-2.0, 0.785, 0.0, 0.3)
  },
  platform() {
    shell({ wall: '#dcc59a', panel: '#a5553c', trim: '#6b3a2a', tiles: ['#e2d4b6', '#b7a688'], ceil: '#8fb0a2', beam: '#3d6358', wins: [[-2.85, 0.03, 2.3, 2.25, true, 1, 1], [0, 0.03, 2.3, 2.25, true, 1, 1], [2.85, 0.03, 2.3, 2.25, true, 1, 1]], frame: '#f1e6c8' })
    // A train waits at the platform
    group(() => {
      box(0, 0.42, 0, 15, 1.35, 1.6, '#a83a2c', K.METAL, 0.08); box(0, 0.42, 0.81, 15, 0.16, 0.05, GOLD, K.METAL); box(0, 1.76, 0.0, 15, 0.92, 1.58, '#f3e2bd', K.METAL, 0.05); box(0, 2.6, 0, 15.2, 0.16, 1.8, '#4e4a4c', K.METAL, 0.06)
      for (let i = 0; i < 13; i++) { const x = -6.9 + i * 1.15; box(x, 1.72, 0.78, 0.86, 0.72, 0.06, '#6b3a2a', K.WOOD, 0.05); const g = box(x, 1.78, 0.8, 0.74, 0.6, 0.05, '#ffe2a0', K.GLASS, 0.04); g.userData.emit = 0.55; box(x - 0.24, 1.78, 0.83, 0.18, 0.6, 0.03, '#b5402f', K.CLOTH, 0.01); box(x + 0.24, 1.78, 0.83, 0.18, 0.6, 0.03, '#b5402f', K.CLOTH, 0.01) }
      for (const x of [-1.42, 1.42]) { box(x, 0.45, 0.8, 0.86, 2.05, 0.07, '#7a2f2a', K.METAL, 0.04); box(x, 1.72, 0.82, 0.56, 0.62, 0.07, '#ffe2a0', K.GLASS, 0.03).userData.emit = 0.55; stroke([[x + 0.34, 1.0, 0.88], [x + 0.34, 1.35, 0.88]], 0.02, GOLD, K.METAL) }
      for (let i = 0; i < 10; i++) { facingUs(0.36, 0.14, INK, K.METAL, -6.6 + i * 1.45, 0.24, 0.62); facingUs(0.1, 0.18, GOLD, K.METAL, -6.6 + i * 1.45, 0.24, 0.62) }
    }, 0, -0.1, -7.6)
    box(0, -0.24, -5.6, 14, 0.2, 2.2, '#c9b593', K.STONE); box(0, -0.05, -6.55, 14, 0.03, 0.16, '#f2c23c', K.PLASTER, 0.004)
    for (const x of [-1.42, 1.42]) { cyl(x, 0, Z + 0.55, 0.2, 0.24, 0.3, '#3d6358', K.METAL, 30); cyl(x, 0.3, Z + 0.55, 0.11, 0.13, 2.7, '#3d6358', K.METAL, 30); cyl(x, 2.95, Z + 0.55, 0.26, 0.13, 0.26, GOLD, K.METAL, 30); for (const q of [-1, 1]) stroke([[x + q * 0.1, 2.6, Z + 0.55], [x + q * 0.42, 2.85, Z + 0.55], [x + q * 0.56, 3.3, Z + 0.55]], 0.035, '#3d6358', K.METAL) }
    bench(-3.1, -1.9, 0.35); bench(3.1, -1.9, -0.35); trunkcase(-1.95, 0, -2.0, 0.8, 0.5, 0.36, '#3f7d78', 0.2); trunkcase(-1.9, 0.5, -2.0, 0.56, 0.32, 0.3, '#e3b04c', 0.05); trunkcase(2.05, 0, -2.0, 0.7, 0.56, 0.34, '#a8743f', -0.15); palm(-3.95, -2.9, 1.05); palm(3.95, -2.9, 1.05); globe(-2.85, 3.02, -2.2, 0.18); globe(2.85, 3.02, -2.2, 0.18)
  },
  cab() {
    // The driver's view: rails run ahead between the meadows, the instruments hang below on the page itself
    const X = 4.7, s = new T.Shape(P2([[-X, -0.4], [X, -0.4], [X, 4.1], [-X, 4.1]])); for (const [x, w] of [[-3.05, 2.35], [0, 3.1], [3.05, 2.35]]) { const o = new T.Path(), a = w / 2, y0 = 1.02, y1 = 3.05, r = 0.34; o.moveTo(x - a, y0); o.lineTo(x + a, y0); o.lineTo(x + a, y1 - r); o.quadraticCurveTo(x + a, y1, x + a - r, y1); o.lineTo(x - a + r, y1); o.quadraticCurveTo(x - a, y1, x - a, y1 - r); o.lineTo(x - a, y0); s.holes.push(o) }
    plate(s, 0.22, '#5a9580', K.METAL, 0, 0, Z, 0.02)
    for (const [x, w] of [[-3.05, 2.35], [0, 3.1], [3.05, 2.35]]) { const a = w / 2 + 0.03, y0 = 0.99, y1 = 3.08, r = 0.36; stroke([[x - a, y0, Z + 0.24], [x - a, 2, Z + 0.24], [x - a, y1 - r, Z + 0.24]], 0.05, GOLD, K.METAL); stroke([[x + a, y0, Z + 0.24], [x + a, 2, Z + 0.24], [x + a, y1 - r, Z + 0.24]], 0.05, GOLD, K.METAL); stroke([[x - a, y0, Z + 0.24], [x, y0, Z + 0.24], [x + a, y0, Z + 0.24]], 0.05, GOLD, K.METAL); stroke([[x - a, y1 - r, Z + 0.24], [x - a + 0.1, y1 - 0.1, Z + 0.24], [x - a + r, y1, Z + 0.24]], 0.05, GOLD, K.METAL); stroke([[x + a, y1 - r, Z + 0.24], [x + a - 0.1, y1 - 0.1, Z + 0.24], [x + a - r, y1, Z + 0.24]], 0.05, GOLD, K.METAL); stroke([[x - a + r, y1, Z + 0.24], [x, y1, Z + 0.24], [x + a - r, y1, Z + 0.24]], 0.05, GOLD, K.METAL); const l = []; for (let i = 0; i <= Math.round(w / 0.4); i++) for (const y of [y0 - 0.14, y1 + 0.14]) l.push({ x: x - w / 2 + (i * w) / Math.round(w / 0.4), y, z: Z + 0.25, sx: 1, sy: 1, sz: 0.6, c: GOLD }); many(new T.SphereGeometry(0.03, 14, 10), l, K.METAL) }
    for (let i = 0; i < 32; i++) box(-X + (i + 0.5) * 0.295, 3.72, 0, 0.285, 0.06, 10, vary('#a8743f', 0.12)).castShadow = false; for (const q of [-1, 1]) box(q * (X + 0.02), -0.4, 0, 0.2, 4.6, 10, '#4f8873', K.METAL).castShadow = false
    stroke([[-4.5, 3.4, Z + 0.5], [0, 3.42, Z + 0.5], [4.5, 3.4, Z + 0.5]], 0.075, '#c07a45', K.METAL); for (const x of [-2.6, 1.55]) { hoop(0.17, 0.035, '#c9452d', K.METAL, x, 3.2, Z + 0.62); for (let i = 0; i < 3; i++) { const m = box(0, 0, 0, 0.32, 0.03, 0.03, '#c9452d', K.METAL, 0.01); m.position.set(x, 3.2, Z + 0.62); m.rotation.z = i * 1.047 } cyl(x, 3.2, Z + 0.55, 0.03, 0.03, 0.22, GOLD, K.METAL) }
    // Whistle cord, shelf with levers under the windows
    stroke([[-1.75, 3.7, -2.6], [-1.75, 3.0, -2.6]], 0.014, '#d9c08f', K.CLOTH); mesh(new T.TorusGeometry(0.1, 0.028, 10, 28), '#8c5a38', K.WOOD, -1.75, 2.9, -2.6)
    box(0, 0.62, Z + 0.75, 9.4, 0.12, 1.1, '#7a4d30'); box(0, 0.6, Z + 1.32, 9.4, 0.16, 0.06, GOLD, K.METAL); for (const [x, t, c] of [[-1.9, 0.3, '#c9452d'], [-1.5, -0.1, '#fbf4e4'], [1.6, 0.18, '#e3b04c'], [2.0, -0.24, '#2c6690']]) group((g) => { g.rotation.z = -t; cyl(0, 0, 0, 0.028, 0.034, 0.66, STEEL, K.METAL); ball(0, 0.7, 0, 0.08, c, K.PLASTER) }, x, 0.72, Z + 0.95)
    lathe([[0.001, 0], [0.09, 0], [0.12, 0.05], [0.12, 0.2], [0.1, 0.2], [0.001, 0.06]], '#fbf6ea', K.PLASTER, 0.75, 0.74, Z + 0.95).scale.setScalar(1.2)
    group(() => { box(0, 0, 0, 0.55, 0.04, 0.4, '#fdf8ea', K.PLASTER, 0.01); for (let i = 0; i < 4; i++) box(0, 0.04, -0.12 + i * 0.08, 0.38, 0.004, 0.018, '#9a8d7c', K.PLASTER, 0.001) }, -0.7, 0.74, Z + 0.95, 0.15)
    // Track
    const l = []; for (let i = 0; i < 90; i++) l.push({ x: 0, y: -0.36, z: -6 - i * 0.85, sx: 2.6, sy: 0.12, sz: 0.3, c: vary('#7a5236', 0.2) }); many(new T.BoxGeometry(1, 1, 1), l, K.WOOD); box(0, -0.44, -46, 3.3, 0.06, 84, '#b9a98c', K.STONE); for (const x of [-0.85, 0.85]) box(x, -0.3, -46, 0.1, 0.12, 84, '#8d8d8a', K.METAL, 0.01)
    for (const [x, z] of [[2.7, -13], [-2.8, -24], [2.7, -36]]) group(() => { cyl(0, 0, 0, 0.06, 0.08, 3.6, '#fbf4e4', K.METAL); const a = box(x > 0 ? -0.45 : 0.45, 3.2, 0.06, 1.0, 0.24, 0.05, '#c9452d', K.METAL); a.rotation.z = x > 0 ? 0.5 : -0.5; ball(0, 3.7, 0, 0.1, GOLD, K.METAL) }, x, -0.4, z)
  },
})

/** The garden gate: a cottage behind the fence, a path down to the front. */
export const gate = (W, H) => {
  const scene = new T.Scene(); reseed(5021); facing.v = [0, 0.5, 1]; const cam = lens(W, H, { eye: 2.1, z: 9, D: 13, tall: 8, horizon: 0.4 })
  const flat = (x, z) => 0.06 * noise(x, z) - 0.08 + smooth(-20, -70, z) * 8 * noise(x * 0.04 + 3, z * 0.04), way = (x, z) => Math.abs(x - 1.2 * Math.sin((z - 4) * 0.13)) < 1.15 && z > -9.5
  scene.add(E.terrain(300, 260, 300, 260, 0, -100, flat, (x, z) => mix(mix('#6f9c47', '#a2c15c', smooth(0.33, 0.64, noise(x * 0.3, z * 0.3))), '#cdd070', 0.4 * noise(x * 0.09, z * 0.09))))
  scene.add(group(() => { places.thatch() }, -1.6, 0, -11.5, 0.12, 1.0)); scene.add(group(() => { places.mill() }, 17, 0, -36, -0.4, 1.1))
  scene.add(group(() => {
    const steps = []; for (let z = 7; z > -9; z -= 0.62) for (let i = -1; i <= 1; i++) steps.push([1.2 * Math.sin((z - 4) * 0.13) + i * 0.66 + (rnd() - 0.5) * 0.12, z + (rnd() - 0.5) * 0.12]); many(new T.CylinderGeometry(0.5, 0.52, 1, 9), steps.map(([x, z]) => ({ x, y: 0.0, z, sx: 0.6 + rnd() * 0.1, sy: 0.12, sz: 0.52 + rnd() * 0.1, ry: rnd() * 6, c: vary(mix('#cdbd9c', '#a99f90', rnd() * 0.8), 0.12) })), K.STONE)
    fence([[-11, 0.6], [-6, 0.2], [-1.9, 0]], '#fbf4e4'); fence([[1.6, 0], [6, 0.2], [11, 0.6]], '#fbf4e4'); for (const x of [-1.8, 1.5]) { box(x, 0, 0, 0.26, 1.35, 0.26, '#fbf4e4'); ball(x, 1.47, 0, 0.17, GOLD, K.METAL) }
    for (const [x, z, s, k] of [[-3.0, -0.8, 1.1, 0], [-4.6, -0.9, 1.3, 1], [-6.6, -0.8, 1.2, 0], [3.0, -0.8, 1.2, 1], [4.8, -0.9, 1.1, 0], [6.8, -0.8, 1.3, 1], [-5.0, 2.6, 1.0, 1], [5.4, 2.8, 1.0, 0]]) shrub(BUSH[k], x, 0, z, s, x); lantern(-2.3, 2.3, 1.2, 1.2, 1.8); bench(6.0, -5, -0.6)
    const tuft = [], dots = []; for (let i = 0; i < 200000 && tuft.length < 60000; i++) { const z = 6 - rnd() ** 1.4 * 60, x = (rnd() - 0.5) * 2 * (5 + (9 - z) * 0.6); if (way(x, z)) continue; tuft.push({ x, y: flat(x, z), z, ry: 1.2 + (rnd() - 0.5) * 1.8, rx: 0.1 + rnd() * 0.25, sx: 0.09, sy: (0.16 + rnd() * 0.2) * (0.6 + 0.7 * noise(x, z)), sz: 0.3, c: mix(mix('#6f9c47', '#a2c15c', noise(x * 0.5, z * 0.5)), rnd() < 0.5 ? '#c9dc7c' : '#5f9040', 0.1 + rnd() * 0.4) }) } grass(tuft)
    for (let i = 0; i < 12000 && dots.length < 700; i++) { const z = 5 - rnd() * 24, x = (rnd() - 0.5) * 24; if (way(x, z) || noise(x * 0.6 + 4, z * 0.6) < 0.5) continue; dots.push({ x, y: 0.2 + rnd() * 0.1, z, sx: 0.09, sy: 0.055, sz: 0.09, c: ['#ffffff', '#f6c944', '#e86a5a', '#f2a3b8'][i % 4] }) } blooms(dots)
    const trees = [11, 12, 13].map((s, i) => treeShape(s, { pal: [GREEN, OLIVE, DEEP][i], n: 6000, size: 0.4 })), by = trees.map(() => []); for (const [x, z, s] of [[-9.5, -9, 0.95], [8.6, -11, 0.95], [-13, -18, 1.1], [13, -20, 1.0]]) by[Math.abs(Math.round(x)) % 3].push({ x, y: -0.1, z, s, ry: x, c: '#ffffff' }); for (let i = 0; i < 150; i++) { const z = -42 - rnd() * 60, x = (rnd() - 0.5) * 2 * (12 - z * 0.55); by[i % 3].push({ x, y: flat(x, z) - 0.2, z, s: 0.85 + rnd() * 0.5, ry: rnd() * 6, c: '#ffffff' }) } trees.forEach((q, i) => { many(q.crown, by[i], K.LEAF, { vc: true }); many(q.trunk, by[i].map((b) => ({ ...b, c: '#755640' })), K.WOOD) })
    for (const [x, z, a, k] of [[-34, -120, 44, 1], [6, -135, 40, 4], [46, -118, 46, 6]]) { const m = mesh(rockGeo(k * 3.7, 7, 1), '#b3a68c', K.ROCK, x, a * 0.34, z); m.scale.set(a * 0.46, a, a * 0.42) }
  }))
  return shot(scene, cam, W, H, { center: [0, 2, -6], extent: 30, kuwahara: [1.5, 5], uniforms: { sun: new T.Vector2(0.8, 0.9) }, nodes: { glow: [] } })
}

// ---- single things in front of the rooms
/** A suitcase from the front, 2.7 wide. */
const suitcase = (c, strap, marks) => aloft(() => {
  box(0, 0, 0, 2.7, 1.8, 0.8, c, K.CLOTH, 0.2); box(0, 0.86, 0, 2.74, 0.07, 0.84, mix(c, '#2a1d18', 0.45), K.CLOTH, 0.02); box(0, 0.78, 0.02, 2.72, 0.05, 0.82, GOLD, K.METAL, 0.015)
  for (const q of [-0.72, 0.72]) { box(q, -0.012, 0, 0.2, 1.83, 0.85, strap, K.CLOTH, 0.03); box(q, 0.62, 0.42, 0.3, 0.3, 0.05, GOLD, K.METAL, 0.05); box(q, 0.68, 0.45, 0.16, 0.18, 0.03, strap, K.CLOTH, 0.02); for (const y of [0.24, 1.3, 1.5]) ball(q, y, 0.435, 0.022, GOLD, K.METAL); for (const s of [-1, 1]) for (let i = 0; i < 14; i++) box(q + s * 0.08, 0.06 + i * 0.125, 0.428, 0.012, 0.06, 0.006, mix(strap, '#fff4d8', 0.55), K.CLOTH, 0.002) }
  for (const a of [-1, 1]) for (const b of [0, 1]) { const p = plate([[0, 0], [0.42, 0], [0.32, 0.32], [0, 0.42]], 0.05, strap, K.CLOTH, a * 1.33, b ? 1.78 : 0.02, 0.39, 0.02); p.scale.set(-a, b ? -1 : 1, 1); for (const [x, y] of [[0.09, 0.09], [0.28, 0.09], [0.09, 0.28]]) ball(a * (1.33 - x), b ? 1.78 - y : 0.02 + y, 0.45, 0.022, GOLD, K.METAL) }
  mesh(sweep([[-0.34, 1.8, 0.1], [-0.3, 2.02, 0.1], [0, 2.09, 0.1], [0.3, 2.02, 0.1], [0.34, 1.8, 0.1]], () => 0.062, { seg: 14 }), strap, K.CLOTH); for (const x of [-0.34, 0.34]) box(x, 1.76, 0.1, 0.16, 0.08, 0.2, GOLD, K.METAL, 0.02)
  marks()
}, 2.5, 1.06, 0.2, { seed: 31 })
const sticker = (x, y, r, fn) => group((g) => { g.rotation.z = r; fn() }, x, y, 0.405)
const disc = (r, c, z = 0) => facingUs(r, 0.012, c, K.PLASTER, 0, 0, z)
const hills = (a, b) => { disc(0.27, '#fbf4e4'); disc(0.23, a, 0.006); plate([[-0.2, -0.1], [-0.08, 0.08], [0.02, -0.03], [0.1, 0.05], [0.2, -0.1]], 0.008, b, K.PLASTER, 0, 0, 0.018, 0); ball(0.08, 0.11, 0.018, 0.045, '#f6d987', K.PLASTER, [1, 1, 0.2]) }
const stripes = (a, b) => { box(0, -0.16, 0, 0.62, 0.36, 0.012, '#fbf4e4', K.PLASTER, 0.02); box(0, -0.12, 0.008, 0.54, 0.28, 0.01, a, K.PLASTER, 0.01); box(0, -0.03, 0.016, 0.54, 0.09, 0.01, b, K.PLASTER, 0.005) }
export const cases = {
  'case-a': suitcase('#b5402f', '#6b4326', () => { sticker(0.02, 1.3, 0.1, () => hills('#7fb7c4', '#5f8f3f')); sticker(-0.05, 0.42, -0.08, () => stripes('#2c6690', '#fbf4e4')) }),
  'case-b': suitcase('#2f7a78', '#8a5a34', () => { sticker(0.06, 0.4, 0.12, () => hills('#f0a868', '#a5553c')); sticker(-0.02, 1.32, -0.06, () => stripes('#c9452d', '#f6d987')); sticker(1.08, 1.3, 0.2, () => { disc(0.17, '#f6d987'); disc(0.12, '#c9452d', 0.006) }) }),
  'case-c': suitcase('#dca23c', '#7a4a2c', () => { sticker(0.0, 1.3, -0.1, () => { disc(0.26, '#fbf4e4'); disc(0.21, '#2c6690', 0.006); plate([[-0.14, -0.03], [0.14, 0.05], [0.16, 0.1], [0.06, 0.08], [0.0, 0.16], [-0.04, 0.15], [-0.02, 0.06], [-0.1, 0.03], [-0.13, 0.07], [-0.16, 0.06]], 0.008, '#fbf4e4', K.PLASTER, 0, -0.03, 0.018, 0) }); sticker(0.04, 0.42, 0.07, () => stripes('#5f8f3f', '#fbf4e4')); sticker(-1.08, 0.5, -0.2, () => { disc(0.17, '#c9452d'); disc(0.11, '#fbf4e4', 0.006) }) }),
}
/** One stretch of the belt. Slats repeat every 0.6 units, so moving it by one slat looks endless. */
export const belt = aloft(() => {
  const l = [], f = []; for (let i = -20; i < 20; i++) { l.push({ x: (i + 0.5) * 0.6, y: 0, z: 0, sx: 0.565, sy: 0.1, sz: 2.3, c: '#55504f' }); f.push({ x: (i + 0.5) * 0.6, y: 0.052, z: 0, sx: 0.4, sy: 0.012, sz: 2.1, c: '#645e5c' }) } many(new T.BoxGeometry(1, 1, 1), l, K.CLOTH); many(new T.BoxGeometry(1, 1, 1), f, K.CLOTH)
  box(0, -0.12, 0, 26, 0.1, 2.2, '#2d2a2a', K.CLOTH, 0.01); across(0.09, 26, STEEL, K.METAL, 0, 0.02, 1.22); box(0, -0.96, 1.14, 26, 0.9, 0.12, '#5d8c94', K.METAL, 0.01); box(0, -0.4, 1.2, 26, 0.13, 0.03, '#f2c23c', K.METAL, 0.004); box(0, -0.96, 1.2, 26, 0.1, 0.05, '#3d6570', K.METAL, 0.01)
  const s = [], b = []; for (let i = -5; i <= 5; i++) { s.push({ x: i * 2.4, y: -0.52, z: 1.21, sx: 0.05, sy: 0.84, sz: 0.03, c: '#3d6570' }); for (const x of [-1.05, 1.05]) for (const y of [-0.22, -0.72]) b.push({ x: i * 2.4 + x + 1.2, y, z: 1.21, s: 1, c: STEEL }) } many(new T.BoxGeometry(1, 1, 1), s, K.METAL); many(new T.SphereGeometry(0.028, 12, 8), b, K.METAL)
}, 1.7, -0.38, 0.2, { seed: 12 })

/** A shelf board seen from the front. */
export const plank = aloft(() => { for (let i = 0; i < 3; i++) box(0, 0, -0.5 + i * 0.33, 17.6, 0.2, 0.32, vary('#b07a4c', 0.12)); box(0, -0.06, 0.4, 17.7, 0.34, 0.1, '#9a663c'); for (const x of [-7.6, -2.55, 2.55, 7.6]) { const p = plate([[0, 0], [0.16, 0], [0.16, -0.5], [0, -0.62]], 0.6, '#6a4229', K.WOOD, x - 0.08, 0, -0.2, 0.02); p.castShadow = true; for (const q of [-0.05, 0.05]) ball(x + q * 5, 0.12, 0.46, 0.035, GOLD, K.METAL, [1, 1, 0.5]) } }, 1.0, -0.12, 0.16, { seed: 8 })

/** The machine for corrections. The page slides its sheet in behind the roller. */
export const typewriter = aloft(() => {
  const C = '#2f7a78', D = '#235c5b'
  // Body: a low front, two shoulders, the well with the type bars
  plate([[-3.3, 0], [3.3, 0], [3.25, 1.15], [2.9, 1.95], [2.35, 2.15], [-2.35, 2.15], [-2.9, 1.95], [-3.25, 1.15]], 1.7, C, K.METAL, 0, 0, -1.5, 0.12); box(0, -0.02, 0.9, 6.75, 0.5, 2.5, C, K.METAL, 0.16); box(0, 0.42, 0.95, 5.9, 0.14, 2.1, D, K.METAL, 0.05)
  plate([[-1.35, 1.0], [1.35, 1.0], [1.7, 2.02], [-1.7, 2.02]], 0.06, '#1f2c2f', K.METAL, 0, 0, 0.32, 0.02); for (let i = 0; i < 25; i++) { const a = (i / 24 - 0.5) * 1.75; stroke([[Math.sin(a) * 1.35, 2.02 - (1 - Math.cos(a)) * 0.9, 0.46], [Math.sin(a) * 0.75, 1.45, 0.52], [Math.sin(a) * 0.32, 1.08, 0.58]], 0.021, STEEL, K.METAL) } stroke(Array.from({ length: 13 }, (_, i) => { const a = (i / 12 - 0.5) * 1.95; return [Math.sin(a) * 1.44, 2.1 - (1 - Math.cos(a)) * 0.95, 0.45] }), 0.055, GOLD, K.METAL)
  for (const q of [-1, 1]) { const x = q * 2.42; facingUs(0.44, 0.12, D, K.METAL, x, 1.52, 0.36); facingUs(0.33, 0.14, '#3a2f35', K.CLOTH, x, 1.52, 0.38); facingUs(0.12, 0.2, GOLD, K.METAL, x, 1.52, 0.4); for (let i = 0; i < 3; i++) { const m = box(0, 0, 0, 0.6, 0.05, 0.03, STEEL, K.METAL, 0.01); m.position.set(x, 1.52, 0.47); m.rotation.z = i * 1.047 } }
  box(0, 0.62, 0.42, 2.0, 0.3, 0.06, GOLD, K.METAL, 0.05); for (let i = 0; i < 7; i++) box(-0.66 + i * 0.22, 0.7, 0.46, 0.12, 0.14, 0.02, '#4a3020', K.PLASTER, 0.01)
  // Four rows of round keys, stepping up to the back
  const tops = [], rims = [], legs = [], dots = []; [[10, 0.0, 0.86, 1.02], [10, 0.12, 0.74, 1.42], [9, 0.3, 0.62, 1.8], [8, 0.42, 0.5, 2.18]].forEach(([n, off, y, z], r) => { for (let i = 0; i < n; i++) { const x = -((n - 1) * 0.54) / 2 + i * 0.54; tops.push({ x, y: y + 0.1, z, s: 1, c: r === 3 && (i === 0 || i === n - 1) ? '#c9452d' : '#fbf4e4' }); rims.push({ x, y: y + 0.09, z, s: 1, c: STEEL }); legs.push({ x, y: y - 0.12, z, sx: 0.06, sy: 0.4, sz: 0.06, c: INK }); dots.push({ x, y: y + 0.142, z, sx: 0.05 + rnd() * 0.05, sy: 0.012, sz: 0.13, c: '#4a3a2c' }) } })
  many(new T.CylinderGeometry(0.2, 0.21, 0.08, 28), tops, K.PLASTER); many(new T.CylinderGeometry(0.235, 0.235, 0.05, 28), rims, K.METAL); many(new T.BoxGeometry(1, 1, 1), legs, K.METAL); many(new T.BoxGeometry(1, 1, 1), dots, K.PLASTER); box(0, 0.5, 2.6, 3.1, 0.13, 0.3, '#4a3020', K.WOOD, 0.06)
  // Carriage: roller, rails, knobs, lever
  box(0, 2.12, -0.75, 7.0, 0.22, 0.9, D, K.METAL, 0.06); across(0.36, 6.3, '#33302f', K.CLOTH, 0, 2.62, -0.55, 50); for (const x of [-3.2, 3.2]) { box(x, 2.2, -0.6, 0.2, 0.75, 0.9, C, K.METAL, 0.08); across(0.1, 0.5, STEEL, K.METAL, x * 1.08, 2.62, -0.55); across(0.3, 0.26, '#2b2726', K.CLOTH, x * 1.17, 2.62, -0.55); across(0.2, 0.3, GOLD, K.METAL, x * 1.18, 2.62, -0.55) }
  across(0.035, 6.1, STEEL, K.METAL, 0, 2.8, -0.12); for (const x of [-1.9, 1.9]) across(0.085, 0.4, INK, K.CLOTH, x, 2.8, -0.12); box(0, 2.24, -0.1, 6.2, 0.07, 0.05, GOLD, K.METAL, 0.01); for (let i = 0; i < 41; i++) box(-3 + i * 0.15, 2.25, -0.07, 0.014, i % 5 ? 0.035 : 0.055, 0.02, '#4a3020', K.METAL, 0.003)
  stroke([[-3.35, 2.75, -0.35], [-3.7, 2.95, 0.05], [-3.72, 3.02, 0.5]], 0.05, STEEL, K.METAL); ball(-3.72, 3.03, 0.55, 0.09, STEEL, K.METAL, [1, 1, 1.5]); box(0, 2.1, 0.12, 0.34, 0.34, 0.06, STEEL, K.METAL, 0.03)
  for (const a of [-2.9, 2.9]) for (const z of [-1.1, 1.9]) cyl(a, -0.16, z, 0.2, 0.22, 0.18, INK, K.CLOTH)
}, 4.6, 1.5, 0.42, { seed: 91 })

/** Pillar box on a post, its flap towards us. */
export const mailbox = aloft(() => {
  const C = '#c9452d', D = '#8f2c1c'
  cyl(0, 0, 0, 0.98, 1.06, 0.3, INK, K.METAL, 60); cyl(0, 0.3, 0, 0.82, 0.86, 3.3, C, K.METAL, 60); for (const y of [0.36, 3.42]) hoop(0.88, 0.07, D, K.METAL, 0, y, 0).rotation.x = Math.PI / 2; lathe([[0.001, 0.62], [0.3, 0.58], [0.72, 0.36], [0.98, 0.12], [1.04, 0], [0.98, -0.06], [0.001, -0.06]].reverse(), C, K.METAL, 0, 3.66, 0, 60); hoop(1.03, 0.05, D, K.METAL, 0, 3.66, 0).rotation.x = Math.PI / 2; ball(0, 4.34, 0, 0.13, GOLD, K.METAL)
  const wrap = (w, h, y, c, kind, out, a0 = 0) => mesh(cloth((u, v) => { const a = a0 + (u - 0.5) * w, r = 0.86 + out; return [Math.sin(a) * r, y + v * h, Math.cos(a) * r] }, 40, 6, () => c), '#fff', kind, 0, 0, 0, { vc: true })
  wrap(1.25, 0.36, 2.72, D, K.METAL, 0.02); wrap(1.02, 0.14, 2.83, '#2a1a16', K.PLASTER, 0.04); wrap(1.2, 0.09, 3.06, C, K.METAL, 0.1); wrap(0.86, 0.92, 1.42, '#fbf4e4', K.PLASTER, 0.02); for (let i = 0; i < 5; i++) wrap(i ? 0.6 - (i % 2) * 0.16 : 0.42, i ? 0.045 : 0.1, 2.12 - i * 0.14, i ? '#9a8d7c' : C, K.PLASTER, 0.035, i ? -0.04 : 0); wrap(0.9, 0.05, 0.62, D, K.METAL, 0.02); wrap(0.05, 0.62, 0.62, D, K.METAL, 0.02, -0.45); wrap(0.05, 0.62, 0.62, D, K.METAL, 0.02, 0.45); wrap(0.9, 0.05, 1.22, D, K.METAL, 0.02); ball(0.28, 0.92, 0.84, 0.05, GOLD, K.METAL)
  const dots = []; for (let i = 0; i < 260; i++) { const a = rnd() * 6.283, r = 0.95 + rnd() * 0.5; dots.push({ x: Math.cos(a) * r, y: -0.02, z: Math.sin(a) * r * 0.9, ry: a, rx: 0.2, sx: 0.12, sy: 0.3 + rnd() * 0.3, sz: 0.4, c: mix('#6f9c47', '#a2c15c', rnd()) }) } grass(dots); shrub(BUSH[0], -0.95, -0.05, 0.55, 0.42, 1); shrub(BUSH[1], 0.98, -0.05, 0.5, 0.36, 2)
}, 5.0, 2.15, 0.16, { seed: 44 })

/** The watering can, its spout to the right. */
export const can = aloft(() => group(() => {
  const C = '#5a9fae', D = '#3f7a88'
  lathe([[0.001, 0], [0.98, 0], [1.06, 0.08], [1.02, 0.3], [0.94, 1.35], [0.86, 1.56], [0.62, 1.66], [0.001, 1.66]], C, K.METAL, 0, 0, 0, 60)
  for (const [y, r] of [[0.1, 1.06], [0.52, 1.0], [1.4, 0.94]]) hoop(r, 0.045, D, K.METAL, 0, y, 0).rotation.x = Math.PI / 2
  hoop(0.6, 0.05, GOLD, K.METAL, 0, 1.68, 0).rotation.x = Math.PI / 2; mesh(new T.CylinderGeometry(0.56, 0.56, 0.03, 40), '#2b4a52', K.PLASTER, 0, 1.68, 0)
  mesh(sweep([[0.82, 0.42, 0], [1.4, 0.72, 0], [1.95, 1.3, 0], [2.35, 1.95, 0]], (q) => 0.2 - 0.075 * q, { seg: 20, steps: 40 }), C, K.METAL); stroke([[0.9, 1.25, 0], [1.35, 1.2, 0], [1.72, 1.04, 0]], 0.04, D, K.METAL)
  group((g) => { g.rotation.z = -0.72; lathe([[0.11, 0], [0.16, 0.08], [0.4, 0.34], [0.42, 0.42], [0.001, 0.46]], GOLD, K.METAL, 0, 0, 0, 40); for (let i = 0; i < 22; i++) { const a = i * 2.4, r = 0.078 * Math.sqrt(i); ball(Math.cos(a) * r, 0.455, Math.sin(a) * r, 0.026, '#4a3020', K.PLASTER) } }, 2.3, 1.9, 0)
  stroke([[-0.88, 1.36, 0], [-1.42, 1.5, 0], [-1.68, 1.05, 0], [-1.46, 0.5, 0], [-0.98, 0.34, 0]], 0.085, D, K.METAL); stroke([[-0.7, 1.6, 0], [-0.42, 2.2, 0], [0.12, 2.36, 0], [0.62, 2.1, 0], [0.78, 1.55, 0]], 0.085, D, K.METAL)
  for (const [x, y] of [[-0.93, 1.36], [-1.0, 0.36], [-0.72, 1.56], [0.78, 1.52]]) ball(x, y, 0.09, 0.05, GOLD, K.METAL)
  // A daisy painted on the side
  group(() => { for (let i = 0; i < 8; i++) { const a = i * 0.785; ball(Math.cos(a) * 0.2, Math.sin(a) * 0.2, 0, 0.115, '#fbf4e4', K.PLASTER, [1, 1, 0.3]) } ball(0, 0, 0.03, 0.11, '#f2c23c', K.PLASTER, [1, 1, 0.5]) }, 0, 0.92, 0.985)
}, -0.6, 0, 0, 0.12), 3.55, 1.14, 0.2, { seed: 23 })

/** The notebook that collects corrected sentences, closed or with its cover lifted. */
const bound = (lift) => aloft(() => group(() => {
  const C = '#b5402f', D = '#7a2a20', W = 2.5, H = 3.3
  box(0, 0, 0, W, 0.09, H, C, K.CLOTH, 0.05); for (let i = 0; i < 7; i++) box(0.03 + 0.012 * (i % 3), 0.09 + i * 0.055, 0.01 * (i % 2), W - 0.16, 0.05, H - 0.16, i % 2 ? '#f6ecd2' : '#fdf8ea', K.PLASTER, 0.01)
  if (lift) for (let i = 0; i < 8; i++) box(0.05, 0.476, -1.15 + i * 0.33, W - 0.55, 0.004, 0.016, '#9fb6bd', K.PLASTER, 0.001)
  group((g) => {
    g.rotation.z = lift; const x = W / 2
    box(x, 0, 0, W, 0.09, H, C, K.CLOTH, 0.05); box(0.17, 0.012, 0, 0.34, 0.095, H + 0.01, D, K.CLOTH, 0.04); for (let i = 0; i < 18; i++) box(0.4, 0.092, -H / 2 + 0.12 + i * 0.18, 0.018, 0.008, 0.1, '#f0cf9a', K.CLOTH, 0.003)
    for (const z of [-1, 1]) { const p = [[0, 0], [0.5, 0], [0, 0.5]], s = plate(p, 0.03, GOLD, K.METAL, W + 0.01, 0.085, (z * H) / 2, 0.01); s.rotation.x = -Math.PI / 2; s.scale.set(-1, z, 1) }
    box(x + 0.16, 0.09, -0.42, 1.46, 0.02, 1.0, '#fdf8ea', K.PLASTER, 0.02); box(x + 0.16, 0.105, -0.42, 1.34, 0.012, 0.88, '#d9a441', K.PLASTER, 0.01); box(x + 0.16, 0.112, -0.42, 1.28, 0.012, 0.82, '#fdf8ea', K.PLASTER, 0.01); for (let i = 0; i < 3; i++) box(x + 0.16 - (i === 2 ? 0.2 : 0), 0.126, -0.62 + i * 0.2, i === 2 ? 0.6 : 1.0, 0.004, 0.035, i ? '#9a8d7c' : C, K.PLASTER, 0.001)
    // A red tick below the label
    stroke([[x - 0.1, 0.12, 0.72], [x + 0.1, 0.12, 0.95], [x + 0.55, 0.12, 0.4]], 0.05, '#f6d987', K.PLASTER)
  }, -W / 2, 0.475, 0)
  mesh(cloth((u, v) => [0.45 + (u - 0.5) * 0.2, 0.3 - 0.27 * Math.min(1, v * 1.6), H / 2 - 0.1 + v * 0.62], 6, 14, () => '#e3b04c'), '#fff', K.CLOTH, 0, 0, 0, { vc: true })
}, 0, 0, 0, 0.26), 4.3, 0.5, 0.82, { seed: 57 })
export const notebooks = { notebook: bound(0), 'notebook-open': bound(0.42) }
