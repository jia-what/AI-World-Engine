// Five houses that belong to no particular scenario. A new scenario without a building of its own gets one of these.
import * as T from 'three'
import { K, rnd, group, mesh, many, box, cyl, ball, plate, sweep, cloth, treeShape, pineShape, shrub, plant, stoneWall, terrace, gable, chimney, win, door, awning, house, BUSH, lantern, barrel, crate, pot, bench, fence, board, ivy, OLIVE } from './kit.js'
import { mix } from './engine.js'
const CREAM = '#fbf1dc', TREE = treeShape(43, { n: 4200, size: 0.4 }), TREE2 = treeShape(59, { n: 4200, size: 0.4, pal: OLIVE, wide: 0.85 }), PINE = pineShape(27)
const ring = (R, r, c, kind, x, y, z, arc = 6.2832) => mesh(new T.TorusGeometry(R, r, 10, 36, arc), c, kind, x, y, z)
const rope = (pts, r, c, kind = K.WOOD) => mesh(sweep(pts, () => r, { seg: 10, steps: 30 }), c, kind)
const bunting = (x0, y0, z0, x1, y1, z1, cs) => { rope([[x0, y0, z0], [(x0 + x1) / 2, (y0 + y1) / 2 - 0.35, (z0 + z1) / 2], [x1, y1, z1]], 0.018, '#5b4636'); const n = 9; for (let i = 0; i < n; i++) { const t = (i + 0.5) / n, m = plate([[-0.15, 0], [0.15, 0], [0, -0.34]], 0.015, cs[i % cs.length], K.CLOTH, x0 + (x1 - x0) * t, y0 + (y1 - y0) * t - 1.4 * t * (1 - t), z0 + (z1 - z0) * t, 0); m.rotation.y = -Math.atan2(z1 - z0, x1 - x0) } }
const sack = (x, z, s = 1, c = '#d9c08f', y = 0) => group(() => { mesh(sweep([[0, 0, 0], [0.02, 0.4, 0], [0, 0.75, 0], [0.02, 0.98, 0]], (t) => 0.1 + 0.26 * Math.sin(Math.min(1, t * 1.25 + 0.12) * 3.0) ** 0.55, { seg: 26, steps: 24, disp: (q, t) => 0.05 * Math.sin(q * 5 + t * 6) }), c, K.CLOTH); ring(0.12, 0.03, '#8a5b3a', K.CLOTH, 0.01, 0.84, 0).rotation.x = Math.PI / 2 }, x, y, z, rnd() * 3, s)
const wheel = (R, c, x, y, z) => group((g) => { ring(R, R * 0.12, c, K.WOOD, 0, 0, 0); cyl(0, 0, 0, R * 0.17, R * 0.17, 0.16, c).rotation.x = Math.PI / 2; for (let i = 0; i < 4; i++) { const b = box(0, 0, 0, 0.06, R * 1.9, 0.06, c); b.position.set(0, 0, 0); b.rotation.z = (i * Math.PI) / 4 } }, x, y, z)

/** A thick straw roof: bundles laid in rows, each row lapping over the one below. */
function thatch(x, y, z, w, d, rise, { over = 0.55, wall = '#f0e2c4' } = {}) {
  group(() => {
    const half = d / 2 + over, ang = Math.atan2(rise, d / 2), len = half / Math.cos(ang), W = w + over * 1.6, straw = () => mix(mix('#e0b95f', '#b98a3e', rnd()), '#7d5d30', rnd() < 0.18 ? 0.5 : 0)
    for (const s of [0, Math.PI]) group(() => { const f = group(() => {
      box(0, -0.04, -len / 2, W, 0.32, len, '#a37c3a', K.WOOD, 0.14); const l = [], rows = Math.round(len / 0.34)
      for (let r = 0; r < rows; r++) for (let i = 0; i < W / 0.055; i++) l.push({ x: -W / 2 + i * 0.055 + (rnd() - 0.5) * 0.05, y: 0.32 + rnd() * 0.07, z: -(r + 0.3) * (len / rows) + (rnd() - 0.5) * 0.2, rx: 0.11, ry: (rnd() - 0.5) * 0.12, sx: 0.06, sy: 0.05, sz: 0.62 + rnd() * 0.25, c: straw() })
      for (let i = 0; i < W / 0.045; i++) l.push({ x: -W / 2 + i * 0.045, y: 0.08 + rnd() * 0.16, z: 0.02 + rnd() * 0.06, rx: 0.5 + rnd() * 0.3, sx: 0.05, sy: 0.05, sz: 0.36, c: mix(straw(), '#7d5d30', 0.25) })
      many(new T.BoxGeometry(1, 1, 1), l, K.WOOD); for (const q of [0.22, 0.55]) { const p = cyl(0, 0, 0, 0.045, 0.045, W * 0.98, '#8a6134', K.WOOD, 8); p.position.set(0, 0.42, -len * q); p.rotation.z = Math.PI / 2 }
    }); f.position.set(0, rise - Math.tan(ang) * half, half); f.rotation.x = ang }, 0, 0, 0, s)
    mesh(sweep([[-W / 2 - 0.05, rise + 0.3, 0], [0, rise + 0.36, 0], [W / 2 + 0.05, rise + 0.3, 0]], () => 0.27, { seg: 26, steps: 60, disp: (q, t) => 0.1 * Math.sin(t * 60) ** 2 }), '#c2954a', K.WOOD)
    for (let i = 0; i < Math.round(W / 0.62); i++) for (const s of [-1, 1]) { const b = box(0, 0, 0, 0.06, 0.95, 0.06, '#7a5230'); b.position.set(-W / 2 + 0.35 + i * 0.62, rise + 0.36, 0); b.rotation.x = s * 0.95 }
    for (const s of [-1, 1]) { const t = plate([[-d / 2, 0], [d / 2, 0], [0, rise]], 0.12, wall, K.PLASTER, s * (w / 2 - 0.06), 0, 0, 0); t.rotation.y = Math.PI / 2 }
  }, x, y, z)
}
/** Walls of stacked round logs that cross at the corners. */
function logs(x, z, w, h, d, c = '#b07a45') {
  group(() => {
    box(0, 0, 0, w - 0.1, h, d - 0.1, '#6d4a2f'); const R = 0.17, n = Math.round(h / (R * 1.86)), l = [], cut = []
    const put = (a, y, b, len, turn) => { const c2 = mix(c, rnd() < 0.5 ? '#d9a565' : '#7c5231', rnd() * 0.55), r = R * (0.96 + rnd() * 0.1), o = turn ? { rx: Math.PI / 2 } : { rz: Math.PI / 2 }; l.push({ x: a, y, z: b, ...o, sx: r, sy: len, sz: r, c: c2 }); cut.push({ x: a, y, z: b, ...o, sx: r * 0.8, sy: len + 0.02, sz: r * 0.8, c: '#e6c189' }) }
    for (let i = 0; i < n; i++) { const y = R + (i * h) / n; for (const s of [-1, 1]) { put(0, y, (s * d) / 2, w + 0.75, false); put((s * w) / 2, y + R * 0.9, 0, d + 0.75, true) } }
    many(new T.CylinderGeometry(1, 1, 1, 16), l, K.WOOD); many(new T.CylinderGeometry(1, 1, 1, 14), cut, K.WOOD)
  }, x, 0, z)
}

export const homes = {
  /** Thatched cottage */
  thatch() {
    terrace(-1.2, 1.5, 2.0, 4.6); house(-0.3, -0.6, 5.6, 2.75, 4.4, '#f6ead0', { foot: 0.75 }); thatch(-0.3, 2.65, -0.6, 5.6, 4.4, 2.8, { wall: '#f6ead0', over: 0.36 }); chimney(-2.2, 4.0, -1.2, 2.2)
    group(() => { box(0, 0, 0, 1.5, 1.2, 1.6, '#f6ead0', K.PLASTER); win(0, 0.22, 0.82, 0.72, 0.78, { lit: 0.55, flowers: true }); thatch(0, 1.05, 0.2, 1.1, 1.7, 0.95, { over: 0.32, wall: '#f6ead0' }) }, 0.75, 3.05, 1.0)
    door(0.15, 1.62, { c: '#8a4f35', glass: true, h: 1.75 }); for (const x of [-1.85, 1.75]) win(x, 0.85, 1.62, 0.85, 1.0, { shut: '#5b86a0', flowers: true, lit: 0.45, curtain: CREAM }); group(() => { win(-1.0, 0.85, 0, 0.8, 1.0, { shut: '#5b86a0' }); win(1.1, 0.85, 0, 0.8, 1.0, { shut: '#5b86a0', flowers: true }) }, -3.12, 0, -0.6, -Math.PI / 2)
    group(() => { cyl(0, 0, 0, 0.62, 0.66, 0.16, '#a99b88', K.STONE, 30); for (let q = 0; q < 10; q++) group(() => stoneWall(-0.2, 0.2, 0, 0.75, 0.6, '#b9ae9a', 0.24, 0.16), 0, 0, 0, (q / 10) * 6.283); cyl(0, 0.3, 0, 0.5, 0.5, 0.05, '#4f8fa6', K.GLASS, 26); for (const s of [-1, 1]) box(s * 0.62, 0, 0, 0.1, 1.9, 0.1, '#74492f'); const r = cyl(0, 0, 0, 0.08, 0.08, 1.24, '#8c6240'); r.position.set(0, 1.4, 0); r.rotation.z = Math.PI / 2; rope([[0.1, 1.38, 0.08], [0.1, 1.0, 0.08]], 0.02, '#d9c08f', K.CLOTH); cyl(0.1, 0.78, 0.08, 0.14, 0.11, 0.24, '#8c6240'); thatch(0, 1.72, 0, 1.3, 0.9, 0.5, { over: 0.16 }) }, 3.0, 0, 2.7)
    fence([[-4.1, 1.8], [-4.1, 4.3], [-1.5, 4.3]]); for (let i = 0; i < 9; i++) shrub(BUSH[i % 3], -3.65 + (i % 3) * 0.8, 0, 2.4 + Math.floor(i / 3) * 0.7, 0.44, i); barrel(-3.75, 0.7, 0.9); lantern(0.85, 2.1, 1.85); bench(-1.95, 2.15, 0); shrub(BUSH[1], 3.2, 0, 0.7, 0.85); plant(TREE, 3.7, 0, -1.9, 0.82); plant(TREE2, -4.3, 0, -2.6, 0.62); ivy(1.9, 2.5, 0.3, 2.3, 1.72, 220)
  },
  /** Log cabin */
  cabin() {
    logs(-0.4, -0.9, 5.4, 3.0, 4.0); gable(-0.4, 2.95, -0.9, 5.4, 4.0, 2.4, '#8a5a3c', { wall: '#b98550', kind: K.WOOD, over: 0.6 }); chimney(-2.4, 0, -2.4, 6.3, '#a99b88')
    { const l = []; for (let i = 0; i < 26; i++) l.push({ x: -3.6 + i * 0.256, y: 0.26, z: 2.2, sx: 0.24, sy: 0.09, sz: 2.0, c: mix('#b98a5c', '#8c6240', rnd()) }); many(new T.BoxGeometry(1, 1, 1), l, K.WOOD); box(-0.4, 0, 2.2, 6.4, 0.22, 1.9, '#6d4a33') }
    for (const x of [-3.4, -1.3, 0.75, 2.6]) { mesh(sweep([[x, 0.3, 3.05], [x + 0.03, 1.4, 3.05], [x, 2.55, 3.05]], (t) => 0.11 - 0.02 * t, { seg: 12, disp: (q, t) => 0.08 * Math.sin(q * 3 + t * 9) }), '#a5733f', K.WOOD); for (const s of [-1, 1]) { const b = box(0, 0, 0, 0.07, 0.72, 0.07, '#8c6240'); b.position.set(x + s * 0.24, 2.28, 3.05); b.rotation.z = -s * 0.8 } }
    group((g) => { g.rotation.x = 0.26; box(0, 0, 0, 6.7, 0.1, 2.1, '#6d4a33'); const l = []; for (let r = 0; r < 5; r++) for (let i = 0; i < 20; i++) l.push({ x: -3.2 + i * 0.337 + (r % 2) * 0.1, y: 0.15, z: 0.88 - r * 0.42, rx: 0.1, sx: 0.32, sy: 0.05, sz: 0.52, c: mix('#8a5a3c', rnd() < 0.5 ? '#b98a5c' : '#5d3b28', rnd() * 0.5) }); many(new T.BoxGeometry(1, 1, 1), l, K.WOOD) }, -0.4, 2.72, 2.25)
    for (const [a, b] of [[-3.4, -1.3], [0.75, 2.6]]) { for (const y of [0.65, 1.05]) { const r = cyl(0, 0, 0, 0.045, 0.045, b - a, '#a5733f', K.WOOD, 10); r.position.set((a + b) / 2, y, 3.05); r.rotation.z = Math.PI / 2 } for (let i = 1; i < 6; i++) cyl(a + ((b - a) * i) / 6, 0.3, 3.05, 0.03, 0.03, 0.75, '#a5733f', K.WOOD, 8) }
    door(-0.35, 1.32, { c: '#4d7347', glass: true, h: 1.85, arch: false, y: 0.3, step: false }); for (const x of [-2.2, 1.45]) win(x, 1.0, 1.34, 0.95, 1.05, { shut: '#b5402f', lit: 0.6, curtain: CREAM }); group(() => { win(0, 1.0, 0, 0.95, 1.05, { shut: '#b5402f', flowers: true, lit: 0.3 }) }, -3.32, 0, -0.9, -Math.PI / 2); for (let i = 0; i < 2; i++) box(-0.3, i * 0.12, 3.75 - i * 0.3, 1.7, 0.14, 0.45, '#a5764c')
    { const l = []; for (let r = 0; r < 5; r++) for (let i = 0; i < 9 - (r % 2); i++) l.push({ x: 3.25 + (r % 2) * 0.12 + i * 0.235, y: 0.14 + r * 0.21, z: 0.5, rx: Math.PI / 2, sx: 0.115, sy: 0.85 + rnd() * 0.1, sz: 0.115, c: mix('#8a5b3a', '#6d4a33', rnd()) }); many(new T.CylinderGeometry(1, 1, 1, 14), l, K.WOOD); many(new T.CylinderGeometry(1, 1, 1, 14), l.map((q) => ({ ...q, sx: 0.09, sz: 0.09, sy: q.sy + 0.02, c: '#e6c189' })), K.WOOD) }
    group(() => { cyl(0, 0, 0, 0.36, 0.42, 0.5, '#8a5b3a', K.WOOD, 24); cyl(0, 0.5, 0, 0.34, 0.34, 0.02, '#e6c189', K.WOOD, 24); const h = box(0, 0, 0, 0.06, 1.0, 0.06, '#c79a5e'); h.position.set(0.25, 0.92, 0); h.rotation.z = -0.55; plate([[-0.04, 0.1], [0.2, 0.16], [0.24, -0.16], [-0.04, -0.06]], 0.06, '#b9bdb9', K.METAL, -0.06, 0.56, 0) }, 3.4, 0, 2.7, 0.3)
    lantern(-1.3, 1.95, 3.2, 0.9); lantern(0.75, 1.95, 3.2, 0.9); barrel(-3.9, 1.5); pot(-1.2, 3.75, 1, 0); shrub(BUSH[2], -4.3, 0, 0.3, 0.8); plant(PINE, 4.0, 0, -2.0, 0.92); plant(PINE, -4.4, 0, -2.3, 0.74); plant(PINE, 3.2, 0, -3.1, 0.66)
  },
  /** Windmill */
  mill() {
    terrace(-2.2, 1.4, 2.2, 4.6); const H = 6.0, rad = (y) => 2.25 - (0.85 * y) / H
    group(() => {
      mesh(sweep([[0, 0, 0], [0, 2, 0], [0, 4, 0], [0, H, 0]], (t) => rad(t * H), { seg: 56, steps: 40 }), '#f6ead0', K.PLASTER)
      for (let r = 0; r < 4; r++) for (let i = 0; i < 24; i++) { const a = ((i + (r % 2) * 0.5) / 24) * 6.283, m = box(0, 0, 0, 0.6, 0.32, 0.26, mix('#b9ae9a', '#8f8578', rnd()), K.STONE, 0.09); m.position.set(Math.sin(a) * (rad(r * 0.32) + 0.02), 0.17 + r * 0.32, Math.cos(a) * (rad(r * 0.32) + 0.02)); m.rotation.y = a }
      door(0, 2.2, { c: '#a5472f', glass: true, h: 1.75 }); for (const [y, a, f] of [[2.35, -0.62, 1], [2.35, 0.62, 1], [4.45, 0, 0], [1.1, -1.25, 1], [3.9, -1.2, 0]]) group(() => win(0, 0, 0, 0.62, 0.85, { shut: y > 3 ? undefined : '#4a719c', flowers: !!f, lit: 0.45 }), Math.sin(a) * (rad(y + 0.4) + 0.06), y, Math.cos(a) * (rad(y + 0.4) + 0.06), a)
      ring(rad(3.55) + 0.05, 0.09, '#74492f', K.WOOD, 0, 3.6, 0).rotation.x = Math.PI / 2; ring(rad(H) + 0.1, 0.14, '#74492f', K.WOOD, 0, H, 0).rotation.x = Math.PI / 2
      mesh(new T.ConeGeometry(1.85, 1.95, 40), '#b9553c', K.TILE, 0, H + 1.0, 0); { const l = []; for (let r = 0; r < 7; r++) { const q = (r + 0.4) / 7.4, R = 1.88 * (1 - q), n = Math.max(6, Math.round((6.283 * R) / 0.3)); for (let i = 0; i < n; i++) { const a = ((i + (r % 2) * 0.5) / n) * 6.283; l.push({ x: Math.sin(a) * R, y: H + 0.06 + q * 1.95, z: Math.cos(a) * R, ry: a, rx: 0.8, sx: ((6.283 * R) / n) * 0.96, sy: 0.07, sz: 0.44, c: mix('#b9553c', rnd() < 0.5 ? '#e08a5c' : '#83351f', rnd() * 0.5) }) } } many(new T.BoxGeometry(1, 1, 1), l, K.TILE) } ball(0, H + 2.05, 0, 0.13, '#e3b04c', K.METAL)
      // Four lattice sails on a hub in front of the cap
      const ax = cyl(0, 0, 0, 0.17, 0.2, 1.5, '#74492f', K.WOOD, 16); ax.position.set(0, H - 0.25, 1.75); ax.rotation.x = Math.PI / 2
      group((g) => { g.rotation.z = 0.42; const c = cyl(0, 0, 0, 0.34, 0.34, 0.36, '#8c6240', K.WOOD, 24); c.position.set(0, 0, 0); c.rotation.x = Math.PI / 2; ball(0, 0, 0.24, 0.17, '#e3b04c', K.METAL)
        for (let i = 0; i < 4; i++) group((s) => { s.rotation.z = (i * Math.PI) / 2; box(0, 0.1, 0, 0.13, 3.7, 0.12, '#74492f'); for (let k = 0; k < 8; k++) box(0.42, 0.85 + k * 0.4, 0, 0.92, 0.055, 0.06, '#8c6240', K.WOOD, 0.01); for (const x of [0.45, 0.86]) box(x, 0.82, 0, 0.055, 2.9, 0.06, '#8c6240', K.WOOD, 0.01); mesh(cloth((u, v) => [0.08 + u * 0.76, 0.95 + v * 2.55, -0.06 - 0.07 * Math.sin(u * 3.1) * (0.6 + 0.4 * Math.sin(v * 9))], 12, 30, (u, v) => (Math.floor(v * 6) % 2 ? '#fbf1dc' : i % 2 ? '#e2a93f' : '#c9503c')), '#fff', K.CLOTH, 0, 0, 0, { vc: true, emit: 0.3 }) }) }, 0, H - 0.25, 2.55)
    }, -0.7, 0, -0.5)
    house(2.6, -0.8, 2.8, 2.0, 3.2, '#e8cfa0'); gable(2.6, 1.95, -0.8, 2.8, 3.2, 1.35, '#b9553c', { wall: '#e8cfa0' }); win(2.7, 0.8, 0.82, 1.1, 0.85, { cols: 3, lit: 0.5, shut: '#4a719c' })
    sack(1.35, 2.35, 1); sack(1.95, 2.15, 0.95, '#cdb07a'); sack(1.7, 2.75, 0.85, '#e2cda0'); sack(1.65, 2.35, 0.8, '#d9c08f', 0.72); wheel(0.62, '#a5733f', 3.75, 0.62, 1.05).rotation.x = -0.18
    { const l = []; for (let k = 0; k < 3; k++) for (let i = 0; i < 70; i++) { const a = rnd() * 6.283, r = rnd() * 0.24; l.push({ x: 3.0 + k * 0.62 + Math.cos(a) * r, y: 0.55 + rnd() * 0.1, z: 3.1 - (k % 2) * 0.4 + Math.sin(a) * r, rz: -Math.cos(a) * r * 0.9, rx: Math.sin(a) * r * 0.9, sx: 0.035, sy: 1.1, sz: 0.035, c: mix('#e8c25e', '#b98a3e', rnd()) }) } many(new T.BoxGeometry(1, 1, 1), l, K.WOOD); for (let k = 0; k < 3; k++) ring(0.26, 0.045, '#a5472f', K.CLOTH, 3.0 + k * 0.62, 0.55, 3.1 - (k % 2) * 0.4).rotation.x = Math.PI / 2 }
    fence([[-4.2, 1.4], [-4.2, 4.2], [-2.5, 4.2]]); shrub(BUSH[0], -3.7, 0, 2.2, 0.7); shrub(BUSH[1], -3.4, 0, 3.4, 0.55); lantern(-2.35, 1.8, 3.6, 1.1, 1.8); pot(-1.75, 2.55, 0.95, 1); pot(0.35, 2.55, 0.95, 0); plant(TREE2, 4.2, 0, -2.8, 0.7); plant(TREE, -4.2, 0, -2.2, 0.7)
  },
  /** Row of narrow town houses */
  row() {
    terrace(-4.4, 4.4, 1.7, 3.9); const three = [[-2.75, 4.9, '#e39a6f', '#8f4a35', '#3f6d68', 1.9], [0, 6.3, '#86aebc', '#47637e', '#f3e6cb', 2.2], [2.75, 5.3, '#eccf86', '#a5472f', '#5e7f4c', 1.9]]
    three.forEach(([x, h, wall, roof, trim, rise], k) => {
      house(x, -0.8, 2.7, h, 4.4, wall, { foot: 0.7 }); group(() => gable(0, h - 0.05, 0, 4.4, 2.7, rise, roof, { wall, over: 0.26 }), x, 0, -0.8, -Math.PI / 2); chimney(x + 0.75, h + 0.5, -2.0, 1.7)
      for (const y of [2.75, ...(h > 6 ? [4.55] : [])]) { box(x, y - 0.42, 1.44, 2.8, 0.14, 0.16, '#e9dcc0', K.STONE); for (const s of [-0.62, 0.62]) win(x + s, y, 1.42, 0.66, 1.05, { shut: k === 1 ? undefined : trim, flowers: (k + (s > 0 ? 1 : 0)) % 2 === 0, lit: s > 0 ? 0.55 : 0.15, curtain: CREAM }) } win(x, h + 0.35, 1.44, 0.6, 0.62, { arch: true, lit: 0.45 })
      door(x + (k === 1 ? -0.55 : 0.6), 1.42, { c: k === 1 ? '#c9503c' : trim, glass: true, h: 1.8, w: 0.85 }); win(x + (k === 1 ? 0.6 : -0.62), 0.95, 1.42, 0.85, 1.05, { lit: 0.6, cols: 2, flowers: k !== 1, frame: '#f4ead2' })
    }); awning(0.6, 2.35, 1.45, 1.3, 0.85, '#c9503c', CREAM, { n: 5, drop: 0.4 }); group(() => { for (const y of [0.95, 2.9]) for (const z of [-1.2, 1.1]) win(z, y, 0, 0.75, 1.05, { shut: '#3f6d68', curtain: CREAM, flowers: y < 2 }) }, -4.13, 0, -0.8, -Math.PI / 2)
    group(() => { cyl(0, 0, 0, 0.3, 0.32, 0.14, '#3f3a38', K.METAL, 24); cyl(0, 0.14, 0, 0.27, 0.27, 1.05, '#c9402f', K.METAL, 26); mesh(new T.SphereGeometry(0.31, 26, 12, 0, 6.283, 0, 1.57), '#c9402f', K.METAL, 0, 1.19, 0).scale.y = 0.55; box(0, 0.95, 0.25, 0.32, 0.06, 0.06, '#3f3a38', K.METAL); box(0, 0.62, 0.26, 0.26, 0.2, 0.03, '#f6efdd', K.PLASTER) }, -1.45, 0, 3.0, 0.2)
    group((g) => { g.rotation.z = 0; const c = '#3f7d78'; for (const x of [-0.55, 0.55]) wheel(0.36, '#3f3a38', x, 0.36, 0); rope([[-0.55, 0.36, 0], [-0.2, 0.85, 0], [0.4, 0.88, 0], [0.55, 0.36, 0]], 0.03, c, K.METAL); rope([[-0.2, 0.85, 0], [0.0, 0.36, 0], [0.4, 0.88, 0]], 0.03, c, K.METAL); rope([[0.4, 0.88, 0], [0.38, 1.1, 0], [0.55, 1.12, 0]], 0.025, '#3f3a38', K.METAL); box(-0.22, 0.95, 0, 0.26, 0.07, 0.14, '#74492f', K.CLOTH); box(0.68, 0.85, 0, 0.3, 0.24, 0.3, '#c79a5e') }, 1.5, 0.05, 2.75, 0.12)
    for (const x of [-3.9, 3.95]) lantern(x, 2.0, 3.4, 1.15, 2.0); bench(3.2, 2.7, -0.05); pot(-0.95, 2.1, 1, 0); pot(-3.2, 2.2, 1, 1); pot(2.75, 2.05, 0.9, 1); shrub(BUSH[1], -4.6, 0, 1.6, 0.75); plant(TREE, 4.7, 0, -1.4, 0.7); ivy(-4.05, -3.3, 0.3, 4.2, 1.52, 420)
  },
  /** Market of tents and stalls */
  market() {
    terrace(-4.4, 4.4, 1.2, 4.6); const A = '#c9503c', B = '#3f7d78', G = '#e2a93f'
    // The big tent
    group(() => {
      const R = 2.75, n = 12; mesh(cloth((u, v) => { const a = u * 6.2832, open = 0, f = 0.05 * Math.sin(a * n); return [Math.sin(a) * (R - 0.25 + 0.12 * v + f), 2.55 * (1 - v), Math.cos(a) * (R - 0.25 + 0.12 * v + f)] }, 216, 12, (u) => (Math.floor(u * n * 2) % 2 ? CREAM : A)), '#fff', K.CLOTH, 0, 0, 0, { vc: true })
      mesh(cloth((u, v) => { const a = u * 6.2832, q = Math.min(1, v / 0.9), k = Math.max(0, (v - 0.9) / 0.1), r = 0.12 + (R + 0.1) * q ** 1.12; return [Math.sin(a) * r, 5.3 - 2.75 * q ** 0.8 - k * (0.2 + 0.18 * Math.abs(Math.sin(a * n))), Math.cos(a) * r] }, 240, 40, (u, v) => (v > 0.9 ? G : Math.floor(u * n * 2) % 2 ? CREAM : A)), '#fff', K.CLOTH, 0, 0, 0, { vc: true })
      cyl(0, 5.1, 0, 0.05, 0.06, 1.5, '#74492f', K.WOOD, 10); mesh(cloth((u, v) => [0.05 + u * 1.15, 6.5 - v * 0.55 - 0.12 * u + 0.06 * Math.sin(u * 7), 0.1 * Math.sin(u * 6)], 24, 8, (u, v) => (Math.abs(v - 0.5) < 0.16 ? CREAM : B)), '#fff', K.CLOTH, 0, 0, 0, { vc: true, emit: 0.3 }); ball(0, 6.65, 0, 0.1, '#e3b04c', K.METAL)
      // Doorway with its flaps tied back
      box(0, 0, R - 0.24, 1.5, 2.1, 0.3, '#f3c77c', K.GLASS, 0.02).userData.emit = 0.5; for (const s of [-1, 1]) mesh(cloth((u, v) => [s * (0.86 - u * (0.24 + 0.55 * (1 - Math.min(1, v * 1.5)) ** 1.5)), 2.35 * (1 - v), R + 0.04 + 0.05 * Math.sin(u * 14)], 20, 20, (u) => (u > 0.85 ? G : B)), '#fff', K.CLOTH, 0, 0, 0, { vc: true, emit: 0.15 })
    }, 0.1, 0, -1.7)
    const stall = (x, z, ry, a, goods) => group(() => {
      for (const s of [-1, 1]) for (const [q, h] of [[-0.6, 2.5], [0.62, 2.15]]) cyl(s * 1.12, 0, q, 0.055, 0.065, h, '#8c6240', K.WOOD, 10); box(0, 0, 0.1, 2.3, 0.82, 0.95, '#a5764c'); for (let i = 0; i < 9; i++) box(-1.02 + i * 0.255, 0.05, 0.6, 0.235, 0.74, 0.04, mix('#b98a5c', '#8c6240', rnd()), K.WOOD, 0.01); box(0, 0.82, 0.12, 2.5, 0.07, 1.15, '#c79a5e')
      awning(0, 2.62, -0.62, 2.65, 1.75, a, CREAM, { n: 7, drop: 0.55 }); goods.forEach(([c, r], i) => { const gx = -0.8 + i * 0.8; group((g) => { g.rotation.x = 0.32; box(0, 0, 0, 0.7, 0.16, 0.62, '#b98a5c'); const l = []; for (let k = 0; k < 30; k++) l.push({ x: (rnd() - 0.5) * 0.55, y: 0.17 + rnd() * 0.12, z: (rnd() - 0.5) * 0.48, s: r * (0.9 + rnd() * 0.25), c: mix(c, rnd() < 0.5 ? '#ffffff' : '#5b2f1c', rnd() * 0.25) }); many(new T.SphereGeometry(1, 14, 11), l, K.CLOTH) }, gx, 0.95, 0.25) })
      const h = rope([[-1.0, 2.05, 0.6], [0, 1.9, 0.62], [1.0, 2.05, 0.6]], 0.015, '#5b4636'); for (let i = 0; i < 5; i++) ball(-0.8 + i * 0.4, 1.88, 0.62, 0.06, ['#c9402f', '#f0c766', '#8fb35e'][i % 3], K.CLOTH, [1, 1.7, 1])
    }, x, 0, z, ry)
    stall(-3.0, 1.9, 0.12, B, [['#d9402f', 0.085], ['#e8963a', 0.09], ['#8fb35e', 0.085]]); stall(3.1, 1.9, -0.12, G, [['#f0c74f', 0.085], ['#8a4a78', 0.07], ['#d9663a', 0.09]])
    for (const x of [-1.35, 1.45]) { cyl(x, 0, 3.6, 0.05, 0.07, 3.0, '#74492f', K.WOOD, 10); ball(x, 3.05, 3.6, 0.09, '#e3b04c', K.METAL) } bunting(-1.35, 2.95, 3.6, 1.45, 2.95, 3.6, [A, G, B, CREAM]); bunting(-4.1, 2.6, 1.4, -1.35, 2.95, 3.6, [G, CREAM, A, B]); bunting(1.45, 2.95, 3.6, 4.3, 2.6, 1.4, [B, A, CREAM, G])
    crate(-1.75, 3.85, 0.55, 0.25, '#d9402f'); crate(-2.35, 4.05, 0.5, -0.2, '#e8963a'); crate(2.0, 3.95, 0.55, -0.15, '#8fb35e'); barrel(2.75, 3.7, 0.85); sack(3.35, 3.75, 0.8); sack(3.8, 3.45, 0.75, '#cdb07a'); lantern(-1.35, 2.2, 3.72, 0.9); lantern(1.45, 2.2, 3.72, 0.9)
    shrub(BUSH[0], -4.5, 0, 0.3, 0.8); shrub(BUSH[1], 4.5, 0, 0.3, 0.8); plant(TREE, -4.1, 0, -2.6, 0.78); plant(TREE2, 4.3, 0, -2.7, 0.75)
  },
}
