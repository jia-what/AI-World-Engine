// The potted flowers of the greenhouse: eight kinds, each in two or three colours, each from seedling to full bloom.
import * as T from 'three'
import * as E from './engine.js'
import { K, rnd, group, mesh, many, ball, sweep, cloth } from './kit.js'
import { aloft } from './journey.js'
const { mix } = E, P2 = (l) => l.map((p) => new T.Vector2(...p)), TAU = Math.PI * 2, STEM = '#6d9246'
const G = ['#5f8f3f', '#7dab4c', '#4d7f45', '#8fb85a'], BLUISH = ['#5b8a63', '#7ba97a', '#4a7a5c', '#8fba86'], DARK = ['#3f7340', '#5b9150', '#356439', '#74a65b']
const vary = (c, k = 0.12) => mix(c, rnd() < 0.5 ? '#ffffff' : '#2a1d18', rnd() * k)

// ---- parts
const lathe = (pts, c, kind) => mesh(new T.LatheGeometry(P2(pts), 48), c, kind)
const hoop = (R, r, c, y) => { mesh(new T.TorusGeometry(R, r, 12, 50), c, K.TILE, 0, y, 0).rotation.x = Math.PI / 2 }
const stem = (pts, r = 0.05, c = STEM) => mesh(sweep(pts, (t) => r * (1.15 - 0.4 * t), { seg: 10, steps: 30 }), c, K.CLOTH)
/** An arching leaf that points to the direction `a`. */
const leaf = (x, y, z, a, len, wide, up, hue, full = 0.8) => { const m = mesh(cloth((u, v) => { const w = Math.sin(Math.min(1, v * 1.02) ** full * Math.PI) * wide * (1 - 0.25 * v), s = (u - 0.5) * 2; return [s * w, up * Math.sin(v * 2.1) * len * 0.75 - v * v * len * 0.32 + Math.abs(s) * w * 0.35, v * len] }, 14, 18, (u, v) => (Math.abs(u - 0.5) < 0.045 ? mix(hue, '#eaf0b0', 0.55) : mix(mix(hue, '#24452a', 0.25 * (1 - v)), '#d3dd7c', 0.32 * v + 0.12 * Math.abs(u - 0.5)))), '#fff', K.CLOTH, x, y, z, { vc: true }); m.rotation.y = a; return m }
const crown = (n, y0, y1, len, wide, hues = G, full) => { for (let i = 0; i < n; i++) { const t = i / Math.max(1, n - 1); leaf(0, y0 + (y1 - y0) * t, 0, i * 2.4 + 0.5, len * (1 - 0.35 * t), wide * (1 - 0.3 * t), 0.75 + 0.35 * t, hues[i % 4], full) } }
/**
 * A strip that starts at the origin, `a0` away from upright, and bends to `a1` at its end, towards +z.
 * Petals and long upright leaves are made of it. `q` moves the widest place, `r` makes the end blunt.
 */
const strip = (len, wide, a0, a1, paint, { cup = 0.3, q = 1, r = 0.7, wave = 0, nu = 12, nv = 18 } = {}) => mesh(cloth((u, v) => {
  const k = a1 - a0 || 1e-4, t = a0 + k * v, s = (u - 0.5) * 2, w = Math.max(0, Math.sin(Math.PI * (0.03 + 0.97 * v) ** q)) ** r * wide, n = -cup * s * s * w + wave * Math.sin(u * 14 + v * 5) * v * wide
  return [s * w, (len * (Math.sin(t) - Math.sin(a0))) / k - Math.sin(t) * n, (len * (Math.cos(a0) - Math.cos(t))) / k + Math.cos(t) * n]
}, nu, nv, paint), '#fff', K.CLOTH, 0, 0, 0, { vc: true })
const petal = (c, { deep = mix(c, '#6a2438', 0.4), pale = mix(c, '#fff6e0', 0.38), vein = 0.1 } = {}) => (u, v) => mix(mix(deep, c, Math.min(1, v * 2.2)), pale, Math.max(0, v - 0.45) * 0.9 + (Math.abs(u - 0.5) < 0.05 ? vein : 0))
const whorl = (n, off, fn, tilt = 0) => { for (let i = 0; i < n; i++) group((g) => { g.rotation.z = tilt; fn(i) }, 0, 0, 0, ((i + off) / n) * TAU) }
/** Turns a flower head: `front` towards the viewer, `side` to the right. */
const head = (x, y, z, s, front, side, fn) => group((g) => { g.rotation.set(front, 0, -side); fn() }, x, y, z, 0, s)
const sepals = (n, len, c = STEM) => whorl(n, 0.5, () => strip(len, len * 0.3, 0.9, 0.1, petal(c, { deep: '#4d7f45', pale: '#a9c878' }), { q: 0.8, nu: 6, nv: 8 }))

// ---- two pot shapes, one glaze for every colour
const inPot = (fill, { glaze, band, round }) => aloft(() => {
  if (round) { lathe([[0.001, 0], [0.42, 0], [0.46, 0.06], [0.7, 0.3], [0.8, 0.58], [0.76, 0.84], [0.68, 0.96], [0.74, 1.02], [0.76, 1.1], [0.68, 1.12], [0.62, 1.0], [0.001, 0.98]], glaze, K.TILE); hoop(0.795, 0.035, band, 0.56); hoop(0.775, 0.02, band, 0.7) }
  else { lathe([[0.001, 0], [0.5, 0], [0.56, 0.06], [0.72, 0.82], [0.84, 0.86], [0.86, 1.1], [0.74, 1.12], [0.7, 0.98], [0.001, 0.98]], glaze, K.TILE); hoop(0.655, 0.035, band, 0.5); hoop(0.62, 0.02, band, 0.36) }
  const R = round ? 0.62 : 0.72; lathe([[0.001, 1.06], [0.3, 1.05], [R, 1.0]].reverse(), '#5b4030', K.CLOTH)
  for (let i = 0; i < 26; i++) { const a = i * 2.4, r = (R / 5.5) * Math.sqrt(i); ball(Math.cos(a) * r, 1.04, Math.sin(a) * r, 0.05, vary('#5b4030', 0.3), K.CLOTH, [1.2, 0.7, 1]) }
  group(fill, 0, 1.02, 0)
}, 4.4, 1.9, 0.22, { seed: 66 })

// ---- the kinds: from seedling (0) to flower (3)
const seedling = (hues, len = 0.42, wide = 0.13, h = 0.42) => { stem([[0, 0, 0], [0.03, h / 2, 0], [0, h, 0.02]], 0.04); leaf(0, h - 0.02, 0, 1.25, len, wide, 1.1, hues[1]); leaf(0, h - 0.02, 0, -1.35, len * 0.95, wide, 1.1, hues[3]); leaf(0, h, 0, 0.1, len / 2, wide / 2, 1.4, hues[3]) }
const spears = (n, len, wide, hues, spread = 0.75) => { for (let i = 0; i < n; i++) { const h = hues[i % 4]; group(() => strip(len * (1 - 0.09 * (i % 3)), wide, 0.12 + 0.05 * (i % 3), spread + 0.12 * (i % 4), (u, v) => mix(mix(h, '#24452a', 0.3 * (1 - v)), '#d3dd7c', 0.3 * v + 0.35 * Math.abs(u - 0.5)), { cup: 0.75, q: 0.85, r: 0.8 }), Math.sin(i * 2.4 + 0.5) * 0.1, 0, Math.cos(i * 2.4 + 0.5) * 0.1, i * 2.4 + 0.5) } }
/** Three stems with a flower each: [x, y, z, size]. */
const trio = (tops, r = 0.045) => tops.forEach(([x, y, z]) => stem([[x * 0.05, 0, z * 0.05], [x * 0.55, y * 0.55, z * 0.6], [x, y, z]], r))

const daisyHead = (c, core) => { for (let ring = 0; ring < 2; ring++) whorl(11, ring / 2, () => group(() => strip(0.44 - ring * 0.1, 0.1, 1.2 - ring * 0.3, 1.45 - ring * 0.35, petal(ring ? mix(c, '#fff4d8', 0.22) : c), { cup: 0.3, q: 1.45, r: 0.45, nu: 8, nv: 14 }), 0, ring * 0.03, 0.08)); ball(0, 0.06, 0, 0.16, core, K.CLOTH, [1, 0.6, 1]); many(new T.SphereGeometry(0.02, 8, 6), Array.from({ length: 34 }, (_, i) => ({ x: Math.cos(i * 2.4) * 0.025 * Math.sqrt(i), y: 0.155 - 0.0016 * i, z: Math.sin(i * 2.4) * 0.025 * Math.sqrt(i), c: mix(core, '#5a3018', 0.25 + 0.3 * rnd()) })), K.CLOTH) }
const tulipHead = (c, open = 1) => { whorl(3, 0, () => strip(0.66, 0.25, 0.75 * open, -0.38, petal(c), { cup: 0.42, q: 0.95, r: 0.62 })); whorl(3, 0.5, () => strip(0.68, 0.26, 0.86 * open, -0.3, petal(c), { cup: 0.42, q: 0.95, r: 0.62 })) }
const roseHead = (c, open = 1) => { const p = petal(c, { deep: mix(c, '#a3203c', 0.55) }); whorl(3, 0, () => strip(0.3, 0.15, 0.32, -0.5, p, { cup: 0.6, q: 1.2, r: 0.5 })); whorl(4, 0.3, () => strip(0.35, 0.2, 0.62, -0.35, p, { cup: 0.5, q: 1.3, r: 0.5 })); if (open < 1) return; whorl(5, 0.1, () => strip(0.41, 0.23, 0.95, 0.2, p, { cup: 0.42, q: 1.35, r: 0.48 })); whorl(6, 0.45, () => strip(0.47, 0.25, 1.2, 1.0, p, { cup: 0.3, q: 1.4, r: 0.46, wave: 0.05 })); whorl(6, 0.9, () => strip(0.5, 0.25, 1.35, 1.75, p, { cup: 0.22, q: 1.4, r: 0.46, wave: 0.05 })) }
const sunHead = (c, core) => { for (let ring = 0; ring < 2; ring++) whorl(17, ring / 2, (i) => group(() => strip(0.5 - ring * 0.05, 0.095, 1.35 - ring * 0.2, 1.62 - ring * 0.3 + 0.12 * ((i % 3) - 1), petal(ring ? mix(c, '#fff0b8', 0.2) : c, { deep: mix(c, '#9a4a1c', 0.5) }), { cup: 0.4, q: 0.9, r: 0.8, nu: 6, nv: 10 }), 0, ring * 0.03, 0.25)); ball(0, 0.03, 0, 0.35, core, K.CLOTH, [1, 0.4, 1]); many(new T.SphereGeometry(0.027, 8, 6), Array.from({ length: 120 }, (_, i) => { const r = 0.0305 * Math.sqrt(i); return { x: Math.cos(i * 2.4) * r, y: 0.03 + 0.14 * Math.sqrt(Math.max(0, 1 - (r / 0.35) ** 2)), z: Math.sin(i * 2.4) * r, c: i < 45 ? mix(core, '#d99a3a', 0.35 + 0.2 * rnd()) : mix(core, '#2a1509', 0.35 * rnd()) } }), K.CLOTH) }
const FLORET = new T.SphereGeometry(1, 12, 8)
/** Small flowers on a round or long body: every one has its petals spread around the direction it looks. */
const florets = (places, size, petals, c, second, eye) => {
  const list = [], eyes = [], up = new T.Vector3(0, 1, 0)
  for (const [p, dir] of places) {
    const q = new T.Quaternion().setFromUnitVectors(up, dir), turn = rnd() * TAU, hue = mix(c, second, rnd())
    for (let i = 0; i < petals; i++) { const a = turn + (i / petals) * TAU, at = new T.Vector3(Math.cos(a) * size * 0.62, size * 0.16, Math.sin(a) * size * 0.62).applyQuaternion(q).add(p), e = new T.Euler().setFromQuaternion(q.clone().multiply(new T.Quaternion().setFromEuler(new T.Euler(0, -a, 0.25))), 'YXZ'); list.push({ x: at.x, y: at.y, z: at.z, sx: size * 0.62, sy: size * 0.16, sz: size * 0.42, rx: e.x, ry: e.y, rz: e.z, c: mix(hue, '#ffffff', 0.12 * (i % 2)) }) }
    const at = dir.clone().multiplyScalar(size * 0.3).add(p); eyes.push({ x: at.x, y: at.y, z: at.z, s: size * 0.2, c: eye })
  }
  many(FLORET, list, K.CLOTH); many(FLORET, eyes, K.CLOTH)
}
const spikePlaces = (h, r, n) => Array.from({ length: n }, (_, i) => { const t = (i + 0.5) / n, a = i * 2.4, w = r * Math.sin(Math.PI * (0.18 + 0.74 * t)) ** 0.7, dir = new T.Vector3(Math.cos(a), 0.15 + 0.9 * t * t, Math.sin(a)).normalize(); return [new T.Vector3(Math.cos(a) * w, h * t, Math.sin(a) * w), dir] })
const domePlaces = (R, n) => Array.from({ length: n }, (_, i) => { const y = 1 - (i / n) * 1.45, r = Math.sqrt(1 - Math.min(1, y * y)), a = i * 2.4, dir = new T.Vector3(Math.cos(a) * r, y, Math.sin(a) * r); return [dir.clone().multiply(new T.Vector3(R, R * 0.82, R)), dir] })
const bells = (list, size, c) => list.forEach(([x, y, z, lean]) => group((g) => {
  g.rotation.set(-0.12, 0, lean); const deep = mix(c, '#3a2a5a', 0.35), pale = mix(c, '#ffffff', 0.45)
  ball(0, 0, 0, 0.085, STEM, K.CLOTH, [1, 0.7, 1])
  mesh(cloth((u, v) => { const a = u * TAU, lobe = 0.5 + 0.5 * Math.cos(a * 5), r = 0.05 + 0.2 * Math.sin(Math.min(1, v * 1.5) * 1.57) ** 0.8 + 0.17 * Math.max(0, v - 0.6) ** 1.3 * 2.4 * (0.6 + 0.6 * lobe); return [Math.cos(a) * r, -0.5 * v - 0.06 * lobe * Math.max(0, v - 0.6) * 2.5, Math.sin(a) * r] }, 50, 18, (u, v) => mix(mix(deep, c, Math.min(1, v * 2)), pale, Math.max(0, v - 0.55) * 1.3 + (Math.cos(u * TAU * 5) > 0.93 ? 0.18 : 0))), '#fff', K.CLOTH, 0, 0, 0, { vc: true })
  ball(0, -0.5, 0, 0.045, '#f3e3a0', K.CLOTH, [1, 1.6, 1])
}, x, y, z, 0, size))

const roseBush = (n) => { for (const [x, y, a] of [[0, 0.5, 0], [-0.25, 0.42, 1], [0.27, 0.46, 2], [0, 0.95, 3], [-0.33, 0.82, 4], [0.36, 0.86, 5]].slice(0, n)) for (let i = 0; i < 5; i++) leaf(x, y - 0.12, 0.05, a + i * 1.257, 0.5, 0.17, 0.75, DARK[(i + a) % 4], 0.75) }
const kinds = {
  daisy(stage, c, core) {
    if (!stage) return seedling(G)
    if (stage === 1) { stem([[0, 0, 0], [0.03, 0.42, 0], [0, 0.82, 0.02]], 0.045); return crown(8, 0.08, 0.8, 0.88, 0.23) }
    const tops = [[0, 1.72, 0.05], [-0.62, 1.28, 0.18], [0.64, 1.16, 0.16]]; trio(tops); crown(12, 0.05, 1.0, 1.02, 0.26)
    tops.forEach(([x, y, z], i) => head(x, y, z, stage === 2 ? 1.25 - i * 0.1 : 1.4 - i * 0.17, stage === 2 ? 0.3 : 0.85, x * 0.4, () => { if (stage === 3) return daisyHead(c, core); sepals(6, 0.24); whorl(9, 0, () => strip(0.42, 0.1, 0.72, -0.4, petal(c), { cup: 0.4, q: 1.3, r: 0.5, nu: 6, nv: 10 })); ball(0, 0.16, 0, 0.14, mix(c, '#6a2438', 0.3), K.CLOTH) }))
  },
  tulip(stage, c) {
    if (!stage) return spears(3, 0.55, 0.11, BLUISH, 0.35)
    if (stage === 1) return spears(6, 1.35, 0.17, BLUISH, 0.75)
    const tops = [[0.02, 1.75, 0.02], [-0.55, 1.35, 0.14], [0.58, 1.45, 0.08], [0.2, 1.08, 0.4]].slice(0, stage === 2 ? 3 : 4); trio(tops, 0.05); spears(8, 1.4, 0.18, BLUISH, 0.95)
    tops.forEach(([x, y, z], i) => head(x, y, z, stage === 2 ? 0.78 : 1.12 - i * 0.06, 0.16, x * 0.35, () => (stage === 3 ? tulipHead(c) : tulipHead(mix(c, '#a9c878', 0.22), 0.5))))
  },
  sunflower(stage, c, core) {
    const big = (n, y0, y1, len) => { for (let i = 0; i < n; i++) leaf(0, y0 + ((y1 - y0) * i) / (n - 1), 0, i * 2.4 + 0.9, len, len * 0.36, 0.85, G[i % 4], 0.62) }
    if (!stage) return seedling(G, 0.44, 0.19, 0.5)
    if (stage === 1) { stem([[0, 0, 0], [0.03, 0.6, 0], [0, 1.15, 0.02]], 0.065); return big(7, 0.15, 1.1, 0.85) }
    stem([[0, 0, 0], [0.05, 1.0, 0], [0, 1.85, 0.05]], 0.08); stem([[0.02, 0.6, 0], [0.42, 0.95, 0.1], [0.68, 1.2, 0.2]], 0.045); big(8, 0.1, 1.25, 0.95)
    for (const [x, y, z, s] of [[0, 1.9, 0.12, 1.12], [0.72, 1.24, 0.28, 0.62]]) head(x, y, z, stage === 2 ? s * 0.95 : s, stage === 2 ? 0.75 : 1.12, x * 0.3, () => { if (stage === 3) return sunHead(c, core); ball(0, 0.02, 0, 0.3, '#7d9a45', K.CLOTH, [1, 0.5, 1]); for (const [n, r, l] of [[13, 0.24, 0.4], [9, 0.13, 0.36]]) whorl(n, r, () => group(() => strip(l, 0.11, 0.55, -1.0, petal(c, { deep: mix(c, '#9a4a1c', 0.3) }), { cup: 0.4, q: 1.0, nu: 6, nv: 10 }), 0, 0.08, r)); ball(0, 0.16, 0, 0.17, mix(c, '#9a4a1c', 0.45), K.CLOTH); whorl(11, 0.5, () => group(() => strip(0.34, 0.12, 1.4, 0.45, petal(STEM, { deep: '#4d7f45', pale: '#a9c878' }), { q: 0.7, nu: 6, nv: 10 }), 0, -0.02, 0.2)) })
  },
  hyacinth(stage, c, second) {
    if (!stage) { ball(0, 0.02, 0, 0.19, '#a97a94', K.CLOTH, [1, 0.8, 1]); return spears(4, 0.42, 0.09, DARK, 0.3) }
    if (stage === 1) { ball(0, 0, 0, 0.22, '#a97a94', K.CLOTH, [1, 0.7, 1]); return spears(8, 1.1, 0.12, DARK, 0.85) }
    spears(11, 1.25, 0.13, DARK, 1.15)
    for (const [x, z, h, y, lean] of [[0, 0, 1.3, 0.95, 0], [-0.5, 0.12, 0.95, 0.72, 0.16], [0.52, 0.1, 1.05, 0.68, -0.16]]) { stem([[x * 0.3, 0, z], [x * 0.8, y * 0.6, z], [x, y + 0.25, z]], 0.06); group((g) => { g.rotation.z = lean; mesh(sweep([[0, 0, 0], [0, h * 0.5, 0], [0, h * 0.96, 0]], (t) => 0.07 + 0.1 * Math.sin(Math.PI * (0.15 + 0.75 * t)), { seg: 14, steps: 20 }), mix(c, '#5b7a45', stage === 2 ? 0.55 : 0.3), K.CLOTH); if (stage === 3) florets(spikePlaces(h, 0.2, Math.round(46 * h)), 0.135, 6, c, second, mix(c, '#fff6d0', 0.7)); else many(FLORET, spikePlaces(h * 0.95, 0.15, Math.round(52 * h)).map(([p, d], i) => ({ x: p.x, y: p.y, z: p.z, sx: 0.075, sy: 0.11, sz: 0.075, rz: -d.x * 0.7, rx: d.z * 0.7, c: mix(mix(c, second, rnd()), '#9ab96a', 0.12 + 0.6 * (i / (52 * h))) })), K.CLOTH) }, x, y, z) }
  },
  hydrangea(stage, c, second) {
    const bush = (n, y1, len) => { for (let i = 0; i < n; i++) leaf(0, 0.08 + (y1 * i) / n, 0, i * 2.4 + 0.3, len * (1 - (0.2 * i) / n), len * 0.33, 0.95, DARK[i % 4], 0.68) }
    if (!stage) return seedling(DARK, 0.4, 0.17, 0.36)
    if (stage === 1) { stem([[0, 0, 0], [0.02, 0.4, 0], [0, 0.8, 0]], 0.055); return bush(9, 0.85, 0.82) }
    const tops = [[0, 1.6, 0], [-0.68, 1.05, 0.2], [0.7, 1.12, 0.16]]; trio(tops, 0.055); bush(13, 1.05, 1.0)
    tops.forEach(([x, y, z], i) => head(x, y, z, stage === 2 ? 0.8 : 1, 0.25, x * 0.45, () => { if (stage === 3) { const R = 0.56 - i * 0.03; ball(0, 0, 0, R * 0.86, mix(c, '#4a5a70', 0.4), K.CLOTH, [1, 0.8, 1]); return florets(domePlaces(R, 58), 0.15, 4, c, second, '#f6efc4') } ball(0, 0, 0, 0.3, '#7d9a55', K.CLOTH, [1, 0.6, 1]); many(FLORET, domePlaces(0.34, 80).map(([p]) => ({ x: p.x, y: p.y * 0.85, z: p.z, s: 0.062, c: mix(mix(c, second, rnd()), '#b9cf86', 0.15 + 0.45 * rnd()) })), K.CLOTH) }))
  },
  rose(stage, c) {
    if (!stage) return seedling(DARK, 0.34, 0.14, 0.4)
    stem([[0, 0, 0], [0.03, 0.5, 0], [0, stage === 1 ? 0.95 : 1.4, 0.02]], 0.055); stem([[0, 0.2, 0], [-0.2, 0.5, 0.04], [-0.33, 0.85, 0.06]], 0.04); stem([[0, 0.25, 0], [0.22, 0.55, 0.04], [0.36, 0.9, 0.06]], 0.04)
    if (stage === 1) return roseBush(6)
    const tops = [[0, 1.62, 0.1], [-0.62, 1.2, 0.22], [0.64, 1.12, 0.24]]; trio(tops); roseBush(6)
    tops.forEach(([x, y, z], i) => head(x, y, z, stage === 2 ? 1.4 - i * 0.1 : 1.25 - i * 0.1, stage === 2 ? 0.2 : 0.7, x * 0.4, () => { sepals(5, 0.3); roseHead(c, stage === 2 ? 0 : 1) }))
  },
  lily(stage, c, throat) {
    const ladder = (h, len, n) => { for (let i = 0; i < n; i++) leaf(0, 0.1 + (h * i) / n, 0, i * 2.4, len * (1 - (0.35 * i) / n), 0.115, 1.0, G[(i + 2) % 4], 0.85) }
    if (!stage) { stem([[0, 0, 0], [0, 0.3, 0], [0, 0.55, 0]], 0.06); return ladder(0.5, 0.3, 7) }
    if (stage === 1) { stem([[0, 0, 0], [0.02, 0.6, 0], [0, 1.25, 0]], 0.06); return ladder(1.2, 0.72, 18) }
    stem([[0, 0, 0], [0.03, 0.9, 0], [0, 1.6, 0.02]], 0.065); ladder(1.35, 0.8, 22)
    for (const [x, y, z, s, front, side] of [[0.05, 1.98, 0.2, 1, 0.75, 0], [-0.62, 1.5, 0.3, 0.92, 0.85, -0.75], [0.66, 1.42, 0.3, 0.92, 0.85, 0.75]]) { stem([[0, 1.3, 0], [x * 0.6, y - 0.18, z * 0.4], [x, y, z]], 0.035); head(x, y, z, s, stage === 2 ? 0.35 : front, side, () => { if (stage === 2) { whorl(3, 0, () => strip(0.7, 0.12, 0.28, -0.24, petal(mix(c, '#a9c878', 0.3)), { cup: 0.7, q: 0.8 })); return whorl(3, 0.5, () => strip(0.7, 0.12, 0.3, -0.24, petal(mix(c, '#a9c878', 0.2)), { cup: 0.7, q: 0.8 })) } const paint = (u, v) => { const base = petal(c, { deep: throat, pale: mix(c, '#ffffff', 0.4), vein: -0 })(u, v); return Math.abs(u - 0.5) < 0.07 ? mix(base, throat, 0.55 * (1 - v)) : Math.sin(u * 40) * Math.sin(v * 46) > 0.82 && v < 0.6 && v > 0.15 ? mix(base, '#8a3527', 0.5) : base }; whorl(3, 0, () => strip(0.86, 0.17, 0.35, 2.25, paint, { cup: 0.25, q: 0.95, r: 0.85 })); whorl(3, 0.5, () => strip(0.88, 0.2, 0.42, 2.15, paint, { cup: 0.2, q: 0.95, r: 0.8, wave: 0.05 })); whorl(6, 0.25, () => { stem([[0, 0, 0], [0, 0.35, 0.07], [0, 0.6, 0.2]], 0.014, '#cfe0a0'); ball(0, 0.61, 0.21, 0.05, '#a5522a', K.CLOTH, [1.5, 0.6, 0.6]) }); stem([[0, 0, 0], [0, 0.4, 0], [0, 0.72, 0.02]], 0.02, '#cfe0a0'); ball(0, 0.73, 0.02, 0.04, '#8fb85a', K.CLOTH) }) }
  },
  bellflower(stage, c) {
    if (!stage) return seedling(BLUISH, 0.32, 0.15, 0.3)
    if (stage === 1) return crown(13, 0.05, 0.5, 0.85, 0.2, BLUISH, 0.65)
    crown(13, 0.05, 0.4, 0.85, 0.19, BLUISH, 0.65)
    stem([[0, 0, 0], [-0.1, 1.2, 0.05], [0.12, 2.1, 0.1], [0.62, 2.2, 0.15]], 0.045); stem([[0, 0, 0], [-0.3, 0.9, 0.1], [-0.6, 1.55, 0.15], [-1.0, 1.55, 0.2]], 0.04); stem([[0, 0, 0], [0.35, 0.7, 0.12], [0.72, 1.15, 0.2], [1.1, 1.1, 0.25]], 0.036)
    const hang = [[0.72, 2.12, 0.18, 0.1, 1.0], [0.28, 2.02, 0.34, 0, 1.05, 0.16, 2.12, 0.1], [-0.3, 1.7, 0.28, -0.15, 1, -0.06, 1.6, 0.07], [-1.08, 1.46, 0.22, -0.1, 0.92], [-0.66, 1.38, 0.38, 0, 1, -0.55, 1.5, 0.15], [1.18, 1.02, 0.27, 0.1, 0.88], [0.72, 1.0, 0.42, 0, 0.98, 0.62, 1.06, 0.18], [0.16, 1.26, 0.45, 0, 0.92, -0.03, 1.3, 0.06]]
    for (const [x, y, z, , , ax, ay, az] of hang) if (ax !== undefined) stem([[ax, ay, az], [(ax + x) / 2, Math.max(ay, y) + 0.08, (az + z) / 2 + 0.03], [x, y, z]], 0.026)
    for (const [x, y, z, lean, s] of hang) stage === 3 ? bells([[x, y, z, lean]], s, c) : head(x, y - 0.02, z, s, Math.PI, 0, () => { sepals(5, 0.2); whorl(5, 0, () => strip(0.42, 0.14, 0.45, -0.5, petal(mix(c, '#a9c878', 0.15)), { cup: 0.6, q: 0.9, nu: 6, nv: 10 })) })
  },
}

// ---- the colours, each with a pot of its own
const CLAY = { glaze: '#c0714c', band: '#e2a77a' }, TEAL = { glaze: '#3f8583', band: '#a9d3c4' }, CREAM = { glaze: '#e6d3ab', band: '#b5804c' }, NAVY = { glaze: '#46679a', band: '#dfe6ea' }, MUSTARD = { glaze: '#d7a13f', band: '#fff0c4' }, PLUM = { glaze: '#7f5474', band: '#e6bcd0' }, SAGE = { glaze: '#8ba06a', band: '#e8edc9' }, BRICK = { glaze: '#a8473a', band: '#f0c09a' }, round = true
const colours = {
  'daisy-red': ['#d9503a', '#f2c23c', CLAY], 'daisy-yellow': ['#f3b936', '#a5553c', TEAL], 'daisy-purple': ['#8e6bb0', '#f6d987', MUSTARD],
  'tulip-pink': ['#ea7596', 0, { ...CREAM, round }], 'tulip-orange': ['#f08a35', 0, { ...NAVY, round }], 'tulip-white': ['#f6ecd8', 0, { ...BRICK, round }],
  'sunflower-gold': ['#f4b228', '#6b4026', NAVY], 'sunflower-rust': ['#bd4f2b', '#4a2a1c', TEAL],
  'hyacinth-violet': ['#7a68c8', '#a58be0', { ...MUSTARD, round }], 'hyacinth-pink': ['#ec86ab', '#f6b3c4', { ...TEAL, round }],
  'hydrangea-blue': ['#5f93dc', '#a99ae6', { ...CLAY, round }], 'hydrangea-pink': ['#e88ab4', '#f7c3cf', { ...PLUM, round }],
  'rose-red': ['#cb2a40', 0, CREAM], 'rose-peach': ['#ff9d8c', 0, SAGE],
  'lily-white': ['#faf3e2', '#c9d27a', TEAL], 'lily-coral': ['#f0764a', '#f4c04a', { ...SAGE, round }],
  'bellflower-blue': ['#5b7fd8', 0, BRICK], 'bellflower-lilac': ['#cdb0ea', 0, { ...NAVY, round }],
}
export const plants = {}
for (const [name, [c, second, glaze]] of Object.entries(colours)) for (let stage = 0; stage < 4; stage++) plants[`plant-${name}-${stage}`] = inPot(() => kinds[name.split('-')[0]](stage, c, second), glaze)
