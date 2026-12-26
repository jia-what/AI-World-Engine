// Rooms of their own for scenarios that used to share the hall, the shop or the parlour. Same shell and camera as rooms.js.
import * as T from 'three'
import * as E from './engine.js'
import { K, rnd, group, mesh, box, cyl, ball, plate, sweep, bench } from './kit.js'
import { rooms, parts } from './rooms.js'
const { shell, lamp, globe, counter, bottles, clock, picture, rug, vase, palm, trunkcase, papers, light } = parts
const { mix } = E, P2 = (l) => l.map((p) => new T.Vector2(...p))
const Z = -4.4, GOLD = '#d9a441', INK = '#3f3a38', STEEL = '#c9ccc8'
const vary = (c, k = 0.12) => mix(c, rnd() < 0.5 ? '#ffffff' : '#2a1d18', rnd() * k)
const stroke = (pts, r, c, kind = K.WOOD) => mesh(sweep(pts, () => r, { seg: 10, steps: 30 }), c, kind)
const lathe = (pts, c, kind, x = 0, y = 0, z = 0, n = 44) => mesh(new T.LatheGeometry(P2(pts), n), c, kind, x, y, z)
const facingUs = (r, d, c, kind, x, y, z, n = 40) => { const m = mesh(new T.CylinderGeometry(r, r, d, n), c, kind, x, y, z); m.rotation.x = Math.PI / 2; return m }
const hoop = (R, r, c, kind, x, y, z) => mesh(new T.TorusGeometry(R, r, 12, 50), c, kind, x, y, z)
/** Outline of a window with a round top, standing on y. */
const arched = (w, h, top = 0.8) => { const s = new T.Shape(), a = w / 2; s.moveTo(-a, 0); s.lineTo(a, 0); s.lineTo(a, h); s.absellipse(0, h, a, a * top, 0, Math.PI, false); s.lineTo(-a, 0); return s }
const bow = (w, h, top = 0.8, n = 14) => Array.from({ length: n + 1 }, (_, i) => { const r = Math.PI - (i / n) * Math.PI; return [Math.cos(r) * w / 2, h + Math.sin(r) * w / 2 * top] })

Object.assign(rooms, {
  /** Railway station: two ticket windows with brass bars, the board of departures, and a train behind the arch. */
  tickets() {
    shell({ wall: '#e8d9ae', panel: '#3d6358', trim: '#2b4a42', tiles: ['#f0e4c8', '#c98a68'], ceil: '#efe3c4', beam: null, wins: [[-3.12, 0.03, 1.75, 2.1, true, 1, 1]], frame: '#f6ecd0' })
    // The train at the platform
    group(() => {
      box(0, 0.42, 0, 13, 1.35, 1.6, '#a83a2c', K.METAL, 0.08); box(0, 0.42, 0.81, 13, 0.16, 0.05, GOLD, K.METAL); box(0, 1.76, 0, 13, 0.92, 1.58, '#f3e2bd', K.METAL, 0.05); box(0, 2.6, 0, 13.2, 0.16, 1.8, '#4e4a4c', K.METAL, 0.06)
      for (let i = 0; i < 11; i++) { const x = -6 + i * 1.15; box(x, 1.72, 0.78, 0.86, 0.72, 0.06, '#6b3a2a', K.WOOD, 0.05); box(x, 1.78, 0.8, 0.74, 0.6, 0.05, '#ffe2a0', K.GLASS, 0.04).userData.emit = 0.55; for (const q of [-0.24, 0.24]) box(x + q, 1.78, 0.83, 0.18, 0.6, 0.03, '#b5402f', K.CLOTH, 0.01) }
      for (let i = 0; i < 9; i++) { facingUs(0.36, 0.14, INK, K.METAL, -5.8 + i * 1.45, 0.24, 0.62); facingUs(0.1, 0.18, GOLD, K.METAL, -5.8 + i * 1.45, 0.24, 0.62) }
    }, -2.6, -0.1, -7.6)
    box(0, -0.24, -5.6, 14, 0.2, 2.2, '#c9b593', K.STONE); box(0, -0.05, -6.55, 14, 0.03, 0.16, '#f2c23c', K.PLASTER, 0.004)

    // The ticket office: a panelled front with a lit window for each clerk
    group(() => {
      const wood = '#8c5a38', dark = '#5e3a26', wins = [-1.08, 1.08], W = 4.5, H = 2.36
      const s = new T.Shape(P2([[-W / 2, 0], [W / 2, 0], [W / 2, H], [-W / 2, H]])); for (const x of wins) { const o = new T.Path(); o.moveTo(x - 0.62, 1.16); o.lineTo(x + 0.62, 1.16); o.lineTo(x + 0.62, 1.78); o.absellipse(x, 1.78, 0.62, 0.46, 0, Math.PI, false); o.lineTo(x - 0.62, 1.16); s.holes.push(o) }
      plate(s, 0.12, wood, K.WOOD, 0, 0, 0, 0.01); box(0, 1.0, -0.62, W, 1.5, 0.05, '#ffe0a0', K.PLASTER).userData.emit = 0.7; box(0, H, 0.02, W + 0.26, 0.12, 0.42, dark); box(0, H + 0.12, 0.02, W + 0.1, 0.07, 0.32, GOLD, K.METAL)
      for (const x of [-2.16, 0, 2.16]) { box(x, 0, 0.1, 0.2, H, 0.14, dark); box(x, H - 0.22, 0.13, 0.28, 0.16, 0.16, GOLD, K.METAL); box(x, 0, 0.13, 0.28, 0.16, 0.16, dark) }
      for (const x of wins) group(() => {
        // Behind the bars: pigeonholes with tickets, a stamp and a small lamp
        for (let i = 0; i < 5; i++) for (let j = 0; j < 3; j++) { box(-0.44 + i * 0.22, 1.42 + j * 0.2, -0.52, 0.2, 0.18, 0.1, '#c99a62', K.WOOD, 0.01).userData.emit = 0.25; if ((i + j * 2) % 3) box(-0.44 + i * 0.22, 1.44 + j * 0.2, -0.46, 0.13, 0.1, 0.02, ['#fff4d0', '#f0907c', '#8fd0c6'][(i + j) % 3], K.PLASTER, 0.004).userData.emit = 0.3 }
        for (let i = 1; i < 7; i++) { const a = -0.62 + (i * 1.24) / 7, h = 0.62 + 0.46 * Math.sqrt(1 - (a / 0.62) ** 2); if (i !== 3 && i !== 4) stroke([[a, 1.18, 0.02], [a, 1.16 + h, 0.02]], 0.017, GOLD, K.METAL); else stroke([[a, 1.5, 0.02], [a, 1.16 + h, 0.02]], 0.017, GOLD, K.METAL) }
        stroke([[-0.62, 1.78, 0.03], [0.62, 1.78, 0.03]], 0.022, GOLD, K.METAL); stroke([[-0.24, 1.5, 0.03], [0.24, 1.5, 0.03]], 0.022, GOLD, K.METAL)
        stroke([[-0.65, 1.16, 0.08], [-0.65, 1.78, 0.08], ...bow(1.3, 1.78, 0.74).slice(1, -1).map(([a, b]) => [a, b, 0.08]), [0.65, 1.78, 0.08], [0.65, 1.16, 0.08]], 0.05, GOLD, K.METAL)
        box(0, 1.06, 0.3, 1.62, 0.09, 0.62, '#e4cfa4'); box(0, 1.15, 0.2, 0.44, 0.02, 0.26, GOLD, K.METAL, 0.01)
        for (const q of [-1, 1]) { box(q * 0.62, 0.78, 0.24, 0.1, 0.28, 0.34, dark) } box(0, 0.2, 0.08, 1.5, 0.7, 0.05, '#3d6358'); box(0, 0.3, 0.11, 1.24, 0.5, 0.04, '#4f7d70')
      }, x, 0, 0)
      // Tickets and coins on the ledge, a sign with a ticket over the middle
      group(() => { for (const [x, ry, c] of [[0, 0.3, '#f6e3ae'], [0.12, -0.15, '#e98a7a']]) { const t = box(x, 0, x * 0.4, 0.3, 0.012, 0.16, c, K.PLASTER, 0.004); t.rotation.y = ry } for (const [x, z] of [[-0.24, 0.06], [-0.32, 0.0], [-0.26, -0.04]]) cyl(x, 0, z, 0.035, 0.035, 0.016, GOLD, K.METAL) }, -1.4, 1.16, 0.46, 0, 1.25)
      group(() => { box(0, 0, 0, 0.2, 0.05, 0.16, INK, K.METAL); cyl(0, 0.05, 0, 0.03, 0.04, 0.12, '#8c5a38'); ball(0, 0.2, 0, 0.055, '#b5402f', K.WOOD) }, 1.5, 1.15, 0.4); vase(0.46, 1.15, 0.4, '#4b8580', 0.55)
    }, 0.75, 0, Z + 0.62)

    // Departures over the office, with little flaps for every letter
    group(() => {
      for (const x of [-1.5, 1.5]) box(x, 0.8, 0, 0.05, 0.2, 0.05, INK, K.METAL); box(0, 0, 0, 3.9, 0.8, 0.14, '#5e3a26'); box(0, 0.05, 0.03, 3.78, 0.7, 0.13, '#2f3c43', K.METAL)
      for (let i = 0; i < 4; i++) { let x = -1.8; for (const [n, c] of [[4, '#f2c65a'], [10, '#fff4d8'], [2, '#f2c65a'], [4, i === 1 ? '#8fce7a' : '#fff4d8']]) { for (let k = 0; k < n; k++) if (!(n === 10 && k > 5 + ((i * 3) % 5))) { box(x + k * 0.145, 0.58 - i * 0.165, 0.1, 0.125, 0.12, 0.015, '#46565e', K.METAL, 0.008); box(x + k * 0.145, 0.61 - i * 0.165, 0.11, 0.07, 0.055, 0.012, c, K.PLASTER, 0.004).userData.emit = 0.5 } x += n * 0.145 + 0.16 } }
    }, 0.75, 2.6, Z + 0.62, 0, 0.92); clock(-1.98, 2.62, 0.31, '#3d6358', Z + 0.2)

    // Ticket machine and folded timetables on the right, scales for the bags, a bench and the rope to queue along
    group(() => { box(0, 0, 0, 0.86, 1.72, 0.5, '#b5402f', K.METAL, 0.09); box(0, 1.72, 0, 0.7, 0.16, 0.36, GOLD, K.METAL, 0.06); box(0, 0.98, 0.25, 0.66, 0.5, 0.04, INK, K.METAL, 0.04); box(0, 1.02, 0.27, 0.58, 0.42, 0.03, '#8fc9cf', K.GLASS, 0.02).userData.emit = 0.45; for (let i = 0; i < 3; i++) for (let j = 0; j < 2; j++) box(-0.2 + i * 0.16, 0.78 - j * 0.12, 0.26, 0.12, 0.085, 0.04, j ? '#fbf1dc' : '#e3b04c', K.PLASTER, 0.02); box(0.27, 0.64, 0.26, 0.05, 0.2, 0.03, INK, K.METAL, 0.01); box(0, 0.26, 0.25, 0.5, 0.2, 0.05, INK, K.METAL, 0.03); const t = box(0.05, 0.3, 0.32, 0.2, 0.012, 0.16, '#f6e3ae', K.PLASTER, 0.004); t.rotation.x = 0.3; box(0, 0, 0.02, 0.96, 0.12, 0.6, INK, K.METAL) }, 3.5, 0, -3.0, -0.35, 0.95)
    bench(-3.0, -1.55, 0.42); trunkcase(-1.92, 0, -1.75, 0.82, 0.54, 0.36, '#2f7a78', 0.16); trunkcase(-1.88, 0.54, -1.75, 0.56, 0.32, 0.3, '#e3b04c', 0.04)
    const posts = [[1.3, -0.55], [2.75, -0.75], [4.0, -0.35]]; for (const [x, z] of posts) { cyl(x, 0, z, 0.17, 0.2, 0.05, GOLD, K.METAL); cyl(x, 0, z, 0.03, 0.03, 0.96, GOLD, K.METAL); ball(x, 1.0, z, 0.055, GOLD, K.METAL) }
    for (let i = 0; i < 2; i++) { const [p, q] = [posts[i], posts[i + 1]]; stroke([[p[0], 0.88, p[1]], [(p[0] + q[0]) / 2, 0.58, (p[1] + q[1]) / 2], [q[0], 0.88, q[1]]], 0.036, '#3d6358', K.CLOTH) }
    palm(-4.0, -3.3, 1.0, '#c98a68'); globe(-2.2, 3.0, -1.6, 0.18); globe(2.95, 3.0, -1.6, 0.18); light([-0.33, 1.7, Z + 0.7, 0.9, '#ffd98c']); light([1.83, 1.7, Z + 0.7, 0.9, '#ffd98c'])
  },

  /** Barber's: three mirrors with bulbs, two leather chairs, and the striped pole by the window. */
  barber() {
    shell({ wall: '#e9cfa0', panel: '#2f7a78', trim: '#1f5553', tiles: ['#f4ead2', '#50605f'], ceil: '#fbf1dc', beam: null, stripes: '#f0dbb4', wins: [[-3.25, 1.2, 1.35, 1.5, false, 2, 2]], frame: '#fbf1dc', skirt: 0.9 })
    vase(-3.25, 1.18, Z + 0.32, '#c9503c', 0.9)
    // Mirrors over one long marble shelf, each with bulbs along its round top
    for (const x of [-1.35, 0.55, 2.45]) group(() => {
      plate(arched(1.36, 1.05, 0.72), 0.08, '#7a4d30', K.WOOD, 0, 0, 0, 0.03); plate(arched(1.14, 1.04, 0.72), 0.06, '#a9d3d2', K.GLASS, 0, 0.07, 0.05, 0.01)
      for (let i = 0; i < 9; i++) { const [a, b] = bow(1.3, 1.05, 0.74, 8)[i]; ball(a, b + 0.02, 0.1, 0.055, '#fff0c8', K.GLASS).userData.emit = 0.95; cyl(a, b - 0.05, 0.06, 0.04, 0.04, 0.05, GOLD, K.METAL) } light([x, 3.0, Z + 0.4, 1.1, '#ffdc96'])
    }, x, 1.32, Z + 0.2)
    box(0.55, 0.98, Z + 0.4, 6.0, 0.09, 0.6, '#fbf4e6', K.PLASTER, 0.02); for (const x of [-2.3, -0.4, 1.5, 3.4]) box(x, 0, Z + 0.36, 0.14, 0.98, 0.44, '#7a4d30')
    for (const x of [-1.35, 0.55, 2.45]) { box(x, 0.62, Z + 0.36, 1.72, 0.32, 0.46, '#8c5a38'); for (const q of [-0.42, 0.42]) { box(x + q, 0.66, Z + 0.6, 0.76, 0.24, 0.04, '#a8743f'); ball(x + q, 0.78, Z + 0.64, 0.028, GOLD, K.METAL) } }
    // Tonics, brushes, a jar of combs and folded towels
    const Y = 1.07, C = Z + 0.45; bottles(-2.2, -1.75, Y, C, ['#3f6d45', '#c08a35', '#7a2f2a']); bottles(1.35, 1.75, Y, C, ['#2c6690', '#c9503c', '#d9c48a']); bottles(3.0, 3.35, Y, C, ['#4b8580', '#c08a35', '#b5402f'])
    group(() => { cyl(0, 0, 0, 0.085, 0.085, 0.24, '#7fc1cf', K.GLASS); cyl(0, 0.24, 0, 0.09, 0.09, 0.03, STEEL, K.METAL); for (const [a, c] of [[-0.05, '#3f3a38'], [0.0, '#b5402f'], [0.05, '#fbf1dc']]) { const m = box(a, 0.12, 0, 0.035, 0.34, 0.014, c, K.PLASTER, 0.006); m.rotation.z = -a * 3 } }, -0.62, Y, C)
    group(() => { lathe([[0.001, 0], [0.12, 0], [0.15, 0.09], [0.13, 0.13], [0.001, 0.1]], '#fbf6ea', K.PLASTER); cyl(0.02, 0.12, 0, 0.03, 0.04, 0.12, '#8c5a38'); lathe([[0.001, 0.36], [0.05, 0.34], [0.07, 0.28], [0.04, 0.22], [0.001, 0.22]], '#f3ead4', K.CLOTH, 0.02) }, -0.05, Y, C)
    const towels = (x, y, z) => [[0, 0], [0.16, 0], [0.32, 0], [0.08, 0.135], [0.24, 0.135]].forEach(([a, b], i) => facingUs(0.075, 0.4, ['#fbf6ea', '#e9a98a', '#fbf6ea', '#9cc7c0', '#fbf6ea'][i], K.CLOTH, x + a, y + b + 0.075, z, 22)); towels(2.15, Y, C)
    group(() => { box(0, 0, 0, 0.3, 0.2, 0.2, '#b5402f', K.METAL, 0.05); box(0, 0.05, 0.11, 0.2, 0.09, 0.02, '#fbf1dc', K.PLASTER, 0.01); stroke([[0, 0.2, 0], [0.05, 0.5, 0]], 0.01, INK, K.METAL) }, 0.95, Y, C)

    // The chairs, turned a little towards us
    const seat = (x, z, ry, c = '#b5402f') => group(() => {
      cyl(0, 0, 0, 0.42, 0.46, 0.07, STEEL, K.METAL, 44); lathe([[0.3, 0.07], [0.12, 0.16], [0.09, 0.2], [0.09, 0.46], [0.14, 0.5]], STEEL, K.METAL); cyl(0, 0.46, 0, 0.36, 0.3, 0.06, INK, K.METAL)
      box(0, 0.52, 0, 0.94, 0.2, 0.86, c, K.CLOTH, 0.09); box(0, 0.5, 0, 0.98, 0.06, 0.9, STEEL, K.METAL, 0.02)
      const b = box(0, 0.7, -0.4, 0.84, 0.86, 0.2, c, K.CLOTH, 0.09); b.rotation.x = -0.13; for (let i = 0; i < 3; i++) for (let j = 0; j < 3; j++) ball(-0.24 + i * 0.24, 0.92 + j * 0.23, -0.31 - j * 0.03, 0.024, GOLD, K.METAL)
      for (const q of [-0.1, 0.1]) stroke([[q, 1.4, -0.5], [q, 1.68, -0.53]], 0.022, STEEL, K.METAL); const h = box(0, 1.6, -0.52, 0.5, 0.22, 0.17, c, K.CLOTH, 0.08); h.rotation.x = -0.1
      for (const q of [-1, 1]) { stroke([[q * 0.5, 0.56, -0.28], [q * 0.53, 0.86, -0.3], [q * 0.53, 0.9, 0.1], [q * 0.53, 0.86, 0.32], [q * 0.5, 0.56, 0.3]], 0.034, STEEL, K.METAL); box(q * 0.53, 0.88, 0, 0.15, 0.09, 0.62, c, K.CLOTH, 0.04) }
      for (const q of [-0.2, 0.2]) stroke([[q, 0.52, 0.4], [q, 0.26, 0.62], [q, 0.2, 0.74]], 0.024, STEEL, K.METAL); const f = box(0, 0.17, 0.78, 0.6, 0.05, 0.26, STEEL, K.METAL, 0.02); f.rotation.x = 0.25; stroke([[0.36, 0.42, 0.1], [0.6, 0.34, 0.2], [0.72, 0.4, 0.24]], 0.02, STEEL, K.METAL); ball(0.74, 0.41, 0.25, 0.045, '#3f3a38', K.WOOD)
    }, x, 0, z, ry)
    seat(-1.6, -2.2, 0.42); seat(1.75, -2.2, -0.42)
    // The striped pole
    group(() => {
      cyl(0, 0, 0, 0.2, 0.24, 0.1, GOLD, K.METAL, 40); cyl(0, 0.1, 0, 0.07, 0.07, 0.86, '#5e3a26'); cyl(0, 0.96, 0, 0.19, 0.17, 0.1, GOLD, K.METAL, 40)
      const n = 48, m = 60, pos = [], idx = [], col = []; for (let j = 0; j <= m; j++) for (let i = 0; i <= n; i++) { const a = (i / n) * 6.2832; pos.push(Math.cos(a) * 0.15, 1.06 + j * 0.018, Math.sin(a) * 0.15); const t = (((i / n) * 2 + j / 17) % 1 + 1) % 1, c = new T.Color(t < 0.27 ? '#c9452d' : t < 0.5 ? '#fbf6ea' : t < 0.77 ? '#2c6690' : '#fbf6ea'); col.push(c.r, c.g, c.b) }
      for (let j = 0; j < m; j++) for (let i = 0; i < n; i++) { const a = j * (n + 1) + i, b = a + n + 1; idx.push(a, b, a + 1, b, b + 1, a + 1) } const g = new T.BufferGeometry(); g.setAttribute('position', new T.Float32BufferAttribute(pos, 3)); g.setAttribute('color', new T.Float32BufferAttribute(col, 3)); g.setIndex(idx); g.computeVertexNormals(); mesh(g, '#fff', K.PLASTER, 0, 0, 0, { vc: true })
      cyl(0, 2.14, 0, 0.17, 0.19, 0.1, GOLD, K.METAL, 40); ball(0, 2.36, 0, 0.15, '#fff0c8', K.GLASS).userData.emit = 0.9; light([-3.35, 2.36, -2.0, 0.9, '#ffdc96'])
    }, -3.35, 0, -2.0)
    // A stand with a coat and a hat, and the trolley between the chairs
    group(() => { cyl(0, 0, 0, 0.26, 0.3, 0.05, '#5e3a26'); cyl(0, 0, 0, 0.032, 0.036, 1.86, '#5e3a26'); ball(0, 1.92, 0, 0.06, GOLD, K.METAL); for (let i = 0; i < 4; i++) { const a = i * 1.571 + 0.5; stroke([[0, 1.62, 0], [Math.cos(a) * 0.2, 1.66, Math.sin(a) * 0.2], [Math.cos(a) * 0.27, 1.8, Math.sin(a) * 0.27]], 0.02, '#5e3a26') }
      mesh(sweep([[0.2, 1.72, 0.12], [0.22, 1.45, 0.14], [0.22, 1.0, 0.14], [0.22, 0.62, 0.14]], (t) => [0.08 + 0.13 * Math.min(1, t * 2.2), 0.07 + 0.05 * t], { seg: 50, steps: 26, disp: (q, t) => 0.07 * t * Math.sin(q * 9) }), '#2c6690', K.CLOTH); cyl(-0.18, 1.78, 0.14, 0.2, 0.21, 0.025, '#e4cfa4', K.CLOTH, 36); lathe([[0.12, 0], [0.115, 0.11], [0.08, 0.15], [0.001, 0.155]], '#e4cfa4', K.CLOTH, -0.18, 1.8, 0.14); hoop(0.12, 0.018, '#b5402f', K.CLOTH, -0.18, 1.83, 0.14).rotation.x = Math.PI / 2 }, 3.62, 0, -3.1)
    group(() => {
      for (const y of [0.16, 0.5, 0.84]) box(0, y, 0, 0.72, 0.05, 0.44, y > 0.8 ? '#fbf4e6' : '#2f7a78', K.METAL, 0.02); for (const a of [-0.34, 0.34]) for (const b of [-0.19, 0.19]) { cyl(a, 0.08, b, 0.018, 0.018, 0.84, STEEL, K.METAL); ball(a, 0.05, b, 0.05, INK, K.METAL) }
      towels(-0.16, 0.55, 0); for (const [x, c] of [[-0.2, '#c9503c'], [0, '#e3b04c'], [0.2, '#c9503c']]) box(x, 0.21, 0, 0.17, 0.2, 0.3, c, K.PLASTER, 0.02)
      group(() => { cyl(0, 0, 0, 0.075, 0.075, 0.2, '#58a9c4', K.PLASTER); cyl(0, 0.2, 0, 0.03, 0.05, 0.07, '#fbf6ea', K.PLASTER); box(0.03, 0.27, 0, 0.13, 0.05, 0.05, '#c9452d', K.PLASTER, 0.01) }, -0.2, 0.89, 0); for (const q of [-1, 1]) { stroke([[0.08, 0.91, 0.02 + q * 0.03], [0.3, 0.91, 0.02 - q * 0.07]], 0.014, STEEL, K.METAL); hoop(0.04, 0.012, INK, K.METAL, 0.05, 0.905, 0.02 + q * 0.05).rotation.x = Math.PI / 2 }
    }, 0.1, 0, -2.75)
    rug(0.15, 0.75, 3.0, 1.6, '#b5402f', '#fbf1dc'); lamp(-1.35, 2.95, -1.3, '#2f7a78', 0.26); lamp(1.7, 2.95, -1.3, '#2f7a78', 0.26)
  },
})
