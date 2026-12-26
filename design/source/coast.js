// Things of the seaside: palms, a sailing boat, plank ways over sand and water, parasols, a rowing boat.
import * as T from 'three'
import * as E from './engine.js'
import { K, rnd, reseed, group, mesh, many, box, cyl, ball, plate, sweep, cloth, join, lantern, lamp } from './kit.js'
import { hour } from './hours.js'
const { mix, smooth } = E, V = (x, y, z) => new T.Vector3(x, y, z)
const stroke = (pts, r, c, kind = K.WOOD) => mesh(sweep(pts, () => r, { seg: 8, steps: 24 }), c, kind)
const vary = (c, k = 0.12) => mix(c, rnd() < 0.5 ? '#ffffff' : '#2a1d18', rnd() * k)

// ---- palms
const TRI = [0, 1, 2, 0, 2, 3, 0, 3, 4, 0, 4, 1, 5, 2, 1, 5, 3, 2, 5, 4, 3, 5, 1, 4]
/** Long thin leaves, each pointing where it is told to. */
function blades(list) {
  const N = list.length, pos = new Float32Array(N * 18), nor = new Float32Array(N * 18), col = new Float32Array(N * 18), idx = new Uint32Array(N * 24), c = new T.Color()
  list.forEach(({ p, d, n, len, wide, c: hue }, i) => {
    const side = V(0, 0, 0).crossVectors(d, n).normalize(), at = [[0.02, 0], [0.36, 1], [0.36, 0, 1], [0.36, -1], [0.36, 0, -1], [1, 0]]
    c.set(hue)
    at.forEach(([t, s, u = 0], k) => { const o = (i * 6 + k) * 3; pos.set([p.x + d.x * len * t + side.x * s * wide + n.x * u * wide * 0.25, p.y + d.y * len * t + side.y * s * wide + n.y * u * wide * 0.25, p.z + d.z * len * t + side.z * s * wide + n.z * u * wide * 0.25], o); nor.set([n.x, n.y, n.z], o); col.set([c.r, c.g, c.b], o) })
    for (let k = 0; k < 24; k++) idx[i * 24 + k] = i * 6 + TRI[k]
  })
  const geo = new T.BufferGeometry(); geo.setAttribute('position', new T.BufferAttribute(pos, 3)); geo.setAttribute('normal', new T.BufferAttribute(nor, 3)); geo.setAttribute('color', new T.BufferAttribute(col, 3)); geo.setIndex(new T.BufferAttribute(idx, 1)); return geo
}
export const PALM = ['#2f6a3c', '#5fa047', '#c4dc6c']
export function palmShape(s0, { h = 8.4, fronds = 15, cut = 24, lean = 1.7, pal = PALM } = {}) {
  reseed(s0); const a0 = rnd() * 6.28, lx = Math.cos(a0) * lean, lz = Math.sin(a0) * lean, top = V(lx, h, lz), list = [], L0 = h * 0.5
  for (let i = 0; i < fronds; i++) {
    const az = i * 2.39996 + rnd() * 0.3, q = i / (fronds - 1), out = V(Math.cos(az), 0, Math.sin(az)), L = L0 * (0.86 + rnd() * 0.24), rise = 1.02 - 1.05 * q, drop = 0.62 + 0.3 * q + rnd() * 0.12
    const at = (t) => V(top.x + out.x * L * t * (1 - 0.12 * t), top.y + L * (rise * t - drop * t * t), top.z + out.z * L * t * (1 - 0.12 * t))
    for (let j = 0; j < cut; j++) {
      const t = (j + 0.8) / cut, p = at(t), tan = at(Math.min(1.02, t + 0.03)).sub(at(t - 0.03)).normalize(), across = V(0, 0, 0).crossVectors(tan, V(0, 1, 0)).normalize(), up = V(0, 0, 0).crossVectors(across, tan).normalize(), size = L * 0.36 * Math.sin(Math.PI * (0.14 + 0.8 * t)) ** 0.7
      for (const s of [-1, 1]) {
        const d = across.clone().multiplyScalar(s).addScaledVector(tan, 0.62 + 0.5 * t).addScaledVector(up, -0.28 - 0.3 * rnd()).normalize(), n = up.clone().addScaledVector(across, s * 0.35).addScaledVector(out, 0.2).normalize(), light = 0.35 + 0.5 * (1 - q) + 0.35 * t - 0.25 * rnd()
        list.push({ p, d, n, len: size * (0.9 + rnd() * 0.2), wide: size * 0.075, c: light > 0.62 ? mix(pal[1], pal[2], (light - 0.62) * 1.5) : mix(pal[0], pal[1], Math.max(0, light / 0.62)) })
      }
      if (j % 2 === 0) list.push({ p, d: tan, n: up, len: L * 0.1, wide: L * 0.013, c: '#a9b45c' })
    }
  }
  const trunk = [sweep([[0, -0.4, 0], [lx * 0.1, h * 0.3, lz * 0.1], [lx * 0.42, h * 0.65, lz * 0.42], [lx, h, lz]], (t) => h * (0.034 - 0.013 * t) + Math.max(0, 0.1 - t) * h * 0.16, { seg: 12, steps: 88, disp: (q, t) => 0.13 * ((t * 21) % 1) - 0.05 })]
  for (let i = 0; i < 5; i++) trunk.push(new T.SphereGeometry(h * 0.029, 12, 9).translate(top.x + Math.cos(i * 1.4) * h * 0.035, h * 0.972, top.z + Math.sin(i * 1.4) * h * 0.035))
  return { crown: blades(list), trunk: join(trunk) }
}

// ---- planks
/** A way of planks along a line. `at(t)` gives the point on it; posts go down `deep`, ropes run along the sides. */
export function planks(at, length, { wide = 2.6, step = 0.44, deep = 0, rail = 0, c = '#c79a63', every = 2.6 } = {}) {
  const n = Math.round(length / step), list = [], posts = [], sides = [[], []], dir = (t) => { const a = at(Math.max(0, t - 0.004)), b = at(Math.min(1, t + 0.004)); return Math.atan2(b[2] - a[2], b[0] - a[0]) }
  for (let i = 0; i < n; i++) { const t = (i + 0.5) / n, [x, y, z] = at(t), a = dir(t); list.push({ x, y: y + (rnd() - 0.5) * 0.03, z, ry: -a + (rnd() - 0.5) * 0.04, sx: step * 0.9, sy: 0.12, sz: wide * (0.96 + rnd() * 0.08), c: vary(mix(c, rnd() < 0.4 ? '#e3c08a' : '#9c7248', rnd() * 0.6), 0.1) }) }
  many(new T.BoxGeometry(1, 1, 1), list, K.WOOD)
  if (!deep && !rail) return
  const m = Math.max(1, Math.round(length / every))
  for (let i = 0; i <= m; i++) { const t = i / m, [x, y, z] = at(t), a = dir(t); [-1, 1].forEach((s, k) => { const px = x - Math.sin(a) * s * wide * 0.5, pz = z + Math.cos(a) * s * wide * 0.5, high = rail + deep; posts.push({ x: px, y: y + rail - high / 2, z: pz, sx: 0.13, sz: 0.13, sy: high, c: vary('#8a6140', 0.2) }); sides[k].push([px, y + rail * 0.86, pz]) }) }
  many(new T.CylinderGeometry(1, 1.1, 1, 10), posts, K.WOOD)
  if (rail) for (const side of sides) { const pts = []; side.forEach((p, i) => { pts.push(p); const q = side[i + 1]; if (q) pts.push([(p[0] + q[0]) / 2, (p[1] + q[1]) / 2 - rail * 0.16, (p[2] + q[2]) / 2]) }); mesh(sweep(pts, () => 0.045, { seg: 6, steps: pts.length * 6 }), '#e9d6ab', K.CLOTH) }
}

// ---- boats
/** A sailing boat, bow towards +x, water line at height 0. */
export function sailboat({ hull = '#c9503c', band = '#fbf1dc', sail = '#fdf6e4', stripe = '#e2a93f' } = {}) {
  const half = (u) => 0.95 * Math.sin(Math.PI * Math.min(1, 0.22 + 0.78 * u)) ** 0.8, sheer = (u) => 0.78 + 0.42 * Math.max(0, u - 0.35) ** 1.6 + 0.12 * (1 - u)
  mesh(cloth((u, v) => { const a = (v - 0.5) * Math.PI, w = half(u), e = Math.abs(Math.sin(a)) ** 0.7 * Math.sign(a); return [-2.7 + 5.6 * u + 0.35 * u * (1 - Math.cos(a)), sheer(u) - (sheer(u) + 0.5 * (1 - 0.5 * u)) * Math.cos(a) ** 0.8, w * e] }, 60, 28, (u, v) => { const q = Math.abs(v - 0.5) * 2; return q > 0.9 ? '#7a4d30' : q > 0.76 ? band : hull }), '#fff', K.WOOD, 0, 0, 0, { vc: true })
  mesh(cloth((u, v) => [-2.62 + 5.4 * u, sheer(u) - 0.16, half(u) * 0.93 * (v * 2 - 1)], 50, 12, (u, v) => (Math.floor(v * 12) % 2 ? '#d3a469' : '#c1905a')), '#fff', K.WOOD, 0, 0, 0, { vc: true })
  box(-0.75, 0.62, 0, 1.5, 0.52, 1.0, '#fbf1dc', K.WOOD, 0.12); box(-0.75, 1.12, 0, 1.66, 0.09, 1.14, '#a5673c', K.WOOD, 0.04); for (const x of [-1.15, -0.4]) ball(x, 0.88, 0.5, 0.13, '#8fc7d2', K.GLASS, [1, 1, 0.3]).userData.emit = hour.v === 'day' ? 0 : 1
  if (hour.v !== 'day') lantern(2.5, 1.3, 0, 1.3)
  cyl(0.4, 0.6, 0, 0.055, 0.085, 6.4, '#a5764c'); stroke([[0.4, 1.7, 0], [-2.6, 1.55, 0.35]], 0.05, '#a5764c'); ball(0.4, 7.05, 0, 0.09, '#d9a441', K.METAL)
  mesh(cloth((u, v) => { const len = 2.95 * (1 - v) ** 0.85 + 0.06; return [0.32 - len * u, 1.8 + 4.85 * v - 0.08 * u, (0.35 * u + 0.42 * Math.sin(Math.PI * u) * (1 - v)) * (1 - 0.7 * v)] }, 30, 48, (u, v) => (v > 0.2 && v < 0.3 ? stripe : v > 0.34 && v < 0.38 ? stripe : (v * 7) % 1 < 0.03 ? '#d9c9a4' : sail)), '#fff', K.CLOTH, 0, 0, 0, { vc: true })
  mesh(cloth((u, v) => { const x = 0.52 + 2.35 * (1 - v) * u; return [x, 1.25 + (5.1 - 1.25) * v - 0.1 * u + 0.2 * u * (1 - v), 0.3 * Math.sin(Math.PI * u) * (1 - v)] }, 24, 40, () => hull), '#fff', K.CLOTH, 0, 0, 0, { vc: true })
  for (const z of [-0.85, 0.85]) stroke([[0.4, 6.4, 0], [0.1, 0.9, z]], 0.018, '#5b4636'); stroke([[0.4, 6.7, 0], [2.95, 1.25, 0]], 0.018, '#5b4636')
  mesh(cloth((u, v) => [0.4 - u * 0.95, 6.95 + (v - 0.5) * 0.34 * (1 - u) + 0.07 * Math.sin(u * 7), 0.08 * Math.sin(u * 8)], 20, 4, () => stripe), '#fff', K.CLOTH, 0, 0, 0, { vc: true })
}
/** Lanterns on the far side of a road, so that whoever walks there passes in front of them. */
export function streetLamps(points, hgt, ok, { gap = 9, off = 2.7, s = 1.5, post = 2.4, from = 0, to = 1 } = {}) {
  const c = new T.CatmullRomCurve3(points.map(([x, z]) => new T.Vector3(x, 0, z)), false, 'centripetal'), n = Math.floor(c.getLength() * (to - from) / gap), done = []
  for (let i = 0; i <= n; i++) for (const d of [0, 0.25, -0.25, 0.5, -0.4]) {
    const t = from + (to - from) * Math.min(1, Math.max(0, (i + d) / n)), p = c.getPointAt(t), q = c.getTangentAt(t), k = q.x > 0 ? 1 : -1, x = p.x + q.z * off * k, z = p.z - q.x * off * k
    if (!ok(x, z) || done.some(([a, b]) => Math.hypot(a - x, b - z) < gap * 0.62)) continue
    done.push([x, z]); lantern(x, hgt(x, z) + post * s - 0.1, z, s, post); lamp(x, hgt(x, z) + post * s, z + 0.6, 7.5 * s, 0.75); sparks([{ x, y: hgt(x, z) + post * s + 0.1, z, sx: 0.13 * s, sy: 0.17 * s, sz: 0.13 * s }], '#ffedb0'); break
  }
  return done
}
/** Points of light that hang in the air. */
export const sparks = (list, c = '#e6ff8c') => many(new T.SphereGeometry(1, 8, 6), list.map((q) => ({ c, ...q })), K.GRASS, { emit: 1 }).castShadow = false
/** A flock on its way home, far off in the sky. */
const BIRD = (() => { const g = new T.BufferGeometry(); g.setAttribute('position', new T.Float32BufferAttribute([0, 0, 0.1, -0.55, 0.34, 0, -0.5, 0.2, 0, 0, -0.16, 0, -1.25, 0.12, 0, 0.55, 0.34, 0, 0.5, 0.2, 0, 1.25, 0.12, 0], 3)); g.setIndex([0, 1, 2, 0, 2, 3, 1, 4, 2, 0, 6, 5, 0, 3, 6, 5, 6, 7]); g.computeVertexNormals(); return g })()
export function flock(x, y, z, n = 9, s = 1.5) { const l = []; for (let i = 0; i < n; i++) { const k = i - (n - 1) / 2; l.push({ x: x + k * 2.3 * s + (rnd() - 0.5) * 1.6, y: y - Math.abs(k) * 0.55 * s + (rnd() - 0.5) * 0.9, z, sx: s * (0.85 + rnd() * 0.3), sy: s * (0.6 + rnd() * 0.9), sz: s, ry: (rnd() - 0.5) * 0.7, rz: (rnd() - 0.5) * 0.3, c: '#33202c' }) } many(BIRD, l, K.GRASS).castShadow = false }
export function rowboat(c = '#3f8f8a') {
  const half = (u) => 0.62 * Math.sin(Math.PI * Math.min(0.98, 0.16 + 0.8 * u)) ** 0.8
  mesh(cloth((u, v) => { const a = (v - 0.5) * Math.PI; return [-1.5 + 3.1 * u, 0.62 + 0.2 * (2 * u - 1) ** 2 - 0.6 * Math.cos(a) ** 0.7, half(u) * Math.sin(a)] }, 40, 22, (u, v) => { const q = Math.abs(v - 0.5) * 2; return q > 0.88 ? '#fbf1dc' : Math.floor(q * 5) % 2 ? c : mix(c, '#1e3b3a', 0.14) }), '#fff', K.WOOD, 0, 0, 0, { vc: true })
  for (const x of [-0.7, 0.1, 0.8]) box(x, 0.46, 0, 0.26, 0.06, 1.05, '#c99a5e'); for (const s of [-1, 1]) { stroke([[-1.0, 0.7, s * 0.2], [1.5, 0.84, s * 0.42]], 0.035, '#d6a86c'); box(1.62, 0.8, s * 0.44, 0.5, 0.03, 0.18, '#d6a86c') }
}

// ---- on the beach
export function parasol(x, y, z, { r = 1.7, h = 2.7, a = '#d9503c', b = '#fdf4e0', tilt = 0.16, ry = 0 } = {}) {
  group((g) => { g.rotation.set(tilt, ry, tilt * 0.6, 'YXZ'); cyl(0, -0.4, 0, 0.045, 0.055, h + 0.5, '#e9d6ab', K.WOOD, 10); ball(0, h + 0.14, 0, 0.09, '#d9a441', K.METAL)
    const N = 12; mesh(cloth((u, v) => { const q = u * 6.2832, edge = 0.05 * Math.abs(Math.sin(u * N * Math.PI)), R = r * v; return [Math.cos(q) * R * (1 - edge * v), h - 0.78 * v ** 1.7 - (v > 0.93 ? (v - 0.93) * 3 * Math.abs(Math.sin(u * N * Math.PI)) : 0), Math.sin(q) * R * (1 - edge * v)] }, 144, 18, (u) => (Math.floor(u * N) % 2 ? b : a)), '#fff', K.CLOTH, 0, 0, 0, { vc: true }) }, x, y, z)
}
export function towel(x, y, z, ry, a = '#3f8f8a', b = '#fdf4e0') { group(() => { mesh(cloth((u, v) => [(u - 0.5) * 2.4, 0.07 + 0.03 * Math.sin(u * 14 + v * 4), (v - 0.5) * 1.05], 40, 12, (u) => (u < 0.05 || u > 0.95 ? b : Math.floor(u * 11) % 2 ? a : b)), '#fff', K.CLOTH, 0, 0, 0, { vc: true }) }, x, y, z, ry) }
export function surfboard(x, y, z, ry, a = '#e2a93f', b = '#d9503c') { group((g) => { g.rotation.set(-0.14, ry, 0.05, 'YXZ'); const s = new T.Shape(); s.moveTo(0, 0); s.bezierCurveTo(0.42, 0.3, 0.46, 1.9, 0, 2.9); s.bezierCurveTo(-0.46, 1.9, -0.42, 0.3, 0, 0); plate(s, 0.05, a, K.WOOD, 0, -0.3, 0, 0.03); box(0, 0.05, 0.05, 0.08, 2.2, 0.03, b, K.WOOD, 0.01); box(0, 0.95, 0.05, 0.66, 0.16, 0.03, b, K.WOOD, 0.01) }, x, y, z) }
export function castle(x, y, z, s = 1) { const c = '#e6c98d'; group(() => { box(0, -0.1, 0, 1.5, 0.55, 1.2, c, K.PLASTER, 0.12); for (const [a, b, h] of [[-0.7, 0.5, 0.95], [0.7, 0.5, 0.95], [-0.7, -0.5, 0.95], [0.7, -0.5, 0.95], [0, -0.05, 1.45]]) { cyl(a, -0.1, b, 0.24, 0.3, h, c, K.PLASTER, 18); mesh(new T.ConeGeometry(0.3, 0.42, 18), mix(c, '#b98f55', 0.25), K.PLASTER, a, h + 0.08, b) } cyl(0, 1.7, -0.05, 0.015, 0.015, 0.5, '#7a4d30', K.WOOD, 6); plate([[0, 0], [0.36, 0.11], [0, 0.22]], 0.02, '#d9503c', K.CLOTH, 0, 1.96, -0.05, 0) }, x, y, z, 0.3, s) }
export function starfish(x, y, z, s, c, ry) { const p = []; for (let i = 0; i < 10; i++) { const a = i * 0.6283, r = i % 2 ? 0.42 : 1; p.push([Math.cos(a) * r, Math.sin(a) * r]) } const m = plate(p, 0.2, c, K.CLOTH, x, y, z, 0.1); m.rotation.set(-Math.PI / 2, 0, ry); m.scale.setScalar(s) }

/** Colour of the sea by depth: foam at the edge, two breaking lines, turquoise shallows, then deep blue. */
export function seaColour(depth, x, z, tint = {}) {
  const { foam = '#fbfdf6', shallow = '#a5e6d3', mid = '#4dbcc6', deep = '#2f83ad' } = tint, ripple = E.noise(x * 0.9, z * 0.9), slow = E.noise(x * 0.22 + 5, z * 0.22)
  if (depth < 0.1 + 0.13 * ripple) return foam
  const base = depth < 1.1 ? mix(shallow, mid, smooth(0.1, 1.1, depth)) : mix(mid, deep, smooth(1.1, 3.4, depth))
  for (const [at, wide] of [[0.52, 0.055], [1.12, 0.04]]) if (Math.abs(depth - at - 0.3 * (slow - 0.5)) < wide * (0.4 + ripple) && slow > 0.36) return mix(foam, base, 0.12)
  return base
}

// ---- running water
/** A brook along a line: it only ever runs downhill, and the ground makes room for it. */
export function stream(points, wide, ground, start) {
  const line = new T.CatmullRomCurve3(points.map(([x, z]) => V(x, 0, z)), false, 'centripetal').getPoints(260), box = [1e9, -1e9, 1e9, -1e9]; let y = start
  for (const p of line) { y = Math.min(y, ground(p.x, p.z) - 0.32); p.y = y; box[0] = Math.min(box[0], p.x); box[1] = Math.max(box[1], p.x); box[2] = Math.min(box[2], p.z); box[3] = Math.max(box[3], p.z) }
  const far = wide * 3.2, near = (x, z) => { if (x < box[0] - far || x > box[1] + far || z < box[2] - far || z > box[3] + far) return [99, 0]; let m = 1e9, lv = 0; for (const p of line) { const q = (p.x - x) ** 2 + (p.z - z) ** 2; if (q < m) { m = q; lv = p.y } } return [Math.sqrt(m), lv] }
  return {
    near,
    at: (t) => { const p = line[Math.min(line.length - 1, Math.floor(t * line.length))]; return [p.x, p.y, p.z] },
    carve(x, z, h) { const [d, lv] = near(x, z); if (d >= far) return h; const bed = lv - 0.7 * (1 - smooth(wide * 0.55, wide * 0.98, d)) + 0.32 * smooth(wide * 0.98, wide * 1.4, d), f = smooth(wide * 1.2, far, d); return bed * (1 - f) + h * f },
    surface() { const pos = [], idx = []; line.forEach((p, i) => { const a = line[Math.max(0, i - 1)], b = line[Math.min(line.length - 1, i + 1)], l = Math.hypot(b.x - a.x, b.z - a.z), nx = -(b.z - a.z) / l, nz = (b.x - a.x) / l; for (const s of [-1, 1]) pos.push(p.x + nx * s * wide * 1.12, p.y, p.z + nz * s * wide * 1.12); if (i) { const k = i * 2; idx.push(k - 2, k - 1, k, k, k - 1, k + 1) } }); const geo = new T.BufferGeometry(); geo.setAttribute('position', new T.Float32BufferAttribute(pos, 3)); geo.setIndex(idx); geo.computeVertexNormals(); if (geo.attributes.normal.getY(0) < 0) { for (let i = 0; i < idx.length; i += 3) [idx[i], idx[i + 1]] = [idx[i + 1], idx[i]]; geo.setIndex(idx); geo.computeVertexNormals() } return geo },
    /** Where a road crosses: a little arched bridge along the road. */
    crossing(road, height, half = 4.4) {
      const way = new T.CatmullRomCurve3(road.map(([x, z]) => V(x, 0, z)), false, 'centripetal').getSpacedPoints(900); let m = 1e9, c = 0
      way.forEach((p, i) => { const [d] = near(p.x, p.z); if (d < m) { m = d; c = i } })
      const step = way[1].distanceTo(way[0]), n = Math.round(half / step), a = way[c - n], b = way[c + n], ya = height(a.x, a.z) + 0.14, yb = height(b.x, b.z) + 0.14
      const at = (t) => { const k = c - n + t * 2 * n, i = Math.min(way.length - 2, Math.floor(k)), p = way[i].clone().lerp(way[i + 1], k - i); return [p.x, ya + (yb - ya) * t + 0.75 * Math.sin(Math.PI * t), p.z] }
      return { at, length: half * 2, deck: (x, z, y) => { let q = 1e9, h = y; for (let i = 0; i <= 40; i++) { const p = at(i / 40), d = (p[0] - x) ** 2 + (p[2] - z) ** 2; if (d < q) { q = d; h = p[1] + 0.08 } } return q < 1 ? Math.max(y, h) : y } }
    },
  }
}
