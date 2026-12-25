import * as T from 'three'
T.ColorManagement.enabled = false
export const R = new T.WebGLRenderer({ antialias: false, preserveDrawingBuffer: true })
R.outputColorSpace = T.LinearSRGBColorSpace; R.shadowMap.enabled = true; R.shadowMap.type = T.PCFShadowMap; R.setPixelRatio(1)

export const GLSL = `
precision highp float; varying vec2 v; uniform vec2 px; uniform float near, far, ortho, time;
uniform sampler2D tA, tN, tD, tI, tK, tO, tM;
float h(vec2 p){ p = fract(p * vec2(123.34, 456.21)); p += dot(p, p + 45.32); return fract(p.x * p.y); }
float n(vec2 p){ vec2 i = floor(p), f = fract(p); f = f*f*(3.-2.*f); return mix(mix(h(i), h(i+vec2(1,0)), f.x), mix(h(i+vec2(0,1)), h(i+vec2(1,1)), f.x), f.y); }
float fbm(vec2 p){ float a = .5, s = 0.; for(int i=0;i<6;i++){ s += a*n(p); p = mat2(1.6,1.2,-1.2,1.6)*p; a *= .5; } return s; }
float Z(vec2 u){ float d = texture2D(tD, u).x; return ortho > .5 ? near + d*(far-near) : near*far/(far - d*(far-near)); }
float isSky(vec2 u){ return step(.999999, texture2D(tD, u).x); }
vec3 N(vec2 u){ return texture2D(tN, u).xyz*2.-1.; }
float edge(vec2 u, float r, float crease){
  float z = Z(u), e = 0.; vec3 a = N(u), i = texture2D(tI, u).rgb; float s = isSky(u);
  for(int k=0;k<8;k++){ float t = float(k)*.785398; vec2 o = vec2(cos(t), sin(t))*r*px; vec2 q = u+o;
    float dz = abs(Z(q) + Z(u-o) - 2.*z)/max(z*.018, .12);
    e = max(e, step(.004, distance(texture2D(tI,q).rgb, i)));
    e = max(e, smoothstep(.8, 1.2, dz)); e = max(e, crease*smoothstep(.55, .85, 1.-dot(N(q), a))); }
  return e; }
`
const quad = new T.Mesh(new T.PlaneGeometry(2, 2)), qs = new T.Scene(), qc = new T.OrthographicCamera(-1, 1, 1, -1, 0, 1); qs.add(quad)
const VS = 'varying vec2 v; void main(){ v = uv; gl_Position = vec4(position.xy, 0., 1.); }'
const RT = (w, h, type = T.UnsignedByteType, o = {}) => new T.WebGLRenderTarget(w, h, { type, minFilter: T.LinearFilter, magFilter: T.LinearFilter, ...o })
export function pass(frag, uniforms, target) {
  quad.material = new T.ShaderMaterial({ vertexShader: VS, fragmentShader: frag, uniforms: Object.fromEntries(Object.entries(uniforms).map(([k, value]) => [k, { value }])), depthTest: false, depthWrite: false })
  R.setRenderTarget(target); R.render(qs, qc); quad.material.dispose()
}
const KUWA = `precision highp float; varying vec2 v; uniform sampler2D t, tD; uniform vec2 px; uniform float r0, r1;
void main(){ float d = texture2D(tD, v).x; float r = mix(r0, r1, smoothstep(.9, 1., d)); float best = 1e9; vec4 c = texture2D(t, v); vec4 outc = c;
 for(int s=0;s<8;s++){ float a = float(s)*.785398; vec3 m = vec3(0.), q = vec3(0.); float w = 0.;
  for(int i=0;i<4;i++) for(int j=-2;j<=2;j++){ float rr = r*(float(i)+.6)/4., b = a + float(j)*.16; vec3 x = texture2D(t, v + vec2(cos(b), sin(b))*rr*px).rgb; m += x; q += x*x; w += 1.; }
  m /= w; q = abs(q/w - m*m); float e = q.r+q.g+q.b; if(e < best){ best = e; outc = vec4(m, c.a); } }
 gl_FragColor = outc; }`

/** Renders the scene's surfaces once, then lets the style's own shader draw the picture. */
export async function shoot({ scene, cam, W, H, ss = 2, key, dome = 40, center = [0, 0, 0], extent = 45, comp, finish, kuwahara, uniforms = {}, transparent }) {
  const w = W * ss, hh = H * ss, center3 = new T.Vector3(...center)
  const meshes = []; scene.traverse((o) => { if (o.isMesh) meshes.push(o) })
  const rand = (i) => new T.Color(((i * 97) % 251) / 255, ((i * 57) % 241) / 255, ((i * 31) % 239) / 255)
  const side = (u) => (u.kind > 0.88 ? T.FrontSide : T.DoubleSide)
  const kinds = {
    albedo: (u) => u.map ? u.map.map((m) => new T.MeshBasicMaterial({ map: m, side: T.DoubleSide })) : new T.MeshBasicMaterial({ color: u.vc ? '#fff' : u.c, vertexColors: !!u.vc, side: side(u) }),
    normal: (u) => new T.MeshNormalMaterial({ side: side(u) }),
    id: (u) => new T.MeshBasicMaterial({ color: rand(u.id || 1), side: side(u) }),
    light: (u) => new T.MeshLambertMaterial({ color: '#fff', side: side(u) }),
    mask: (u) => new T.MeshBasicMaterial({ color: new T.Color(u.emit || 0, u.cel || 0, u.kind || 0), side: side(u) }),
  }
  const set = (kind) => { const cache = {}; for (const m of meshes) { if (m.userData.ic === undefined) m.userData.ic = m.instanceColor || null; m.instanceColor = kind === 'albedo' ? m.userData.ic : null
    const u = m.userData, k = kind === 'albedo' ? (u.map ? 'm' + u.id : u.c + !!u.vc + side(u)) : kind === 'id' ? u.id + '-' + side(u) : kind === 'mask' ? [u.emit, u.cel, u.kind].join() : side(u); m.material = cache[k] ??= kinds[kind](u); m.visible = !(kind === 'light' && u.noLight) } }
  const draw = (target, bg = 0) => { R.setRenderTarget(target); R.setClearColor(bg, 1); R.clear(); R.render(scene, cam) }
  const near8 = { minFilter: T.NearestFilter, magFilter: T.NearestFilter }
  const A = RT(w, hh), Nn = RT(w, hh, T.HalfFloatType, { depthTexture: new T.DepthTexture(w, hh, T.FloatType) }), I = RT(w, hh, T.UnsignedByteType, near8), K = RT(w, hh), M = RT(w, hh, T.UnsignedByteType, near8)
  R.shadowMap.autoUpdate = false
  set('albedo'); draw(A); set('normal'); draw(Nn); set('id'); draw(I); set('mask'); draw(M); set('light')
  const L = new T.DirectionalLight('#fff', Math.PI); L.castShadow = true; L.shadow.mapSize.set(4096, 4096); L.shadow.bias = -0.0005; L.shadow.normalBias = 0.06
  Object.assign(L.shadow.camera, { left: -extent, right: extent, top: extent, bottom: -extent, near: 1, far: extent * 5 }); L.target.position.copy(center3); scene.add(L, L.target)
  const aim = (x, y, z) => { L.position.set(x, y, z).normalize().multiplyScalar(extent * 2.4).add(center3); L.updateMatrixWorld(); R.shadowMap.needsUpdate = true }
  aim(...key); draw(K)
  // Open-sky light, gathered from many directions: soft contact shadows for every style.
  let a = RT(W, H, T.FloatType), b = RT(W, H, T.FloatType); const s = RT(W, H); R.setRenderTarget(a); R.setClearColor(0, 1); R.clear()
  let seed = 11; const rnd = () => (seed = (seed * 16807) % 2147483647) / 2147483647
  for (let i = 0; i < dome; i++) { const t = (i * 2.39996) % 6.28318, y = 0.1 + 0.9 * ((i + rnd()) / dome), q = Math.sqrt(1 - y * y); aim(Math.cos(t) * q, y, Math.sin(t) * q); draw(s)
    pass('varying vec2 v; uniform sampler2D x, y; uniform float k; void main(){ gl_FragColor = texture2D(x, v) + texture2D(y, v)*k; }', { x: a.texture, y: s.texture, k: 2 / dome }, b); [a, b] = [b, a]; if (i % 12 === 0) await new Promise((r) => setTimeout(r)) }
  scene.remove(L, L.target)
  const base = { tA: A.texture, tN: Nn.texture, tD: Nn.depthTexture, tI: I.texture, tK: K.texture, tO: a.texture, tM: M.texture, px: new T.Vector2(1 / w, 1 / hh), near: cam.near, far: cam.far, ortho: cam.isOrthographicCamera ? 1 : 0, time: 0, ...uniforms }
  let c1 = RT(w, hh, T.HalfFloatType), c2 = RT(w, hh, T.HalfFloatType)
  pass(GLSL + comp, base, c1)
  if (kuwahara) { pass(KUWA, { t: c1.texture, tD: Nn.depthTexture, px: base.px, r0: kuwahara[0], r1: kuwahara[1] }, c2); [c1, c2] = [c2, c1] }
  if (finish) { pass(GLSL + 'uniform sampler2D tC;' + finish, { ...base, tC: c1.texture }, c2); [c1, c2] = [c2, c1] }
  const out = RT(w, hh); pass('varying vec2 v; uniform sampler2D t; void main(){ gl_FragColor = texture2D(t, v); }', { t: c1.texture }, out)
  const buf = new Uint8Array(w * hh * 4); R.readRenderTargetPixels(out, 0, 0, w, hh, buf)
  const big = document.createElement('canvas'); big.width = w; big.height = hh; const im = new ImageData(w, hh)
  for (let y = 0; y < hh; y++) im.data.set(buf.subarray((hh - 1 - y) * w * 4, (hh - y) * w * 4), y * w * 4)
  if (!transparent) for (let i = 3; i < im.data.length; i += 4) im.data[i] = 255
  big.getContext('2d').putImageData(im, 0, 0)
  const cv = document.createElement('canvas'); cv.width = W; cv.height = H; const cx = cv.getContext('2d'); cx.imageSmoothingQuality = 'high'; cx.drawImage(big, 0, 0, W, H)
  for (const t of [A, Nn, I, K, M, a, b, s, c1, c2, out]) t.dispose()
  return cv
}
export async function save(name, cv, q = 0.9) {
  const blob = await new Promise((r) => cv.toBlob(r, 'image/webp', q)); await fetch('/save/' + name, { method: 'POST', body: blob })
  cv.title = name; const out = document.getElementById('out'); out.querySelector(`[title="${name}"]`)?.remove(); out.prepend(cv); return blob.size
}
export const project = (cam, [x, y, z]) => { const p = new T.Vector3(x, y, z).project(cam); return [+((p.x + 1) * 50).toFixed(2), +((1 - p.y) * 50).toFixed(2)] }

// Terrain helpers shared by the four non-block styles
const H2 = (x, y) => { const s = Math.sin(x * 127.1 + y * 311.7) * 43758.5453; return s - Math.floor(s) }
export const noise = (x, y) => { const i = Math.floor(x), j = Math.floor(y), f = x - i, g = y - j, u = f * f * (3 - 2 * f), v = g * g * (3 - 2 * g); return (H2(i, j) * (1 - u) + H2(i + 1, j) * u) * (1 - v) + (H2(i, j + 1) * (1 - u) + H2(i + 1, j + 1) * u) * v }
export const fbm = (x, y) => { let a = 0.5, s = 0; for (let i = 0; i < 5; i++) { s += a * noise(x, y); x = x * 2.03 + 7; y = y * 2.03 + 3; a *= 0.5 } return s }
export const smooth = (a, b, x) => { const t = Math.min(1, Math.max(0, (x - a) / (b - a))); return t * t * (3 - 2 * t) }
export function terrain(w, d, nx, nz, cx, cz, height, color) {
  const geo = new T.PlaneGeometry(w, d, nx, nz); geo.rotateX(-Math.PI / 2); geo.translate(cx, 0, cz)
  const p = geo.attributes.position, c = new Float32Array(p.count * 3)
  for (let i = 0; i < p.count; i++) { const x = p.getX(i), z = p.getZ(i), y = height(x, z); p.setY(i, y); const k = new T.Color(color(x, z, y)); c.set([k.r, k.g, k.b], i * 3) }
  geo.setAttribute('color', new T.BufferAttribute(c, 3)); geo.computeVertexNormals(); const m = new T.Mesh(geo); m.userData = { vc: true, id: 900, c: '#fff' }; m.castShadow = m.receiveShadow = true; return m
}
export function trail(points) { const c = new T.CatmullRomCurve3(points.map(([x, z]) => new T.Vector3(x, 0, z)), false, 'centripetal').getPoints(220); return (x, z) => { let m = 1e9; for (const p of c) { const q = (p.x - x) ** 2 + (p.z - z) ** 2; if (q < m) m = q } return Math.sqrt(m) } }
export function instances(geo, list, id, more = {}) {
  const m = new T.InstancedMesh(geo, undefined, list.length), o = new T.Object3D()
  list.forEach((q, i) => { o.position.set(q.x, q.y, q.z); o.rotation.set(q.rx || 0, q.ry || 0, q.rz || 0); o.scale.set(q.sx ?? q.s ?? 1, q.sy ?? q.s ?? 1, q.sz ?? q.s ?? 1); o.updateMatrix(); m.setMatrixAt(i, o.matrix); m.setColorAt(i, new T.Color(q.c)) })
  m.userData = { c: '#fff', id, ...more }; m.castShadow = m.receiveShadow = true; m.frustumCulled = false; return m
}
export const mix = (a, b, t) => '#' + new T.Color(a).lerp(new T.Color(b), t).getHexString()
