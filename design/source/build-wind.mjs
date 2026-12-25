// Writes the walk board: the camera closes in on the traveller, the next season's wind covers the screen, and the next map opens up behind it.
import fs from 'node:fs'
const [out, idsFile, mapFile, nodesFile] = process.argv.slice(2), ids = JSON.parse(fs.readFileSync(idsFile, 'utf8').replace(/^\uFEFF/, ''))
const src = fs.readFileSync(mapFile, 'utf8'), css = new Function(src.slice(src.indexOf('const paper ='), src.indexOf('const svg =')) + ';return css')()
const nodes = JSON.parse(fs.readFileSync(nodesFile, 'utf8')), GATE = [50, 69.07, 43.35], CROSS = 0.467
const SETS = {
  A: { pano: 'pano', gate: 'gate', alt: '一条小路从绿野穿过石拱门，通向红叶山谷', plots: [['机场值机', 'airport', 21.65, 66.76, 42.64, 25, 'done'], ['买衣服', 'clothes', 37.75, 69.72, 44.59, 20, 'done'], ['看医生', 'doctor', 61.71, 62.42, 40.53, 24, 'now'], ['求职面试', 'interview', 78.47, 64.67, 41.93, 13, 'locked']] },
  B: { pano: 'pano-cold', gate: 'gate-cold', alt: '小路穿过积雪的石拱门，通向雪原小镇', plots: [['图书馆办证', 'library', 61.71, 62.42, 40.53, 22, 'locked'], ['火车站买票', 'station', 78.47, 64.67, 41.93, 14, 'locked']] },
}
const icon = { done: 'M4 11l4 4 8-9', now: 'M6 4l9 6-9 6z', locked: 'M5 9h10v8H5zM7 9V6a3 3 0 0 1 6 0v3' }
const mark = (d, s = 16, w = 3.2) => `<svg aria-hidden="true" width="${s}" height="${s}" viewBox="0 0 20 20" fill="none" stroke="currentColor" stroke-width="${w}" stroke-linecap="round" stroke-linejoin="round"><path d="${d}"></path></svg>`
const more = `
.app .walk{overflow:hidden}.app .pano{position:absolute;left:0;top:0;height:100%;aspect-ratio:3.75;transform-origin:0 0}
.set{position:absolute;inset:0}
.gate,.hero{position:absolute;transform:translate(-50%,-78%);aspect-ratio:1;pointer-events:none}
.gate{z-index:50}.gate img{display:block;width:100%;height:100%}
.hero{z-index:60;overflow:hidden;transform-origin:50% 78%}.hero img{position:absolute;left:0;top:0;height:100%;width:1700%;max-width:none}.hero .l{visibility:hidden}
.app .sign{z-index:220;pointer-events:auto}.sign .tag{background-color:#2c6690;color:#fff7e2;font-size:17px}
.app .bottom{justify-content:center}.app .bottom .key{pointer-events:auto;width:300px;max-width:100%}
.app .spot,.app .hud{transition:opacity .3s}.away .spot,.away .hud{opacity:0;pointer-events:none}.away .hud *{pointer-events:none}
.store{display:none}.wind{position:absolute;inset:0;width:100%;height:100%;z-index:250;pointer-events:none}
.arrive{position:absolute;left:0;right:0;top:19%;z-index:360;margin:0;text-align:center;font-size:clamp(46px,7vw,84px);line-height:1.1;font-weight:900;letter-spacing:.14em;text-indent:.14em;color:#fff7e2;-webkit-text-stroke:10px #2b1f18;paint-order:stroke fill;opacity:0;pointer-events:none}
.app .catch{position:absolute;inset:0;z-index:400;width:100%;height:100%;display:flex;align-items:flex-end;justify-content:center;padding-bottom:26px}.catch span{padding:4px 14px;border-radius:12px;background:#2b1f18cc;color:#fff7e2;font-size:14px}`
const building = ([name, art, x, y, h, top, st]) => `
        <div class="place ${st}" style="left:${x}%;top:${y}%;height:${h}%;z-index:10"><img src="/_blob/${ids['q-' + art]}" alt="" draggable="false"></div>
        <div class="spot ${st}" style="left:${x}%;top:${(y - h * (0.78 - top / 100) - 1.6).toFixed(2)}%"><span class="tag">${mark(icon[st])}${name}</span></div>`
const set = (k) => { const s = SETS[k]; return `
      <div class="set" ref="{{ set${k} }}">
        <img class="land" decoding="sync" src="/_blob/${ids[s.pano]}" alt="${s.alt}" draggable="false">${s.plots.map(building).join('')}
        <div class="gate" style="left:${GATE[0]}%;top:${GATE[1]}%;height:${GATE[2]}%"><img src="/_blob/${ids[s.gate]}" alt="" draggable="false"></div>
        <button type="button" class="spot sign" onClick="{{ sign${k}.go }}" style="left:${GATE[0]}%;top:${(GATE[1] - GATE[2] * 0.72 - 1.2).toFixed(2)}%"><span class="tag">{{ sign${k}.text }}</span></button>
      </div>` }
const page = `<!doctype html>
<html lang="zh-CN">
<head>
<meta charset="utf-8">
<title>走路过图</title>
<script src="./support.js"></script>
</head>
<body>
<x-dc>
<helmet>
<link rel="stylesheet" href="https://fonts.googleapis.com/css2?family=Fraunces:opsz,wght@9..144,700;9..144,900&family=Noto+Serif+SC:wght@600;700;900&display=swap">
<style>
${css}${more}
</style>
</helmet>
<div class="{{ cls }}">
  <div class="map walk" ref="{{ mapRef }}">
    <div class="pano" ref="{{ panoRef }}">${set('A')}${set('B')}
      <div class="hero" ref="{{ heroRef }}"><img class="r" src="/_blob/${ids['walk-r']}" alt="" draggable="false"><img class="l" src="/_blob/${ids['walk-l']}" alt="" draggable="false"></div>
    </div>
  </div>
  <div class="store" ref="{{ storeRef }}" aria-hidden="true">${['blown', 'bank-red', 'bank-green', 'drift'].map((k) => `<img src="/_blob/${ids[k]}" alt="">`).join('')}</div>
  <canvas class="wind" ref="{{ windRef }}" aria-hidden="true"></canvas>
  <div class="hud">
    <header style="justify-content:center">
      <div class="panel where"><button type="button" class="turn" onClick="{{ prev }}" disabled="{{ first }}" aria-label="上一张地图">${mark('M12 4l-6 6 6 6', 20, 3)}</button><b role="status">{{ place }}</b><span>{{ count }}</span><button type="button" class="turn" onClick="{{ next }}" disabled="{{ last }}" aria-label="下一张地图">${mark('M8 4l6 6-6 6', 20, 3)}</button></div>
    </header>
    <div class="foot bottom"><button type="button" class="key go" onClick="{{ main }}">{{ action }}</button></div>
  </div>
  <p class="arrive" ref="{{ titleRef }}" aria-hidden="true">{{ place }}</p>
  <sc-if value="{{ moving }}" hint-placeholder-val="{{ false }}"><button type="button" class="catch" onClick="{{ skip }}"><span>点一下跳过</span></button></sc-if>
</div>
</x-dc>
<script type="text/x-dc" data-dc-script data-props='{"$preview":{"width":1280,"height":800}}'>
class Component extends DCLogic {
  constructor(props) {
    super(props);
    this.state = { at: 0, moving: false };
    this.move = null; this.job = 0; this.pics = {}; this.calm = window.matchMedia('(prefers-reduced-motion: reduce)').matches;
    const keep = (k) => (el) => { this[k] = el; if (el) this.show(performance.now()); };
    this.refs = { mapRef: keep('map'), panoRef: keep('pano'), heroRef: keep('hero'), windRef: keep('wind'), titleRef: keep('title'), storeRef: keep('store'), setA: keep('a'), setB: keep('b') };
    this.dust = this.scatter();
  }
  componentDidMount() {
    if (this.store) ['blown', 'red', 'green', 'snow'].forEach((k, i) => { const im = this.store.children[i], take = () => createImageBitmap(im).then((bit) => { this.pics[k] = bit; this.warm = [...(this.warm || []), bit]; }).catch(() => { this.pics[k] = im; }); if (im.complete && im.naturalWidth) take(); else im.addEventListener('load', take, { once: true }); });
    // Have the hidden map ready, so nothing stalls while the wind covers the screen
    if (this.map) this.map.querySelectorAll('img').forEach((im) => im.decode && im.decode().catch(() => {}));
    const tick = (now) => { this.job = requestAnimationFrame(tick); this.step(now); };
    if (this.calm) { this.onSize = () => this.show(0); window.addEventListener('resize', this.onSize); this.show(0); } else this.job = requestAnimationFrame(tick);
  }
  componentWillUnmount() { cancelAnimationFrame(this.job); if (this.onSize) window.removeEventListener('resize', this.onSize); }
  // Each stop: which long picture, where on its road the traveller stands, where the camera rests, and the wind that belongs there
  stops() { return [{ name: '湖畔绿野', set: 'a', t: 0, cam: 0.33, wind: 'green' }, { name: '红叶山谷', set: 'a', t: 1, cam: 0.67, wind: 'red' }, { name: '雪原小镇', set: 'b', t: 1, cam: 0.67, wind: 'snow' }]; }
  roads() { return ${JSON.stringify({ a: nodes.A, b: nodes.B })}; }
  // The same scatter of leaves and flakes every time; only the clock moves them
  scatter() { let s = 20261; const r = () => (s = (s * 16807) % 2147483647) / 2147483647; return Array.from({ length: 460 }, () => ({ m: (r() + r() + r() - 1.5) * 0.85 + 0.14, y: r(), z: r() ** 2.2, k: r(), spin: (r() - 0.5) * 9, flip: 3 + r() * 6, a: r() * 6.28, amp: 0.02 + r() * 0.07 })); }
  ease(a, b, x) { const t = Math.min(1, Math.max(0, (x - a) / (b - a))); return t * t * t * (t * (6 * t - 15) + 10); }
  go(to) {
    if ((this.move && !this.move.done) || to < 0 || to > 2 || to === this.state.at) return;
    if (this.calm) { this.setState({ at: to }); this.show(0); return; }
    this.move = { from: this.state.at, to, dir: to > this.state.at ? 1 : -1, start: performance.now(), swapped: false, done: false }; this.setState({ moving: true });
  }
  skip() { if (this.move) this.move.start = Math.min(this.move.start, performance.now() - 3400); }
  step(now) {
    const m = this.move;
    if (m) { const s = (now - m.start) / 1000; if (s >= 1.6 && !m.swapped) { m.swapped = true; this.setState({ at: m.to }); } if (s >= 3.4 && !m.done) { m.done = true; this.setState({ moving: false }); } if (s >= 4.6 || (m.done && s < 0)) this.move = null; }
    this.show(now);
  }
  // Draws one moment: the traveller, the camera and the wind all follow from the clock
  show(now) {
    const { map, pano, hero, a, b, title } = this; if (!map || !pano || !hero || !a || !b) return;
    const m = this.move, s = m ? (now - m.start) / 1000 : 9, before = m && s < 1.6, stop = this.stops()[m ? (before ? m.from : m.to) : this.state.at], dir = m ? m.dir : this.dir || 1, v = 0.29; this.dir = dir;
    let t = stop.t, gone = 0, still = true;
    if (before) { gone = s < 0.25 ? (v * s * s) / 0.5 : v * (s - 0.125); t += dir * Math.max(0, gone); still = false; }
    else if (m && s < 3.35) { const r = 3.35 - s; gone = r < 0.35 ? (v * r * r) / 0.7 : v * (r - 0.175); t -= dir * gone; gone = 1 - gone; still = false; }
    const road = this.roads()[stop.set], q = Math.min(road.length - 1.001, Math.max(0, t * 60)), i = Math.floor(q), f = q - i, [x, y, u] = road[i].map((n, k) => n + (road[i + 1][k] - n) * f);
    a.style.visibility = stop.set === 'a' ? 'visible' : 'hidden'; b.style.visibility = stop.set === 'b' ? 'visible' : 'hidden';
    const gust = m ? this.ease(0.75, 1.35, s) * (1 - this.ease(1.9, 2.8, s)) : 0, H = map.clientHeight, W = map.clientWidth, PW = H * 3.75;
    hero.style.left = x + '%'; hero.style.top = y + '%'; hero.style.height = u * 7.6 + '%'; hero.style.zIndex = t < ${CROSS} ? 60 : 40; hero.style.transform = 'translate(-50%,-78%) rotate(' + (dir * 6 * gust).toFixed(2) + 'deg)';
    const [right, left] = hero.children, on = dir > 0 ? right : left; right.style.visibility = dir > 0 ? 'visible' : 'hidden'; left.style.visibility = dir > 0 ? 'hidden' : 'visible'; on.style.transform = 'translateX(' + (-(still ? 16 : Math.floor(gone * 96) % 16) * 100) / 17 + '%)';
    const k = m ? this.ease(0, 0.95, s) * (1 - this.ease(1.95, 3.4, s)) : 0, Z = Math.pow(W > 760 ? 2.15 : 1.7, k), hx = (x / 100) * PW, hy = ((y - u * 2.9) / 100) * H, wide = W / PW < 0.3 ? hx : stop.cam * PW, clamp = (n, lo, hi) => Math.min(Math.max(n, lo), Math.max(lo, hi));
    const cx = clamp(wide + (hx + (dir * W * 0.05) / Z - wide) * k, W / 2 / Z, PW - W / 2 / Z), cy = clamp(H / 2 + (hy - H / 2) * k, H / 2 / Z, H - H / 2 / Z);
    pano.style.transform = 'translate(' + (W / 2 - cx * Z).toFixed(2) + 'px,' + (H / 2 - cy * Z).toFixed(2) + 'px) scale(' + Z.toFixed(4) + ')';
    if (title) { const o = m ? this.ease(2.35, 2.8, s) * (1 - this.ease(3.8, 4.35, s)) : 0; title.style.opacity = o.toFixed(3); title.style.transform = 'translateY(' + ((1 - this.ease(2.35, 2.95, s)) * 18).toFixed(1) + 'px)'; }
    if (!this.calm) this.blow(now, s, W, H);
  }
  blow(now, s, W, H) {
    const c = this.wind; if (!c) return; const D = Math.min(1.5, window.devicePixelRatio || 1), w = Math.round(W * D), h = Math.round(H * D); if (c.width !== w || c.height !== h) { c.width = w; c.height = h; }
    const g = c.getContext('2d'), m = this.move, P = this.pics, T = now / 1000; g.setTransform(D, 0, 0, D, 0, 0); g.clearRect(0, 0, W, H); c.style.zIndex = m && s < 3.0 ? 350 : 250;
    const ready = (im) => im && im.width, unit = Math.min(1.15, Math.max(0.7, H / 800));
    const leafAt = (d, kind, x, y, size, turn, flat, al) => { const row = kind === 'green' ? 1 : 0, n = kind === 'green' && d.k < 0.6 ? Math.floor(d.k / 0.12) : Math.floor(((d.k * 7.3) % 1) * 8), px = P.blown.height / 2; g.save(); g.globalAlpha = al; g.translate(x, y); g.rotate(turn); g.scale(1, flat); g.drawImage(P.blown, n * px, row * px, px, px, -size / 2, -size / 2, size, size); g.restore(); };
    // Send each picture to the graphics card once, unseen, before the first gust needs it
    if (!m && this.warm && this.warm.length) { g.globalAlpha = 0.004; g.drawImage(this.warm.pop(), 0, 0, W, H); g.globalAlpha = 1; }
    if (!this.dot) { this.dot = Object.assign(document.createElement('canvas'), { width: 64, height: 64 }); const p = this.dot.getContext('2d'), l = p.createRadialGradient(32, 32, 0, 32, 32, 32); l.addColorStop(0, '#fff'); l.addColorStop(0.42, '#fffffff0'); l.addColorStop(1, '#ffffff00'); p.fillStyle = l; p.fillRect(0, 0, 64, 64); }
    const flake = (x, y, r, long, turn, al) => { g.save(); g.globalAlpha = al; g.translate(x, y); g.rotate(turn); g.drawImage(this.dot, -r * long, -r, 2 * r * long, 2 * r); g.restore(); };
    // A few keep drifting while nothing else happens, so each map has its own weather
    const idle = m ? (s < 1.6 ? 1 - this.ease(0, 0.6, s) : this.ease(2.6, 3.8, s)) : 1, here = this.stops()[this.state.at].wind;
    if (idle > 0.01) for (let i = 0; i < (here === 'snow' ? 90 : here === 'red' ? 11 : 6); i++) { const d = this.dust[i], sp = 0.05 + 0.05 * d.z, p = (d.y * 7 + T * sp * (here === 'snow' ? 1.5 : 1)) % 1.2 - 0.1, x = (((d.k * 5 - T * 0.018 * (1 + d.z) + 0.02 * Math.sin(T * 0.9 + d.a)) % 1.1) + 1.1) % 1.1 * W - 0.05 * W, y = p * H; if (here === 'snow') flake(x, y, (1.8 + d.z * 4.5) * unit, 1, 0, 0.9 * idle); else if (ready(P.blown)) leafAt(d, here, x, y, (24 + 26 * d.z) * unit, T * d.spin * 0.12 + d.a, 0.35 + 0.65 * Math.abs(Math.cos(T * d.flip * 0.2 + d.a)), idle); }
    if (!m) return;
    const kind = this.stops()[m.to].wind, sgn = -m.dir, q = s - 1.6, snow = kind === 'snow', bank = P[kind], full = this.ease(1.3, 1.53, s) * (1 - this.ease(1.67, 1.9, s));
    // Behind the leaves, a plain wash closes any gap at the moment the maps change
    if (full > 0) { g.globalAlpha = full; g.fillStyle = { red: '#a63c26', green: '#4c7f3a', snow: '#dbe7f1' }[kind]; g.fillRect(0, 0, W, H); }
    if (ready(bank)) for (const [size, slow, fy, lift] of [[2.5, 0.72, -1, 0.05], [2.9, 0.66, 1, -0.04]]) { const bw = Math.max(W * size, H * 2.35), bh = bw / 2, n = q / slow; if (Math.abs(n) >= 1) continue; const x = W / 2 + sgn * ((bw + W) / 2) * (0.85 * n + 0.15 * n * n * n), y = H / 2 + H * (lift + 0.05 * Math.sin(s * 5 + size)); g.save(); g.globalAlpha = 1; g.translate(x, y); g.scale(-sgn, fy); g.drawImage(bank, -bw / 2, -bh / 2, bw, bh); g.restore(); }
    const list = this.dust, n = snow ? 460 : 150;
    for (let i = 0; i < n; i++) { const d = list[i], e = q - d.m, sp = W * (0.75 + 1.1 * d.z) + 420 + 700 * d.z, x = W / 2 + sgn * e * sp, y = d.y * 1.1 * H - 0.05 * H + H * d.amp * Math.sin(e * 5 + d.a) + e * H * 0.1;
      if (snow) { const r = (2.2 + 26 * d.z * d.z + 5 * d.z) * unit; if (x < -160 || x > W + 160) continue; flake(x, y + Math.abs(e) * e * sp * 0.05, r, 1.5 + 2.6 * (1 - d.z), sgn * 0.17, (0.95 - 0.35 * d.z) * (0.7 + 0.3 * d.k)); continue; }
      const size = (30 + 250 * d.z) * unit; if (x < -size || x > W + size || !ready(P.blown)) continue; const turn = d.a + e * d.spin, flat = 0.3 + 0.7 * Math.abs(Math.cos(e * d.flip + d.a)); if (d.z > 0.3) for (const j of [2, 1]) leafAt(d, kind, x - sgn * sp * 0.009 * j, y, size, turn - d.spin * 0.012 * j, flat, 0.22); leafAt(d, kind, x, y, size, turn, flat, 1); }
    g.globalAlpha = 1;
  }
  renderVals() {
    const { at, moving } = this.state, S = this.stops(), last = at === 2;
    return { ...this.refs, moving, cls: moving ? 'app away' : 'app', place: S[at].name, count: at + 1 + ' / 3', first: at === 0 || moving, last: last || moving, prev: () => this.go(this.state.at - 1), next: () => this.go(this.state.at + 1), skip: () => this.skip(),
      signA: { text: at ? '回湖畔绿野' : '去红叶山谷', go: () => this.go(this.state.at ? 0 : 1) }, signB: { text: '回红叶山谷', go: () => this.go(1) }, main: () => this.go(this.state.at === 2 ? 1 : this.state.at + 1), action: (last ? '走回' : '走去') + S[last ? 1 : at + 1].name };
  }
}
</script>
</body>
</html>
`
fs.writeFileSync(`${out}/Walk.dc.html`, page)
