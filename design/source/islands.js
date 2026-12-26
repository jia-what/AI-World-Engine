// The big map of a chapter: four islands, one for each season, with six cleared plots on every one.
import * as T from 'three'
import * as E from './engine.js'
import { K, rnd, reseed, group, mesh, many, ball, box, cyl, treeShape, pineShape, bushShape, rockGeo, blooms, grass, facing, GREEN, OLIVE, DEEP, RED, GOLD, RUST, lamp } from './kit.js'
import { shot, finish, FRAME } from './world.js'
import { SEA, seaSheet } from './summer.js'
import { lighthouse } from './journey.js'
import { palmShape, planks, sailboat, parasol, towel, sparks } from './coast.js'
import { hour } from './hours.js'
const { noise, fbm, smooth, mix } = E, V = (x, y, z) => new T.Vector3(x, y, z)
const swap = (s, list) => { for (const [a, b] of list) { if (!s.includes(a)) throw new Error('shader text missing: ' + a); s = s.replaceAll(a, b) } return s }

/** The camera looks down from far away, so a house has the same size on every plot. */
export const PITCH = 0.76
const FAR = 330, NEAR = FAR - 70
// Mist and thin lines belong to distance; here everything is equally far
const PAINT = swap(SEA, [['z = Z(v), s = isSky(v)', `z = Z(v) - ${NEAR}., s = isSky(v)`]])
const LINES = swap(finish, [['max(z*.012, .09)', '.55'], ['smoothstep(60.,170.,zf)', '0.']])

const HOUSE = 0.8, LEVEL = 1.75
/** No two islands are alike. Every one is grown from round patches [x, z, rx, rz]; its road visits the plots in order. */
const SHAPE = {
  // A bay full of blossom
  spring: { land: [[-11, 8, 9.5, 8.5], [-13, -2, 9.5, 9], [-6, -8.5, 11, 9], [5, -6, 10, 9], [13, -3.5, 8, 7.5], [-3, 1.5, 8, 7]], plots: [[-11, 10], [-4, 2.5], [-14, -1], [-7, -10.5], [4.5, -8], [13, -3.5]], road: [[-15, 14], [-11, 13.7], [-5.6, 11], [-3.9, 6.3], [-9, 4], [-14, 2.8], [-10.2, -3.6], [-6.8, -6.7], [-1, -3.4], [4.6, -4.1], [9, -1.6], [13, 0.3]], cliffs: [[-18.4, -12, 5.2], [11, -12.4, 4.2]] },
  // A ring of sand around a lagoon
  summer: { land: [[-14, 5, 7.5, 8], [-13, -5, 9, 8.5], [-3, -9.5, 10, 7.5], [8, -8, 10, 8], [14, 1, 8.5, 9], [10, 10, 9, 7.5]], plots: [[-14, 6], [-13, -5], [-3, -9.5], [7.5, -8], [14, 0.5], [9, 10.5]], road: [[-17, 11], [-14, 9.8], [-9.2, 5], [-9.4, 0.6], [-13, -1.2], [-8, -4.6], [-3, -5.7], [2.6, -5.4], [7.5, -4.1], [9.6, 0.6], [14, 4.4], [15.4, 9.6], [9, 14.3]], cliffs: [] },
  // Long and slanting
  autumn: { land: [[-12, -8, 8.5, 8], [-2, -10, 9.5, 8.5], [7, -5.5, 9, 8.5], [-4, 1, 9, 8], [5.5, 6, 9.5, 8.5], [14, 11.5, 8.5, 8]], plots: [[-12, -8], [-2, -11], [7.5, -5.5], [-5, 1], [5.5, 6], [13.5, 11.5]], road: [[-15.5, -5], [-12, -4.3], [-7, -6.4], [-2, -7.3], [3, -4], [7.5, -1.8], [1.4, 1.6], [-5, 4.8], [0, 8.4], [5.5, 9.8], [9, 11], [13.5, 15.2]], cliffs: [[-19.4, -11.6, 4.4], [6.6, -14.4, 5.4]] },
  // Two lobes with a narrow waist
  winter: { land: [[-15, -3, 8.5, 8.5], [-10, 7.5, 10, 8], [0, 1.5, 9, 7.5], [4, -9, 9, 8], [14, -4, 8.5, 9], [12, 7.5, 9.5, 8]], plots: [[-15, -3], [-10, 8], [0, 1.5], [4, -9.5], [14, -4], [12, 7.5]], road: [[-18.5, 0.4], [-15, 0.9], [-16.2, 6], [-10, 11.9], [-4.8, 8.6], [0, 5.3], [5, 0], [4, -5.7], [9, -3], [14, -0.2], [18, 5], [12, 11.3]], cliffs: [[-8.6, -8.6, 4.8], [11, -13.6, 4.6]] },
}
const FROST = ['#5d7f78', '#a9c4bf', '#fbfdfd'], PALE = ['#7b8f8a', '#c3d3d1', '#ffffff'], SAKURA = ['#b05f80', '#ee9ab6', '#ffe3ea'], BLUSH = ['#c07f97', '#f6bdcd', '#fff7f7'], FRESH = ['#4f8a3e', '#86b851', '#d3e27c']
const SEASON = {
  spring: { g: ['#7fae52', '#abcb65', '#d2dc8a'], road: ['#e6d6a8', '#d0b888'], shore: '#ead9ab', pals: [SAKURA, BLUSH, SAKURA, FRESH], pine: 0, dots: ['#ffffff', '#f9bdd0', '#f7dc6a', '#f291ab', '#cdb0ec'], tuft: ['#d3e27c', '#5f9a45'], rock: '#b8ab92' },
  summer: { g: ['#7fb14c', '#a8ca5c', '#d6d886'], road: ['#dcb87c', '#c79f64'], shore: '#f5e2b2', pals: [GREEN, OLIVE], pine: 0, dots: ['#ff7a59', '#ffd257', '#ffffff'], tuft: ['#d5e27c', '#5f9a45'], rock: '#c7ac84' },
  autumn: { g: ['#b3a24a', '#d8b956', '#e0a04c'], road: ['#ecdcae', '#d3ba88'], shore: '#e6d2a0', pals: [RED, GOLD, RUST, GOLD], pine: 0.07, dots: ['#e8663a', '#f2c14e', '#f7ead0'], tuft: ['#ecc96a', '#96823a'], rock: '#b59a7c' },
  winter: { g: ['#e3ebef', '#f6f8f8', '#d3e0e8'], road: ['#d8cdb8', '#bfb09a'], shore: '#dbe6ee', pals: [FROST, PALE], pine: 0.55, dots: ['#d9563f', '#f7f5ee'], tuft: ['#ffffff', '#c9d6de'], rock: '#aab0b4' },
}
const BLUE = { shallow: '#a4e4d2', mid: '#52bcc8', deep: '#3a8db5' }, COLD = { shallow: '#d3f0f3', mid: '#86c8dc', deep: '#3f8db6' }

/** `isles` holds [x, z, season]; `links` are ways over the water between two of them: { from, to, line, stones }; `islets` are bits of land on the way: [x, z, radius, isle]. */
const chapter = ({ isles, links, islets, tall, mid = 0, boats, light }) => (W, H) => {
  const scene = new T.Scene(); reseed(9071); facing.v = [0.2, 0.7, 1]
  const cam = new T.PerspectiveCamera(2 * Math.atan(tall / 2 / FAR) * 57.2958, W / H, NEAR, FAR + 150), look = V(0, 1.2, mid); cam.position.set(0, look.y + FAR * Math.sin(PITCH), mid + FAR * Math.cos(PITCH)); cam.lookAt(look); cam.updateMatrixWorld()
  const wide = tall * W / H * 1.12, deep = tall / Math.sin(PITCH) * 1.2
  // Distance to the coast in units of 15: below 1 is land, above 1 is sea. Patches melt into each other.
  const dist = (i, x, z) => {
    const [a, b, k] = isles[i]; let sum = 0, best = 99; const add = (px, pz, rx, rz) => { const s = (Math.hypot((x - px) / rx, (z - pz) / rz) - 1) * Math.min(rx, rz); best = Math.min(best, s); sum += Math.exp(-s / 1.6) }
    if (Math.abs(x - a) < 36 && Math.abs(z - b) < 34) for (const [p, q, rx, rz] of SHAPE[k].land) add(a + p, b + q, rx, rz)
    for (const [p, q, r, n] of islets) if (n === i && Math.hypot(p - x, q - z) < 14) add(p, q, r, r * 0.86)
    return best === 99 ? 9 : 1 + (-1.6 * Math.log(sum) + (noise(x * 0.17 + i * 9, z * 0.17) - 0.5) * 5 + (noise(x * 0.5, z * 0.5 + i * 7) - 0.5) * 1.1) / 15
  }
  const which = (x, z) => { let b = 0, m = 1e9; isles.forEach((_, i) => { const d = dist(i, x, z); if (d < m) { m = d; b = i } }); return [b, m] }
  const loops = isles.map(([a, b, k]) => E.trail(SHAPE[k].road.map(([x, z]) => [a + x, b + z])))
  // From each bridge head a path leads to the nearest bend of the road
  const ends = links.map(({ line }) => [line[0], line[line.length - 1]])
  const spurs = links.flatMap(({ from, to }, n) => [[from, ends[n][0]], [to, ends[n][1]]]).map(([i, [x, z]]) => { const [a, b, k] = isles[i], q = SHAPE[k].road.map(([m, n]) => [Math.hypot(a + m - x, b + n - z), [a + m, b + n]]).sort((m, n) => m[0] - n[0])[0][1]; return [i, E.trail([[x, z], [(x + q[0]) / 2 + 0.7, (z + q[1]) / 2], q])] })
  const near = (x, z, i = which(x, z)[0]) => Math.min(loops[i](x, z), ...spurs.filter((s) => s[0] === i).map((s) => s[1](x, z)))
  const spots = isles.flatMap(([a, b, k], i) => SHAPE[k].plots.map(([x, z]) => [a + x, b + z, i])), plot = (x, z, r) => spots.some(([a, b]) => Math.hypot(x - a, (z - b - 0.5) * 1.1) < r)
  const hgt = (x, z) => {
    const [i, d] = which(x, z), sandy = isles[i][2] === 'summer'
    if (d > 1.02) return Math.max(-5, -0.05 - (d - 1.02) * (sandy ? 8.5 : 14))
    const land = sandy ? 0.02 + smooth(1.02, 0.6, d) * 1.7 : -0.05 + smooth(1.02, 0.93, d) * 1.45 + smooth(0.95, 0.4, d) * 0.4
    let y = land + smooth(0.92, 0.5, d) * 2.3 * (fbm(x * 0.11, z * 0.11) - 0.42)
    for (const [a, b] of spots) { const f = smooth(3.7, 6, Math.hypot(x - a, z - b - 0.4)); if (f < 1) y = y * f + (sandy ? 1.5 : LEVEL) * (1 - f) }
    return Math.max(y, 0.03)
  }
  const way = (x, z, i) => near(x, z, i) - 0.72 - 0.3 * noise(x * 0.9, z * 0.9)
  scene.add(E.terrain(wide, deep, 900, Math.round(900 * deep / wide), 0, 0, hgt, (x, z, y) => {
    const [i, d] = which(x, z), k = isles[i][2], s = SEASON[k]; if (y < -0.4) return mix(s.shore, '#a99b72', 0.5)
    if (d < 1.0 && way(x, z, i) < 0) return mix(s.road[0], s.road[1], noise(x * 1.7, z * 1.7))
    const g = mix(mix(s.g[0], s.g[1], smooth(0.33, 0.64, fbm(x * 0.2, z * 0.2))), s.g[2], smooth(0.56, 0.74, fbm(x * 0.13 + 8, z * 0.13)) * 0.75), edge = k === 'summer' ? smooth(0.8, 0.7, d + (noise(x * 0.5, z * 0.5) - 0.5) * 0.24) : smooth(0.985, 0.955, d)
    const base = mix(mix(s.shore, k === 'winter' ? '#9db7c8' : '#b8a67c', smooth(0.5, 0.0, y) * 0.6), g, edge); return plot(x, z, 3.5) ? mix(base, k === 'winter' ? '#c3d4e2' : '#f4e6bd', 0.6) : base
  }))
  const cold = (x, z) => isles[which(x, z)[0]][2] === 'winter'
  { const m = seaSheet(wide * 1.3, deep * 1.25, 760, Math.round(760 * deep / wide), 0, 0, hgt, BLUE), c = m.geometry.attributes.color, p = m.geometry.attributes.position, iceA = new T.Color(COLD.shallow), iceB = new T.Color(COLD.mid); for (let i = 0; i < p.count; i++) { const x = p.getX(i), z = p.getZ(i), depth = -hgt(x, z); if (depth > 0.2 && depth < 3 && cold(x, z)) { const k = depth < 1.1 ? iceA : iceB, f = 0.65 * smooth(3, 1.2, depth); c.setXYZ(i, c.getX(i) + (k.r - c.getX(i)) * f, c.getY(i) + (k.g - c.getY(i)) * f, c.getZ(i) + (k.b - c.getZ(i)) * f) } } scene.add(m) }
  scene.add(group(() => {
    // Bridges
    links.forEach(({ line, stones }) => {
      const curve = new T.CatmullRomCurve3(line.map(([x, z]) => V(x, 0, z)), false, 'centripetal'), L = curve.getLength(), y = (x, z) => Math.max(0.55, hgt(x, z)) + 0.15
      if (stones) { const l = []; for (let i = 0; i < L / 1.5; i++) { const p = curve.getPointAt(Math.min(1, (i + 0.3) * 1.5 / L)), s = 0.62 + rnd() * 0.3; l.push({ x: p.x + (rnd() - 0.5) * 0.9, y: 0.1, z: p.z + (rnd() - 0.5) * 0.9, sx: s * 1.15, sy: 0.75, sz: s, ry: rnd() * 6, c: mix('#cdbd9c', '#a0968a', rnd()) }) } many(rockGeo(4.4, 4, 0.8), l, K.STONE); return }
      const [a, b] = [curve.getPointAt(0), curve.getPointAt(1)], ya = y(a.x, a.z), yb = y(b.x, b.z)
      planks((t) => { const p = curve.getPointAt(Math.min(1, Math.max(0, t))); return [p.x, Math.max(y(p.x, p.z), ya + (yb - ya) * t + 0.9 * Math.sin(Math.PI * t)), p.z] }, L, { wide: 2.2, step: 0.46, deep: 3.4, rail: 0.95, every: 2.2 })
    })
    // Grass and flowers
    const tuft = [], dots = []
    for (let i = 0; i < 400000 && tuft.length < 90000; i++) { const x = (rnd() - 0.5) * wide, z = (rnd() - 0.5) * deep, [b, d] = which(x, z), k = isles[b][2], s = SEASON[k]; if (d > (k === 'summer' ? 0.72 : 0.94) || way(x, z, b) < 0.15 || plot(x, z, 3.3) || (k === 'winter' && noise(x * 0.4, z * 0.4) < 0.7)) continue; const g = mix(s.g[0], s.g[1], smooth(0.33, 0.64, fbm(x * 0.2, z * 0.2))); tuft.push({ x, y: hgt(x, z) - 0.03, z, ry: 1.2 + (rnd() - 0.5) * 1.8, rx: 0.1 + rnd() * 0.25, sx: 0.17, sy: 0.26 + rnd() * 0.3, sz: 0.4, c: mix(g, rnd() < 0.5 ? s.tuft[0] : s.tuft[1], 0.15 + rnd() * 0.3) }) } grass(tuft)
    for (let i = 0; i < 90000 && dots.length < 7000; i++) { const x = (rnd() - 0.5) * wide, z = (rnd() - 0.5) * deep, [b, d] = which(x, z), s = SEASON[isles[b][2]]; if (d > (isles[b][2] === 'summer' ? 0.7 : 0.92) || noise(x * 0.4 + 40, z * 0.4) < (isles[b][2] === 'winter' ? 0.86 : 0.62) || way(x, z, b) < 0.2 || plot(x, z, 3.4)) continue; dots.push({ x, y: hgt(x, z) + 0.36, z, sx: 0.16, sy: 0.12, sz: 0.16, c: s.dots[Math.floor(noise(x * 0.25, z * 0.25 + 9) * 1.4 * s.dots.length) % s.dots.length] }) } blooms(dots)
    // Trees keep clear of the plots, and of what stands behind them on the picture
    const taken = [], shapes = new Map(), crowded = (x, z, s) => spots.some(([a, c]) => (Math.abs(x - a) < 4.1 && z > c - 3.6 && z < c + 3.6 + 6.4 * s) || Math.hypot(x - a, z - c) < 4.4), put = (key, make, x, z, s) => { if (!shapes.has(key)) shapes.set(key, [make(), [], key.includes('palm') ? '#a98561' : '#755640']); shapes.get(key)[1].push({ x, y: hgt(x, z) - 0.1, z, sx: s, sy: s * (0.9 + rnd() * 0.2), sz: s, ry: rnd() * 6.28, c: mix('#ffffff', '#dfe6cf', rnd() * 0.7) }) }
    for (let i = 0; i < 26000; i++) { const x = (rnd() - 0.5) * wide, z = (rnd() - 0.5) * deep, [b, d] = which(x, z), k = isles[b][2], q = SEASON[k]; if (d > 0.93 || way(x, z, b) < 0.9) continue; const pine = rnd() < q.pine, palm = k === 'summer' && (d > 0.5 || rnd() < 0.7), s = palm ? 0.42 + rnd() * 0.16 : 0.44 + rnd() * 0.2, r = palm ? s * 2.4 : s * 1.8; if (crowded(x, z, palm ? s * 1.35 : s) || taken.some(([a, c, m]) => (a - x) ** 2 + (c - z) ** 2 < (m + r) ** 2)) continue; if (k === 'summer' && d > 0.86) continue; taken.push([x, z, r]); const j = i % q.pals.length
      if (palm) put('palm' + (i % 3), () => palmShape(17 + (i % 3) * 13, { h: 8, cut: 18, fronds: 13, lean: 1 + (i % 3) }), x, z, s); else if (pine) put(k + 'pine', () => pineShape(31, { n: 2200, size: 0.5, pal: k === 'winter' ? ['#3d6660', '#8fb3ab', '#ffffff'] : DEEP }), x, z, s * 1.05); else put(k + j, () => treeShape(11 + j, { pal: q.pals[j], n: 4200, size: 0.5 }), x, z, s) }
    for (const [shape, list, bark] of shapes.values()) { many(shape.crown, list, K.LEAF, { vc: true }); many(shape.trunk, list.map((q) => ({ ...q, c: bark })), K.WOOD) }
    isles.forEach(([a, b, k], i) => { const list = [], q = SEASON[k], shape = bushShape(30 + i, { pal: k === 'summer' ? ['#3b7a3f', '#6fae4c', '#c3dc72'] : q.pals[i % q.pals.length], flowers: k === 'winter' ? undefined : q.dots.slice(0, 3) }); for (let n = 0; n < 700 && list.length < 26; n++) { const x = a + (rnd() - 0.5) * 34, z = b + (rnd() - 0.5) * 28, [w, d] = which(x, z); if (w !== i || d > (k === 'summer' ? 0.6 : 0.88) || way(x, z, i) < 0.7 || plot(x, z, 4.1) || taken.some(([c, e, m]) => Math.hypot(c - x, e - z) < m + 0.7)) continue; taken.push([x, z, 0.7]); list.push({ x, y: hgt(x, z) - 0.05, z, s: 0.75 + rnd() * 0.5, ry: rnd() * 6 }) } if (list.length) many(shape, list, K.LEAF, { vc: true }) })
    // Boulders along the shore and cliffs at the back
    const rl = isles.map(() => []); for (let i = 0; i < 9000; i++) { const x = (rnd() - 0.5) * wide, z = (rnd() - 0.5) * deep, [b, d] = which(x, z); if (Math.abs(d - 1.03) > 0.03 || ends.some((e) => e.some(([c, f]) => Math.hypot(c - x, f - z) < 3)) || noise(x * 0.2 + 7, z * 0.2) < 0.5 || rnd() < 0.55) continue; const s = 0.22 + rnd() ** 2 * 0.95; rl[b].push({ x, y: Math.max(-0.3, hgt(x, z)) + s * 0.2, z, s, ry: rnd() * 6, c: mix(SEASON[isles[b][2]].rock, '#837c72', rnd() * 0.8) }) } rl.forEach((l) => many(rockGeo(5.1, 4), l, K.ROCK))
    isles.forEach(([a, b, k], i) => { for (const [dx, dz, h] of SHAPE[k].cliffs) for (const [ex, ez, s, sy] of [[0, 0, 1, 1], [0.42, 0.15, 0.62, 0.66], [-0.4, 0.2, 0.55, 0.5]]) { const m = mesh(rockGeo(i * 3.7 + s * 9 + dx, 6, 1), SEASON[k].rock, K.ROCK, a + dx + ex * h, 0.9 + h * 0.3 * sy, b + dz + ez * h); m.scale.set(h * 0.42 * s, h * sy * 0.92, h * 0.4 * s); m.rotation.y = i + s * 3 } })
    for (const [a, b, k] of isles) {
      const on = (x, z, f) => f(a + x, hgt(a + x, b + z), b + z)
      if (k === 'spring') { const l = [], C = ['#f59ab6', '#fff6ee', '#f7d154', '#ee6f86', '#c3a1ea']; for (let i = 0; i < 26000; i++) { const f = i % 2, x = f ? 5.6 + (rnd() - 0.5) * 8 : -17.6 + (rnd() - 0.5) * 6, z = f ? 0.6 + (rnd() - 0.5) * 3.4 : 8.2 + (rnd() - 0.5) * 5, w = a + x, v = b + z; if (Math.hypot((x - (f ? 5.6 : -17.6)) / (f ? 4 : 2.6), (z - (f ? 0.6 : 8.2)) / (f ? 1.7 : 2.4)) > 1 || which(w, v)[1] > 0.9 || way(w, v, which(w, v)[0]) < 0.4 || plot(w, v, 3.6)) continue; const u = z / 0.62 + 20, r = Math.floor(u); if (Math.abs(u - r - 0.5) > 0.36) continue; l.push({ x: w, y: hgt(w, v) + 0.36 + rnd() * 0.15, z: v, sx: 0.15, sy: 0.17, sz: 0.15, c: C[r % 5] }) } blooms(l) }
      if (k === 'summer') { on(-3.4, -2.6, (x, y, z) => { parasol(x, y, z, { r: 1.35, h: 2.0 }); towel(x + 1.4, y, z + 0.5, 0.4) }); on(4.4, 5.0, (x, y, z) => { parasol(x, y, z, { r: 1.35, h: 2.0, a: '#2f8f98' }); towel(x - 1.5, y, z + 0.3, 0.1, '#d9503c') }); on(19.6, 5.6, (x, y, z) => parasol(x, y, z, { r: 1.3, h: 1.9, a: '#e9a63a' })) }
      if (k === 'autumn') for (const [x, z] of [[-11.4, 3.4], [12.6, 1.6], [2.2, -1.2]]) on(x, z, (px, py, pz) => { for (const [dx, dz, s] of [[0, 0, 0.42], [0.8, 0.25, 0.32], [0.3, 0.75, 0.36]]) { ball(px + dx, py + s * 0.72, pz + dz, s, '#e8853a', K.CLOTH, [1.12, 0.84, 1.12]); cyl(px + dx, py + s * 1.45, pz + dz, 0.05, 0.07, 0.2, '#6a7a3a', K.WOOD, 8) } })
      if (k === 'winter') { const l = []; for (let i = 0; i < 1500 && l.length < 30; i++) { const x = a + (rnd() - 0.5) * 46, z = b + (rnd() - 0.5) * 40, [w, d] = which(x, z); if (isles[w][2] !== 'winter' || d < 1.1 || d > 1.24 || ends.some((e) => e.some(([c, f]) => Math.hypot(c - x, f - z) < 4)) || l.some((q) => Math.hypot(q.x - x, q.z - z) < q.sx + 1.4)) continue; const s = 0.4 + rnd() * 0.75; l.push({ x, y: 0.05, z, sx: s, sy: 0.3, sz: s * 0.8, ry: rnd() * 6, c: mix('#ffffff', '#cfe6f0', rnd()) }) } many(new T.CylinderGeometry(1, 0.9, 1, 8), l, K.GRASS) }
    }
    boats.forEach(([x, z, ry, s], i) => group(() => sailboat(i ? { hull: '#2f7a78', sail: '#fff6e6', stripe: '#d9503c' } : {}), x, 0, z, ry, s))
    if (hour.v !== 'day') {
      const post = (x, z, k = 0.8) => { const y = Math.max(0.6, hgt(x, z)); cyl(x, y - 0.1, z, 0.07, 0.1, 2.5, '#4b3b32', K.WOOD, 8); lamp(x, y + 2.4, z + 0.5, 6.4, k, [1.75, 0.74, 0.18]); sparks([{ x, y: y + 2.8, z, sx: 0.42, sy: 0.5, sz: 0.42 }], '#ffd987') }
      // One by every plot, on the side with more land, and one at each end of a bridge
      for (const [x, z] of spots) post(which(x + 4.3, z + 2.2)[1] < 0.86 ? x + 4.3 : x - 4.3, z + 2.2)
      ends.forEach((pair, n) => { if (!links[n].stones) for (const [x, z] of pair) if (hgt(x + 1.9, z - 0.6) > 0.5) post(x + 1.9, z - 0.6, 0.6) })
      if (hour.v === 'night') { const l = []; for (let i = 0; i < 9000 && l.length < 130; i++) { const x = (rnd() - 0.5) * wide, z = (rnd() - 0.5) * deep, [b, d] = which(x, z); if (isles[b][2] !== 'spring' || d > 0.95 || plot(x, z, 3.4)) continue; l.push({ x, y: hgt(x, z) + 0.8 + rnd() * 3.4, z, s: 0.10 + rnd() * 0.06 }) } sparks(l, '#dcff7a') }
    }
    { const [x, z] = light; for (const [dx, dz, s] of [[0, 0, 2.3], [1.6, 0.8, 1.2], [-1.7, 0.6, 1.4]]) { const m = mesh(rockGeo(s * 7, 6, 1), '#bfa98a', K.ROCK, x + dx, -0.1, z + dz); m.scale.set(s, 1.0, s * 0.8) } group(lighthouse, x, 0.7, z, 0.1, 0.72) }
  }))
  const at = (x, y, z) => E.project(cam, [x, y, z]), size = (x, z) => { const up = V(0, Math.cos(PITCH), -Math.sin(PITCH)).multiplyScalar(FRAME * HOUSE), a = at(x, LEVEL, z), b = at(x + up.x, LEVEL + up.y, z + up.z); return +(a[1] - b[1]).toFixed(2) }
  const nodes = isles.map(([a, b, season], i) => ({ season, plots: SHAPE[season].plots.map(([x, z]) => [...at(a + x, season === 'summer' ? 1.5 : LEVEL, b + z), size(a + x, b + z)]), centre: at(a, 1, b) }))
  const beacon = at(light[0], 0.7 + 7.95 * 0.72, light[1]), out = light[0] > 0 ? 2.75 : 0.4
  return shot(scene, cam, W, H, { gs: 1.2, hours: { dusk: { uniforms: { glit: V(0.47, 0.15, 0), slant: 0.5 } }, night: { uniforms: { glit: V(0.47, 0.13, 0), slant: 0.5, ray: new T.Vector4(beacon[0] / 100, 1 - beacon[1] / 100, out, tall > 100 ? 0.28 : 0.42), lit: V(0.44, 0.55, 0.84), dim: V(0.16, 0.21, 0.41) } } }, center: [0, 0, 0], extent: Math.max(wide, deep) * 0.62, kuwahara: [1.3, 2.2], comp: PAINT, finish: LINES, nodes, uniforms: { sun: new T.Vector2(1.6, 1.7), lw: 1.9 } })
}
export const atlas = chapter({
  tall: 70, isles: [[-30.4, -17.5, 'spring'], [19, -28, 'summer'], [28, 16, 'autumn'], [-15, 23, 'winter']], islets: [[12.6, 23.4, 2.7, 2], [-44, 9.6, 2.6, 0], [6.4, -4.6, 2.4, 1]],
  links: [{ from: 0, to: 1, line: [[-11.2, -19.4], [-7.4, -16.6], [-3, -18.4], [0.6, -21.6]] }, { from: 1, to: 2, line: [[26.4, -11.4], [24.6, -8.6], [27, -5.4], [25.4, -2]], stones: true }, { from: 2, to: 3, line: [[16, 19.4], [13.2, 23.2], [9.6, 25.8], [5.6, 24.6]] }, { from: 0, to: 3, line: [[-43.4, -1.4], [-45.2, 4], [-43.4, 9.8], [-38.4, 13.6], [-34, 17.4]] }],
  boats: [[-9.6, -1.6, 0.35, 1.05], [47, -8, 2.6, 0.8], [-45.6, 33.6, 0.25, 0.85]], light: [46.6, -37],
})
export const atlasTall = chapter({
  tall: 118, mid: 5, isles: [[-2.6, -64, 'spring'], [2, -22.5, 'summer'], [-1.6, 17.5, 'autumn'], [1.4, 57.5, 'winter']], islets: [[19, -48, 2.4, 0], [-18.4, 35.4, 2.5, 3]],
  links: [{ from: 0, to: 1, line: [[-13.2, -47], [-16.8, -43.4], [-14.4, -39.4], [-11.2, -35.2]] }, { from: 1, to: 2, line: [[8.6, -5.8], [5.4, -4.2], [6.6, -1.4], [2.4, 0.6]], stones: true }, { from: 2, to: 3, line: [[10.6, 35.8], [8, 38.6], [10, 41.4], [7.4, 44]] }],
  boats: [[-18.6, -2.6, 0.35, 0.85], [20.4, 38, 2.7, 0.7]], light: [20.4, -47.8],
})
