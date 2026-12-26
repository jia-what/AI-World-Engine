// Conversations in the open: camp, market street and beach, and three plain places that suit any of them.
import * as T from 'three'
import * as E from './engine.js'
import { K, rnd, reseed, group, mesh, many, box, cyl, ball, plate, cloth, sweep, treeShape, pineShape, plant, shrub, rockGeo, terrace, stoneWall, awning, chair, table, bench, crate, pot, barrel, fence, lantern, ivy, facing, grass, blooms, flags, win, BUSH, GREEN, OLIVE, DEEP } from './kit.js'
import { places } from './places.js'
import { shot, mesh2 } from './world.js'
import { lens } from './inn.js'
import { parts } from './rooms.js'
import { SEA, seaSheet } from './summer.js'
import { palmShape, sailboat, rowboat, parasol, towel, surfboard, planks, flock } from './coast.js'
import { stroke, lathe, facingUs, hoop, bunting, bulbs, bicycle } from './interiors.js'
const { noise, fbm, smooth, mix } = E, V = (x, y, z) => new T.Vector3(x, y, z)
const { papers, trunkcase, vase, stool } = parts
const GOLD = '#d9a441', INK = '#3f3a38', STEEL = '#c9ccc8', CREAM = '#fbf1dc', RED = '#c9503c', TEAL = '#2f7a78', BLUE = '#2c6690', YELLOW = '#e3b04c'
const vary = (c, k = 0.12) => mix(c, rnd() < 0.5 ? '#ffffff' : '#2a1d18', rnd() * k), glows = (m, k = 0.9) => { m.userData.emit = k; return m }
const VIEW = { eye: 1.7, z: 9, D: 13, tall: 8, horizon: 0.5 }

/** Meadow with trees and mountains. `bare(x, z)` tells where nothing grows, `trees` are [x, z, size, kind]. */
function country({ flat, bare = () => false, path, soil = '#d9c08f', trees = [], wood = 150, from = -42, pines = 0, peaks = [[-34, -120, 44, 1], [6, -135, 40, 4], [46, -118, 46, 6]], tufts = 60000, tall = 1 }) {
  const lawn = (x, z) => mix(mix('#6f9c47', '#a2c15c', smooth(0.33, 0.64, noise(x * 0.3, z * 0.3))), '#cdd070', 0.4 * noise(x * 0.09, z * 0.09))
  const all = E.terrain(300, 260, 420, 420, 0, -100, flat, (x, z) => (path?.(x, z) ? mix(soil, '#b99b69', noise(x * 1.6, z * 1.6) * 0.8) : lawn(x, z))); mesh2(all.geometry, '#fff', K.TERRAIN); return [all, () => {
    const tuft = [], dots = []; for (let i = 0; i < 240000 && tuft.length < tufts; i++) { const z = 6 - rnd() ** 1.4 * 60, x = (rnd() - 0.5) * 2 * (5 + (9 - z) * 0.6); if (path?.(x, z) || bare(x, z)) continue; tuft.push({ x, y: flat(x, z), z, ry: 1.2 + (rnd() - 0.5) * 1.8, rx: 0.1 + rnd() * 0.25, sx: 0.09, sy: tall * (0.16 + rnd() * 0.2) * (0.6 + 0.7 * noise(x, z)), sz: 0.3, c: mix(mix('#6f9c47', '#a2c15c', noise(x * 0.5, z * 0.5)), rnd() < 0.5 ? '#c9dc7c' : '#5f9040', 0.1 + rnd() * 0.4) }) } grass(tuft)
    for (let i = 0; i < 12000 && dots.length < 650; i++) { const z = 5 - rnd() * 26, x = (rnd() - 0.5) * 26; if (path?.(x, z) || bare(x, z) || noise(x * 0.6 + 4, z * 0.6) < 0.52) continue; dots.push({ x, y: flat(x, z) + 0.22 + rnd() * 0.1, z, sx: 0.09, sy: 0.055, sz: 0.09, c: ['#ffffff', '#f6c944', '#e86a5a', '#f2a3b8'][i % 4] }) } blooms(dots)
    const kinds = [...[11, 12, 13].map((s, i) => treeShape(s, { pal: [GREEN, OLIVE, DEEP][i], n: 6000, size: 0.4 })), pineShape(31, { n: 5200, size: 0.36 }), pineShape(33, { n: 5200, size: 0.36, pal: ['#3b6b4a', '#5f9558', '#a9c878'] })], by = kinds.map(() => [])
    for (const [x, z, s, k = 0] of trees) by[k].push({ x, y: flat(x, z) - 0.1, z, s, ry: x, c: '#ffffff' })
    for (let i = 0; i < wood; i++) { const z = from - rnd() * 60, x = (rnd() - 0.5) * 2 * (12 - z * 0.55), k = rnd() < pines ? 3 + (i % 2) : i % 3; if (bare(x, z) || path?.(x, z)) continue; by[k].push({ x, y: flat(x, z) - 0.2, z, s: 0.85 + rnd() * 0.5, ry: rnd() * 6, c: '#ffffff' }) }
    kinds.forEach((q, i) => { if (!by[i].length) return; many(q.crown, by[i], K.LEAF, { vc: true }); many(q.trunk, by[i].map((b) => ({ ...b, c: '#755640' })), K.WOOD) })
    for (const [x, z, a, k, wide = 0.46, c = '#b3a68c'] of peaks) { const m = mesh(rockGeo(k * 3.7, 7, 1), c, K.ROCK, x, a * 0.34, z); m.scale.set(a * wide, a, a * 0.42) }
  }]
}
const scenery = (seed, fn, { view = VIEW, extent = 30, ...more } = {}) => (W, H) => {
  const scene = new T.Scene(); reseed(seed); facing.v = [0, 0.5, 1]; const cam = lens(W, H, view)
  fn(scene); const { uniforms, ...rest } = more
  return shot(scene, cam, W, H, { center: [0, 2, -6], extent, kuwahara: [1.5, 5], uniforms: { sun: new T.Vector2(0.84, 0.9), ...uniforms }, nodes: { glow: [] }, ...rest })
}
const post = (x, z, h, c = '#8c6240', y = 0) => cyl(x, y, z, 0.055, 0.075, h, c, K.WOOD, 12)
/** A stall under an awning; `goods` draws what lies on it. */
const stall = (x, z, ry, a, goods, { w = 3.0, wood = '#a5764c', sign } = {}) => group(() => {
  for (const s of [-1, 1]) for (const [q, h] of [[-0.75, 2.75], [0.72, 2.35]]) post(s * (w / 2 - 0.08), q, h); box(0, 0, 0.05, w - 0.1, 0.86, 1.0, mix(wood, '#2a1d18', 0.2)); const n = Math.round(w / 0.25); for (let i = 0; i < n; i++) box(-w / 2 + 0.14 + (i * (w - 0.28)) / (n - 1), 0.04, 0.57, (w - 0.2) / n - 0.012, 0.8, 0.04, vary(wood, 0.16), K.WOOD, 0.01); box(0, 0.86, 0.08, w + 0.14, 0.07, 1.2, '#cfa066')
  awning(0, 2.86, -0.78, w + 0.3, 2.0, a, CREAM, { n: Math.round(w * 2.4), drop: 0.6 }); goods(); if (sign) group(sign, 0, 2.06, 0.98)
}, x, 0, z, ry)
const heap = (x, z, c, r, w = 0.74, d = 0.66) => group((g) => { g.rotation.x = 0.34; box(0, 0, 0, w, 0.16, d, '#b98a5c'); box(0, 0.12, 0, w - 0.08, 0.05, d - 0.08, '#7d5636'); const l = []; for (let k = 0; k < 44; k++) l.push({ x: (rnd() - 0.5) * (w - 0.18), y: 0.19 + rnd() * 0.12, z: (rnd() - 0.5) * (d - 0.16), s: r * (0.9 + rnd() * 0.25), c: mix(c, rnd() < 0.5 ? '#ffffff' : '#5b2f1c', rnd() * 0.22) }); many(new T.SphereGeometry(1, 16, 12), l, K.CLOTH) }, x, 0.97, z)
const paper = (x, y, z, r, c, k = 1.15) => { stroke([[x, y + r * k, z], [x, y + r * k + 0.2, z]], 0.008, INK, K.CLOTH); mesh(sweep([[x, y - r * k, z], [x, y, z], [x, y + r * k, z]], (t) => r * (0.42 + 0.58 * Math.sin(Math.PI * Math.min(0.999, Math.max(0.001, t))) ** 0.6), { seg: 40, steps: 24, disp: (q, t) => 0.035 * Math.abs(Math.sin(t * 22)) }), c, K.CLOTH).userData.emit = 0.45; for (const s of [-1, 1]) cyl(x, y + s * r * k - 0.02, z, r * 0.42, r * 0.42, 0.045, GOLD, K.METAL, 24) }
const cobbles = (scene, ok) => {
  const l = []; for (let z = 7.5; z > -40; z -= 0.5) for (let x = -14; x < 14; x += 0.62) { const a = x + (Math.round(z * 2) % 2) * 0.31 + (rnd() - 0.5) * 0.14, b = z + (rnd() - 0.5) * 0.12; if (ok(a, b)) l.push({ x: a, y: 0.0, z: b, sx: 0.31 + rnd() * 0.05, sy: 0.1, sz: 0.25 + rnd() * 0.04, ry: (rnd() - 0.5) * 0.5, c: vary(mix('#d8c6a0', '#b3a68f', rnd() * 0.8), 0.1) }) }
  many(new T.CylinderGeometry(0.93, 1, 1, 7), l, K.STONE)
}
const flatland = (x, z) => 0.05 * noise(x, z) - 0.08 + smooth(-24, -80, z) * 9 * noise(x * 0.04 + 3, z * 0.04)

export const tent = (x, z, ry, c, s = 1) => group(() => {
  const w = 1.5, h = 1.95, d = 1.7, L = Math.hypot(w, h), a = Math.atan2(h, w); for (const q of [-1, 1]) group((g) => { g.rotation.z = -q * a; for (let i = 0; i < 6; i++) box(q * L / 2, -0.03, -d + 0.283 + i * 0.567, L + 0.06, 0.05, 0.56, i % 3 === 2 ? CREAM : vary(c, 0.04), K.CLOTH, 0.02); box(q * (L - 0.06), -0.02, 0, 0.16, 0.06, d * 2 + 0.08, CREAM, K.CLOTH, 0.02) }, 0, h, 0)
  plate([[-w, 0], [w, 0], [0, h]], 0.04, mix(c, '#ffffff', 0.16), K.CLOTH, 0, 0, d - 0.12); plate([[-0.62, 0], [0.62, 0], [0, h * 0.84]], 0.02, '#4a332c', K.CLOTH, 0, 0, d - 0.07, 0); for (const q of [-1, 1]) plate([[q * 0.62, 0], [q * 1.02, 0.02], [q * 0.5, 0.86], [q * 0.06, h * 0.8]], 0.03, CREAM, K.CLOTH, 0, 0, d - 0.03, 0.01)
  post(0, d + 0.02, h + 0.16); ball(0, h + 0.18, d + 0.02, 0.07, YELLOW, K.WOOD); for (const q of [-1, 1]) { stroke([[0, h, d], [q * 1.7, 0.02, d + 0.9]], 0.012, CREAM, K.CLOTH); cyl(q * 1.7, 0, d + 0.9, 0.03, 0.02, 0.16, '#6a4229') }
}, x, 0, z, ry, s)
export const campfire = () => { for (let i = 0; i < 11; i++) { const a = i * 0.571; const m = mesh(rockGeo(i + 1, 2), vary('#a99f90', 0.14), K.ROCK, Math.cos(a) * 0.55, 0.08, Math.sin(a) * 0.5); m.scale.setScalar(0.17) } for (const a of [0.3, 1.5, 2.7]) { const m = cyl(0, 0, 0, 0.07, 0.07, 0.85, '#6a4229', K.WOOD, 14); m.position.set(0, 0.14, 0); m.rotation.set(Math.PI / 2 - 0.12, 0, a) } for (let i = 0; i < 11; i++) { const x = Math.cos(i * 2.4) * 0.2 * Math.sqrt(i / 11), z = Math.sin(i * 2.4) * 0.16 * Math.sqrt(i / 11), h = 0.7 - Math.hypot(x, z) * 1.8 + rnd() * 0.12; mesh(sweep([[x, 0.1, z], [x + 0.05, 0.1 + h * 0.5, z], [x - 0.02, 0.1 + h, z]], (t) => 0.1 * Math.sin(Math.PI * Math.min(0.97, t * 0.8 + 0.2)), { seg: 10 }), i % 3 ? '#ffb13c' : '#ff7a30', K.CLOTH).userData.emit = 1 }
  for (const s of [-1, 1]) { stroke([[s * 0.85, 0, 0], [s * 0.8, 1.35, 0]], 0.03, '#7a5236'); stroke([[s * 0.8, 1.25, 0], [s * 0.72, 1.45, 0]], 0.022, '#7a5236') } stroke([[-0.95, 1.34, 0], [0.95, 1.34, 0]], 0.026, '#8c6240'); stroke([[0, 1.34, 0], [0, 1.08, 0]], 0.012, INK, K.METAL); lathe([[0.001, 0], [0.17, 0], [0.2, 0.1], [0.13, 0.22], [0.001, 0.25]], INK, K.METAL, 0, 0.78, 0) }
export const outside = {
  /** Camp site: the ranger's hut with its hatch, a board with the map, tents among pines and a fire. */
  camp: scenery(6101, (scene) => {
    const path = (x, z) => Math.abs(x - 1.1 - 0.9 * Math.sin((z - 2) * 0.16)) < 1.25 + 0.25 * noise(z, 3) && z > -30, [ground, grow] = country({ flat: flatland, path, bare: (x, z) => (x < -1.0 && x > -7.2 && z < -1.2 && z > -8) || Math.hypot(x - 4.6, z + 3.6) < 1.1 || Math.hypot(x - 7.2, z + 8.5) < 2.4 || Math.hypot(x - 2.9, z + 15) < 2.3, pines: 0.85, wood: 230, from: -30, peaks: [[-52, -150, 40, 1, 0.9], [26, -160, 46, 3, 0.95], [78, -170, 36, 6, 0.9]], trees: [[-9.4, -7, 0.95, 3], [-8.2, -14, 1.1, 4], [-3.6, -14, 1.05, 3], [11.4, -9, 1.05, 3], [9.2, -17, 1.2, 4], [-1.2, -21, 1.0, 4], [6.0, -23, 1.15, 3], [13.5, -16, 1.2, 4]] }); scene.add(ground)
    scene.add(group(() => {
      grow()
      group(() => {
        // Log walls, a hatch with a counter, a mossy roof
        const LOG = '#a9744a'; box(0, -0.05, -1.5, 4.7, 0.3, 3.4, '#9a8a74', K.STONE); for (let i = 0; i < 10; i++) { const y = 0.36 + i * 0.27; const run = (x0, x1, z) => { const m = cyl(0, 0, 0, 0.15, 0.15, x1 - x0, vary(LOG, 0.16), K.WOOD, 18); m.rotation.z = Math.PI / 2; m.position.set((x0 + x1) / 2, y, z) }; if (y > 1.05 && y < 2.3) { run(-2.45, -1.55, 0); run(1.05, 2.45, 0) } else run(-2.45, 2.45, 0); for (const s of [-1, 1]) { const m = cyl(0, 0, 0, 0.15, 0.15, 3.2, vary(LOG, 0.16), K.WOOD, 18); m.rotation.x = Math.PI / 2; m.position.set(s * 2.2, y + 0.13, -1.5) } }
        glows(box(-0.25, 1.1, -1.0, 2.7, 1.3, 0.06, '#e9b96e', K.PLASTER), 0.35); for (const y of [1.45, 1.9]) box(-0.25, y, -0.85, 2.5, 0.05, 0.28, '#8c5a38'); for (let i = 0; i < 9; i++) box(-1.25 + i * 0.25, i % 2 ? 1.5 : 1.95, -0.84, 0.17, 0.18 + (i % 3) * 0.05, 0.16, [RED, TEAL, YELLOW, CREAM][i % 4], K.PLASTER, 0.01)
        for (const s of [-1, 1]) box(-0.25 + s * 1.34, 1.0, 0.08, 0.14, 1.42, 0.3, '#6a4229'); box(-0.25, 2.36, 0.08, 2.86, 0.14, 0.32, '#6a4229'); box(-0.25, 1.0, 0.3, 3.0, 0.1, 0.72, '#cfa066'); for (const s of [-1, 1]) box(-0.25 + s * 1.2, 0.66, 0.24, 0.1, 0.34, 0.4, '#6a4229')
        group((g) => { g.rotation.x = -0.72; for (let i = 0; i < 9; i++) box(-1.24 + i * 0.31, 0, 0, 0.3, 0.05, 1.05, i % 2 ? '#4f8a62' : CREAM) }, -0.25, 2.5, 0.78)
        // On the counter: the guest book, a bell, a lantern, leaflets
        papers(-0.55, 1.1, 0.34, 0.1); group(() => { box(0, 0, 0, 0.52, 0.05, 0.36, '#8c3a2c', K.CLOTH, 0.01); for (const s of [-1, 1]) { const m = box(s * 0.125, 0.045, 0, 0.24, 0.025, 0.33, '#fdf8ea', K.PLASTER, 0.004); m.rotation.z = s * 0.05 } }, 0.3, 1.1, 0.36, -0.1); parts.bell(-1.05, 1.1, 0.4); lantern(0.86, 1.36, 0.36, 0.72)
        // Roof
        for (const s of [-1, 1]) group((g) => { g.rotation.z = -s * 0.6; for (let r = 0; r < 8; r++) for (let i = 0; i < 9; i++) box(s * (0.2 + r * 0.4), 0.02 - r * 0.004, -3.3 + i * 0.5 + (r % 2) * 0.12, 0.46, 0.07, 0.48, vary(['#5f8a5a', '#7a9a58', '#4f7a52'][(i * 3 + r) % 3], 0.14), K.TILE, 0.02) }, 0, 4.55, 0)
        plate([[-2.45, 0], [2.45, 0], [0, 1.72]], 0.1, '#b9855a', K.WOOD, 0, 2.95, 0.0); for (const s of [-1, 1]) { const m = box(0, 0, 0, 3.3, 0.18, 0.12, '#6a4229'); m.rotation.z = -s * 0.6; m.position.set(s * 1.42, 3.66, 0.72) }
        // Sign: a tent and a fir tree
        group(() => { box(0, -0.4, 0, 1.7, 0.8, 0.1, '#6a4229', K.WOOD, 0.06); box(0, -0.34, 0.03, 1.56, 0.68, 0.1, '#3f6f58', K.WOOD, 0.05); plate([[-0.42, -0.22], [0.34, -0.22], [-0.04, 0.24]], 0.03, CREAM, K.PLASTER, 0, 0, 0.09); plate([[-0.14, -0.22], [0.06, -0.22], [-0.04, 0.08]], 0.03, '#d98a3a', K.PLASTER, 0, 0, 0.12, 0.005); for (let i = 0; i < 3; i++) plate([[-0.17 + i * 0.035, 0], [0.17 - i * 0.035, 0], [0, 0.22]], 0.02, '#a9c878', K.PLASTER, 0.52, -0.2 + i * 0.13, 0.09 + i * 0.012, 0.005); ball(-0.56, 0.16, 0.12, 0.08, YELLOW, K.PLASTER, [1, 1, 0.4]) }, 0, 3.42, 0.16)
        lantern(-2.05, 2.05, 0.42, 1.0); barrel(2.0, 0.75, 0.8); for (let row = 0; row < 3; row++) for (let i = 0; i < 4 - row; i++) facingUs(0.15, 0.85, vary('#c08a58', 0.14), K.WOOD, -2.0 + (i + row / 2) * 0.31, 0.15 + row * 0.27, 0.85, 20)
      }, -4.0, 0, -4.4, 0.3)
      // The board with the map
      group(() => { for (const s of [-1, 1]) post(s * 0.78, 0, 2.2, '#7a5236'); box(0, 0.85, 0.02, 1.76, 1.2, 0.08, '#7a5236'); box(0, 0.93, 0.06, 1.6, 1.04, 0.05, '#f3e6bf', K.PLASTER); plate([[-0.7, 0.08], [0.1, 0.06], [0.7, 0.2], [0.72, 0.9], [-0.1, 0.96], [-0.72, 0.8]], 0.012, '#a9c878', K.PLASTER, 0, 0.93, 0.112, 0); plate([[0.2, 0.5], [0.45, 0.44], [0.62, 0.6], [0.5, 0.78], [0.26, 0.74]], 0.012, '#7fc1cf', K.PLASTER, 0, 0.93, 0.126, 0); stroke([[-0.6, 1.1, 0.14], [-0.3, 1.36, 0.14], [0.0, 1.3, 0.14], [0.12, 1.62, 0.14], [0.5, 1.78, 0.14]], 0.014, RED, K.PLASTER); for (const [x, y] of [[-0.42, 1.6], [-0.2, 1.7], [-0.12, 1.12]]) plate([[-0.09, 0], [0.09, 0], [0, 0.14]], 0.02, [YELLOW, RED, TEAL][Math.round(x * -7) % 3], K.PLASTER, x, y, 0.125, 0); for (const s of [-1, 1]) { const m = box(0, 0, 0, 1.15, 0.07, 0.5, '#4f7a52'); m.rotation.z = -s * 0.32; m.position.set(s * 0.5, 2.24, 0.04) } }, -0.55, 0, -4.7, -0.1)
      // Tents
      tent(7.6, -9.2, -0.5, '#d9663a', 1.1); tent(2.9, -15.5, -0.1, '#e3b04c', 1.1); tent(-0.4, -25, 0.2, '#58a0a8', 1.1)
      // Fire with a kettle, log seats, a rucksack
      group(campfire, 4.6, 0, -3.6)
      for (const [x, z, r] of [[3.0, -2.9, 0.9], [6.3, -3.0, -0.8]]) group(() => { const m = cyl(0, 0, 0, 0.24, 0.24, 1.5, '#9a6a43', K.WOOD, 26); m.rotation.z = Math.PI / 2; m.position.set(0, 0.24, 0); for (const s of [-1, 1]) { const q = cyl(0, 0, 0, 0.2, 0.2, 0.02, '#e0bd86', K.WOOD, 26); q.rotation.z = Math.PI / 2; q.position.set(s * 0.755, 0.24, 0) } }, x, 0, z, r)
      group(() => { box(0, 0, 0, 0.62, 0.78, 0.36, RED, K.CLOTH, 0.14); box(0, 0.12, 0.2, 0.44, 0.34, 0.16, '#e08a54', K.CLOTH, 0.07); box(0, 0.62, 0.02, 0.66, 0.24, 0.42, '#a63f30', K.CLOTH, 0.1); const m = cyl(0, 0, 0, 0.13, 0.13, 0.78, TEAL, K.CLOTH, 24); m.rotation.z = Math.PI / 2; m.position.set(0, 0.98, 0); for (const q of [-0.18, 0.18]) box(q, 0.4, 0.225, 0.04, 0.42, 0.02, CREAM, K.CLOTH, 0.005) }, -1.6, 0, -1.5, 0.35)
      bulbs([-1.7, 3.0, -3.4], [3.6, 3.7, -7.5], 0.6, 11, 0.075); bulbs([3.6, 3.7, -7.5], [9.6, 3.4, -9.2], 0.6, 10, 0.075); post(3.6, -7.5, 3.8, '#7a5236')
      for (const [x, z, s, k] of [[-7.6, -1.6, 1.0, 0], [-6.6, -0.4, 0.8, 2], [8.4, -1.6, 1.0, 1], [9.4, -4.4, 1.1, 3]]) shrub(BUSH[k], x, 0, z, s, x)
    }))
  }),

  /** Market street: stalls on both sides, lanterns and bulbs from roof to roof, the old town behind. */
  bazaar: scenery(6202, (scene) => {
    const stone = (x, z) => Math.abs(x) < 9.5 && z > -24, [ground, grow] = country({ flat: flatland, path: stone, soil: '#c9b48c', trees: [[-12.5, -15, 1.0, 0], [12.8, -16, 1.0, 1]], tufts: 26000, peaks: [] }); scene.add(ground)
    for (const [k, x, z, ry, s] of [['row', -9.6, -15, 0.55, 1], ['house', 9.8, -14.5, -0.6, 1], ['clothes', -7.8, -27, 0.5, 1], ['restaurant', 8.2, -27.5, -0.5, 1], ['row', 0.6, -36, 0, 1.05]]) scene.add(group(() => places[k](), x, 0, z, ry, s))
    scene.add(group(() => {
      grow(); cobbles(scene, stone)
      // Fruit and vegetables on the left, in front
      stall(-4.3, -3.0, 0.62, TEAL, () => { [['#d9402f', 0.085], ['#f0a03c', 0.09], ['#8fb35e', 0.085], ['#8a4a78', 0.07]].forEach(([c, r], i) => heap(-1.2 + i * 0.8, 0.28, c, r)); for (let i = 0; i < 6; i++) { const c = ['#c9402f', '#f0c766', '#8fb35e'][i % 3]; for (let k = 0; k < 6; k++) ball(-1.2 + i * 0.48 + (rnd() - 0.5) * 0.1, 2.0 - k * 0.07, 0.68 + (rnd() - 0.5) * 0.08, 0.05, c, K.CLOTH, [1, 1.5, 1]) } }, { w: 3.4 })
      // Snacks on the right: a grill with skewers and steamers
      stall(4.4, -3.0, -0.62, RED, () => {
        group(() => { box(0, 0, 0, 1.3, 0.22, 0.62, INK, K.METAL, 0.03); glows(box(0, 0.2, 0, 1.18, 0.04, 0.5, '#ff8a3c', K.CLOTH, 0.01), 0.9); for (let i = 0; i < 9; i++) { const x = -0.52 + i * 0.13; const m = cyl(0, 0, 0, 0.01, 0.01, 0.72, '#e8d0a0', K.WOOD, 8); m.rotation.x = Math.PI / 2; m.position.set(x, 0.29, 0.06); for (let k = 0; k < 4; k++) ball(x, 0.3, -0.2 + k * 0.12, 0.052, ['#a8582c', '#d9402f', '#c07a3a', '#8fb35e'][(k + i) % 4], K.CLOTH) } }, -0.7, 0.93, 0.2)
        for (const [x, n] of [[0.4, 3], [0.98, 4]]) { for (let i = 0; i < n; i++) { cyl(x, 0.93 + i * 0.17, 0.12, 0.27, 0.27, 0.15, vary('#dcb679', 0.08), K.WOOD, 34); hoop(0.27, 0.014, '#a87840', K.CLOTH, x, 1.06 + i * 0.17, 0.12).rotation.x = Math.PI / 2 } lathe([[0.27, 0], [0.2, 0.08], [0.001, 0.11]], '#dcb679', K.WOOD, x, 0.93 + n * 0.17, 0.12) } for (let i = 0; i < 4; i++) box(1.42, 0.93, -0.1 + i * 0.14, 0.12, 0.2, 0.1, [RED, YELLOW, '#8fb35e', CREAM][i], K.PLASTER, 0.02)
        for (const [x, c] of [[-1.2, RED], [0, YELLOW], [1.2, RED]]) paper(x, 1.92, 0.72, 0.17, c)
      }, { w: 3.4 })
      // Crafts and flowers farther back
      stall(-3.9, -9.2, 0.35, YELLOW, () => { for (let i = 0; i < 7; i++) { const x = -1.15 + i * 0.38, c = [TEAL, RED, BLUE, '#c98d55', YELLOW, '#8fb35e', '#d98aa0'][i]; lathe([[0.001, 0], [0.09, 0], [0.15, 0.12], [0.08, 0.28], [0.1, 0.34], [0.001, 0.32]], c, K.TILE, x, 0.93, (i % 2) * 0.3) } for (let i = 0; i < 5; i++) mesh(cloth((u, v) => [-1.2 + i * 0.56 + u * 0.42, 2.1 - v * 0.75, 0.66 + 0.03 * Math.sin(u * 12)], 16, 12, (u, v) => (Math.floor(v * 7) % 2 ? CREAM : [RED, TEAL, YELLOW, BLUE, '#d98aa0'][i])), '#fff', K.CLOTH, 0, 0, 0, { vc: true }) })
      stall(4.0, -9.2, -0.35, '#5f8a5a', () => { for (let i = 0; i < 6; i++) { cyl(-1.1 + i * 0.44, 0.93, 0.2 + (i % 2) * 0.16, 0.13, 0.1, 0.24, STEEL, K.METAL, 22); shrub(BUSH[i % 2], -1.1 + i * 0.44, 1.1, 0.2 + (i % 2) * 0.16, 0.3, i) } })
      for (const [x, z, a] of [[-3.4, -14.6, RED], [3.5, -14.8, TEAL]]) stall(x, z, -Math.sign(x) * 0.2, a, () => { [['#f0c74f', 0.085], ['#d9663a', 0.09], ['#8fb35e', 0.085]].forEach(([c, r], i) => heap(-0.8 + i * 0.8, 0.28, c, r)) })
      // Lanterns and bulbs over the street
      for (const [x, z] of [[-2.55, -5.6], [2.6, -5.6], [-2.4, -11.8], [2.4, -11.8]]) { post(x, z, 4.4, '#74492f'); ball(x, 4.46, z, 0.1, GOLD, K.METAL) }
      bulbs([-2.55, 4.3, -5.6], [2.6, 4.3, -5.6], 0.7, 11, 0.08); bulbs([-2.4, 4.3, -11.8], [2.4, 4.3, -11.8], 0.7, 9, 0.08); bulbs([-7.4, 3.9, -3.2], [-2.55, 4.3, -5.6], 0.6, 9, 0.08); bulbs([2.6, 4.3, -5.6], [7.4, 3.9, -3.2], 0.6, 9, 0.08); for (const [x, y, z, c] of [[-1.5, 3.55, -5.6, RED], [0, 3.3, -5.6, YELLOW], [1.5, 3.55, -5.6, RED], [-1.1, 3.6, -11.8, YELLOW], [1.1, 3.6, -11.8, RED]]) paper(x, y - 0.12, z, 0.27, c)
      bunting([-2.4, 4.0, -11.8], [-2.55, 4.0, -5.6], [RED, CREAM, TEAL, YELLOW], 0.5, 10); bunting([2.4, 4.0, -11.8], [2.6, 4.0, -5.6], [YELLOW, TEAL, CREAM, RED], 0.5, 10)
      crate(-2.35, -1.5, 0.6, 0.3, '#e2574c'); crate(-1.75, -2.0, 0.55, -0.2, '#f0a03c'); barrel(2.4, -1.7, 0.85); stool(1.7, -1.1); crate(6.9, -1.0, 0.7, 0.2, '#8fb35e'); pot(-6.6, -0.6, 1.2, 0); lantern(-6.2, 2.3, 0.2, 1.2, 1.8); lantern(6.3, 2.3, 0.2, 1.2, 1.8)
    }))
  }, { uniforms: { lit: V(1.26, 1.08, 0.88), dim: V(0.62, 0.60, 0.74) } }),

  /** Beach: the hire hut with boards and bicycles, the jetty with a boat, a whale far out. */
  beach: scenery(6303, (scene) => {
    const shore = (x) => -9.2 + 1.1 * Math.sin(x * 0.18 + 1) + 0.5 * noise(x * 0.4, 2), hgt = (x, z) => { const d = z - shore(x); return d < 0 ? Math.max(-5, d * 0.16) : Math.min(0.02 + d * 0.035, 0.28) + 0.05 * noise(x * 1.1, z * 1.1) }
    const far = (x, z) => { let y = -5; for (const [a, b, r, h] of [[-46, -150, 20, 9], [58, -170, 26, 8]]) { const q = Math.hypot((x - a) / r, (z - b) / (r * 0.6)); if (q < 1.3) y = Math.max(y, -5 + (5 + h) * smooth(1.25, 0.3, q)) } return y }
    scene.add(E.terrain(420, 260, 520, 480, 0, -110, (x, z) => (z < -60 ? far(x, z) : hgt(x, z)), (x, z, y) => (y > 1.4 ? mix('#7fb14c', '#a8ca5c', noise(x * 0.3, z * 0.3)) : mix(mix('#f6e3b4', '#ebd09a', noise(x * 0.5, z * 0.5)), '#cda972', smooth(0.09, 0.0, y)))))
    const blue = { shallow: '#a9ead6', mid: '#43bcc9', deep: '#2b84b4' }; scene.add(seaSheet(130, 60, 520, 260, 0, -36, hgt, blue), seaSheet(700, 260, 420, 220, 0, -190, far, blue))
    scene.add(group(() => {
      const G = 0.24
      // Hire hut: a counter under a palm roof
      group(() => {
        box(0, 0, -0.9, 4.4, 0.2, 2.8, '#b98a5c'); for (const x of [-2.0, 2.0]) for (const [z, h] of [[-2.1, 2.9], [0.32, 2.75]]) post(x, z, h, '#8c6240', 0.1); for (let i = 0; i < 14; i++) box(-1.95 + i * 0.3, 0.2, -2.1, 0.28, 2.6, 0.08, vary('#7fb8b4', 0.12)); box(0, 0.2, 0.2, 3.9, 0.86, 0.6, '#8c6240'); for (let i = 0; i < 13; i++) box(-1.8 + i * 0.3, 0.24, 0.52, 0.28, 0.8, 0.05, i % 2 ? '#fbf1dc' : '#e08a54'); box(0, 1.06, 0.24, 4.2, 0.09, 0.86, '#dcae74')
        for (const y of [1.5, 2.05]) box(0.2, y, -1.9, 3.2, 0.06, 0.36, '#c99a62'); for (let i = 0; i < 8; i++) { const c = [RED, YELLOW, BLUE, CREAM][i % 4]; hoop(0.15, 0.055, c, K.CLOTH, -1.15 + i * 0.4, i % 2 ? 1.76 : 2.31, -1.82) }
        // Thatch of palm leaves
        for (const [r, y, d] of [[0, 3.55, 0.7], [1, 3.15, 1.35], [2, 2.72, 2.0]]) { const l = []; for (let i = 0; i < 90 + r * 40; i++) { const u = rnd(), side = i % 4; const w = 1.35 + r * 0.62, q = side < 2 ? [(u - 0.5) * 2 * w, (side ? 1 : -1) * d * 0.98] : [(side === 2 ? 1 : -1) * w, (u - 0.5) * 2 * d * 0.98]; l.push({ x: q[0], y: y + rnd() * 0.14, z: q[1] - 0.85, sx: 0.12, sy: 0.92, sz: 0.05, rx: side < 2 ? (side ? -0.75 : 0.75) : 0, rz: side >= 2 ? (side === 2 ? 0.75 : -0.75) : (rnd() - 0.5) * 0.2, c: vary(mix('#d9b765', '#b98f45', rnd()), 0.12) }) } many(new T.BoxGeometry(1, 1, 1), l, K.WOOD); box(0, y - 0.1, -0.85, (1.3 + r * 0.6) * 2, 0.5, d * 1.8, '#a9803e') } ball(0, 4.0, -0.85, 0.2, '#b98f45', K.WOOD, [3.2, 0.8, 0.9])
        // Sign with a wave and a board; the hire clock; sun cream and shells on the counter
        group(() => { box(0, -0.32, 0, 2.3, 0.64, 0.1, '#7a5236', K.WOOD, 0.08); box(0, -0.26, 0.03, 2.16, 0.52, 0.1, '#fbf1dc', K.WOOD, 0.06); stroke(Array.from({ length: 15 }, (_, i) => [-0.9 + i * 0.075, -0.1 + 0.07 * Math.sin(i * 1.5), 0.1]), 0.03, '#43a5b8', K.PLASTER); group((g) => { g.rotation.z = -1.1; const s = new T.Shape(); s.absellipse(0, 0, 0.1, 0.34, 0, 6.283); plate(s, 0.03, RED, K.PLASTER) }, 0.5, 0.0, 0.1); ball(0.9, 0.08, 0.12, 0.09, YELLOW, K.PLASTER, [1, 1, 0.4]) }, 0, 3.42, 1.02, 0, 1.15)
        parts.till(-1.35, 1.15, 0.2, TEAL); for (const [x, c] of [[0.2, YELLOW], [0.36, '#fbf6ea'], [0.52, '#e08a54']]) { cyl(x, 1.15, 0.2, 0.055, 0.055, 0.2, c, K.PLASTER, 18); cyl(x, 1.35, 0.2, 0.03, 0.03, 0.05, BLUE, K.PLASTER, 14) } vase(1.35, 1.15, 0.2, RED, 0.9); papers(0.95, 1.15, 0.3, 0.2)
        lantern(-2.05, 2.3, 0.62, 0.8); lantern(2.05, 2.3, 0.62, 0.8)
      }, -3.5, G - 0.1, -4.6, 0.28)
      // Rack of boards and two bicycles
      group(() => { for (const x of [-1.25, 1.25]) { post(x, 0, 1.7); post(x, -0.7, 1.5) } for (const y of [0.55, 1.45]) box(0, y, 0.06, 2.8, 0.09, 0.1, '#c99a62'); [['#f3c25a', RED], ['#fdf4e0', TEAL], ['#ee7f63', CREAM], ['#58a9c4', YELLOW]].forEach(([a, b], i) => surfboard(-0.95 + i * 0.63, 0.1, 0.3, (i - 1.5) * 0.05, a, b)) }, 1.35, G - 0.05, -6.1, -0.06)
      bicycle(4.35, G - 0.04, -3.6, -0.18, RED, 1.35); bicycle(5.7, G - 0.04, -4.7, -0.12, '#58a9c4', 1.35); bicycle(-0.35, G - 0.04, -2.7, 0.12, YELLOW, 1.35)
      parasol(8.7, G, -5.6, { r: 1.7, h: 2.6 }); towel(8.0, G, -4.2, -0.35, YELLOW); parasol(-8.6, G, -3.2, { r: 1.6, h: 2.5, a: TEAL, tilt: 0.12 }); towel(-3.0, G + 0.02, -0.2, 1.2, '#58a9c4', CREAM)
      group(() => { const s = [RED, CREAM, YELLOW, CREAM, BLUE, CREAM]; mesh(cloth((u, v) => { const a = u * 6.2832, b = v * Math.PI; return [0.3 * Math.sin(b) * Math.cos(a), 0.3 + 0.3 * Math.cos(b), 0.3 * Math.sin(b) * Math.sin(a)] }, 60, 24, (u) => s[Math.floor(u * 6) % 6]), '#fff', K.CLOTH, 0, 0, 0, { vc: true }).rotation.z = 0.5 }, 3.5, G, -0.6)
      // Sand castle, a line of footprints, shells and pebbles
      group(() => { const c = '#e6c583'; for (const [x, z, h, q] of [[-0.42, 0, 0.42, 0.17], [0.42, 0, 0.42, 0.17], [0, -0.1, 0.66, 0.2], [0, 0.3, 0.3, 0.14]]) { cyl(x, 0, z, q * 0.92, q * 1.08, h, c, K.CLOTH, 26); for (let i = 0; i < 6; i++) box(x + Math.cos(i * 1.05) * q * 0.78, h, z + Math.sin(i * 1.05) * q * 0.78, 0.07, 0.08, 0.07, c, K.CLOTH, 0.01) } box(0, 0, 0.02, 0.9, 0.24, 0.24, c, K.CLOTH, 0.02); cyl(0, 0.66, -0.1, 0.012, 0.012, 0.4, '#8c6240'); plate([[0, 0], [0.26, 0.08], [0, 0.17]], 0.012, RED, K.CLOTH, 0, 0.88, -0.1, 0) }, 0.2, G, 1.5, 0.2, 1.1)
      { const l = []; for (let i = 0; i < 15; i++) { const t = i / 14, x = 6.2 - 4.4 * t + 0.6 * Math.sin(t * 4), z = 4.6 - 6.4 * t; l.push({ x: x + (i % 2 ? 0.16 : -0.16), y: hgt(x, z) + 0.004, z, sx: 0.1, sy: 0.014, sz: 0.2, ry: 0.6, c: '#cfa968' }) } many(new T.SphereGeometry(1, 18, 10), l, K.CLOTH); const p = []; for (let i = 0; i < 70; i++) { const x = (rnd() - 0.5) * 17, z = 5.5 - rnd() * 8; p.push({ x, y: hgt(x, z) + 0.01, z, sx: 0.05 + rnd() * 0.06, sy: 0.03, sz: 0.05 + rnd() * 0.04, ry: rnd() * 6, c: ['#fbf1dc', '#f3b8a4', '#c9ad84', '#e9d3a4'][i % 4] }) } many(new T.SphereGeometry(1, 12, 8), p, K.PLASTER) }
      group(() => { cyl(0, 0, 0, 0.17, 0.13, 0.28, RED, K.PLASTER, 26); hoop(0.17, 0.012, CREAM, K.METAL, 0, 0.3, 0, 3.14); stroke([[0.3, 0.02, 0.1], [0.5, 0.05, 0.3]], 0.02, YELLOW, K.PLASTER); box(0.56, 0.03, 0.36, 0.14, 0.03, 0.16, YELLOW, K.PLASTER, 0.01) }, 1.35, G, 1.3)
      // Jetty with a boat, sails and a whale
      const at = (t) => [6.6 + 2.6 * t, 0.62, -9.5 - 15 * t]; planks(at, 15.2, { wide: 2.2, deep: 2.2, rail: 0.9, every: 2.4 }); group(() => sailboat(), 16.5, 0.1, -32, 0.3, 1.1); group(() => sailboat({ hull: TEAL, sail: '#fff6e6', stripe: RED }), -22, 0, -60, 2.8, 1.5); group(() => sailboat({ hull: '#fdf4e0', band: BLUE, sail: '#f3c25a', stripe: '#fdf4e0' }), -1.6, 0, -70, 0.4, 1.4); group(() => rowboat(), -9.4, 0.12, -8.2, 0.5, 1.3)
      group(() => { const c = '#3f6f96', b = mix(c, '#ffffff', 0.12); mesh(cloth((u, v) => { const a = u * Math.PI, w = Math.sin(a) ** 0.7; return [-3.2 + 6.4 * u, 1.5 * w * Math.sin(v * Math.PI), 1.5 * w * Math.cos(v * Math.PI)] }, 50, 24, (u, v) => (Math.floor(v * 18) % 5 ? c : b)), '#fff', K.CLOTH, 0, 0, 0, { vc: true }); mesh(sweep([[3.4, -0.6, 0], [4.4, 0.8, 0], [5.0, 2.2, 0]], (t) => [0.75 * (1 - 0.72 * t), 0.5 * (1 - 0.7 * t)], { seg: 24 }), c, K.CLOTH); for (const s of [-1, 1]) mesh(sweep([[5.0, 2.1, 0], [5.0 + s * 0.8, 2.75, 0], [5.0 + s * 1.7, 2.7, 0]], (t) => [0.46 * Math.sin(Math.PI * Math.min(0.97, 0.25 + t * 0.75)), 0.14], { seg: 20, ref: [0, 0, 1] }), c, K.CLOTH); ball(-2.2, 0.55, 1.05, 0.1, INK, K.PLASTER); for (let i = 0; i < 9; i++) { const a = (i / 8 - 0.5) * 1.9; stroke([[-1.4, 1.4, 0], [-1.4 + Math.sin(a) * 0.7, 3.2 + Math.cos(a) * 0.5, 0], [-1.4 + Math.sin(a) * 1.6, 2.7 + Math.cos(a) * 0.4, 0]], 0.075, '#e6f6fa', K.PLASTER) } }, 15.5, -0.15, -60, 0.1, 1.35)
      flock(-14, 20, -70, 5, 1.5)
      // Palms, dune grass, shells
      const P = [1, 2, 3].map((s) => palmShape(s * 13, { h: 7 + (s % 3) * 0.8, lean: 1.2 })); for (const [x, z, k, s] of [[-9.2, -7.4, 0, 1.0], [-7.4, -8.6, 1, 0.92], [10.6, -5.6, 2, 0.95], [-12.5, -5, 1, 1.1]]) { const q = P[k]; const m = mesh(q.crown, '#fff', K.LEAF, x, G, z, { vc: true }); m.scale.setScalar(s); m.rotation.y = x; const t = mesh(q.trunk, '#a98561', K.WOOD, x, G, z); t.scale.setScalar(s); t.rotation.y = x }
      const tuft = []; for (let i = 0; i < 60000 && tuft.length < 5200; i++) { const x = (rnd() - 0.5) * 30, z = 5 - rnd() * 13; if (noise(x * 0.35 + 9, z * 0.35) < 0.66 || Math.abs(x) < 5.4 || z < shore(x) + 1.4) continue; tuft.push({ x, y: G - 0.04, z, ry: rnd() * 3, rx: 0.1 + rnd() * 0.3, sx: 0.07, sy: 0.35 + rnd() * 0.4, sz: 0.3, c: mix('#9fb95a', '#d9d08a', rnd()) }) } grass(tuft)
    }))
  }, { comp: SEA, uniforms: { sun: new T.Vector2(0.3, 0.9), hazeA: V(0.70, 0.87, 0.94), hazeB: V(1.0, 0.94, 0.80), lit: V(1.22, 1.13, 0.94), dim: V(0.58, 0.67, 0.80) } }),

  // ---- plain places outdoors, for scenarios without a picture of their own
  /** Back garden: a table under a parasol on the terrace, vines, a string of bulbs and flower beds. */
  yard: scenery(6404, (scene) => {
    const paved = (x, z) => Math.hypot(x / 6.4, (z + 3.4) / 4.6) < 1 || (Math.abs(x) < 1.2 && z > -3), [ground, grow] = country({ flat: flatland, bare: paved, trees: [[-9.4, -12, 1.0, 0], [9.6, -13, 1.05, 1], [4.4, -17, 0.95, 2], [-3.4, -19, 1.0, 1]], from: -26, peaks: [[-60, -190, 26, 2, 2.6, '#8fb79a'], [34, -200, 30, 5, 2.8, '#9cbf9c']] }); scene.add(ground)
    scene.add(group(() => {
      grow(); const f = []; for (let z = -7.6; z < 6.5; z += 0.62) for (let x = -6.6; x < 6.6; x += 0.86) { const a = x + (rnd() - 0.5) * 0.14 + (Math.round(z / 0.62) % 2) * 0.4, b = z + (rnd() - 0.5) * 0.1; if (paved(a, b)) f.push([a, b, 0.8 + rnd() * 0.12, 0.57]) } flags(f)
      // House wall with an open door on the left
      group(() => { box(0, 0, -0.4, 5.6, 4.6, 0.7, '#f0dcb0', K.PLASTER); stoneWall(-2.8, 2.8, 0, 0.7, 0.0, '#b7a88c', 0.36, 0.12); box(0.9, 0, 0.0, 1.5, 2.5, 0.16, '#8c5a38'); for (const s of [-1, 1]) { box(0.9 + s * 0.32, 0.05, 0.06, 0.62, 2.36, 0.08, TEAL); for (let i = 0; i < 3; i++) glows(box(0.9 + s * 0.32, 0.95 + i * 0.46, 0.09, 0.44, 0.4, 0.05, '#f6dc9c', K.GLASS, 0.01), 0.4); box(0.9 + s * 0.32, 0.2, 0.09, 0.44, 0.6, 0.05, mix(TEAL, '#ffffff', 0.14)); ball(0.9 + s * 0.07, 1.02, 0.16, 0.035, GOLD, K.METAL) } win(-1.35, 1.25, 0.0, 1.2, 1.3, { shut: '#3f7d78', flowers: true }); ivy(-2.8, 2.8, 2.7, 4.6, 0.0, 700, GREEN, 1.25); ivy(1.8, 2.8, 0.3, 4.2, 0.0, 420, GREEN, 1.3); awning(0.9, 3.05, 0.05, 2.0, 0.9, RED, CREAM, { n: 6, drop: 0.34 }) }, -6.2, 0, -5.4, 0.72)
      // Table and chairs under the parasol, lemonade on it
      group(() => { cyl(0, 0.7, 0, 1.12, 1.12, 0.07, '#d9a86c', K.WOOD, 60); lathe([[0.001, 0], [0.4, 0], [0.36, 0.06], [0.08, 0.12], [0.07, 0.7]], '#6a4229', K.WOOD); cyl(0, 0.7, 0, 0.035, 0.035, 2.5, '#e8dcc0', K.WOOD, 12); const n = 10; mesh(cloth((u, v) => { const a = u * 6.2832, e = Math.abs(Math.sin(u * n * Math.PI)), R = 2.15 * v; return [Math.cos(a) * R * (1 - 0.05 * e * v), 3.3 - 0.8 * v ** 1.6 - (v > 0.92 ? (v - 0.92) * 3 * e : 0), Math.sin(a) * R * (1 - 0.05 * e * v)] }, 160, 18, (u) => (Math.floor(u * n) % 2 ? CREAM : '#e08a54')), '#fff', K.CLOTH, 0, 0, 0, { vc: true }); ball(0, 3.36, 0, 0.09, GOLD, K.METAL)
        group(() => { lathe([[0.001, 0], [0.12, 0], [0.15, 0.1], [0.11, 0.3], [0.13, 0.36], [0.001, 0.34]], '#f6df8a', K.METAL); stroke([[0.13, 0.28, 0], [0.24, 0.24, 0], [0.22, 0.1, 0], [0.14, 0.08, 0]], 0.016, '#dfe9e4', K.METAL) }, 0.4, 0.77, 0.3); for (const [a, r] of [[0.6, 0.78], [2.1, 0.8], [3.8, 0.78], [5.3, 0.78]]) { cyl(Math.cos(a) * r, 0.77, Math.sin(a) * r, 0.055, 0.045, 0.16, '#f6df8a', K.METAL, 18) } group(() => { cyl(0, 0, 0, 0.26, 0.2, 0.03, CREAM, K.PLASTER, 34); for (let i = 0; i < 6; i++) ball(Math.cos(i * 1.05) * 0.13, 0.07, Math.sin(i * 1.05) * 0.13, 0.07, vary('#d0924c', 0.12), K.CLOTH, [1, 0.6, 1]) }, -0.35, 0.77, 0.32) }, 0.7, 0.08, -3.4, 0, 1.12)
      for (const [x, z, r] of [[-0.95, -3.0, 1.45], [2.4, -3.1, -1.5], [0.0, -4.9, 0.2], [1.75, -4.75, -0.3]]) group(() => chair(0, 0, 0, ['#3f7d78', '#c9503c', '#3f7d78', '#c9503c'][Math.round(Math.abs(x)) % 4]), x, 0.08, z, r, 1.25)
      // Pergola of bulbs, flower beds, fence, a bench swing for two
      for (const [x, z] of [[-3.4, -6.9], [4.9, -6.9], [6.2, -1.6]]) { post(x, z, 3.7, '#7a5236'); ball(x, 3.76, z, 0.1, GOLD, K.METAL) } bulbs([-3.4, 3.6, -6.9], [4.9, 3.6, -6.9], 0.7, 15, 0.075); bulbs([4.9, 3.6, -6.9], [6.2, 3.6, -1.6], 0.5, 9, 0.075); bulbs([-4.6, 4.0, -3.2], [4.9, 3.6, -6.9], 0.7, 15, 0.075)
      fence([[-3.2, -8.6], [2.0, -8.9], [9.6, -7.2]], '#fbf4e4'); for (const [x, z, s, k] of [[-2.6, -8.0, 1.15, 0], [-0.9, -8.2, 1.0, 1], [0.8, -8.3, 1.2, 0], [2.6, -8.2, 1.1, 1], [4.3, -7.8, 1.25, 0], [6.4, -7.0, 1.3, 1], [8.0, -5.4, 1.2, 0]]) shrub(BUSH[k], x, 0, z, s, x); bench(5.9, -4.1, -0.95)
      for (const [x, z, s, k] of [[-3.7, -2.7, 1.15, 0], [-3.1, -1.7, 0.95, 1], [-4.9, -0.7, 1.3, 1], [4.4, -0.7, 1.2, 0], [5.1, -1.5, 0.95, 1]]) pot(x, z, s, k); group(() => { cyl(0, 0, 0, 0.2, 0.17, 0.32, TEAL, K.METAL, 28); stroke([[0.18, 0.1, 0], [0.4, 0.26, 0], [0.5, 0.42, 0]], 0.03, TEAL, K.METAL); stroke([[-0.16, 0.28, 0], [-0.34, 0.34, 0], [-0.3, 0.08, 0], [-0.18, 0.06, 0]], 0.02, TEAL, K.METAL) }, -2.4, 0.08, -1.3)
    }))
  }),

  /** Park: a path along the lake, benches, a small bridge and ducks. */
  park: scenery(6505, (scene) => {
    const LAKE = [3.6, -12.5, 10.5, 5.2], lk = (x, z) => Math.hypot((x - LAKE[0]) / LAKE[2], (z - LAKE[1]) / LAKE[3]) + (noise(x * 0.22, z * 0.22) - 0.5) * 0.3
    const flat = (x, z) => { const y = flatland(x, z), l = smooth(0.86, 1.1, lk(x, z)); return y * l - 0.95 * (1 - l) }, way = (x) => -3.2 - 0.9 * Math.sin(x * 0.22 + 0.6), path = (x, z) => Math.abs(z - way(x)) < 1.05 + 0.2 * noise(x, 3) || (Math.abs(x + 1.0 - (z + 3) * 0.1) < 1.0 && z > -4)
    const [ground, grow] = country({ flat, path, bare: (x, z) => lk(x, z) < 1.06, from: -30, trees: [[-8.4, -7.4, 1.05, 0], [-10.6, -15, 1.1, 1], [10.8, -6.2, 1.05, 2], [-5.6, -21, 1.05, 2], [15.5, -17, 1.1, 0], [2, -23, 0.95, 1], [8.4, -23, 1.05, 0]], peaks: [[-30, -180, 30, 4, 2.4, '#94b7a4'], [50, -170, 24, 7, 2.2, '#a4c49a']] }); scene.add(ground)
    const water = mesh2(new T.PlaneGeometry(40, 24), '#5f9fb5', K.WATER); water.rotation.x = -Math.PI / 2; water.position.set(LAKE[0], -0.32, LAKE[1]); scene.add(water)
    scene.add(group(() => {
      grow()
      group(() => { bench(0, 0, 0) }, 3.4, 0, -5.3, 0, 1.35); group(() => { bench(0, 0, 0) }, -4.1, 0, -5.1, 0.25, 1.35); for (const [x, z] of [[-1.5, -5.4], [5.4, -5.3], [-7.6, -4.4]]) lantern(x, 2.75, z, 1.25, 2.2); group(() => { cyl(0, 0, 0, 0.24, 0.2, 0.72, '#3f6a58', K.METAL, 26); hoop(0.25, 0.03, '#2b4a42', K.METAL, 0, 0.72, 0).rotation.x = Math.PI / 2 }, 4.5, 0, -5.2)
      // Arched bridge over the narrow end of the lake
      group(() => { const at = (t) => [(t - 0.5) * 7, 0.3 + 1.0 * Math.sin(t * Math.PI), 0]; planks(at, 7.6, { wide: 1.7, deep: 0, rail: 0, c: '#c98d55' }); for (const s of [-1, 1]) { stroke(Array.from({ length: 11 }, (_, i) => { const [x, y] = at(i / 10); return [x, y + 0.92, s * 0.85] }), 0.055, '#a63f30'); stroke(Array.from({ length: 11 }, (_, i) => { const [x, y] = at(i / 10); return [x, y - 0.1, s * 0.85] }), 0.1, '#8c5a38'); for (let i = 0; i <= 8; i++) { const [x, y] = at(i / 8); box(x, y - 0.1, s * 0.85, 0.09, 1.02, 0.09, '#a63f30') } } }, -5.4, -0.1, -12.2, 0.12)
      // Ducks, reeds, lilies
      const duck = (x, z, ry, s = 1, c = '#fbf6ea') => group(() => { ball(0, 0.12, 0, 0.26, c, K.CLOTH, [1.3, 0.72, 0.9]); ball(0.27, 0.36, 0, 0.13, c, K.CLOTH); mesh(sweep([[0.18, 0.18, 0], [0.24, 0.3, 0], [0.27, 0.36, 0]], () => 0.085, { seg: 14 }), c, K.CLOTH); const b = mesh(new T.ConeGeometry(0.05, 0.16, 14), '#e8963a', K.PLASTER, 0.42, 0.34, 0); b.rotation.z = -Math.PI / 2; ball(0.32, 0.4, 0.1, 0.02, INK, K.PLASTER); const t = mesh(new T.ConeGeometry(0.1, 0.24, 14), c, K.CLOTH, -0.36, 0.2, 0); t.rotation.z = 0.9 }, x, -0.34, z, ry, s)
      duck(-0.5, -9.3, 0.3, 1.25); duck(0.6, -9.7, 0.2, 0.85, '#f2d06a'); duck(1.4, -9.4, 0.4, 0.85, '#f2d06a'); duck(8.4, -11.5, 2.8, 1.25, '#b98a5c'); for (let i = 0; i < 13; i++) { const x = -1.5 + rnd() * 11, z = -8.6 - rnd() * 6; if (lk(x, z) > 0.82) continue; cyl(x, -0.32, z, 0.24, 0.24, 0.02, vary('#6fa255', 0.14), K.CLOTH, 20); if (i % 3 === 0) for (let k = 0; k < 6; k++) { const m = ball(x + Math.cos(k * 1.05) * 0.07, -0.24, z + Math.sin(k * 1.05) * 0.07, 0.06, '#f6b8c8', K.CLOTH, [0.7, 1.3, 0.7]); void m } }
      const reed = []; for (let i = 0; i < 5000 && reed.length < 420; i++) { const x = -8 + rnd() * 23, z = -19 + rnd() * 13, q = lk(x, z); if (q < 0.9 || q > 1.04 || noise(x * 0.5, z * 0.5) < 0.52 || (x > -2.5 && x < 6 && z > -11)) continue; reed.push({ x, y: -0.35, z, ry: rnd() * 3, rx: 0.08, sx: 0.07, sy: 0.9 + rnd() * 0.6, sz: 0.3, c: mix('#6f9a48', '#b9c86a', rnd()) }) } grass(reed)
      // A kite over the meadow, a picnic
      group(() => { plate([[0, -0.7], [0.45, 0], [0, 0.45], [-0.45, 0]], 0.02, RED, K.CLOTH); plate([[0, -0.7], [0.45, 0], [0, 0.45]], 0.02, YELLOW, K.CLOTH, 0, 0, 0.03, 0); stroke([[0, -0.7, 0], [0.3, -1.2, 0], [0.1, -1.7, 0], [0.5, -2.2, 0]], 0.02, CREAM, K.CLOTH) }, -3.6, 5.4, -14, -0.2, 1.1).rotation.z = 0.35
      for (const [x, z, s, k] of [[-6.4, -1.0, 1.1, 0], [6.6, -1.0, 1.1, 1], [8.8, -3.4, 1.2, 0], [-9.2, -2.6, 1.1, 2]]) shrub(BUSH[k], x, 0, z, s, x)
    }))
  }),

  /** Mountain path: a way-post, a rail along the slope and the valley with a village below. */
  trail: scenery(6606, (scene) => {
    const path = (x, z) => Math.abs(x + 0.6 - 1.9 * Math.sin((z - 1) * 0.17)) < 1.15 + 0.3 * noise(z, 3) && z > -17
    const flat = (x, z) => 0.1 * noise(x * 0.8, z * 0.8) - 0.08 + 1.7 * smooth(-3.2, -10, x) * smooth(-30, -8, z) + (z < -14 ? -4.6 * smooth(-14, -34, z) : 0) - 5 * smooth(5.5, 15, x) * smooth(3, -8, z) + smooth(-84, -170, z) * 16 * fbm(x * 0.02 + 3, z * 0.02) + smooth(26, 80, Math.abs(x)) * smooth(-30, -70, z) * 12
    const [ground, grow] = country({ flat, path, bare: (x, z) => z < -30 && z > -84 && Math.abs(x - 6 + (z + 30) * 0.08) < 17, pines: 0.6, wood: 330, from: -34, tall: 1.15, trees: [[-8.8, -8.5, 1.0, 3], [-11, -14, 1.15, 4], [-6.6, -15.5, 0.95, 3], [10.2, -10.5, 1.0, 4], [13, -17, 1.1, 3]], peaks: [[-78, -210, 44, 1, 1.0], [-28, -250, 52, 4, 1.05], [30, -240, 42, 6, 1.1], [84, -220, 54, 2, 0.95]] }); scene.add(ground)
    for (const [k, x, z, ry] of [['house', 5, -50, -0.3], ['mill', 15, -60, -0.4], ['thatch', -3, -60, 0.3], ['house', 12, -46, -0.5], ['row', 5, -70, 0]]) scene.add(group(() => places[k](), x, flat(x, z) - 0.2, z, ry, 0.85))
    scene.add(group(() => {
      grow()
      // Way-post with yellow arrows and a painted mark
      group(() => { for (let i = 0; i < 9; i++) { const m = mesh(rockGeo(i + 2, 2), vary('#a99f90', 0.14), K.ROCK, Math.cos(i * 0.7) * 0.34, 0.1, Math.sin(i * 0.7) * 0.3); m.scale.setScalar(0.19) } cyl(0, 0, 0, 0.085, 0.11, 3.2, '#7a5236'); ball(0, 3.3, 0, 0.12, GOLD, K.METAL); for (const [y, q, c, ry, l] of [[2.7, 1, YELLOW, 0.12, 1.5], [2.24, -1, YELLOW, -0.16, 1.4], [1.78, 1, CREAM, 0.2, 1.25]]) group(() => { plate([[-0.2, -0.17], [l - 0.24, -0.17], [l, 0], [l - 0.24, 0.17], [-0.2, 0.17]].map(([x, yy]) => [x * q, yy]), 0.06, c, K.WOOD, 0, 0, 0.1); for (let i = 0; i < 3; i++) box(q * (0.24 + i * 0.27), -0.035, 0.18, 0.18, 0.05, 0.02, '#6a4229', K.PLASTER, 0.006) }, 0, y, 0, ry); box(0, 1.15, 0.1, 0.17, 0.24, 0.02, CREAM, K.PLASTER, 0.004); box(0, 1.22, 0.115, 0.17, 0.1, 0.02, RED, K.PLASTER, 0.004) }, 2.5, flat(2.5, -4.6), -4.6, -0.1, 1.05)
      // Rustic rail on the valley side
      const R = [[4.2, 0.4], [4.8, -2.6], [4.7, -5.8], [3.9, -9], [2.9, -12.2]]; R.forEach(([x, z], i) => { const y = flat(x, z); post(x, z, 1.15, '#8c6240', y - 0.1); if (i) { const [a, b] = R[i - 1], y0 = flat(a, b); for (const h of [0.5, 0.92]) stroke([[a, y0 + h, b], [(a + x) / 2, (y0 + y) / 2 + h - 0.03, (b + z) / 2], [x, y + h, z]], 0.05, '#a5764c') } })
      // Resting place: bench, rucksack with a hat, stick and boots; rocks by the way
      group(() => bench(0, 0, 0), -3.5, flat(-3.5, -4.6), -4.6, 0.55, 1.3)
      group(() => { box(0, 0, 0, 0.6, 0.76, 0.36, TEAL, K.CLOTH, 0.14); box(0, 0.12, 0.2, 0.42, 0.32, 0.16, '#58a0a8', K.CLOTH, 0.07); box(0, 0.6, 0.02, 0.64, 0.24, 0.42, '#235d5b', K.CLOTH, 0.1); const m = cyl(0, 0, 0, 0.13, 0.13, 0.76, '#e08a54', K.CLOTH, 24); m.rotation.z = Math.PI / 2; m.position.set(0, 0.96, 0); for (const q of [-0.17, 0.17]) box(q, 0.4, 0.225, 0.04, 0.4, 0.02, CREAM, K.CLOTH, 0.005); stroke([[0.45, 0, 0.1], [0.36, 1.35, -0.12]], 0.025, '#a5764c'); stroke([[-0.5, 0.06, 0.25], [-0.5, 0.06, 0.02], [-0.5, 0.3, 0.0]], 0.075, '#8c4f30', K.CLOTH); stroke([[-0.72, 0.06, 0.3], [-0.72, 0.06, 0.07], [-0.72, 0.3, 0.05]], 0.075, '#8c4f30', K.CLOTH) }, -2.1, flat(-2.1, -3.0), -3.0, 0.3, 1.05)
      for (const [x, z, s, k] of [[-5.0, -2.0, 0.8, 2], [-5.8, -7.4, 1.3, 5], [3.4, -1.4, 0.42, 3], [-2.3, -9.6, 0.6, 7], [5.6, -0.4, 0.55, 8], [-6.2, 0.6, 0.6, 4]]) { const m = mesh(rockGeo(k * 2.3, 4), vary('#b0a48e', 0.1), K.ROCK, x, flat(x, z) + s * 0.25, z); m.scale.setScalar(s) } for (const [x, z, s, k] of [[-5.6, -4.6, 1.0, 0], [5.9, -3.4, 0.9, 1], [-4.0, -11, 1.1, 2], [6.4, -7.6, 1.0, 3]]) shrub(BUSH[k], x, flat(x, z), z, s, x); flock(8, 15, -60, 5, 1.2)
    }))
  }, { extent: 34, view: { ...VIEW, eye: 3.1 } }),
}
