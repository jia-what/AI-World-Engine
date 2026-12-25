// The walk from one map to the next: one long picture that turns from summer to autumn, a stone gate, and the walker's frames.
import * as T from 'three'
import * as E from './engine.js'
import { K, rnd, reseed, group, mesh, many, box, ball, plate, sweep, cloth, treeShape, pineShape, bushShape, plant, shrub, rockGeo, stoneWall, gable, lantern, ivy, grass, blooms, facing, BUSH, GREEN, OLIVE, DEEP, RED, GOLD, RUST } from './kit.js'
import { places } from './places.js'
import { traveller, comp, finish, shot, persp, mesh2 } from './world.js'
const { noise, fbm, smooth, mix } = E, V = (x, y, z) => new T.Vector3(x, y, z)
const swap = (s, list) => { for (const [a, b] of list) { if (!s.includes(a)) throw new Error('shader text missing: ' + a); s = s.replaceAll(a, b) } return s }

// ---- anything drawn alone on a clear background. Ground point: 50% across, 78% down.
const FROST = ['#5d7f78', '#a9c4bf', '#fbfdfd'], PALE = ['#7b8f8a', '#c3d3d1', '#ffffff']
// Snow lies on whatever faces up
export const snowy = () => swap(comp, [['if(s < .5) a = stuff(a, w3, n3, kd, df);', 'if(s < .5) { a = stuff(a, w3, n3, kd, df); if(kd != 2. && kd != 3.) a = mix(a, vec3(.93,.96,1.), smoothstep(.44,.60, n3.y + (fbm(w3.xz*1.5)-.5)*.55)); }']])
export const alone = (make, F, pitch, key = [0.72, 0.76, 0.74], snow = false) => (W, H) => {
  const scene = new T.Scene(); make(scene)
  const D = 60, cam = new T.PerspectiveCamera(2 * Math.atan(F / 2 / D) * 57.2958, W / H, 5, 200), f = V(0, -Math.sin(pitch), -Math.cos(pitch)), up = V(0, Math.cos(pitch), -Math.sin(pitch)), at = V(0, 0, 0).addScaledVector(up, F * 0.28); cam.position.copy(at).addScaledVector(f, -D); cam.lookAt(at); cam.updateMatrixWorld()
  const pl = mesh2(new T.PlaneGeometry(40, 40), '#87a94f', K.CATCH); pl.rotation.x = -Math.PI / 2; scene.add(pl)
  return shot(scene, cam, W, H, { key, center: [0, 4, 0], extent: 13, transparent: true, uniforms: { sprite: 1, lw: 2.2 }, kuwahara: [1.2, 1.2], ...(snow ? { comp: snowy() } : {}) })
}
export const WALK = 12, FRAMES = 16
/** dir 1 walks right, -1 walks left; both are turned a little away so the pack and scarf show. */
export const walker = (dir, ph, still) => alone((scene) => {
  const ry = dir > 0 ? Math.PI / 2 + 0.28 : -Math.PI / 2 - 0.28, dy = still ? 0 : -0.04 + 0.16 * Math.cos(4 * Math.PI * (ph - 0.275))
  const g = group(() => group((b) => { b.rotation.x = still ? 0 : 0.05; group(() => traveller({ ph, still, dy, face: [-Math.sin(ry), 0.2, Math.cos(ry)] }), 0, dy, 0) }), 0, 0, 0, ry); scene.add(g)
}, WALK, 0.22)

export const GATE = 17, TURN = -0.7
function gateway(cold) {
  reseed(4711); const a = 3.6, sp = 5.2, w = 1.7, d = 2.0, c = '#b7a88c', arc = (x) => sp + Math.sqrt(Math.max(0, (a + 0.62) ** 2 - x * x)), roof = 10.1
  for (const s of [-1, 1]) group(() => { box(0, 0, 0, w - 0.1, sp, d - 0.1, c, K.STONE); for (const [q, len, off] of [[0, w, d], [Math.PI, w, d], [Math.PI / 2, d, w], [-Math.PI / 2, d, w]]) group(() => { stoneWall(-len / 2, len / 2, 0, sp, off / 2, c, 0.46); stoneWall(-len / 2 - 0.16, len / 2 + 0.16, 0, 0.8, off / 2 + 0.14, '#a2957f', 0.5, 0.36) }, 0, 0, 0, q); box(0, sp - 0.16, 0, w + 0.4, 0.3, d + 0.4, '#cfc0a0', K.STONE, 0.06) }, s * (a + w / 2), 0, 0)
  const sh = new T.Shape(); sh.moveTo(-a - w, sp); sh.lineTo(-a, sp); sh.absarc(0, sp, a, Math.PI, 0, true); sh.lineTo(a + w, sp); sh.lineTo(a + w, roof); sh.lineTo(-a - w, roof); plate(sh, d - 0.12, '#a99b82', K.STONE)
  for (const z of [d / 2, -d / 2]) for (let x = -a - w; x < a + w - 0.1; x += 0.66) { const y0 = Math.abs(x + 0.33) > a + 0.6 ? sp + 0.15 : arc(x + 0.33); if (roof - y0 > 0.15) stoneWall(x, x + 0.66, y0, roof, z, c, 0.44) }
  for (const s of [-1, 1]) group(() => stoneWall(-d / 2, d / 2, sp + 0.15, roof, a + w, c, 0.46), 0, 0, 0, (s * Math.PI) / 2)
  for (let i = 0; i < 19; i++) { const q = ((i + 0.5) / 19) * Math.PI, m = box(0, 0, 0, 0.62, 0.62, d + 0.34, mix('#d6c7a6', '#b3a285', rnd()), K.STONE, 0.07); m.position.set(Math.cos(q) * (a + 0.3), sp + Math.sin(q) * (a + 0.3), 0); m.rotation.z = q }
  box(0, sp + a - 0.12, 0, 0.95, 1.25, d + 0.6, '#dccdab', K.STONE, 0.08); for (const z of [1.36, -1.36]) { const m = mesh(new T.CylinderGeometry(0.36, 0.36, 0.1, 30), '#e3b04c', K.METAL, 0, sp + a + 0.52, z); m.rotation.x = Math.PI / 2 }
  box(0, roof - 0.05, 0, 2 * (a + w) + 0.5, 0.26, d + 0.5, '#cfc0a0', K.STONE, 0.05); gable(0, roof + 0.2, 0, 2 * (a + w), d, 1.15, '#b9553c', { over: 0.36, wall: '#cfc0a0', kind: K.STONE })
  // Summer grows on one side, autumn on the other
  for (const s of [-1, 1]) { const pal = s < 0 ? (cold ? RED : GREEN) : cold ? FROST : RED, x = s * (a + w / 2); lantern(x - s * 0.1, 3.5, d / 2 + 0.42, 1.7); box(x - s * 0.1, 4.1, d / 2 + 0.3, 0.1, 0.1, 0.6, '#3f3a38', K.METAL); ivy(x - 0.95, x + 0.95, 0.4, 6.4, d / 2 + 0.12, 620, pal, 1.12); ivy(s < 0 ? -5.2 : 1.6, s < 0 ? -1.4 : 5.2, 7.4, 10.0, d / 2 + 0.16, 620, pal, 1.15); group(() => ivy(-1, 1, 0.3, 8.5, a + w + 0.12, 700, pal, 1.12), 0, 0, 0, (s * Math.PI) / 2)
    const m = mesh(rockGeo(s + 4, 4, 1), '#a99b84', K.ROCK, s * (a + w + 0.95), 0.45, 0.2); m.scale.set(1.15, 1.25, 1.1); const m2 = mesh(rockGeo(s + 9, 4, 1), '#b3a68c', K.ROCK, s * (a + w + 0.2), 0.2, 1.75); m2.scale.setScalar(0.62)
    const b = bushShape(60 + s, { pal: cold ? (s < 0 ? GOLD : PALE) : s < 0 ? GREEN : GOLD, flowers: s < 0 && !cold ? ['#ffffff', '#f6c944', '#e86a5a'] : ['#e8663a', '#f7ead0'] }); shrub(b, s * (a + w + 1.7), 0, 1.3, 1.05); shrub(b, s * (a + w - 0.4), 0, 1.75, 0.62, 2) }
}
export const gate = alone((scene) => { facing.v = [0.2, 0.7, 1]; scene.add(group(() => gateway(), 0, 0, 0, TURN)) }, GATE, 0.22, [0.2, 0.8, 1.0])
export const gateCold = alone((scene) => { facing.v = [0.2, 0.7, 1]; scene.add(group(() => gateway(true), 0, 0, 0, TURN)) }, GATE, 0.22, [0.2, 0.8, 1.0], true)

/** A building seen from the same height as the long picture. */
export const spot = (name, snow) => alone((scene) => { reseed(1000 + name.length * 77 + name.charCodeAt(0)); facing.v = [0.2, 0.7, 1]; scene.add(group(() => { places[name]() }, 0, 0, 0, 0.42)) }, 15, 0.22, undefined, snow)

// ---- the long picture
const P = [[-46, -10], [-19, -5], [20, -16], [47, -12]], S = 1.2, TY = [2.6, 2.2, 3.6, 3.2], ARCH = [0, 3.0, -2]
const ROAD = [[-100, 4], [-72, 1], [-46, -1.6], [-30, 2.5], [-17, 4.2], [-6, 4.0], [0, -2], [5.5, -8], [18, -8], [32, -6], [47, -3.6], [72, -1], [100, 2]]
const ASP = 3.75, OFF = 37
const curve = new T.CatmullRomCurve3(ROAD.map(([x, z]) => V(x, 0, z)), false, 'centripetal')
const LAND = {
  summer: { base: ['#6f9c47', '#a2c15c', '#cdd070'], road: ['#e0cf9f', '#cdb584'], tuft: ['#c9dc7c', '#5f9040'], fc: ['#ffffff', '#f6c944', '#e86a5a', '#b79be0', '#f2a3b8'], pal: [GREEN, OLIVE, GREEN, DEEP, GREEN], pine: [0.18, 0.3], pines: DEEP, bush: [GREEN, OLIVE] },
  autumn: { base: ['#a99a45', '#d0b350', '#dc9a48'], road: ['#e0cf9f', '#cdb584'], tuft: ['#ecc96a', '#96823a'], fc: ['#e8663a', '#f2c14e', '#f7ead0'], pal: [RED, GOLD, RUST, GOLD, RED], pine: [0, 0.12], pines: DEEP, bush: [RED, GOLD] },
  winter: { base: ['#c6d5e2', '#e3ebf0', '#b4c9db'], road: ['#cfc4b2', '#b3a691'], tuft: ['#ffffff', '#c2b48c'], fc: ['#d9563f', '#f7f5ee', '#d9563f'], pal: [FROST, PALE, FROST, PALE, FROST], pine: [0.5, 0.45], pines: ['#3d6660', '#8fb3ab', '#ffffff'], bush: [FROST, PALE], snow: true },
}
export const winter = (W, H) => pano(W, H, { from: 'autumn', to: 'winter', sd: 60 })
export function pano(W, H, { from = 'summer', to = 'autumn', sd = 0 } = {}) {
  const LA = LAND[from], LB = LAND[to]
  const scene = new T.Scene(); reseed(177); facing.v = [0.2, 0.7, 1]; const near = E.trail(ROAD)
  // How far autumn has come at a spot: the line runs through the gate and wanders a little
  const fall = (x, z) => { const s = x - (z > -2 ? 0.62 * Math.min(13, z + 2) : 0), wide = 1 + Math.max(0, -z - 10) / 45; return smooth(-5, 7, s / wide + (noise(x * 0.13 + 3, z * 0.13) - 0.5) * 9) }
  const lake = [-62, -46, 25, 12], LY = 1.5, lk = (x, z) => Math.hypot((x - lake[0]) / lake[2], (z - lake[1]) / lake[3]) + (noise(x * 0.12, z * 0.12) - 0.5) * 0.35
  const hgt = (x, z) => { let y = (fbm(x * 0.032 + 13 + sd, z * 0.032 + 6) - 0.42) * 13 + 0.05 * Math.min(60, Math.max(0, -z - 14)); const m = smooth(-66, -200, z); y += m * (1 + 40 * (1 - Math.abs(2 * fbm(x * 0.0115 + 4 + sd, z * 0.012) - 1)) ** 2 * fbm(x * 0.03, z * 0.03)); y -= smooth(12, 34, z) * 2.5; const l = smooth(0.8, 1.35, lk(x, z)); y = Math.max(y, LY + 0.7) * l + (LY - 1.6) * (1 - l)
    const rd = smooth(9, 2.5, near(x, z)); y = y * (1 - rd * 0.75) + rd * 0.75 * (2.2 + 1.3 * smooth(-10, 14, x)); P.forEach(([a, b], i) => { const f = smooth(5.6 * S, 11.5 * S, Math.hypot((x - a) * 0.95, z - b - 1.2)); y = y * f + TY[i] * (1 - f) }); const g = smooth(5.5, 11, Math.hypot(x - ARCH[0], z - ARCH[2])); return y * g + ARCH[1] * (1 - g) }
  const sum = LA.base, aut = LB.base, ground = (x, z) => { const f = fall(x, z), k = smooth(0.33, 0.64, fbm(x * 0.08, z * 0.08)), q = smooth(0.56, 0.74, fbm(x * 0.05 + 8, z * 0.05)) * 0.75, one = (b) => mix(mix(b[0], b[1], k), b[2], q); return mix(one(sum), one(aut), f) }
  const slope = (x, z) => Math.hypot(hgt(x + 0.6, z) - hgt(x - 0.6, z), hgt(x, z + 0.6) - hgt(x, z - 0.6)) / 1.2, road = (x, z) => near(x, z) - 0.55 * noise(x * 0.8, z * 0.8) - 1.5 - 0.4 * noise(x * 0.2, z * 0.2), plot = (x, z, k = 5.2) => P.some(([a, b]) => Math.hypot(x - a, (z - b - 0.8) * 1.12) < k * S)
  const cam = persp(W, H, 22, [0, 21, 100], [0, 10.9, 0], 5, 520), scr = (x, y, z) => { const p = V(x, y, z).project(cam); return [p.x * ASP, p.y] }
  const line = curve.getSpacedPoints(400).filter((p) => Math.abs(p.x) < 80), zone = [...P.map(([a, b], i) => { const [x, y0] = scr(a, TY[i], b), u = scr(a, TY[i] + 15 * S, b)[1] - y0; return [x - u * 0.45, x + u * 0.47, y0 - u * 0.14, y0 + u * 0.66, b] }), (() => { const [x, y0] = scr(...ARCH), u = scr(ARCH[0], ARCH[1] + GATE, ARCH[2])[1] - y0; return [x - u * 0.36, x + u * 0.36, y0 - u * 0.12, y0 + u * 0.7, ARCH[2] - 5] })(), ...line.filter((_, i) => i % 6 === 0).map((p) => { const y = hgt(p.x, p.z), [x, y0] = scr(p.x, y, p.z), y1 = scr(p.x, y + 7, p.z)[1]; return [x - 0.12, x + 0.12, y0 - 0.02, y1, p.z] })]
  const covers = (x, z, h, r) => { const y = hgt(x, z), [sx, a] = scr(x, y, z), t = scr(x, y + h, z)[1], k = (t - a) / h * r; return zone.some(([x0, x1, y0, y1, b]) => z > b + 0.8 && sx + k > x0 && sx - k < x1 && t > y0 && a < y1) }
  const rockc = ['#b3a68c', '#8b8577'], half = (z) => (100 - z) * 0.735 + 6
  scene.add(E.terrain(620, 440, 900, 560, 0, -170, hgt, (x, z, y) => { if (road(x, z) < 0) return mix(mix(LA.road[0], LB.road[0], fall(x, z)), mix(LA.road[1], LB.road[1], fall(x, z)), noise(x * 1.7, z * 1.7)); const s = slope(x, z), l = lk(x, z); if (l < 1.16) return mix('#d9cc9a', '#a99b72', noise(x, z)); const g = ground(x, z), sn = y + 7 * (noise(x * 0.16, z * 0.16) - 0.5) - 3 * s; if (sn > (LB.snow ? 25 - 15 * fall(x, z) : 25)) return mix('#f7f5ee', '#c5cdd2', smooth(0.8, 1.6, s)); return s > 1.0 ? mix(rockc[0], rockc[1], noise(x, z)) : s > 0.8 ? mix(g, rockc[0], (s - 0.8) * 5) : plot(x, z, 4.4) ? mix(g, '#d8c690', 0.35) : g }))
  const water = mesh2(new T.PlaneGeometry(90, 60), '#5f9fb5', K.WATER); water.rotation.x = -Math.PI / 2; water.position.set(lake[0], LY, lake[1]); scene.add(water)
  scene.add(group(() => {
    const tuft = [], dots = [[], []], fc = [LA.fc, LB.fc]
    for (let i = 0; i < 1100000 && tuft.length < 420000; i++) { const z = -46 + rnd() ** 0.7 * 100, x = (rnd() - 0.5) * 2 * half(z); const rd = road(x, z); if (rd < 0.12 || plot(x, z, 3.9) || lk(x, z) < 1.2 || (Math.abs(x) < 7 && Math.hypot(x, z + 2) < 6.2 && rd < 1)) continue; const cl = smooth(8, 50, z), n1 = noise(x * 0.35, z * 0.35), edge = Math.min(1, rd / 1.3), f = fall(x, z), li = rnd() < 0.5; if (LB.snow && f > 0.45 && noise(x * 0.3, z * 0.3) < 0.6) continue; tuft.push({ x, y: hgt(x, z) - 0.04, z, ry: 1.2 + (rnd() - 0.5) * 1.8, rx: 0.1 + rnd() * 0.25, sx: 0.21 - cl * 0.08, sy: (0.42 + rnd() * 0.5) * (0.55 + 0.75 * n1) * (0.45 + 0.55 * edge) * (1 + cl * 0.35), sz: 0.55, c: mix(ground(x, z), li ? mix(LA.tuft[0], LB.tuft[0], f) : mix(LA.tuft[1], LB.tuft[1], f), 0.12 + rnd() * 0.36) }) } grass(tuft)
    for (let i = 0; i < 60000 && dots[0].length < 6500; i++) { const z = -22 + rnd() ** 0.6 * 72, x = (rnd() - 0.5) * 2 * half(z), q = noise(x * 0.22 + 40, z * 0.22); if (q < 0.62 || road(x, z) < 0.4 || plot(x, z, 4.4) || lk(x, z) < 1.25 || slope(x, z) > 0.8) continue; const c = fc[rnd() < fall(x, z) ? 1 : 0]; dots[0].push({ x, y: hgt(x, z) + 0.42 + rnd() * 0.3, z, sx: 0.17, sy: 0.1, sz: 0.17, c: c[Math.floor(noise(x * 0.12, z * 0.12 + 9) * 1.4 * c.length) % c.length] }) } blooms(dots[0])
    const pals = [LA.pal, LB.pal], full = pals.map((p, k) => [11, 12, 13, 14, 15].map((s, i) => treeShape(s + k * 40, { pal: p[i], n: 7600, size: 0.38, wide: 0.9 + (i % 3) * 0.15 }))), lite = pals.map((p, k) => [21, 22, 23].map((s, i) => treeShape(s + k * 40, { pal: p[i], n: 1500, size: 0.8 }))), pines = [LA, LB].map((l) => [31, 32].map((s) => pineShape(s, { n: 1500, size: 0.5, pal: l.pines })))
    const sets = new Map(), put = (shape, x, z, s) => { if (!sets.has(shape)) sets.set(shape, []); sets.get(shape).push({ x, y: hgt(x, z) - 0.15, z, ry: rnd() * 6.28, sy: s * (0.92 + rnd() * 0.2), sx: s, sz: s, c: mix('#ffffff', rnd() < 0.5 ? '#e6efc8' : '#c9d6c9', rnd() * 0.7) }) }, taken = [], free = (x, z, r) => { if (taken.some(([a, b, q]) => (a - x) ** 2 + (b - z) ** 2 < (r + q) ** 2)) return false; taken.push([x, z, r]); return true }
    const blocks = (x, z) => P.some(([a, b]) => Math.hypot(x - a, z - b) < 7.6 * S) || Math.hypot(x, z + 2) < 9
    for (let i = 0; i < 5200; i++) { const z = 30 - rnd() ** 0.75 * 82, x = (rnd() - 0.5) * 2 * half(z); if (noise(x * 0.06 + 5, z * 0.07) < 0.42 || road(x, z) < 1.8 || blocks(x, z) || lk(x, z) < 1.32 || slope(x, z) > 0.75) continue; const s = 0.72 + rnd() * 0.5; if (covers(x, z, 6 * s, 2.4 * s) || !free(x, z, 1.55 * s)) continue; const f = rnd() < fall(x, z) ? 1 : 0; put(rnd() < [LA, LB][f].pine[0] ? pines[f][i % 2] : full[f][i % 5], x, z, s) }
    for (let i = 0; i < 17000; i++) { const z = -48 - rnd() * 145, x = (rnd() - 0.5) * 2 * half(z), y = hgt(x, z); if (noise(x * 0.035, z * 0.04) < 0.34 || y > 34 || road(x, z) < 1.5 || blocks(x, z) || lk(x, z) < 1.3 || slope(x, z) > 1.05) continue; const s = 0.85 + rnd() * 0.65; if (!free(x, z, 1.3 * s)) continue; const f = rnd() < fall(x, z) ? 1 : 0; put(rnd() < (y > 24 ? 0.7 : [LA, LB][f].pine[1]) ? pines[f][i % 2] : lite[f][i % 3], x, z, s) }
    for (const [shape, list] of sets) { many(shape.crown, list, K.LEAF, { vc: true }); many(shape.trunk, list.map((q) => ({ ...q, c: '#755640' })), K.WOOD) }
    const bsh = [bushShape(3, { pal: LA.bush[0], flowers: fc[0].slice(0, 3) }), bushShape(5, { pal: LA.bush[1] }), bushShape(43, { pal: LB.bush[0], flowers: fc[1] }), bushShape(45, { pal: LB.bush[1] })], bl = [[], [], [], []]; for (let i = 0; i < 1700; i++) { const z = 40 - rnd() * 80, x = (rnd() - 0.5) * 2 * half(z); if (road(x, z) < 0.8 || plot(x, z, 5.4) || lk(x, z) < 1.25 || slope(x, z) > 0.9 || noise(x * 0.15 + 9, z * 0.15) < 0.52 || covers(x, z, 1.4, 1.2)) continue; bl[(rnd() < fall(x, z) ? 2 : 0) + (i % 2)].push({ x, y: hgt(x, z) - 0.05, z, s: 0.7 + rnd() * 0.75, ry: rnd() * 6 }) } bl.forEach((l, i) => l.length && many(bsh[i], l, K.LEAF, { vc: true }))
    const rk = [2.3, 5.1, 8.7].map((s) => rockGeo(s, 4)), rl = [[], [], []]; for (let i = 0; i < 2600; i++) { const z = 42 - rnd() * 100, x = (rnd() - 0.5) * 2 * half(z), rd = road(x, z), shore = Math.abs(lk(x, z) - 1.15) < 0.09, verge = rd > 0.15 && rd < 0.55; if (plot(x, z, 4.8) || rd < 0.1 || (!shore && !verge && rnd() > 0.06) || (verge && rnd() > 0.5) || lk(x, z) < 1.0) continue; const s = verge ? 0.13 + rnd() * 0.22 : 0.35 + rnd() * 1.0; if (s > 0.3 && covers(x, z, s, s)) continue; rl[i % 3].push({ x, y: hgt(x, z) + s * 0.12, z, s, ry: rnd() * 6, c: mix(rockc[0], rockc[1], rnd()) }) } rl.forEach((l, i) => l.length && many(rk[i], l, K.ROCK))
    // Crags close in behind the gate, so the valley has a natural way through
    for (const [x, z, h, k] of sd ? [[-17, -46, 15, 5], [10, -40, 11, 3], [27, -52, 17, 1], [66, -38, 14, 6], [-70, -44, 14, 2], [92, -80, 19, 4], [44, -100, 18, 7]] : [[-15, -40, 13, 1], [13, -44, 16, 2], [-3, -62, 11, 6], [-88, -36, 13, 3], [86, -44, 15, 4], [60, -90, 17, 5], [-42, -96, 16, 7]]) for (const [dx, dz, s, sy] of [[0, 0, 1, 1], [0.42, 0.15, 0.62, 0.66], [-0.4, 0.2, 0.55, 0.5], [0.12, 0.42, 0.5, 0.36]]) { const m = mesh(rockGeo(k * 3.7 + s * 9, 7, 1), rockc[0], K.ROCK, x + dx * h, hgt(x + dx * h, z + dz * h) + h * 0.32 * sy, z + dz * h); m.scale.set(h * 0.44 * s, h * sy, h * 0.42 * s); m.rotation.y = k + s * 3 }
  }))
  const at = (x, y, z, F) => { const a = E.project(cam, [x, y, z]), b = E.project(cam, [x, y + F, z]); return [...a, +((a[1] - b[1]) * 1.02).toFixed(2)] }
  const A = [-13.5, 0], B = [14.5, 0], pts = curve.getSpacedPoints(3000).filter((p) => p.x >= A[0] && p.x <= B[0]), more = curve.getSpacedPoints(3000).filter((p) => p.x > B[0] && p.x < 40), N = 60, path = Array.from({ length: N + 1 }, (_, i) => { const p = pts[Math.round((i / N) * (pts.length - 1))]; return at(p.x, hgt(p.x, p.z), p.z, 1).map((v) => +v.toFixed(3)) }), dArch = pts.map((p) => Math.hypot(p.x, p.z + 2)), cross = dArch.indexOf(Math.min(...dArch)) / (pts.length - 1)
  const wide = [['vec2(2.,1.)', 'vec2(3.75,1.)'], ['v.x*2.,', 'v.x*3.75,'], ['vec2(2.,1.9)', 'vec2(3.75,1.9)'], ['z-62.', 'z-99.'], ['smoothstep(120.,40.,z)', 'smoothstep(157.,77.,z)']]
  return shot(scene, cam, W, H, { comp: swap(comp, wide), finish: swap(finish, [['smoothstep(60.,170.,zf)', 'smoothstep(97.,207.,zf)'], ['length((v-.5)*vec2(1.08,1.2))', 'length((v-.5)*vec2(.92,1.1))']]), center: [0, 4, -28], extent: 112, nodes: { ext: Array.from({ length: Math.floor(more.length / ((pts.length - 1) / N)) }, (_, i) => { const p = more[Math.round((i + 1) * (pts.length - 1) / N) - 1]; return at(p.x, hgt(p.x, p.z), p.z, 1).map((v) => +v.toFixed(3)) }), plots: P.map(([x, z], i) => at(x, TY[i], z, 15 * S)), arch: at(...ARCH, GATE), path, cross: +cross.toFixed(3) }, uniforms: { sun: new T.Vector2(0.52, 0.95), ...(LB.snow ? { hazeA: V(0.83, 0.86, 0.88), hazeB: V(1.0, 0.92, 0.82), lit: V(1.13, 1.05, 0.95), dim: V(0.57, 0.66, 0.83) } : { hazeA: V(0.78, 0.86, 0.87), hazeB: V(1.0, 0.92, 0.76), lit: V(1.21, 1.1, 0.92) }) } })
}

// ---- what the wind carries: single leaves and petals, each bent and turned its own way
const half = (pts) => [...pts, ...pts.slice(1, -1).reverse().map(([x, y]) => [-x, y])]
const MAPLE = half([[0, 1.08], [0.1, 0.84], [0.26, 0.88], [0.2, 0.62], [0.19, 0.4], [0.46, 0.6], [0.6, 0.62], [0.98, 0.62], [0.76, 0.42], [0.9, 0.26], [0.6, 0.16], [0.42, 0.06], [0.66, -0.04], [0.86, -0.2], [0.6, -0.24], [0.5, -0.4], [0.3, -0.3], [0.07, -0.36], [0, -0.38]])
const OVAL = half(Array.from({ length: 25 }, (_, i) => { const a = (i / 24) * Math.PI; return [0.5 * Math.sin(a) * (1 - 0.32 * Math.cos(a)) + 0.012 * Math.sin(i * 2.1), Math.cos(a) * (Math.cos(a) > 0 ? 1.08 : 0.86)] }))
const PETAL = half(Array.from({ length: 25 }, (_, i) => { const a = (i / 24) * Math.PI; return [0.62 * Math.sin(a) * (1 + 0.3 * Math.cos(a)), 0.86 * Math.cos(a) - 0.2 * Math.exp(-((a / 0.25) ** 2))] }))
const TIPS = { maple: [0, 0.82, -0.82, 1.45, -1.45], oval: [0], petal: [] }
export const leaf = (kind, c, i) => (W, H) => {
  const scene = new T.Scene(), R = 4, line = { maple: MAPLE, oval: OVAL, petal: PETAL }[kind], n = line.length, r = (k) => { const v = Math.sin(i * 12.9 + k * 78.2) * 43758.5; return v - Math.floor(v) }
  const rim = (u) => { const f = ((u % 1) + 1) % 1 * n, a = line[Math.floor(f) % n], b = line[(Math.floor(f) + 1) % n], k = f - Math.floor(f); return [a[0] + (b[0] - a[0]) * k, a[1] + (b[1] - a[1]) * k] }, bx = (r(1) - 0.35) * 0.55, by = (r(2) - 0.5) * 0.5
  const at = (u, v) => { const [x, y] = rim(u); return [x * v, y * v] }, vein = (x, y) => Math.min(9, ...TIPS[kind].map((q) => { const t = x * Math.sin(q) + (y + 0.3 * (kind === 'maple')) * Math.cos(q); return t < 0 ? 9 : Math.abs(x * Math.cos(q) - (y + 0.3 * (kind === 'maple')) * Math.sin(q)) }), ...(kind === 'oval' ? [Math.abs((((y - Math.abs(x) * 0.7) * 3.2 + 50) % 1) - 0.5) * 0.6 + 0.013] : []))
  scene.add(group((g) => { const tilt = kind === 'maple' ? 1 : 0.55; g.rotation.set((r(3) - 0.5) * 1.1 * tilt, (r(4) - 0.5) * 1.3 * tilt, r(5) * 6.28)
    mesh(cloth((u, v) => { const [x, y] = at(u, v), q = Math.min(0.12, vein(x, y)); return [x * R, y * R, R * (bx * x * x * 1.6 + by * y * y + (kind === 'oval' ? 0.28 * Math.abs(x) : 0.5 * q) + 0.05 * Math.sin(x * 7 + i) * v)] }, 260, 26, (u, v) => { const [x, y] = at(u, v), base = mix(mix(c, '#ffd98a', kind === 'petal' ? 0.05 : 0.30 * (1 - v)), kind === 'petal' ? '#ffffff' : '#7a2a1c', kind === 'maple' ? 0.32 * smooth(0.72, 1, v) : kind === 'petal' ? 0.5 * (1 - v) : 0); return vein(x, y) < 0.022 ? mix(base, kind === 'oval' ? '#e4efa8' : '#ffe0a0', kind === 'oval' ? 0.4 : 0.62) : base }), '#fff', K.CLOTH, 0, 0, 0, { vc: true, emit: 0.12 })
    if (kind !== 'petal') mesh(sweep([[0, -0.3 * R, 0.02], [0.05 * R, -0.72 * R, 0.25], [(r(6) - 0.5) * 0.5 * R, -1.08 * R, 0.1]], (t) => 0.13 - 0.04 * t, { seg: 10 }), kind === 'maple' ? '#8a4a2a' : '#6f8a3c', K.CLOTH) }))
  const cam = persp(W, H, 2 * Math.atan(5.0 / 60) * 57.2958, [0, 0, 60], [0, 0, 0], 5, 200)
  return shot(scene, cam, W, H, { key: [0.35, 0.7, 0.9], center: [0, 0, 0], extent: 8, transparent: true, uniforms: { sprite: 1, lw: 2.4 }, kuwahara: [1.2, 1.2] })
}
