// The overview: every map as an island of its own season, joined by one road. Also the signpost that stands at a map's end.
import * as T from 'three'
import * as E from './engine.js'
import { K, rnd, reseed, group, mesh, many, box, cyl, ball, plate, sweep, treeShape, pineShape, bushShape, rockGeo, shrub, facing, BUSH, GREEN, OLIVE, DEEP, RED, GOLD, RUST } from './kit.js'
import { places } from './places.js'
import { shot, persp, mesh2, comp } from './world.js'
import { alone } from './pass.js'
const { noise, fbm, smooth, mix } = E, V = (x, y, z) => new T.Vector3(x, y, z)

/** Wooden arrow sign, blank, so the page can write the next map's name on it. */
export const post = alone((scene) => { reseed(515); facing.v = [0.1, 0.5, 1]; scene.add(group(() => {
  mesh(sweep([[0, 0, 0], [0.03, 1.4, 0], [0, 3.0, 0]], (t) => 0.13 - 0.02 * t, { seg: 14, disp: (q, t) => 0.06 * Math.sin(q * 4 + t * 12) }), '#8a5b3a', K.WOOD); ball(0, 3.02, 0, 0.13, '#a5764c', K.WOOD, [1, 0.6, 1])
  group((g) => { g.rotation.z = -0.02; plate([[-1.85, 0], [1.35, 0], [1.95, 0.46], [1.35, 0.92], [-1.85, 0.92], [-1.66, 0.46]], 0.13, '#cf9f62', K.WOOD, 0, 1.72, 0.12, 0.03); for (const x of [-0.16, 0.16]) for (const y of [1.9, 2.46]) ball(x * 0.6, y, 0.29, 0.035, '#4b3b32', K.METAL) }, 0, 0, 0)
  for (const [x, z, s] of [[-0.42, 0.2, 0.24], [0.36, 0.28, 0.2], [0.05, 0.42, 0.15], [-0.15, -0.3, 0.22]]) { const m = mesh(rockGeo(s * 31, 4), '#b3a68c', K.ROCK, x, s * 0.3, z); m.scale.setScalar(s) }
  shrub(BUSH[0], -0.75, 0, 0.05, 0.42, 1); shrub(BUSH[1], 0.8, 0, 0.0, 0.36, 2)
})); scene.traverse((o) => { if (o.isMesh && o.position.y > 1) o.castShadow = false }) }, 5, 0.12)

const SEASON = {
  summer: { g: ['#7aa54c', '#a9c663', '#cfd274'], road: ['#e2d1a2', '#cdb584'], shore: '#e3d3a0', pals: [GREEN, OLIVE, DEEP], homes: [['coffee', -5.6, 3.6], ['hotel', 1.2, -2.6], ['restaurant', 6.4, 3.4]] },
  autumn: { g: ['#b3a24a', '#d8b956', '#e0a04c'], road: ['#ecdcae', '#d3ba88'], shore: '#e6d2a0', pals: [RED, GOLD, RUST], homes: [['library', -5.6, 3.2], ['row', 1.0, -2.8], ['market', 6.2, 3.4]] },
  winter: { g: ['#e3ebef', '#f6f8f8', '#d3e0e8'], road: ['#d8cdb8', '#bfb09a'], shore: '#d9dde0', pals: [['#5d7f78', '#a9c4bf', '#fbfdfd'], ['#7b8f8a', '#c3d3d1', '#ffffff'], ['#5d7f78', '#a9c4bf', '#fbfdfd']], homes: [['cabin', -5.8, 3.4], ['house', 0.6, -2.6], ['mill', 6.4, 3.2]] },
}
const CALM = comp.replace('smoothstep(.70,.76,r)*.8', 'smoothstep(.85,.89,r)*.55'); if (CALM === comp) throw new Error('water text missing')
const world = (isles, road, eye, at, fov, sea) => (W, H) => {
  const scene = new T.Scene(), R = 12.6; reseed(9071); facing.v = [0.2, 0.7, 1]
  const near = E.trail(road), dist = (i, x, z) => Math.hypot((x - isles[i][0]) / R, (z - isles[i][1]) / (R * 0.82)) + (noise(x * 0.16 + i * 9, z * 0.16) - 0.5) * 0.36
  const which = (x, z) => { let b = 0, m = 1e9; isles.forEach((_, i) => { const d = dist(i, x, z); if (d < m) { m = d; b = i } }); return [b, m] }
  const spots = isles.flatMap(([a, b, k], i) => SEASON[k].homes.map(([n, x, z]) => [n, a + x, b + z, i]))
  const hgt = (x, z) => { const [, d] = which(x, z), l = smooth(1.12, 0.88, d); let y = -2.6 + l * (4.1 + 2.4 * smooth(0.9, 0.2, d) * (fbm(x * 0.09, z * 0.09) - 0.1)); const c = smooth(3.6, 1.7, near(x, z) + noise(x * 0.5, z * 0.5) * 0.8); y = Math.max(y, -2.6 + 3.7 * c); for (const [, a, b] of spots) { const f = smooth(3.0, 5.2, Math.hypot(x - a, z - b - 0.4)); y = y * f + 2.1 * (1 - f) } return y }
  const cam = persp(W, H, fov, eye, at, 5, 260)
  const kindAt = (x, z) => SEASON[isles[which(x, z)[0]][2]], way = (x, z) => near(x, z) - 0.62 - 0.3 * noise(x * 0.9, z * 0.9)
  scene.add(E.terrain(sea[0], sea[1], 760, 620, 0, 0, hgt, (x, z, y) => { const s = kindAt(x, z); if (way(x, z) < 0 && y > 0.1) return mix(s.road[0], s.road[1], noise(x * 1.7, z * 1.7)); if (y < 0.75) return mix(s.shore, '#b8a67c', smooth(0.5, -1.4, y)); return mix(mix(s.g[0], s.g[1], smooth(0.33, 0.64, fbm(x * 0.2, z * 0.2))), s.g[2], smooth(0.56, 0.74, fbm(x * 0.13 + 8, z * 0.13)) * 0.75) }))
  const water = mesh2(new T.PlaneGeometry(400, 300), '#4f9db8', K.WATER); water.rotation.x = -Math.PI / 2; water.position.y = 0; scene.add(water)
  scene.add(group(() => {
    for (const [n, x, z] of spots) { reseed(1000 + n.length * 77 + n.charCodeAt(0)); group(() => { places[n]() }, x, 2.08, z, 0.42, 0.56) }
    reseed(4410); const taken = [], shapes = new Map(), put = (key, make, x, z, s) => { if (!shapes.has(key)) shapes.set(key, [make(), []]); shapes.get(key)[1].push({ x, y: hgt(x, z) - 0.1, z, s, sx: s, sy: s * (0.9 + rnd() * 0.2), sz: s, ry: rnd() * 6.28, c: mix('#ffffff', '#dfe6cf', rnd() * 0.7) }) }
    for (let i = 0; i < 9000; i++) { const x = (rnd() - 0.5) * sea[0], z = (rnd() - 0.5) * sea[1], [b, d] = which(x, z), y = hgt(x, z); if (d > 0.93 || y < 1.0 || near(x, z) < 1.7) continue; const s = 0.3 + rnd() * 0.2; if (spots.some(([, a, c]) => Math.abs(x - a) < 3.0 && z > c - 1.8 && z < c + 5.4)) continue; if (taken.some(([a, c, q]) => (a - x) ** 2 + (c - z) ** 2 < (q + s * 1.75) ** 2)) continue; taken.push([x, z, s * 1.75]); const k = isles[b][2], j = i % 3; if (rnd() < (k === 'winter' ? 0.6 : 0.2)) put(k + 'pine', () => pineShape(31, { n: 1500, size: 0.5, pal: k === 'winter' ? ['#3d6660', '#8fb3ab', '#ffffff'] : DEEP }), x, z, s); else put(k + j, () => treeShape(11 + j, { pal: SEASON[k].pals[j], n: 2600, size: 0.62 }), x, z, s) }
    for (const [shape, list] of shapes.values()) { many(shape.crown, list, K.LEAF, { vc: true }); many(shape.trunk, list.map((q) => ({ ...q, c: '#755640' })), K.WOOD) }
    const rk = rockGeo(5.1, 4), rl = []; for (let i = 0; i < 1600; i++) { const x = (rnd() - 0.5) * sea[0], z = (rnd() - 0.5) * sea[1], [, d] = which(x, z); if (Math.abs(d - 1.03) > 0.05 || near(x, z) < 2.2) continue; const s = 0.25 + rnd() * 0.65; rl.push({ x, y: hgt(x, z) + s * 0.15, z, s, ry: rnd() * 6, c: mix('#b3a68c', '#8b8577', rnd()) }) } many(rk, rl, K.ROCK)
    for (const [a, b] of isles) for (const [dx, dz, h] of [[-7.4, -5.6, 5.2], [8.0, -5.2, 4.2]]) for (const [ex, ez, s, sy] of [[0, 0, 1, 1], [0.42, 0.15, 0.62, 0.66], [-0.4, 0.2, 0.55, 0.5]]) { const m = mesh(rockGeo(a * 0.37 + s * 9 + dx, 6, 1), '#b3a68c', K.ROCK, a + dx + ex * h, 1.4 + h * 0.3 * sy, b + dz + ez * h); m.scale.set(h * 0.42 * s, h * sy * 0.9, h * 0.4 * s); m.rotation.y = a + s * 3 }
    // A little sailing boat, for scale
    const [bx, bz] = sea[2]; group(() => { const c = sweep([[-1.5, 0.35, 0], [-0.6, 0.05, 0], [0.6, 0.05, 0], [1.6, 0.42, 0]], (t) => [0.62 * Math.sin(Math.PI * Math.min(0.97, t * 0.86 + 0.1)), 0.34], { seg: 20 }); mesh(c, '#8a4f35', K.WOOD); cyl(0, 0.2, 0, 0.05, 0.06, 3.0, '#74492f'); plate([[0.1, 0.7], [1.5, 0.7], [0.1, 3.0]], 0.05, '#fbf1dc', K.CLOTH); plate([[-0.1, 0.8], [-1.0, 0.8], [-0.1, 2.6]], 0.05, '#c9503c', K.CLOTH) }, bx, 0, bz, 0.35, 1.1)
  }))
  const pins = isles.map(([x, z]) => E.project(cam, [x, 1, z + 10.6]))
  return shot(scene, cam, W, H, { center: [0, 0, 0], extent: 62, kuwahara: [1.3, 2.5], comp: CALM, nodes: pins, uniforms: { hazeA: V(0.62, 0.8, 0.86), hazeB: V(0.86, 0.9, 0.86), lw: 1.8 } })
}
export const atlas = world([[-24.5, 12, 'summer'], [0, -12, 'autumn'], [24.5, 12, 'winter']], [[-35, 17], [-30.1, 17.6], [-23.5, 11.6], [-17.5, 16.4], [-13, 7], [-9, -2], [-5, -6.4], [1, -10.6], [7, -5.8], [11, 0], [13.6, 9], [18.6, 17.4], [25.1, 12.2], [31.1, 17.8]], [0, 60, 46], [0, 0, 2.5], 41, [130, 84, [0, 19]])
export const atlasTall = world([[-3, 28, 'summer'], [4, 0, 'autumn'], [-3, -28, 'winter']], [[-16, 32], [-8, 33.4], [-2, 27.4], [4, 32], [9.6, 22], [6, 14], [-2, 7], [4.4, 0.6], [10.6, 5.4], [11, -8], [4, -15], [-8, -20], [-2.4, -27], [4, -22]], [0, 88, 58], [0, 0, 1.5], 43, [84, 140, [13.4, 15.6]])
