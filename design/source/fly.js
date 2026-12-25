// One unbroken camera move: from the map, down to the restaurant, through its door and up to the learner's table.
import * as T from 'three'
import * as E from './engine.js'
import { K, rnd, reseed, group, box, ball, door, facing } from './kit.js'
import { places } from './places.js'
import { traveller, comp, finish, land, sprite, shot, mesh2, FRAME } from './world.js'
import { inside, DOOR } from './inn.js'
import { alone, WALK } from './pass.js'
const { smooth, mix } = E, V = (x, y, z) => new T.Vector3(x, y, z)
const swap = (s, list) => { for (const [a, b] of list) { if (!s.includes(a)) throw new Error('shader text missing: ' + a); s = s.replaceAll(a, b) } return s }
const vary = (c, k = 0.12) => mix(c, rnd() < 0.5 ? '#ffffff' : '#2a1d18', rnd() * k)

export const TURN = 0.42, SHRINK = 0.86, SIZE = 1.25 * SHRINK, SPOT = [16, 2.6, -13], AXIS = -0.7, SILL = 1.56, ROOMZ = 5.3
const PORTAL = 9999991, pid = V(((PORTAL * 97) % 251) / 255, ((PORTAL * 57) % 241) / 255, ((PORTAL * 31) % 239) / 255), { w, h } = DOOR
/** Two door leaves on hinges; swing(angle) turns them inward. */
const leavesOf = () => { const hinge = []; for (const s of [-1, 1]) { const a = w / 2; hinge.push([s, group(() => group(() => {
  for (let i = 0; i < 4; i++) box(-a / 2 + (a * (i + 0.5)) / 4, 0, 0, a / 4 - 0.008, h, 0.06, vary('#4d7347', 0.1)); for (const q of [-1, 1]) box(q * (a / 2 - 0.05), 0, 0.04, 0.1, h, 0.05, '#3f6239'); for (const y of [0, 0.82, h - 0.12]) box(0, y, 0.04, a, 0.12, 0.05, '#3f6239')
  box(0, 0.94, 0.035, a - 0.2, h - 1.06, 0.03, '#f6cf7c', K.GLASS, 0.005).userData.emit = 0.75; box(0, 0.94, 0.06, 0.035, h - 1.06, 0.03, '#3f6239'); for (const y of [1.33, 1.72]) box(0, y, 0.06, a - 0.2, 0.035, 0.03, '#3f6239')
  box(-s * (a / 2 - 0.09), 0.78, 0.09, 0.05, 0.34, 0.03, '#d9a441', K.METAL); ball(-s * (a / 2 - 0.09), 0.98, 0.13, 0.05, '#e3b04c', K.METAL) }, -s * w / 4, 0, 0), s * w / 2, 0, 0)]) }
  return (deg) => { for (const [s, g] of hinge) g.rotation.y = (-s * deg * Math.PI) / 180 } }
/** The restaurant with its double door, exactly as it stands in the shot. */
const seedOf = (n) => reseed(1000 + n.length * 77 + n.charCodeAt(0))
const inn = () => { let swing; seedOf('restaurant'); facing.v = [0.2, 0.7, 1]; places.restaurant(() => { door(AXIS, 1.32, { c: '#4d7347', h, w }); group(() => { swing = leavesOf() }, AXIS, 0, 1.6) }); return swing }
export const house = (W, H) => { const o = places.restaurant, keep = places.restaurant; let n = 0; places.restaurant = (a) => (a || n++ ? keep(a) : inn()); try { return sprite('restaurant')(W, H) } finally { places.restaurant = o } }
/** The traveller waiting on the road, looking at the door. */
export const wait = alone((scene) => { scene.add(group(() => traveller({ ph: 0, still: true, dy: 0, face: [0, 0.2, -1] }), 0, 0, 0, Math.PI + TURN)) }, WALK, 0.27)

const faded = (g) => g.traverse((o) => { if (!o.isMesh) return; const f = (c) => { const l = c.r * 0.3 + c.g * 0.59 + c.b * 0.11; return c.setRGB(...[c.r, c.g, c.b].map((q) => (l + (q - l) * 0.5) * 0.93)) }, c = new T.Color(); o.userData.c = '#' + f(new T.Color(o.userData.c)).getHexString(); for (const at of [o.instanceColor, o.userData.vc && o.geometry.attributes.color]) if (at) { if (at !== o.instanceColor) { o.geometry = o.geometry.clone() } const b = at === o.instanceColor ? at : o.geometry.attributes.color; for (let i = 0; i < b.count; i++) { c.setRGB(b.getX(i), b.getY(i), b.getZ(i)); f(c); b.setXYZ(i, c.r, c.g, c.b) } } })

// ---- the set
let set
export function build(W, H) {
  if (set) return set; let hgt, swing
  const posed = [], base = new T.Group(); base.position.set(...SPOT); base.rotation.y = TURN; base.scale.setScalar(SIZE); base.updateMatrixWorld(true)
  const out = land({ figure: false, more: (f) => { hgt = f } })(W, H), scene = out.scene, P = [[-32, -1], [-19, -14], [0, -5], [16, -13], [31, -31], [-13, -42]], S = [1.22, 1.22, 1.3, 1.25, 1.4, 1.45], Y = [2, 3.4, 1.2, 2.6, 6.5, 5.5]
  ;['coffee', 'directions', 'hotel', '', 'airport', 'clothes'].forEach((n, i) => { if (!n) return; seedOf(n); facing.v = [0.2, 0.7, 1]; const g = group(() => { places[n]() }, P[i][0], Y[i], P[i][1], TURN, S[i] * SHRINK); if (n === 'clothes') faded(g); scene.add(g); posed.push(g) })
  const home = group(() => { swing = inn(); const p = mesh2(new T.PlaneGeometry(w, h - 0.04), '#000', K.PLASTER); p.userData.id = PORTAL; p.position.set(AXIS, 0.04 + (h - 0.04) / 2, SILL); home0.portal = p; }, ...SPOT, TURN, SIZE); home.add(home0.portal); scene.add(home, base); posed.push(home); for (const g of posed) g.userData.rest = [g.position.clone(), g.quaternion.clone(), g.scale.x]
  const room = inside(W, H); let swing2; const g2 = group(() => { box(0, -0.06, ROOMZ - 0.25, 2.2, 0.06, 0.9, '#8c5a38'); group(() => { swing2 = leavesOf() }, 0, 0, ROOMZ + 0.04) }); room.scene.add(g2); g2.traverse((o) => { o.castShadow = false })
  return (set = { out, scene, home: base, posed, room, hgt, swing: (d) => { swing(d); swing2(d) } })
}
const home0 = {}

// ---- the move
const ease = (up, down) => { const n = 400, l = [0]; for (let i = 1; i <= n; i++) { const x = (i - 0.5) / n; l.push(l[i - 1] + Math.min(smooth(0, up, x), smooth(0, down, 1 - x))) } return (x) => { const q = Math.min(1, Math.max(0, x)) * n, i = Math.min(n - 1, Math.floor(q)); return (l[i] + (l[i + 1] - l[i]) * (q - i)) / l[n] } }
const IN = 3.3, OUT = 2.0, PACE = 3.6 / IN, push = ease(0.2, 0.36), pull = ease(0.25, 0.36)
export const LENGTH = { in: IN, out: OUT }
const local = (p) => set.home.localToWorld(p)
const START = V(5, 21, 63), Q0 = (() => { const c = new T.PerspectiveCamera(); c.position.copy(START); c.lookAt(2.5, 7.9, -12); return c.quaternion.clone() })(), look = (from, to) => { const c = new T.PerspectiveCamera(); c.position.copy(from); c.lookAt(to); return c.quaternion.clone() }
const RAYS = [[-0.4756, 0.61146, 0.30573, -0.30573], [-0.4054, 0.4054, 0.1916, -0.2645]]
const SPRITE = new T.Quaternion().setFromAxisAngle(V(1, 0, 0), -0.33).invert()
const settle = (s) => { const k = 1 - smooth(0, 0.24, s), e = 0.06 * k; for (const g of set.posed) { const [p, q, z] = g.userData.rest, t = new T.Quaternion().setFromUnitVectors(V(0, 0, -1).applyQuaternion(Q0), p.clone().add(V(0, 4.2 * z, 0)).sub(START).normalize()).multiply(Q0).multiply(SPRITE); g.position.copy(p).lerp(START, e); g.quaternion.copy(new T.Quaternion().slerp(t, k).multiply(q)); g.scale.setScalar(z * (1 - e) * (1 + 0.025 * k)) } set.scene.updateMatrixWorld(true) }
export function camera(s) {
  const aim = local(V(AXIS, 1.6, SILL)), d0 = START.clone().sub(aim), r0 = d0.length(), az0 = Math.atan2(d0.x, d0.z), el0 = Math.asin(d0.y / r0), r1 = 1.7 * SIZE
  const r = r0 * (r1 / r0) ** s, az = az0 + (TURN - az0) * smooth(0.02, 0.8, s), el = el0 * (1 - smooth(0.3, 0.86, s)), pos = aim.clone().add(V(Math.sin(az) * Math.cos(el), Math.sin(el), Math.cos(az) * Math.cos(el)).multiplyScalar(r))
  const off = look(START, aim).invert().multiply(Q0), q = look(pos, aim).multiply(off.slerp(new T.Quaternion(), smooth(0, 0.85, s))), k = smooth(0, 0.95, s), [l, R, t, b] = RAYS[0].map((v, i) => v + (RAYS[1][i] - v) * k)
  return { pos, q, l, R, t, b, near: Math.min(2, r * 0.25) }
}
const lens = (c, pos, q, far) => { const cam = new T.PerspectiveCamera(); cam.near = c.near; cam.far = far; cam.position.copy(pos); cam.quaternion.copy(q); cam.updateMatrixWorld(); cam.updateProjectionMatrix = () => {}; cam.projectionMatrix.makePerspective(c.l * c.near, c.R * c.near, c.t * c.near, c.b * c.near, c.near, far); cam.projectionMatrixInverse.copy(cam.projectionMatrix).invert(); return cam }
const yawOf = (q) => { const f = V(0, 0, -1).applyQuaternion(q); return [Math.atan2(f.x, -f.z), Math.asin(f.y)] }
const SKY = swap(comp, [['uniform vec2 sun;', 'uniform float h0; uniform vec2 sun, skA, skB;'], ['float f = 1.-exp(-max(0., z-62.)*.0092);', 'float f = 1.-exp(-max(0., z-62.)*.0092); if((kd > 2.5 && kd < 7.5) || (kd > 10.5 && kd < 11.5) || (kd > 12.5 && kd < 15.5)) f *= 1.-h0;'], ['void main(){ vec2 p = v/px;', 'void main(){ vec2 sv = v*skA + skB; vec2 p = v/px;'], ['distance(v*vec2(2.,1.),', 'distance(sv*vec2(2.,1.),'], ['vec2(v.x*2., v.y*1.9)', 'vec2(sv.x*2., sv.y*1.9)'], ['v.y + ds*.09', 'sv.y + ds*.09']])
const HOLE = 'uniform vec3 pid;' + finish.trimEnd().replace(/\}$/, ' if(distance(texture2D(tI, v).rgb, pid) < .003) gl_FragColor = vec4(0.); }')
const pathIn = new T.CatmullRomCurve3([[AXIS, 6.2], [AXIS, 4.2], [AXIS, 2.6], [AXIS, SILL], [AXIS + 0.3, SILL - 0.6], [AXIS + 1.25, SILL - 0.98], [AXIS + 2.6, SILL - 1.1], [AXIS + 4, SILL - 1.1]].map(([x, z]) => V(x, 0, z)), false, 'centripetal')
const total = pathIn.getLength(), REAL = 1.7 / 8.4, BIG = 1.75
/** Where the traveller is after t seconds: along the path, size, and point in the step. */
const steps = (() => { const l = [[0, 0]], n = 480; for (let i = 1; i <= n; i++) { const t = (i / n) * IN, v = 2.75 * PACE * smooth(0.05, 0.5, t * PACE), d = l[i - 1][0] + (v * IN) / n, k = BIG + (1 - BIG) * smooth(0.1, 1.5, t * PACE); l.push([d, l[i - 1][1] + (v * IN) / n / (1.2 * k)]) } return (t) => l[Math.min(n, Math.round((t / IN) * n))] })()
export const starts = () => { const p = local(V(AXIS, 0, 6.2)); p.y = set.hgt(p.x, p.z); return p }

function person(t) {
  const [d, ph] = steps(t), u = Math.min(1, d / total), p = pathIn.getPointAt(u), a = pathIn.getTangentAt(u), k = BIG + (1 - BIG) * smooth(0.1, 1.5, t * PACE), go = smooth(0.05, 0.3, t * PACE), still = go < 0.02, dy = still ? 0 : (-0.04 + 0.16 * Math.cos(4 * Math.PI * (ph - 0.275))) * go
  const make = () => group((b) => { b.rotation.x = still ? 0 : 0.05; group(() => traveller({ ph: ph + 0.25, still, dy, face: [0, 0.2, -1] }), 0, dy, 0) }), ry = Math.atan2(a.x, a.z)
  return { p, ry, s: REAL * k, make }
}
const bloom = (cv, lamps, cam, W, H) => { const g = cv.getContext('2d'); g.globalCompositeOperation = 'screen'; for (const [x, y, z, r, c] of lamps) { const p = V(x, y, z).applyMatrix4(cam.matrixWorldInverse); if (p.z > -0.3) continue; const [X0, Y0] = E.project(cam, [x, y, z]), X = (X0 / 100) * W, Y = (Y0 / 100) * H, R = (r / -p.z) * cam.projectionMatrix.elements[5] * H * 0.5, l = g.createRadialGradient(X, Y, 0, X, Y, R); l.addColorStop(0, c + 'b0'); l.addColorStop(0.18, c + '58'); l.addColorStop(0.5, c + '1c'); l.addColorStop(1, c + '00'); g.fillStyle = l; g.fillRect(X - R, Y - R, 2 * R, 2 * R) } g.globalCompositeOperation = 'source-over' }

/** One picture of the move. mode 'in' has the traveller; 'out' is the way back, without them. */
export async function frame(mode, t, W, H, { ss = 2, dome = 24 } = {}) {
  build(W, H); const s = mode === 'in' ? push(t / IN) : 1 - pull(t / OUT), c = camera(s), open = mode === 'in' ? 118 * smooth(1.2, 2.0, t * PACE) : 118 * (1 - smooth(0.75, 1.35, t)); set.swing(open); settle(s)
  const cam = lens(c, c.pos, c.q, 460), [y0, p0] = yawOf(Q0), [y1, p1] = yawOf(c.q), wx = 1.22292, wy = 0.61146, extra = []
  if (mode === 'in') { const m = person(t), g = group(m.make, 0, 0, 0, m.ry, m.s); g.position.copy(m.p); if (m.p.z > SILL - 0.7) { const at = local(m.p.clone()), low = m.p.z > 5 ? set.hgt(at.x, at.z) : at.y; g.position.y = (low - SPOT[1]) / SIZE + 0.04; set.home.add(g); const e = 0.075 * (1 - smooth(0, 0.24, s)); g.position.lerp(set.home.worldToLocal(START.clone()), e); g.scale.multiplyScalar(1 - e); extra.push([set.home, g]) }
    if (m.p.z < SILL + 0.9) { const g2 = group(m.make, m.p.x - AXIS, 0, m.p.z - SILL + ROOMZ, m.ry, m.s); set.room.scene.add(g2); extra.push([set.room.scene, g2]) } }
  const k = smooth(0.2, 0.9, s), uniforms = { skA: new T.Vector2((c.R - c.l) / wx, (c.t - c.b) / wy), skB: new T.Vector2(c.l / wx + 0.5 + Math.tan(y1 - y0) / wx, c.b / wy + 0.5 + Math.tan(p1 - p0) / wy), pid, h0: 1 - smooth(0.05, 0.4, s), lw: (ss / 2) * (H / 1280) * (1.5 * (1 - k) + 1.58 * k) }
  const A = shot(set.scene, cam, W, H, { center: [12, 4, -10], extent: 62, comp: SKY, finish: HOLE, transparent: true, kuwahara: [(ss / 2) * (1.0 + 0.1 * k), (ss / 2) * (5 - 1.7 * k)], uniforms }); let cv
  if (s < 0.9999) cv = await E.shoot({ ...A, ss, dome })
  if (open > 0) {
    const m = new T.Matrix4().copy(set.home.matrixWorld).invert(), pos = c.pos.clone().applyMatrix4(m).add(V(-AXIS, 0, ROOMZ - SILL)), q = new T.Quaternion().setFromAxisAngle(V(0, 1, 0), -TURN).multiply(c.q), rc = lens({ ...c, near: c.near / SIZE }, pos, q, 420), o = set.room
    const B = { ...o, cam: rc, W, H, kuwahara: [ss / 2, (ss / 2) * 2.7], uniforms: { ...o.uniforms, iVP: new T.Matrix4().multiplyMatrices(rc.projectionMatrix, rc.matrixWorldInverse).invert(), cW: rc.matrixWorld.clone(), lw: (ss / 2) * (H / 1620) * 2 } }, under = await E.shoot({ ...B, ss, dome }); bloom(under, o.lamps, rc, W, H); if (cv) under.getContext('2d').drawImage(cv, 0, 0); cv = under
  }
  for (const [a, g] of extra) { a.remove(g); g.traverse((o) => o.geometry?.dispose()) } return cv
}
export const probe = (W, H) => { build(W, H); const c = camera(0), cam = lens(c, c.pos, c.q, 460), p = starts(); return { feet: E.project(cam, [p.x, p.y, p.z]), door: E.project(cam, local(V(AXIS, 1.6, SILL)).toArray()), total, ends: steps(IN)[0] } }
