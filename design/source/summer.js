// The summer island: a beach between the open sea and a lagoon, a plank road from house to house, a pier with a boat.
import * as T from 'three'
import * as E from './engine.js'
import { K, rnd, reseed, group, mesh, many, box, ball, treeShape, bushShape, rockGeo, grass, blooms, facing, lantern, barrel, crate, GREEN, OLIVE } from './kit.js'
import { shot, persp, comp, FRAME } from './world.js'
import { lighthouse } from './journey.js'
import { palmShape, planks, sailboat, rowboat, parasol, towel, surfboard, castle, starfish, seaColour, streetLamps, flock } from './coast.js'
import { hour } from './hours.js'
const { noise, fbm, smooth, mix } = E, V = (x, y, z) => new T.Vector3(x, y, z)
const swap = (s, list) => { for (const [a, b] of list) { if (!s.includes(a)) throw new Error('shader text missing: ' + a); s = s.replaceAll(a, b) } return s }
/** The sea keeps the colours painted on it, so it can be clear over sand and dark far out. */
export const SEA = swap(comp, [
  ['c = mix(vec3(.30,.55,.66), vec3(.62,.80,.84), smoothstep(.30,.75, fbm(w3.xz*vec2(.06,.13))));', 'c = a*mix(.90, 1.10, smoothstep(.30,.75, fbm(w3.xz*vec2(.06,.13))));'],
  ['smoothstep(.70,.76,r)*.8', 'smoothstep(.84,.88,r)*.6'],
])
export const seaSheet = (w, d, nx, nz, cx, cz, hgt, tint, level = 0) => { const m = E.terrain(w, d, nx, nz, cx, cz, () => level, (x, z) => seaColour(level - hgt(x, z), x, z, tint)); m.userData = { vc: true, id: 901, c: '#fff', kind: K.WATER / 20 }; m.castShadow = false; return m }

export const summer = (W, H) => {
  const scene = new T.Scene(); reseed(2077); facing.v = [0.2, 0.7, 1]
  const P = [[-29.4, 0], [-20, -14], [1, -4], [18, -12], [32.5, -28], [12, -44]], S = [1.22, 1.22, 1.3, 1.25, 1.4, 1.45], TY = [2.0, 3.1, 1.8, 3.0, 5.4, 5.4]
  const PIER = [[1, -35.5], [-8, -38], [-15, -47], [-20.5, -66]], ROAD = [[-60, 9], ...P.map(([x, z], i) => [x + 0.5, z + 6.2 * S[i]]), ...PIER]
  const near = E.trail(ROAD), curve = new T.CatmullRomCurve3(ROAD.map(([x, z]) => V(x, 0, z)), false, 'centripetal')
  const back = (x) => -57 + 22 * smooth(-22, -62, x) - 12 * smooth(30, 70, x) + 23 * Math.exp(-(((x + 14) / 12.5) ** 2)) + 3 * Math.sin(x * 0.17) + (noise(x * 0.12, 3) - 0.5) * 5, front = (x) => 11.2 + 5 * smooth(-2, 24, x) + 1.6 * Math.sin(x * 0.21 + 1) + (noise(x * 0.2, 9) - 0.5) * 2.4
  const plot = (x, z, k = 5.2) => P.some(([a, b], i) => Math.hypot(x - a, (z - b - 0.8) * 1.12) < k * S[i]), inland = (x, z) => Math.min(z - back(x), front(x) - z)
  const hgt = (x, z) => {
    const d = inland(x, z); let y = (fbm(x * 0.034 + 53, z * 0.034 + 6) - 0.42) * 11 + 3 + 7 * smooth(44, 78, x) * smooth(8, -30, z)
    y = Math.min(y, 2.7 + 9 * smooth(4, 17, Math.abs(x + 12)) + 9 * smooth(-22, -10, z)); const beach = d < 0 ? Math.max(-5, d * 0.2) : 0.02 + d * 0.17 + 0.012 * d * d; y = d < 0 ? beach : Math.min(Math.max(y, 0.4), beach)
    P.forEach(([a, b], i) => { const f = smooth(5.6 * S[i], 11.5 * S[i], Math.hypot((x - a) * 0.95, z - b - 1.2)); y = y * f + TY[i] * (1 - f) })
    // Small islands on the horizon
    for (const [a, b, r, h] of [[-78, -150, 13, 5], [-8, -205, 20, 6], [44, -178, 11, 4]]) { const q = Math.hypot((x - a) / r, (z - b) / (r * 0.6)); if (q < 1.3) y = Math.max(y, -5 + (5 + h) * smooth(1.25, 0.35, q)) }
    return y
  }
  const slope = (x, z) => Math.hypot(hgt(x + 0.6, z) - hgt(x - 0.6, z), hgt(x, z + 0.6) - hgt(x, z - 0.6)) / 1.2
  const cam = persp(W, H, 34, [5, 21, 63], [2.5, 7.9, -12], 2, 460), scr = (x, y, z) => { const p = V(x, y, z).project(cam); return [p.x * 2, p.y] }
  const zone = P.map(([a, b], i) => { const [x, y0] = scr(a, TY[i], b), u = scr(a, TY[i] + FRAME * S[i], b)[1] - y0; return [x - u * 0.43, x + u * 0.45, y0 - u * 0.14, y0 + u * 0.66, b] })
  const covers = (x, z, h, r) => { const y = hgt(x, z), [sx, a] = scr(x, y, z), t = scr(x, y + h, z)[1], k = (t - a) / h * r; return zone.some(([x0, x1, y0, y1, b]) => z > b + 1 && sx + k > x0 && sx - k < x1 && t > y0 && a < y1) }
  // Grass grows away from the water, in patches
  const green = (x, z) => smooth(4.5, 9.5, inland(x, z)) * smooth(0.36, 0.5, fbm(x * 0.075 + 2, z * 0.075 + 4) + 0.12 * smooth(8, 26, z - back(x) > 30 ? 0 : inland(x, z)))
  const meadow = ['#7fb14c', '#a8ca5c', '#d6d886'], sand = (x, z, y) => mix(mix('#f3dfad', '#e6c98d', smooth(0.35, 0.7, fbm(x * 0.12, z * 0.12))), '#c9a56c', smooth(0.42, 0.05, y))
  const lawn = (x, z) => mix(mix(meadow[0], meadow[1], smooth(0.33, 0.64, fbm(x * 0.08, z * 0.08))), meadow[2], smooth(0.56, 0.74, fbm(x * 0.05 + 8, z * 0.05)) * 0.75)
  scene.add(E.terrain(460, 330, 900, 640, 0, -118, hgt, (x, z, y) => { const g = green(x, z), s = slope(x, z), base = mix(sand(x, z, y), lawn(x, z), smooth(0.35, 0.65, g + (noise(x * 0.9, z * 0.9) - 0.5) * 0.5)); return s > 0.95 && y > 1 ? mix('#c7ac84', '#97866f', noise(x, z)) : plot(x, z, 4.4) ? mix(base, '#f7e8c2', 0.75) : near(x, z) < 1.9 ? mix(base, '#e8cf98', 0.6) : base }))
  const blue = { shallow: '#a9ead6', mid: '#43bcc9', deep: '#2b84b4' }
  scene.add(seaSheet(120, 46, 460, 190, 2, 30, hgt, blue), seaSheet(230, 62, 640, 180, 4, -59, hgt, blue), seaSheet(900, 330, 420, 220, 0, -255, hgt, blue), seaSheet(120, 62, 240, 120, -118, -20, hgt, blue))
  const woods = []
  scene.add(group(() => {
    // The plank road and the pier it ends in
    const N = 1200, line = curve.getSpacedPoints(N), long = curve.getLength(), end = line.findIndex((p) => p.z < back(p.x) + 5 && p.z < -36), lift = (p) => Math.max(hgt(p.x, p.z) + 0.16, 1.15)
    const piece = (a, b) => (t) => { const k = (a + (b - a) * t), i = Math.min(N - 1, Math.floor(k)), p = line[i].clone().lerp(line[i + 1], k - i), q = [line[Math.max(0, i - 8)], line[Math.min(N, i + 8)]]; return [p.x, (lift(p) * 2 + lift(q[0]) + lift(q[1])) / 4, p.z] }
    const deck = piece(end, N), pierLong = long * (N - end) / N
    planks(piece(0, end), long * end / N, { wide: 2.9 }); planks(deck, pierLong, { wide: 3.0, deep: 4, rail: 0.95 })
    for (const t of [0.05, 0.55, 0.98]) { const [x, y, z] = deck(t); lantern(x + 1.7, y + 2.6, z, 1.5, 2.6) }
    { const [x, y, z] = deck(0.97); group(() => { barrel(0, 0, 1.1); crate(1.2, 0.3, 0.9, 0.3) }, x - 1.0, y + 0.05, z - 0.6) }
    group(() => sailboat(), -13, 0, -62, 0.18, 1.6)
    group(() => sailboat({ hull: '#2f7a78', sail: '#fff6e6', stripe: '#d9503c' }), -36, 0, -150, 2.7, 1.7); group(() => sailboat({ hull: '#fdf4e0', band: '#2f6a8c', sail: '#f3c25a', stripe: '#fdf4e0' }), 34, 0, -150, 0.4, 1.7)
    // Grass and flowers
    const tuft = []; for (let i = 0; i < 700000 && tuft.length < 165000; i++) { const z = -50 + rnd() ** 0.7 * 68, x = 4 + (rnd() - 0.5) * 2 * (26 + (46 - z) * 0.52), g = green(x, z); if (g < 0.42 + rnd() * 0.4 || near(x, z) < 1.75 || plot(x, z, 3.9) || slope(x, z) > 0.95) continue; const edge = smooth(0.4, 0.9, g), n1 = noise(x * 0.35, z * 0.35); tuft.push({ x, y: hgt(x, z) - 0.04, z, ry: 1.2 + (rnd() - 0.5) * 1.8, rx: 0.1 + rnd() * 0.25, sx: 0.2, sy: (0.45 + rnd() * 0.5) * (0.6 + 0.75 * n1) * (0.5 + 0.5 * edge), sz: 0.55, c: mix(lawn(x, z), rnd() < 0.5 ? '#d5e27c' : '#5f9a45', 0.12 + rnd() * 0.36) }) } grass(tuft)
    const fc = ['#ff7a59', '#ffd257', '#ffffff', '#ff9fb5'], dots = []; for (let i = 0; i < 30000 && dots.length < 3000; i++) { const z = -30 + rnd() ** 0.6 * 44, x = 4 + (rnd() - 0.5) * 2 * (26 + (46 - z) * 0.5); if (noise(x * 0.22 + 40, z * 0.22) < 0.58 || green(x, z) < 0.6 || near(x, z) < 1.9 || plot(x, z, 4.4)) continue; dots.push({ x, y: hgt(x, z) + 0.45 + rnd() * 0.3, z, sx: 0.18, sy: 0.1, sz: 0.18, c: fc[Math.floor(noise(x * 0.12, z * 0.12 + 9) * 1.4 * 4) % 4] }) } blooms(dots)
    // Palms in groves, a few broad trees behind them
    const palms = [1, 2, 3, 4].map((s) => palmShape(s * 13, { h: 8 + (s % 3) * 0.9, lean: 1 + (s % 3) * 0.9 })), light = [6, 7].map((s) => palmShape(s * 13, { cut: 13, fronds: 12 })), broad = [61, 62].map((s, i) => treeShape(s, { pal: i ? OLIVE : GREEN, n: 5200, size: 0.45, wide: 1.15 })), sets = new Map()
    const put = (shape, x, z, s) => { woods.push([x, z, s]); if (!sets.has(shape)) sets.set(shape, []); sets.get(shape).push({ x, y: hgt(x, z) - 0.15, z, sx: s, sy: s * (0.92 + rnd() * 0.2), sz: s, ry: rnd() * 6.28, c: mix('#ffffff', rnd() < 0.5 ? '#f1efc4' : '#cfdccb', rnd() * 0.7) }) }
    const taken = [], free = (x, z, r) => { if (taken.some(([a, b, q]) => (a - x) ** 2 + (b - z) ** 2 < (r + q) ** 2)) return false; taken.push([x, z, r]); return true }, open = (x, z, h) => { const [sx] = scr(x, hgt(x, z), z), top = scr(x, hgt(x, z) + h, z)[1], at = 50 + sx * 25; return top > 0.02 && ((at > 31 && at < 48) || (at > 11.5 && at < 22)) }, blocks = (x, z, k) => P.some(([a, b], i) => Math.hypot(x - a, z - b) < k * S[i] || (Math.abs(x - a) < 5.4 * S[i] && z > b && z < b + 12)) || near(x, z) < 2.6
    for (const [x, z, s] of [[35, 9, 1.35], [38.5, 5, 1.2]]) if (free(x, z, 1.4)) put(palms[Math.abs(Math.round(x)) % 4], x, z, s)
    for (let i = 0; i < 3600; i++) { const z = 9 - rnd() ** 0.85 * 62, x = 4 + (rnd() - 0.5) * 2 * (30 + (46 - z) * 0.55), d = inland(x, z); if (d < 2.6 || noise(x * 0.07 + 15, z * 0.08) < 0.47 || blocks(x, z, 7) || slope(x, z) > 0.8 || hgt(x, z) < 0.6) continue; const tree = d > 9 && rnd() < 0.3, s = tree ? 0.7 + rnd() * 0.35 : 0.85 + rnd() * 0.5; if (covers(x, z, (tree ? 6 : 10) * s, (tree ? 2.6 : 4) * s) || open(x, z, (tree ? 6 : 10) * s) || !free(x, z, (tree ? 1.6 : 1.5) * s)) continue; put(tree ? broad[i % 2] : palms[i % 4], x, z, s) }
    for (let i = 0; i < 900; i++) { const x = (rnd() - 0.5) * 220, z = -130 - rnd() * 90; if (hgt(x, z) < 1.2 || !free(x, z, 2.1)) continue; put(light[i % 2], x, z, 0.9 + rnd() * 0.5) }
    for (const [shape, list] of sets) { many(shape.crown, list, K.LEAF, { vc: true }); many(shape.trunk, list.map((q) => ({ ...q, c: broad.includes(shape) ? '#755640' : '#a98561' })), K.WOOD) }
    const bushes = [bushShape(103, { pal: ['#3b7a3f', '#6fae4c', '#c3dc72'], flowers: ['#ff6f59', '#ff8fa8', '#ffd257'] }), bushShape(105, { pal: ['#3f7d3a', '#83b64e', '#d6e07d'], flowers: ['#ffffff', '#ffb23e'] })], bl = [[], []]; for (let i = 0; i < 1500; i++) { const z = 12 - rnd() * 58, x = 4 + (rnd() - 0.5) * 2 * (26 + (46 - z) * 0.52); if (green(x, z) < 0.35 || near(x, z) < 2.6 || plot(x, z, 5.4) || noise(x * 0.15 + 9, z * 0.15) < 0.5 || covers(x, z, 1.4, 1.2)) continue; bl[i % 2].push({ x, y: hgt(x, z) - 0.05, z, s: 0.7 + rnd() * 0.7, ry: rnd() * 6 }) } bl.forEach((l, i) => l.length && many(bushes[i], l, K.LEAF, { vc: true }))
    // Rocks in the surf, shells and starfish on the sand
    const rk = [2.3, 5.1, 8.7].map((s) => rockGeo(s, 4)), rl = [[], [], []]; for (let i = 0; i < 2600; i++) { const z = 34 - rnd() * 100, x = 4 + (rnd() - 0.5) * 2 * (28 + (46 - z) * 0.52), d = inland(x, z); if (d > 0.8 || d < -7 || noise(x * 0.16, z * 0.16 + 30) < 0.66 || near(x, z) < 3 || rnd() < 0.5) continue; const s = 0.3 + rnd() ** 2 * 1.5; if (covers(x, z, s, s)) continue; rl[i % 3].push({ x, y: hgt(x, z) + s * 0.25, z, s, ry: rnd() * 6, c: mix('#bfa98a', '#8e8579', rnd()) }) } rl.forEach((l, i) => l.length && many(rk[i], l, K.ROCK))
    const shells = []; for (let i = 0; i < 130; i++) { const z = 2 + rnd() * 15, x = 4 + (rnd() - 0.5) * 66, d = inland(x, z); if (d < 0.6 || d > 6 || near(x, z) < 2) continue; shells.push({ x, y: hgt(x, z) + 0.04, z, sx: 0.2 + rnd() * 0.1, sy: 0.1, sz: 0.16, ry: rnd() * 6, c: ['#fff6e6', '#f7c7b5', '#e9a98c', '#fdf0d0'][i % 4] }) } many(new T.SphereGeometry(1, 8, 6), shells, K.GRASS)
    // Weathered stacks standing in the sea, and the light on the headland
    for (const [x, z, h, k] of [[-58, -58, 9, 1], [66, -84, 9, 3]]) for (const [dx, dz, s, sy] of [[0, 0, 1, 1], [0.42, 0.15, 0.62, 0.66], [-0.4, 0.2, 0.55, 0.5]]) { const m = mesh(rockGeo(k * 3.7 + s * 9, 7, 1), '#bfa98a', K.ROCK, x + dx * h, -1 + h * 0.32 * sy, z + dz * h); m.scale.set(h * 0.44 * s, h * sy, h * 0.42 * s); m.rotation.y = k + s * 3 }
    for (const [dx, dz, w, h] of [[0, 0, 8, 2.6], [6, 2.5, 4.5, 1.7], [-6, 1.5, 5, 2.0]]) { const m = mesh(rockGeo(w * 1.7, 7, 1), '#bfa98a', K.ROCK, -64 + dx, -0.6, -100 + dz); m.scale.set(w, h * 1.5, w * 0.7) } group(lighthouse, -64, 2.2, -100, 0.1, 1.85)
    if (hour.v !== 'day') { streetLamps(ROAD, hgt, (x, z) => !plot(x, z, 4.7) && !covers(x, z, 4.4, 0.5) && inland(x, z) > 1 && slope(x, z) < 0.8 && !woods.some(([a, b, s]) => Math.hypot(a - x, b - z) < 1.2 * s), { from: 0.09, to: 0.80, off: 3.1, gap: 7 }); if (hour.v === 'dusk') { flock(-32, 29, -80, 7, 2.2); flock(24, 31, -100, 5, 1.8) } }
    // A day at the beach
    const on = (x, z, f) => f(x, hgt(x, z), z)
    on(9.5, 9.6, (x, y, z) => { parasol(x, y, z, { r: 2.1, h: 3.1 }); towel(x + 1.9, y + 0.05, z + 0.8, 0.5); towel(x - 1.7, y + 0.05, z + 1.0, 0.25, '#e2a93f') }); on(18.6, 11.5, (x, y, z) => { parasol(x, y, z, { r: 2.1, h: 3.0, a: '#2f8f98', tilt: 0.12 }); towel(x + 0.4, y + 0.06, z + 1.7, 0.15, '#d9503c') }); on(27.4, 8.6, (x, y, z) => { parasol(x, y, z, { r: 2.0, h: 3.0, a: '#e9a63a', tilt: 0.2 }); towel(x - 1.8, y + 0.06, z + 0.9, -0.2, '#5b8fd0') })
    on(14.2, 13.2, (x, y, z) => castle(x, y, z, 1.15)); on(23.2, 6.0, (x, y, z) => { surfboard(x, y, z, 0.2, '#f3c25a', '#d9503c'); surfboard(x + 1.05, y, z + 0.1, 0.05, '#fdf4e0', '#2f8f98'); surfboard(x + 2.1, y, z, -0.12, '#ee7f63', '#fdf4e0') })
    on(-14.5, 9.7, (x, y, z) => { const g = group(() => rowboat(), x, y + 0.05, z, 0.5, 1.7); g.rotation.z = 0.08 }); on(-6.6, 9.4, (x, y, z) => { ball(x, y + 0.45, z, 0.5, '#fdf4e0', K.CLOTH); mesh(new T.SphereGeometry(0.505, 24, 18, 0, 1.05), '#d9503c', K.CLOTH, x, y + 0.45, z); mesh(new T.SphereGeometry(0.505, 24, 18, 2.1, 1.05), '#2f8f98', K.CLOTH, x, y + 0.45, z); mesh(new T.SphereGeometry(0.505, 24, 18, 4.2, 1.05), '#e9a63a', K.CLOTH, x, y + 0.45, z) })
    for (const [x, z, s, c, r] of [[3.4, 11.0, 0.42, '#ee7f63', 0.3], [22.2, 13.6, 0.36, '#f3a13c', 1.0], [-10.2, 9.9, 0.34, '#e8607a', 0.6], [30.6, 13.2, 0.4, '#ee7f63', 2]]) on(x, z, (a, y, b) => starfish(a, y + 0.08, b, s, c, r))
  }))
  const lift = (x, z) => Math.max(hgt(x, z) + 0.2, near(x, z) < 1.6 && z < -38 ? 1.2 : -9)
  const behind = (x, z) => { const y = lift(x, z) + 1.5, [sx, sy] = scr(x, y, z), c = cam.position; for (let i = 2; i < 80; i++) { const t = i / 80, a = x + (c.x - x) * t, b = z + (c.z - z) * t; if (hgt(a, b) > y + (c.y - y) * t) return 1 } return woods.some(([a, b, s]) => { if (b < z + 0.5) return false; const g = hgt(a, b), [tx, t0] = scr(a, g + 5 * s, b), t1 = scr(a, g + 9.5 * s, b)[1], r = (t1 - t0) * 0.7; return Math.abs(tx - sx) < r && sy > t0 && sy < t1 }) ? 1 : 0 }
  const seen = (x, z, y = lift(x, z)) => { const a = E.project(cam, [x, y, z]), b = E.project(cam, [x, y + 1, z]); return [...a, +(a[1] - b[1]).toFixed(3)] }
  const way = curve.getPoints((ROAD.length - 1) * 24).slice(0, 6 * 24 + 1).map((p) => [...seen(p.x, p.z), behind(p.x, p.z)])
  const stand = P.map(([x, z], i) => { const k = S[i] * 0.86, c = Math.cos(0.42), n = Math.sin(0.42), a = -0.7 * k, b = 6.2 * k; return seen(x + a * c + b * n, z - a * n + b * c) })
  const plots = P.map(([x, z], i) => { const y = TY[i], a = E.project(cam, [x, y, z]), b = E.project(cam, [x, y + FRAME * S[i], z]); return [...a, +((a[1] - b[1]) * 1.045).toFixed(2)] })
  const lightAt = E.project(cam, [-64, 2.2 + 7.95 * 1.85, -100])
  return shot(scene, cam, W, H, { hours: { dusk: { uniforms: { sun: new T.Vector2(0.36, 0.842), glit: V(0.36, 0.018, 0.16) } }, night: { uniforms: { sun: new T.Vector2(0.40, 0.93), moon: V(0.40, 0.93, 0.036), glit: V(0.40, 0.008, 0.13), ray: new T.Vector4(lightAt[0] / 100, 1 - lightAt[1] / 100, 0.12, 0.62), rayz: 90 } } }, gs: 1.5, center: [0, 4, -24], extent: 88, comp: SEA, nodes: { plots, way, stand }, uniforms: { hazeA: V(0.70, 0.87, 0.94), hazeB: V(1.0, 0.94, 0.80), lit: V(1.22, 1.13, 0.94), dim: V(0.55, 0.65, 0.80) } })
}
