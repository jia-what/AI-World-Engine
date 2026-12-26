// Things for the pages around the map: the balloon and flying islands of the level test, the chart table of the passport,
// and the pegs that hold the postcards.
import * as T from 'three'
import * as E from './engine.js'
import { K, rnd, reseed, group, mesh, many, box, cyl, ball, plate, sweep, cloth, treeShape, pineShape, plant, shrub, bushShape, rockGeo, join, grass, blooms, win,
 door, house, gable, chimney, lantern, bench, fence, crate, barrel, facing, ivy, BUSH, GREEN, OLIVE, RED, GOLD, RUST, lamp } from './kit.js'
import { places } from './places.js'
import { shot } from './world.js'
import { snowy } from './pass.js'
const { noise, fbm, smooth, mix } = E, V = (x, y, z) => new T.Vector3(x, y, z), P2 = (l) => l.map((p) => new T.Vector2(...p))
const vary = (c, k = 0.12) => mix(c, rnd() < 0.5 ? '#ffffff' : '#2a1d18', rnd() * k), INK = '#3f3a38', BRASS = '#d9a441'
const stroke = (pts, r, c, kind = K.WOOD) => mesh(sweep(pts, () => r, { seg: 10, steps: 30 }), c, kind)
const ring = (R, r, c, kind, x, y, z) => { const m = mesh(new T.TorusGeometry(R, r, 12, 60), c, kind, x, y, z); m.rotation.x = Math.PI / 2; return m }
const lathe = (pts, c, kind, x = 0, y = 0, z = 0, n = 44) => mesh(new T.LatheGeometry(P2(pts), n), c, kind, x, y, z)
const turned = (pts, c, kind) => lathe(new T.CatmullRomCurve3(pts.map(([a, b]) => V(a, b, 0)), false, 'centripetal').getPoints(60).map((p) => [Math.max(0.001, p.x), p.y]), c, kind)

/** Something in the air, without a shadow on the ground. F units high, centred on height `mid`. */
export const aloft = (make, F, mid, pitch, more = {}) => (W, H) => {
  const scene = new T.Scene(); reseed(more.seed ?? 77); facing.v = [0.2, 0.7, 1]; scene.add(group(make))
  const D = 70, cam = new T.PerspectiveCamera(2 * Math.atan(F / 2 / D) * 57.2958, W / H, 5, 200), f = V(0, -Math.sin(pitch), -Math.cos(pitch)), at = V(0, mid, 0)
  cam.position.copy(at).addScaledVector(f, -D); cam.lookAt(at); cam.updateMatrixWorld()
  return shot(scene, cam, W, H, { center: [0, mid, 0], extent: F * 0.75, transparent: true, kuwahara: [1.2, 1.2], ...(more.comp ? { comp: more.comp } : {}), uniforms: { sprite: 1, lw: 2.2, ...more.uniforms } })
}

// ---- the balloon
const HUES = ['#c9452d', '#fbf0d6', '#e2a93f', '#fbf0d6', '#2f7a78', '#fbf0d6'], GORES = 24
const PROFILE = new T.CatmullRomCurve3([[0.02, 9.6], [1.5, 9.42], [3.0, 8.6], [3.86, 7.0], [3.92, 5.6], [3.3, 3.9], [2.2, 2.3], [1.3, 1.1], [0.98, 0.5]].map(([a, b]) => V(a, b, 0)), false, 'centripetal')
const skin = (u, v, out = 0) => { const p = PROFILE.getPoint(v), a = u * Math.PI * 2, r = p.x * (1 + 0.045 * Math.abs(Math.sin(u * GORES * Math.PI)) * Math.min(1, p.x)) + out; return [Math.sin(a) * r, p.y, Math.cos(a) * r] }
export const balloon = aloft(() => {
  mesh(cloth((u, v) => skin(u, v), 960, 420, (u, v) => {
    const g = Math.floor(u * GORES), y = PROFILE.getPoint(v).y, f = u * GORES - g
    if (y > 5.15 && y < 6.95) { const zig = 6.05 + 0.42 * (Math.abs(f - 0.5) * 2 - 0.5) * (g % 2 ? 1 : -1); return y > 6.72 || y < 5.38 ? '#e2a93f' : Math.abs(y - zig) < 0.2 ? '#fbf0d6' : '#24506e' }
    if (y > 9.0 || y < 1.5) return '#24506e'
    return HUES[Math.floor(g / 2) % HUES.length]
  }), '#fff', K.CLOTH, 0, 0, 0, { vc: true })
  for (let i = 0; i < GORES; i += 2) stroke(Array.from({ length: 16 }, (_, k) => skin(i / GORES, 0.02 + k * 0.064, 0.02)), 0.026, '#7a4d30', K.CLOTH)
  // The skirt with its scallops, the crown ring
  mesh(cloth((u, v) => { const a = u * 6.2832, r = 0.98 + 0.16 * v; return [Math.sin(a) * r, 0.52 - v * (0.42 + 0.16 * Math.abs(Math.sin(u * 12 * Math.PI))), Math.cos(a) * r] }, 144, 8, (u) => (Math.floor(u * 12) % 2 ? '#fbf0d6' : '#c9452d')), '#fff', K.CLOTH, 0, 0, 0, { vc: true }); ring(1.0, 0.05, '#7a4d30', K.CLOTH, 0, 0.52, 0); ball(0, 9.62, 0, 0.16, BRASS, K.METAL)
  // Burner and ropes
  const B = -3.3; ball(0, -0.55, 0, 0.22, '#ffcf6b', K.GLASS, [0.8, 1.7, 0.8]).userData.emit = 1; cyl(0, -1.35, 0, 0.16, 0.2, 0.5, '#8d8d8a', K.METAL); ring(0.5, 0.035, INK, K.METAL, 0, -1.1, 0); for (const q of [0, 1.57]) stroke([[Math.cos(q) * -0.5, -1.1, Math.sin(q) * -0.5], [Math.cos(q) * 0.5, -1.1, Math.sin(q) * 0.5]], 0.028, INK, K.METAL)
  for (let i = 0; i < 8; i++) { const a = (i / 8) * 6.2832 + 0.39; stroke([[Math.sin(a) * 1.06, 0.4, Math.cos(a) * 1.06], [Math.sin(a) * 0.98, -1.2, Math.cos(a) * 0.98], [Math.sin(a) * 0.98, B + 1.42, Math.cos(a) * 0.98]], 0.028, '#8c6a45', K.CLOTH) }
  // Wicker basket: every strand passes in front of one post and behind the next
  { const l = [], n = 40; for (let r = 0; r < 15; r++) for (let i = 0; i < n; i++) { const a = ((i + 0.5) / n) * 6.2832, out = (i + r) % 2 ? 0.035 : -0.015, R = 0.92 + 0.012 * r + 0.05 * Math.sin((r / 14) * 3.14) + out; l.push({ x: Math.sin(a) * R, y: B + 0.06 + r * 0.088, z: Math.cos(a) * R, ry: a, sx: 0.158, sy: 0.082, sz: 0.06, c: mix('#c08a4c', '#8f5e30', rnd() * 0.75) }) } many(new T.SphereGeometry(0.62, 12, 8), l, K.WOOD); cyl(0, B, 0, 0.95, 0.88, 1.3, '#7a4e2a', K.WOOD, 40) }
  ring(1.06, 0.095, '#8a4a30', K.CLOTH, 0, B + 1.4, 0); ring(0.94, 0.07, '#8a4a30', K.CLOTH, 0, B + 0.03, 0); for (let i = 0; i < 16; i++) { const a = (i / 16) * 6.2832; const t = mesh(new T.TorusGeometry(0.115, 0.018, 8, 20), '#ecc877', K.CLOTH, Math.sin(a) * 1.06, B + 1.4, Math.cos(a) * 1.06); t.rotation.y = a + Math.PI / 2 }
  // Sandbags, a case, a rolled blanket, bunting
  for (const a of [-1.05, -0.35, 0.5, 1.25, 2.6, 3.9]) group(() => { stroke([[0, 0.42, -0.1], [0, 0.2, 0]], 0.018, '#8c6a45', K.CLOTH); turned([[0.001, -0.5], [0.17, -0.46], [0.21, -0.2], [0.15, 0.06], [0.06, 0.13], [0.09, 0.22], [0.001, 0.2]], vary('#d9c08f', 0.12), K.CLOTH) }, Math.sin(a) * 1.16, B + 0.95, Math.cos(a) * 1.16, a)
  group(() => { box(0, 0, 0, 0.72, 0.5, 0.26, '#b5402f', K.CLOTH, 0.06); for (const q of [-0.2, 0.2]) box(q, -0.005, 0, 0.07, 0.51, 0.27, '#6b4326', K.CLOTH, 0.01); stroke([[-0.12, 0.5, 0], [0, 0.6, 0], [0.12, 0.5, 0]], 0.025, '#4d3224', K.CLOTH) }, 0.12, B + 0.2, 1.16, 0.05)
  { const l = []; for (let i = 0; i < 22; i++) { const t = i / 21, a = -1.5 + t * 3, sag = 0.2 * Math.abs(Math.sin(t * 9.42)); l.push([Math.sin(a) * 1.05, -1.32 - sag, Math.cos(a) * 1.05, a, i]) } stroke(l.map(([x, y, z]) => [x, y, z]), 0.014, '#5b4636'); for (const [x, y, z, a, i] of l) { const f = plate([[-0.07, 0], [0.07, 0], [0, -0.2]], 0.012, ['#c9452d', '#e2a93f', '#2f7a78', '#fbf0d6'][i % 4], K.CLOTH, x, y, z, 0.002); f.rotation.y = a } }
}, 14.6, 3.1, 0.06, { seed: 311 })

// ---- islands in the sky
/** A piece of country that broke off: a meadow above, layered rock below. */
function island(R, { g, rock = ['#b3a68c', '#8b8577'], deep = 5.4, flat = 2.6, sd = 0, blades, dots, bare }) {
  const rim = (a) => R * (0.9 + 0.2 * noise(Math.cos(a) * 1.7 + sd + 5, Math.sin(a) * 1.7 + sd + 5)), h = (x, z) => 0.5 * smooth(flat, R * 0.8, Math.hypot(x, z)) * (fbm(x * 0.4 + sd, z * 0.4 + 9) - 0.3) * 2.2 * smooth(1, 0.75, Math.hypot(x, z) / rim(Math.atan2(x, z)))
  mesh(cloth((u, v) => { const a = u * 6.2832, r = rim(a) * v * 1.02, x = Math.sin(a) * r, z = Math.cos(a) * r; return [x, h(x, z) - 0.5 * smooth(0.93, 1, v), z] }, 220, 70, (u, v) => { const a = u * 6.2832, r = rim(a) * v, x = Math.sin(a) * r, z = Math.cos(a) * r; return v > 0.985 ? mix(g[0], '#5d4a34', 0.5) : mix(mix(g[0], g[1], smooth(0.33, 0.64, fbm(x * 0.5 + sd, z * 0.5))), g[2], smooth(0.55, 0.74, fbm(x * 0.3 + 8, z * 0.3 + sd)) * 0.7) }), '#fff', K.TERRAIN, 0, 0, 0, { vc: true })
  mesh(cloth((u, v) => { const a = u * 6.2832, step = Math.floor(v * 6) / 6, t = v * 0.6 + step * 0.4, k = (1 - t) ** 0.72 * (0.86 + 0.34 * fbm(Math.cos(a) * 2.2 + sd + t * 2, Math.sin(a) * 2.2 + t * 3)) + 0.02; const r = rim(a) * k; return [Math.sin(a) * r * 1.02 + 0.5 * t, -0.44 - v * deep * (0.8 + 0.4 * noise(Math.cos(a) * 1.3 + sd, Math.sin(a) * 1.3)), Math.cos(a) * r] }, 200, 80, (u, v) => (v < 0.05 ? '#7a5a3c' : mix(rock[0], rock[1], smooth(0.2, 0.9, v) * 0.7 + 0.3 * noise(u * 30, v * 9)))), '#fff', K.ROCK, 0, 0, 0, { vc: true, emit: 0.42 })
  const rk = [2.3, 5.1, 8.7].map((s) => rockGeo(s, 5, 1)), l = [[], [], []]; for (let i = 0; i < 46; i++) { const a = i * 2.4, q = 0.94 - 0.8 * (i / 46), r = rim(a) * q, y = -0.7 - (1 - q) * deep * 0.95, s = 0.4 + rnd() * 0.55 + (1 - q) * 0.35; l[i % 3].push({ x: Math.sin(a) * r * 0.93, y, z: Math.cos(a) * r * 0.93, sx: s, sy: s * (1.5 + rnd()), sz: s, ry: rnd() * 6, c: mix(rock[0], rock[1], rnd()) }) } l.forEach((q, i) => many(rk[i], q, K.ROCK, { emit: 0.34 }))
  for (let i = 0; i < 16; i++) { const a = (i / 16) * 6.2832 + rnd() * 0.3, r = rim(a) * 0.97, n = 0.7 + rnd() * 1.5; stroke([[Math.sin(a) * r, -0.15, Math.cos(a) * r], [Math.sin(a) * r * 1.03, -0.3 - n * 0.4, Math.cos(a) * r * 1.03], [Math.sin(a) * r * 0.98, -0.3 - n, Math.cos(a) * r * 0.98]], 0.035, vary('#7a5a3c', 0.2)) }
  const tuft = [], dot = []; for (let i = 0; i < 26000; i++) { const a = rnd() * 6.2832, q = Math.sqrt(rnd()), r = rim(a) * q * 0.995, x = Math.sin(a) * r, z = Math.cos(a) * r; if (bare?.(x, z)) continue; if (blades && tuft.length < blades) tuft.push({ x, y: h(x, z) - 0.03, z, ry: 1.2 + (rnd() - 0.5) * 1.8, rx: 0.1 + rnd() * 0.25 + (q > 0.94 ? 0.5 : 0), sx: 0.11, sy: 0.24 + rnd() * 0.3, sz: 0.4, c: mix(mix(g[0], g[1], rnd()), rnd() < 0.4 ? g[2] : g[0], rnd() * 0.6) }); if (dots && dot.length < 220 && noise(x * 0.9 + 3, z * 0.9 + sd) > 0.62 && rnd() < 0.3) dot.push({ x, y: h(x, z) + 0.3 + rnd() * 0.14, z, sx: 0.13, sy: 0.08, sz: 0.13, c: dots[i % dots.length] }) }
  if (tuft.length) grass(tuft); if (dot.length) blooms(dot); return h
}
const wood = (list, shapes, h) => list.forEach(([x, z, s], i) => plant(shapes[i % shapes.length], x, h(x, z) - 0.1, z, s, i * 1.7))
const clear = (x, z) => Math.abs(x) < 3.9 && z > -3 && z < 4.4
export const isleRed = aloft(() => {
  const h = island(7.4, { g: ['#b3a24a', '#d8b956', '#e0a04c'], rock: ['#bd9d7c', '#8f7f72'], sd: 40, blades: 15000, dots: ['#e8663a', '#f2c14e', '#f7ead0'], bare: clear }), shapes = [treeShape(51, { pal: RED, size: 0.4 }), treeShape(52, { pal: GOLD, size: 0.4 }), treeShape(53, { pal: RUST, size: 0.4 })]
  wood([[-5.3, 0.6, 0.62], [5.4, 0.4, 0.6], [-4.4, -3.4, 0.74], [4.5, -3.6, 0.72], [0.4, -5.2, 0.72], [-2.3, -5.0, 0.6], [2.9, -5.2, 0.55]], shapes, h); group(() => { places.mill() }, 0, 0.12, 0, 0.42, 0.92)
  for (const [x, z, s] of [[-4.7, 3.4, 0.7], [4.9, 3.2, 0.65], [2.6, 5.4, 0.55], [-2.2, 5.6, 0.5]]) shrub(bushShape(9 + x, { pal: x < 0 ? RED : GOLD }), x, h(x, z), z, s)
}, 20, 1.5, 0.2, { seed: 512 })
export const isleSnow = aloft(() => {
  const FROST = ['#3d6660', '#8fb3ab', '#ffffff'], h = island(7.2, { g: ['#dbe5ea', '#f6f9fa', '#c9d8e2'], rock: ['#9aa3a8', '#707a84'], sd: 90, blades: 900, bare: clear }), shapes = [pineShape(61, { pal: FROST, n: 3600 }), pineShape(62, { pal: ['#5d7f78', '#a9c4bf', '#fbfdfd'], n: 3600 })]
  wood([[-5.2, 0.4, 0.62], [5.3, 0.2, 0.68], [-4.3, -3.2, 0.86], [4.4, -3.4, 0.8], [0.2, -5.2, 0.9], [-2.4, -4.9, 0.7], [2.6, -5.0, 0.74], [-5.0, 3.0, 0.4], [5.2, 2.9, 0.42]], shapes, h); group(() => { places.cabin() }, 0, 0.1, 0, 0.42, 0.88)
  { const l = []; for (let i = 0; i < 26; i++) { const a = -1.7 + (i / 25) * 3.4, r = 6.35 + 0.35 * noise(i, 3), n = 0.3 + rnd() * 0.8; l.push({ x: Math.sin(a) * r, y: -0.35 - n / 2, z: Math.cos(a) * r, sx: 0.09, sy: n, sz: 0.09, rx: Math.PI, c: '#d9ecf4' }) } many(new T.ConeGeometry(1, 1, 10), l, K.METAL) }
  // A snowman beside the path
  group(() => { ball(0, 0.42, 0, 0.5, '#fbfdfd', K.PLASTER); ball(0, 1.12, 0, 0.36, '#fbfdfd', K.PLASTER); ball(0, 1.62, 0, 0.26, '#fbfdfd', K.PLASTER); const n = mesh(new T.ConeGeometry(0.05, 0.3, 10), '#e07a2e', K.WOOD, 0, 1.62, 0.36); n.rotation.x = Math.PI / 2; for (const x of [-0.09, 0.09]) ball(x, 1.7, 0.235, 0.03, INK, K.METAL); for (const y of [1.02, 1.22]) ball(0, y, 0.35, 0.035, INK, K.METAL); ring(0.27, 0.07, '#c9452d', K.CLOTH, 0, 1.4, 0); stroke([[-0.3, 1.2, 0], [-0.8, 1.55, 0.1]], 0.028, '#6d4a33'); stroke([[0.3, 1.2, 0], [0.8, 1.5, 0.1]], 0.028, '#6d4a33'); cyl(0, 1.82, 0, 0.18, 0.2, 0.28, '#24506e', K.CLOTH); cyl(0, 1.8, 0, 0.3, 0.3, 0.05, '#24506e', K.CLOTH) }, 3.6, 0.1, 4.3, -0.2, 0.9)
}, 20, 1.5, 0.2, { seed: 613, comp: snowy() })
export const isleStar = aloft(() => {
  const h = island(7.0, { g: ['#3f6f62', '#5f9678', '#86a985'], rock: ['#8d88a3', '#5f5d7d'], sd: 140, blades: 15000, dots: ['#fff2b8', '#cfe3ff', '#f7c9e0'], bare: (x, z) => Math.hypot(x, z) < 3.2 || (Math.abs(x) < 0.8 && z > 0) }), pal = ['#234b4c', '#3f7a68', '#8fc09a'], shapes = [treeShape(71, { pal, size: 0.4 }), pineShape(72, { pal, n: 3600 })]
  wood([[-5.0, 0.2, 0.52], [5.0, -0.2, 0.62], [-4.2, -3.2, 0.7], [4.0, -3.6, 0.78], [-1.4, -5.2, 0.62], [1.8, -5.0, 0.7]], shapes, h)
  // The observatory: a round stone tower under a copper dome that is open for the telescope
  group(() => {
    cyl(0, 0, 0, 3.0, 3.1, 0.35, '#b9b1c4', K.STONE, 60); cyl(0, 0.35, 0, 2.3, 2.45, 3.6, '#efe2cf', K.PLASTER, 60); for (const y of [0.35, 1.9, 3.7]) ring(2.36 + (y < 1 ? 0.12 : 0.02), 0.1, '#a89fb8', K.STONE, 0, y + 0.1, 0); cyl(0, 3.95, 0, 2.62, 2.5, 0.28, '#7a4d30', K.WOOD, 60)
    const S = 2.42; mesh(cloth((u, v) => { const a = 0.44 + u * 5.4, b = v * 1.52; return [Math.sin(a) * Math.cos(b) * S, 4.2 + Math.sin(b) * S * 1.02, Math.cos(a) * Math.cos(b) * S] }, 120, 34, (u, v) => (Math.floor(u * 18) % 2 ? '#4b9a90' : '#5fb0a2')), '#fff', K.METAL, 0, 0, 0, { vc: true })
    for (const q of [0.44, 5.84]) stroke(Array.from({ length: 14 }, (_, i) => { const b = (i / 13) * 1.45; return [Math.sin(q) * Math.cos(b) * (S + 0.04), 4.2 + Math.sin(b) * S * 1.03, Math.cos(q) * Math.cos(b) * (S + 0.04)] }), 0.085, BRASS, K.METAL); ring(S + 0.03, 0.1, BRASS, K.METAL, 0, 4.24, 0); ball(0, 6.75, 0, 0.16, BRASS, K.METAL); ball(0, 4.9, 0.4, 1.3, '#ffdf96', K.GLASS).userData.emit = 1
    group((g) => { g.rotation.x = -0.72; mesh(new T.CylinderGeometry(0.36, 0.3, 2.0, 36), '#7a3f2a', K.WOOD, 0, 0, 0); mesh(new T.CylinderGeometry(0.47, 0.42, 1.3, 36), BRASS, K.METAL, 0, 1.5, 0); for (const y of [-0.85, 0.85, 2.12]) ring(0.42, 0.06, '#ecc877', K.METAL, 0, y, 0); mesh(new T.CylinderGeometry(0.4, 0.4, 0.03, 36), '#bfe3ee', K.GLASS, 0, 2.16, 0) }, 0, 5.0, 1.1).rotation.x = 0.85
    door(0, 2.44, { c: '#7a3f2a', glass: true, h: 1.8, y: 0.35, w: 1.05 }); for (const a of [-0.85, 0.85, -1.75, 1.75]) group(() => win(0, 1.35, 2.42, 0.62, 1.05, { arch: true, lit: 1, frame: '#7a4d30' }), 0, 0, 0, a); lantern(-0.95, 1.9, 2.55, 1.1); lantern(0.95, 1.9, 2.55, 1.1); ivy(-2.1, -1.2, 0.3, 3.2, 1.95, 420, pal)
  }, 0, 0.05, -0.2, 0.3)
  lantern(-2.6, 1.9, 3.7, 1.25, 1.75); lantern(2.7, 1.9, 3.4, 1.25, 1.75); bench(3.9, 1.7, -0.7)
}, 20, 1.5, 0.2, { seed: 714,
 uniforms: { lit: V(0.96, 0.98, 1.10), dim: V(0.40, 0.45, 0.72) } })
/** A lighthouse with a stripe that winds up the tower. */
export function lighthouse() {
  const H = 6.6, R = (v) => 1.62 - 0.66 * v ** 0.8
  cyl(0, 0, 0, 2.05, 2.2, 0.4, '#9aa0bd', K.STONE, 60); ring(1.78, 0.12, '#8a90b0', K.STONE, 0, 0.46, 0)
  mesh(cloth((u, v) => [Math.sin(u * 6.2832) * R(v), 0.4 + v * H, Math.cos(u * 6.2832) * R(v)], 300, 260, (u, v) => ((v * 2.6 - u + 9) % 1 < 0.46 ? '#cf4a32' : '#fbf0dc')), '#fff', K.PLASTER, 0, 0, 0, { vc: true })
  const top = H + 0.4; lathe([[0.9, -0.5], [1.05, -0.3], [1.42, -0.06], [1.5, 0], [1.5, 0.16], [0.001, 0.16]], '#6d5a72', K.STONE, 0, top, 0)
  for (let i = 0; i < 16; i++) { const a = (i / 16) * 6.2832; cyl(Math.sin(a) * 1.4, top + 0.14, Math.cos(a) * 1.4, 0.028, 0.028, 0.62, INK, K.METAL, 8) } for (const y of [0.44, 0.76]) ring(1.4, 0.034, INK, K.METAL, 0, top + y, 0)
  lamp(0, top + 1, 0, 9, 1.1); cyl(0, top + 0.16, 0, 0.82, 0.86, 0.3, '#fbf0dc', K.PLASTER, 40); cyl(0, top + 0.46, 0, 0.7, 0.7, 1.05, '#ffe9a0', K.GLASS, 40).userData.emit = 1
  for (let i = 0; i < 8; i++) { const a = (i / 8) * 6.2832 + 0.39; cyl(Math.sin(a) * 0.74, top + 0.46, Math.cos(a) * 0.74, 0.04, 0.04, 1.05, BRASS, K.METAL, 8) } ring(0.76, 0.07, BRASS, K.METAL, 0, top + 0.48, 0)
  lathe([[1.06, 0], [1.02, 0.12], [0.78, 0.46], [0.42, 0.76], [0.16, 0.92], [0.001, 0.95]], '#3f8f8a', K.METAL, 0, top + 1.5, 0); ring(1.04, 0.07, BRASS, K.METAL, 0, top + 1.52, 0); ball(0, top + 2.55, 0, 0.15, BRASS, K.METAL); cyl(0, top + 2.6, 0, 0.022, 0.03, 0.6, INK, K.METAL, 8)
  door(0, 1.62, { c: '#24506e', glass: true, h: 1.55, y: 0.35, w: 0.9 }); for (const [y, a] of [[2.75, 0.12], [4.2, -0.5], [5.4, 0.35]]) group(() => win(0, 0, R((y - 0.4) / H) + 0.03, 0.4, 0.66, { arch: true, lit: 1, frame: '#6b4a3a', cols: 1 }), 0, y, 0, a)
  lantern(-0.82, 1.55, 1.75, 0.95)
}
export const isleAurora = aloft(() => {
  const near = (x, z) => Math.hypot(x + 0.9, z + 0.4) < 2.3 || (x > 0.6 && x < 4.4 && z > -2.3 && z < 1.5) || (Math.abs(x + 0.5) < 0.6 && z > 0)
  const h = island(7.0, { g: ['#54508c', '#8474b4', '#a9a0d6'], rock: ['#7f8bb4', '#4e5788'], sd: 210, blades: 15000, dots: ['#f0cdfa', '#a8f2dc', '#fff2b8'], bare: near }), pal = ['#25406a', '#3f7391', '#97d3cf'], shapes = [pineShape(81, { pal, n: 3600 }), pineShape(82, { pal: ['#33356f', '#5a62a4', '#b0bbea'], n: 3600 })]
  wood([[-5.1, -0.2, 0.6], [2.2, -5.2, 0.72], [4.5, -3.7, 0.76], [-4.2, -3.3, 0.8], [-1.9, -5.1, 0.64], [5.5, -0.8, 0.52]], shapes, h)
  group(lighthouse, -0.9, 0.05, -0.4, 0.12)
  // The keeper's cottage leans against it
  group(() => { house(0, 0, 2.7, 1.9, 2.1, '#f3e6d2'); gable(0, 1.9, 0, 2.7, 2.1, 1.1, '#3a5f86'); chimney(0.85, 2.2, -0.45, 1.1); win(-0.62, 0.78, 1.08, 0.62, 0.7, { lit: 1, frame: '#6b4a3a' }); win(0.62, 0.78, 1.08, 0.62, 0.7, { lit: 1, frame: '#6b4a3a' }) }, 2.4, 0.05, -0.5, -0.16)
  // Crystals that hold the light of the sky
  for (const [x, z, s] of [[-4.3, 3.3, 1], [4.6, 3.0, 0.85], [3.1, 4.9, 0.62], [-5.9, 1.4, 0.6], [-2.6, 5.2, 0.5]]) group(() => { for (let i = 0; i < 6; i++) { const a = i * 1.15 + x, q = i ? 0.34 : 0, n = (i ? 0.6 + rnd() * 0.5 : 1.6) * 0.8, m = mesh(join([new T.CylinderGeometry(0.17, 0.2, n, 6), new T.ConeGeometry(0.17, 0.3, 6).translate(0, n / 2 + 0.15, 0)]), i % 2 ? '#8fe9d6' : '#b9a7f5', K.GLASS, Math.sin(a) * q, n / 2 - 0.1, Math.cos(a) * q, { emit: 0.55 }); m.rotation.set(Math.cos(a) * q * 0.9, a, -Math.sin(a) * q * 0.9) } }, x, h(x, z), z, 0, s)
  lantern(-2.7, 1.9, 3.6, 1.2, 1.75); barrel(4.2, 0.9, 0.8); crate(3.7, 1.35, 0.5, 0.3)
}, 20, 1.5, 0.2, { seed: 815, uniforms: { lit: V(0.96, 1.0, 1.10), dim: V(0.42, 0.45, 0.74) } })

/** Heaped cloud with a level base. */
// Every puff carries smaller puffs, and all are shaded as parts of one large body, so no seams show between them.
const cloud = (seed, w, F) => aloft(() => {
  const puffs = [], geos = [], heads = [[-0.62, 0.62], [-0.2, 1.0], [0.24, 0.84], [0.66, 0.5]].map(([x, s]) => [(x + (rnd() - 0.5) * 0.1) * w, s * (0.92 + rnd() * 0.16)])
  for (const [x, s] of heads) { const R = 1.32 * s, y = R * 0.62; puffs.push([x, y, 0, R, x]); for (let i = 0; i < 60; i++) { const a = i * 2.39996, up = 1 - 1.25 * ((i + 0.5) / 60), q = Math.sqrt(Math.max(0, 1 - up * up)), k = R * (0.86 + 0.1 * rnd()); const p = [x + Math.cos(a) * q * k * 1.18, y + up * k, Math.sin(a) * q * k]; if (p[1] > 0.12) puffs.push([...p, R * (0.2 + rnd() * 0.17), x]) } }
  for (let i = 0; i < 44; i++) { const u = (i + 0.5) / 22 % 2 - 1; puffs.push([u * w * 0.98, 0.26 + 0.1 * rnd(), (rnd() - 0.5) * 1.3, 0.26 + 0.34 * (1 - u * u) + rnd() * 0.1, u * w * 0.8]) }
  for (const [x, y, z, r, cx] of puffs) { const geo = new T.SphereGeometry(r, 26, 18), p = geo.attributes.position, n = geo.attributes.normal, v = V(); geo.translate(x, y, z); for (let i = 0; i < p.count; i++) { v.set(p.getX(i) - cx, (p.getY(i) - 0.5) * 1.1, p.getZ(i)).normalize().multiplyScalar(1.7).add(V(n.getX(i), n.getY(i), n.getZ(i))).normalize(); n.setXYZ(i, v.x, v.y, v.z) } geos.push(geo) }
  const m = mesh(join(geos), '#fffaf0', K.LEAF); m.castShadow = false
}, F, F * 0.27, 0.04, { seed: 900 + seed, uniforms: { lit: V(1.04, 1.0, 0.94), dim: V(0.80, 0.87, 0.98) } })
export const cloudA = cloud(3, 3.4, 4.0), cloudB = cloud(17, 2.3, 3.6)

// ---- the chart table, seen from straight above, 16 by 10
export const chart = (W, H) => {
  const scene = new T.Scene(); reseed(8080); facing.v = [0, 1, 0]
  const land = (x, z) => fbm(x * 0.24 + 11, z * 0.24 + 4.4)
  scene.add(group(() => {
    for (let x = -10; x < 10; ) { const k = 1.5 + rnd() * 0.6, c = mix('#5d3a26', rnd() < 0.5 ? '#7a4d30' : '#432a1d', rnd() * 0.6); box(x + k / 2, -0.6, 0, k - 0.04, 0.5, 13, c, K.WOOD, 0.05); x += k }
    mesh(cloth((u, v) => [(u - 0.5) * 17.2, 0.02 + 0.05 * noise(u * 9, v * 6) + 0.35 * smooth(0.985, 1, Math.max(u, v)), (v - 0.5) * 11.2], 760, 480, (u, v) => {
      const x = (u - 0.5) * 17.2, z = (v - 0.5) * 11.2, h = land(x, z), age = noise(x * 0.7, z * 0.7), d = Math.abs(h - 0.5)
      if (Math.min(Math.abs(((x + 40) % 1.7) - 0.85), Math.abs(((z + 40) % 1.7) - 0.85)) < 0.011) return '#b98f5c'
      if (d < 0.0075) return '#7a4f33'
      if (h > 0.5) return mix(mix('#ecd9a6', '#cfd09a', smooth(0.52, 0.62, h)), '#b9bf86', smooth(0.62, 0.72, h) * 0.8 + age * 0.1)
      if (h > 0.455 && Math.abs(((h * 150) % 1) - 0.5) < 0.14) return '#8fb3ae'
      return mix('#cfe0d3', '#a9cbc6', smooth(0.45, 0.28, h) * 0.8 + age * 0.15)
    }), '#fff', K.CLOTH, 0, 0, 0, { vc: true })
    // Printed on the chart: a compass rose, small hills, one dashed route with pins
    group(() => { for (let i = 0; i < 16; i++) { const long = i % 4 ? (i % 2 ? 0.55 : 0.85) : 1.35, m = plate([[-0.13 * long, 0], [0.13 * long, 0], [0, long]], 0.012, i % 4 ? '#b98f5c' : '#b5402f', K.CLOTH, 0, 0.12 + (i % 4 ? 0 : 0.012), 0, 0); m.rotation.order = 'YXZ'; m.rotation.y = (i / 16) * 6.2832; m.rotation.x = -Math.PI / 2 } ring(0.92, 0.022, '#7a4f33', K.CLOTH, 0, 0.13, 0); ring(1.02, 0.012, '#7a4f33', K.CLOTH, 0, 0.13, 0) }, 6.35, 0, 3.35, 0.2, 0.95)
    { const way = new T.CatmullRomCurve3([[-7.7, 2.2], [-6.6, 0.6], [-6.9, -1.4], [-5.4, -3.0], [-3.6, -4.4], [0, -4.55], [3.4, -4.3], [5.4, -3.2], [6.9, -1.2], [7.6, 0.8]].map(([x, z]) => V(x, 0.12, z))), l = []; for (let i = 0; i < 74; i++) { const p = way.getPoint(i / 74), t = way.getTangent(i / 74); l.push({ x: p.x, y: 0.12, z: p.z, ry: Math.atan2(t.x, t.z), sx: 0.075, sy: 0.02, sz: 0.2, c: '#b5402f' }) } many(new T.BoxGeometry(1, 1, 1), l, K.CLOTH); for (const [t, c] of [[0.13, '#c9452d'], [0.36, '#e2a93f'], [0.63, '#2f7a78'], [0.9, '#c9452d']]) { const p = way.getPoint(t); cyl(p.x, 0.05, p.z, 0.02, 0.012, 0.3, INK, K.METAL); ball(p.x, 0.42, p.z, 0.17, c, K.METAL) } }
    // Camera
    group(() => { box(0, 0.05, 0, 2.2, 0.75, 1.0, '#7a3f2a', K.CLOTH, 0.12); box(0, 0.16, 0, 2.24, 0.68, 0.52, '#c9ccc8', K.METAL, 0.08); const a = mesh(new T.CylinderGeometry(0.46, 0.5, 0.75, 40), INK, K.METAL, 0, 0.42, 0.75); a.rotation.x = Math.PI / 2; for (const z of [0.85, 1.05]) mesh(new T.TorusGeometry(0.49, 0.035, 10, 40), BRASS, K.METAL, 0, 0.42, z); cyl(0.75, 0.8, 0, 0.2, 0.2, 0.14, '#e4e6e2', K.METAL, 30); cyl(0.32, 0.8, 0.05, 0.1, 0.1, 0.12, '#c9452d', K.METAL, 24); cyl(-0.72, 0.8, 0, 0.26, 0.26, 0.1, '#e4e6e2', K.METAL, 30); box(0, 0.8, 0, 0.6, 0.14, 0.42, '#c9ccc8', K.METAL, 0.05); stroke([[-1.1, 0.5, 0], [-1.7, 0.12, -0.5], [-1.2, 0.1, -1.1], [0.2, 0.1, -1.25], [1.4, 0.1, -0.9], [1.1, 0.5, 0]], 0.05, '#4d3224', K.CLOTH) }, -6.75, 0, 3.75, 0.5, 0.95)
    // Magnifying glass, ink pad, luggage tag, coins
    group(() => { ring(0.82, 0.09, BRASS, K.METAL, 0, 0.2, 0); mesh(new T.CylinderGeometry(0.8, 0.8, 0.03, 50), '#d9ecee', K.GLASS, 0, 0.17, 0); const s = mesh(sweep([[0, 0, 0.9], [0, 0, 1.6], [0, 0, 2.5]], (t) => 0.09 + 0.07 * Math.sin(t * 2.9), { seg: 18, ref: [0, 1, 0] }), '#7a3f2a', K.WOOD, 0, 0.2, 0); ball(0, 0.2, 2.5, 0.13, BRASS, K.METAL); return s }, 6.9, 0, -3.5, -0.75, 0.9)
    group(() => { box(0, 0, 0, 1.9, 0.16, 1.25, '#2f5a72', K.METAL, 0.08); box(0, 0.1, 0, 1.6, 0.1, 0.95, '#a03325', K.CLOTH, 0.04); const l = box(0, 0.02, -1.25, 1.9, 0.12, 1.25, '#3a6d88', K.METAL, 0.08); box(0, 0.12, -1.25, 1.3, 0.03, 0.62, '#fbf0d6', K.PLASTER, 0.01); for (let i = 0; i < 3; i++) box(0, 0.145, -1.42 + i * 0.17, 0.9 - i * 0.2, 0.01, 0.05, '#c9452d', K.PLASTER, 0.002); return l }, -7.0, 0.05, -3.35, 0.28)
    group(() => { const s = new T.Shape(P2([[-0.9, -0.42], [0.62, -0.42], [0.95, -0.12], [0.95, 0.12], [0.62, 0.42], [-0.9, 0.42]])), o = new T.Path(); o.absellipse(0.7, 0, 0.09, 0.09, 0, 6.2832); s.holes.push(o); const m = plate(s, 0.04, '#e8c98a', K.CLOTH, 0, 0.12, 0); m.rotation.x = -Math.PI / 2; for (let i = 0; i < 3; i++) box(-0.2, 0.15, -0.2 + i * 0.19, 1.0 - i * 0.22, 0.008, 0.04, '#8a6a44', K.PLASTER, 0.002); stroke([[0.7, 0.16, 0], [1.1, 0.2, 0.3], [1.5, 0.12, 0.05], [1.9, 0.12, 0.4]], 0.025, '#c9452d', K.CLOTH) }, 7.0, 0, 1.4, 1.2)
    for (const [x, z, c] of [[-7.4, -0.9, BRASS], [-7.05, -0.45, '#c9ccc8'], [-7.6, -0.2, '#c98a55']]) { cyl(x, 0.08, z, 0.24, 0.24, 0.05, c, K.METAL, 36); ring(0.19, 0.012, mix(c, '#4a3428', 0.4), K.METAL, x, 0.135, z) }
  }))
  const h = 60, cam = new T.PerspectiveCamera(2 * Math.atan((16 * H) / W / 2 / h) * 57.29578, W / H, 5, 200); cam.up.set(0, 0, -1); cam.position.set(0, h, 0); cam.lookAt(0, 0, 0); cam.updateMatrixWorld()
  return shot(scene, cam, W, H, { center: [0, 0, 0], extent: 13, kuwahara: [1.2, 1.2], uniforms: { lw: 2.1, lit: V(1.16, 1.08, 0.93), dim: V(0.58, 0.60, 0.68) } })
}

/** Rubber stamp, standing upright. */
export const stamp = aloft(() => { box(0, 0, 0, 2.5, 0.2, 1.5, '#a03325', K.CLOTH, 0.05); box(0, 0.18, 0, 2.7, 0.5, 1.7, '#b07a45', K.WOOD, 0.1); box(0, 0.38, 0.86, 1.6, 0.2, 0.03, '#fbf0d6', K.PLASTER, 0.01); group(() => turned([[0.001, 0], [0.62, 0], [0.66, 0.14], [0.36, 0.3], [0.27, 0.62], [0.26, 1.1], [0.42, 1.5], [0.62, 1.95], [0.55, 2.45], [0.28, 2.68], [0.001, 2.72]], '#8a4a30', K.WOOD), 0, 0.66, 0); ring(0.34, 0.07, BRASS, K.METAL, 0, 1.02, 0); ring(0.29, 0.05, BRASS, K.METAL, 0, 1.72, 0) }, 4.0, 1.6, 0.35, { seed: 21 })
/** Wooden clothes peg with its spring. */
export const peg = aloft(() => { for (const q of [-1, 1]) { const m = plate([[0.03, 0], [0.2, 0.05], [0.24, 0.6], [0.2, 1.5], [0.32, 2.5], [0.1, 2.56], [0.05, 1.7], [0.1, 1.45], [0.03, 1.2], [0.1, 0.75], [0.03, 0.55]].map(([x, y]) => [x * q, y]), 0.42, vary('#d9ab6c', 0.1), K.WOOD, 0, 0, 0, 0.03); m.rotation.z = 0 } for (let i = 0; i < 4; i++) { const r = mesh(new T.TorusGeometry(0.15, 0.035, 10, 26), '#c9ccc8', K.METAL, 0, 1.45, 0.24 + i * 0.03); r.rotation.z = i } for (const q of [-1, 1]) stroke([[q * 0.1, 1.45, 0.28], [q * 0.26, 1.42, 0.27], [q * 0.27, 1.4, 0]], 0.032, '#c9ccc8', K.METAL) }, 2.9, 1.28, 0.02, { seed: 5 })
