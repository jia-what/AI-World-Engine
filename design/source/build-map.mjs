// Writes 新增情景演示: the map, showing what happens when a scenario is added. (The learner's map itself comes from build-quest.mjs.)
import fs from 'node:fs'
const [out, idsFile] = process.argv.slice(2), ids = JSON.parse(fs.readFileSync(idsFile, 'utf8').replace(/^\uFEFF/, ''))
const TOP = { coffee: 23, directions: 39.6, hotel: 5.9, restaurant: 30.4, airport: 25, clothes: 20, doctor: 25.5, interview: 13, library: 24, station: 19.8, house: 35.9, thatch: 34.5, cabin: 28.3, mill: 21, row: 15.9, market: 31.9, plot: 65.3 }
// Houses for scenarios that have no building of their own, in the order they are handed out
const SPARE = [['house', '通用小屋'], ['thatch', '茅草屋'], ['cabin', '木屋'], ['mill', '风车磨坊'], ['row', '联排小楼'], ['market', '帐篷集市']]
const geo = JSON.parse(fs.readFileSync(new URL('./geo.json', import.meta.url), 'utf8').replace(/^\uFEFF/, ''))
const LANDS = [['landA0', '湖畔绿野', 'A'], ['landB0', '红叶山谷', 'B'], ['landC0', '雪原小镇', 'C']].map(([art, name, k]) => ({ art, name, plots: geo[k].plots.map((p) => p.slice(0, 3)) }))
const paper = `url("data:image/svg+xml,%3Csvg xmlns='http://www.w3.org/2000/svg' width='260' height='260'%3E%3Cfilter id='n'%3E%3CfeTurbulence type='fractalNoise' baseFrequency='.55' numOctaves='3' stitchTiles='stitch'/%3E%3CfeDiffuseLighting lighting-color='%23fff' surfaceScale='.85'%3E%3CfeDistantLight azimuth='50' elevation='72'/%3E%3C/feDiffuseLighting%3E%3C/filter%3E%3Crect width='100%25' height='100%25' filter='url(%23n)'/%3E%3C/svg%3E")`
const css = `body{margin:0}
.app{--ink:#2b1f18;--soft:#665443;--on:#5f8f3f;--off:#dccfae;--font:Fraunces,'Noto Serif SC','Songti SC',SimSun,serif;--paper:${paper};position:relative;height:100vh;min-height:760px;overflow:hidden;background:#8fae55;color:var(--ink);font-family:var(--font);font-size:16px;font-weight:700;line-height:1.5;font-variant-numeric:lining-nums}
.app *{box-sizing:border-box}
:where(.app) a{color:inherit;text-decoration:none}
:where(.app button){font:inherit;color:inherit;border:0;padding:0;background:none;cursor:pointer;touch-action:manipulation}:where(.app button:disabled){cursor:default}
.map{position:absolute;inset:0;overflow-x:auto;overflow-y:hidden;scrollbar-width:none}.map::-webkit-scrollbar{display:none}
.world{position:relative;width:max(200vh,1520px,100vw);aspect-ratio:2}.land{display:block;width:100%;height:100%}
.place{position:absolute;transform:translate(-50%,-78%);aspect-ratio:1;pointer-events:none!important}
.place img{display:block;width:100%;height:100%;transform-origin:50% 80%;transition:transform .5s cubic-bezier(.2,2.2,.4,1),filter .25s}
.place i{position:absolute;left:14%;right:14%;top:26%;bottom:10%;pointer-events:auto}
.place:hover img{filter:brightness(1.06)}.place:active img{transform:scale(1.05,.92);transition-duration:.06s}
.place.locked img{filter:saturate(.4) brightness(.93)}.place.on img{filter:brightness(1.06) drop-shadow(0 0 2px #fff) drop-shadow(0 0 8px #fff3bf)}
.place.plot i{display:none}.place.fresh img{animation:land .75s cubic-bezier(.3,1.5,.5,1) both}@keyframes land{0%{opacity:0;transform:translateY(-34%) scale(.9,1.1)}55%{opacity:1;transform:translateY(0) scale(1.09,.86)}100%{transform:none}}
.spot{position:absolute;transform:translate(-50%,-100%);z-index:200}
.spot.on{z-index:210}
.tag{position:relative;display:inline-flex;align-items:center;gap:6px;padding:3px 12px;font-size:16px;font-weight:900;white-space:nowrap;background-color:#fff7e2;border:2.5px solid #2b1f18;border-radius:14px 12px 15px 11px/12px 15px 11px 14px;box-shadow:0 3px 0 #2b1f18}
.tag::after{content:'';position:absolute;left:50%;top:100%;width:3px;height:11px;margin-left:-1px;background:#2b1f18}
.done .tag{background-color:#cfe3a4}.now .tag{background-color:#c9452d;color:#fff8e6;font-size:18px}.spot.locked .tag{background-color:#d6cdb6;color:#584d40}.spot.plot .tag{background-color:#f6e3ae;font-size:14px;font-weight:700}.new .tag{background-color:#2c6690;color:#fff7e2}
.spot.on .tag{outline:3px solid #fff;outline-offset:2px}
.bob{display:block;animation:bob 1.6s ease-in-out infinite}@keyframes bob{50%{transform:translateY(-6px)}}
.panel,.card,.key,.dock,.tag{background-image:var(--paper);background-blend-mode:multiply}
.hud{position:absolute;inset:0;z-index:300;display:flex;flex-direction:column;justify-content:space-between;padding:20px 26px 24px;pointer-events:none}
.hud header{display:flex;flex-wrap:wrap;justify-content:space-between;gap:10px}.stats{display:flex;gap:10px}
.panel{display:flex;align-items:center;gap:8px;height:56px;padding:0 16px 0 12px;pointer-events:auto;font-size:16px;font-weight:700;background-color:#fff7e2;border:3px solid #2b1f18;border-radius:20px 17px 21px 16px/17px 21px 16px 20px;box-shadow:0 5px 0 #2b1f18,0 10px 18px #2b1f1833}.panel strong{font-size:23px;line-height:1;font-weight:900}
.where{padding:0 7px;gap:10px}.where b{font-weight:900;font-size:18px;white-space:nowrap}.where span{font-size:14px;color:var(--soft)}
.app .turn{width:38px;height:38px;border-radius:13px 11px 14px 10px;background-color:#f6d987;border:2.5px solid #2b1f18;display:grid;place-items:center}.app .turn:disabled{background-color:#e6dcc4;opacity:.45}
.foot{display:flex;align-items:flex-end;justify-content:space-between;gap:22px}
.card{position:relative;pointer-events:auto;flex:0 1 600px;padding:18px 24px 24px;display:flex;flex-wrap:wrap;align-items:center;gap:12px 24px;background-color:#fff7e2;border:4px solid #2b1f18;border-radius:30px 25px 32px 26px/26px 31px 25px 30px;box-shadow:0 7px 0 #2b1f18,0 20px 34px #2b1f1859}
.card::before{content:'';position:absolute;inset:6px;border:1.5px solid #c69d48;border-radius:22px 18px 24px 19px/19px 23px 18px 22px;pointer-events:none}
.info{flex:1 1 270px;min-width:0}.info p{margin:0;font-weight:600}.info .path{font-size:15px;font-weight:700;color:var(--soft)}.card h1{margin:0;font-size:31px;line-height:1.25;font-weight:900;letter-spacing:.06em}
.bar{display:flex;gap:6px;margin-top:8px}.bar span{flex:1 1 0;min-width:0;font-size:13px;color:var(--soft)}.bar i{display:block;margin-bottom:2px;height:13px;border:2.5px solid #2b1f18;border-radius:8px 7px 9px 6px;box-shadow:inset 0 3px 0 #ffffff59}
.acts{flex:1 0 178px;display:flex;flex-direction:column;gap:14px}
.app .key{display:block;width:100%;border:3.5px solid #2b1f18;border-radius:22px 18px 23px 17px/19px 23px 17px 22px;font-weight:900;letter-spacing:.06em;box-shadow:inset 0 3px 0 #ffffff70,inset 0 -5px 0 #2b1f1824,0 7px 0 #2b1f18;transform-origin:50% 100%;transition:transform .45s cubic-bezier(.2,2.3,.4,1),box-shadow .18s,filter .2s}
.app .key:hover:not(:disabled){filter:brightness(1.05);transform:translateY(-1px)}
.app .key:active:not(:disabled){transform:translateY(7px) scale(1.035,.87);box-shadow:inset 0 3px 0 #ffffff50,inset 0 -2px 0 #2b1f1824,0 0 0 #2b1f18;transition-duration:.05s}
.app .key:disabled{filter:grayscale(1);opacity:.7}
.app .go{height:60px;font-size:22px;background-color:#c9452d;color:#fff8e6;text-shadow:0 2px 0 #6d1f12}.app .alt{height:46px;font-size:17px;background-color:#f6e3ae}
.ask{flex:1 1 100%}.ask p{margin:0}.ask .line{font-size:23px;line-height:1.35;font-weight:700}.path{font-size:15px;color:var(--soft)}
.app .tell{flex:1 1 150px}.app .redo{width:112px;flex:none}
.opts{flex:1 1 100%;display:grid;grid-template-columns:1fr 1fr;gap:15px 14px}.app .opt{min-height:52px;padding:8px 14px;font-size:17px;font-weight:700;letter-spacing:0;text-align:left;background-color:#fffaf0}.app .opt.yes{background-color:#c4dc93}.app .opt.no{background-color:#f3b19c}
@media(min-width:761px){.four{grid-template-columns:repeat(4,1fr);gap:10px}.app .four .opt{padding:6px 4px;font-size:15px;text-align:center}}
.end{flex:1 1 100%;display:flex;align-items:center;justify-content:space-between;gap:16px;min-height:48px}.end p{margin:0}.app .end .alt{width:132px;flex:none}
.dock{pointer-events:auto;display:flex;gap:4px;padding:8px;background-color:#2c6690;border:4px solid #2b1f18;border-radius:28px 24px 30px 23px/24px 29px 23px 28px;box-shadow:0 7px 0 #2b1f18,0 18px 30px #2b1f1840}.dock a{display:flex;flex-direction:column;align-items:center;justify-content:center;gap:2px;width:62px;height:60px;font-size:14px;color:#fff7e2;border-radius:17px 15px 18px 14px;font-weight:700}.dock a.sel{background:#f6d987;color:#2b1f18;box-shadow:inset 0 0 0 2.5px #2b1f18}
.app :focus-visible{outline:4px solid #fff;outline-offset:3px}
@media(max-width:760px){.world{width:276vh}.hud{padding:14px 12px}.panel{padding:0 11px 0 9px;gap:5px}.panel span.w{display:none}.where{order:3;margin:0 auto;height:48px;padding:0 5px;gap:9px}.app .turn{width:34px;height:34px}.foot{flex-direction:column;align-items:center;gap:16px}.card{flex:none;width:100%;padding:14px 18px 18px}.app .card h1{font-size:27px}.acts{flex:1 1 100%}.app .go{height:54px}.app .alt{height:44px}.opts{gap:12px 10px}.app .opt{font-size:15px;padding:8px 10px}.ask .line{font-size:19px}.dock a{width:60px;height:56px}}
@media(prefers-reduced-motion:reduce){.bob,.place.fresh img{animation:none}.app .key,.place img{transition:none}}`
const svg = (d, s = 24, w = 2.5, fill = 'none') => `<svg aria-hidden="true" width="${s}" height="${s}" viewBox="0 0 24 24" fill="${fill}" stroke="currentColor" stroke-width="${w}" stroke-linecap="round" stroke-linejoin="round"><path d="${d}"></path></svg>`
const page = (grow) => `<!doctype html>
<html lang="zh-CN">
<head>
<meta charset="utf-8">
<title>${grow ? '新增情景演示' : '首页 闯关地图'}</title>
<script src="./support.js"></script>
</head>
<body>
<x-dc>
<helmet>
<link rel="stylesheet" href="https://fonts.googleapis.com/css2?family=Fraunces:opsz,wght@9..144,700;9..144,900&family=Noto+Serif+SC:wght@600;700;900&display=swap">
<style>
${css}
</style>
</helmet>
<div class="app">
  <div class="map" ref="{{ mapRef }}" onWheel="{{ wheel }}">
    <div class="world">
      <img class="land" src="/_blob/{{ land.art }}" alt="{{ land.alt }}" draggable="false">
      <sc-for list="{{ places }}" as="p" hint-placeholder-count="6">
        <button type="button" tabindex="-1" aria-hidden="true" class="{{ p.cls }}" onClick="{{ p.pick }}" style="left: {{ p.x }}; top: {{ p.y }}; height: {{ p.h }}; z-index: {{ p.z }}"><img src="/_blob/{{ p.art }}" alt="" draggable="false"><i></i></button>
      </sc-for>
      <sc-for list="{{ places }}" as="p" hint-placeholder-count="6">
        <button type="button" class="{{ p.spot }}" onClick="{{ p.pick }}" disabled="{{ p.empty }}" aria-pressed="{{ p.on }}" style="left: {{ p.x }}; top: {{ p.top }}"><span class="{{ p.move }}"><span class="tag"><svg aria-hidden="true" width="16" height="16" viewBox="0 0 20 20" fill="none" stroke="currentColor" stroke-width="3.2" stroke-linecap="round" stroke-linejoin="round"><path d="{{ p.icon }}"></path></svg>{{ p.name }}</span></span></button>
      </sc-for>
    </div>
  </div>
  <div class="hud">
    <header>
      <a href="#me" class="panel me" aria-label="我的资料，当前水平 A2">${svg('M5 21V3M5 4h15v10h-7l-3 3v-3H5', 28, 2, '#f6d987')}<strong>A2</strong></a>
      <div class="panel where"><button type="button" class="turn" onClick="{{ prev }}" disabled="{{ first }}" aria-label="上一张地图">${svg('M15 5l-7 7 7 7', 20, 3.4)}</button><b>{{ land.name }}</b><span>{{ land.count }}</span><button type="button" class="turn" onClick="{{ next }}" disabled="{{ last }}" aria-label="下一张地图">${svg('M9 5l7 7-7 7', 20, 3.4)}</button></div>
      <div class="stats">
        <button type="button" class="panel stat" onClick="{{ check }}" aria-label="{{ checkLabel }}">${svg('M12 2c1 4 6 6 6 12a6 6 0 0 1-12 0c0-3 2-4 2-7 2 1 3 2 3 4 1-2 1-5 1-9z', 26, 1.8, '#e8742c')}<strong>{{ streak }}</strong><span class="w">{{ checkText }}</span></button>
        <a href="#me" class="panel stat" aria-label="今天有 6 项要复习">${svg('M8 3h12v15H8zM8 6L4 7l2 14 10-1v-2', 26, 1.8, '#58a9c4')}<strong>6</strong><span class="w">待复习</span></a>
        <a href="#me" class="panel stat" aria-label="{{ totalLabel }}">${svg('M7 3h10v6a5 5 0 0 1-10 0zM7 5H3c0 4 2 5 4 5M17 5h4c0 4-2 5-4 5M12 14v4M8 21h8l-1-3H9z', 26, 1.8, '#eab53d')}<strong>3</strong><span class="w">{{ total }}</span></a>
      </div>
    </header>
    <div class="foot">
      <main class="card">
${grow ? `        <div class="ask tell"><p class="line">点一个新情景，看它落到地图上</p><p class="path" role="status">{{ grown }}</p></div><button type="button" class="key alt redo" onClick="{{ reset }}">重新演示</button>
        <div class="opts four"><sc-for list="{{ adds }}" as="o" hint-placeholder-count="4"><button type="button" class="key opt" onClick="{{ o.pick }}">{{ o.text }}</button></sc-for></div>` : `        <sc-if value="{{ map }}" hint-placeholder-val="{{ true }}">
          <div class="info">
            <p class="path">{{ now.path }}</p>
            <h1>{{ now.name }}</h1>
            <p>{{ now.text }}</p>
            <div class="bar" role="img" aria-label="{{ now.barLabel }}"><sc-for list="{{ now.tasks }}" as="t" hint-placeholder-count="3"><span><i style="background-color: {{ t.bg }}"></i>{{ t.name }}</span></sc-for></div>
          </div>
          <div class="acts">
            <button type="button" class="key go" onClick="{{ start }}" disabled="{{ now.locked }}">{{ now.action }}</button>
            <button type="button" class="key alt">先看单词</button>
          </div>
        </sc-if>
        <sc-if value="{{ quiz }}" hint-placeholder-val="{{ false }}">
          <div class="ask"><p class="path">服务员来到桌边，你想点意面</p><p class="line">Are you ready to order?</p></div>
          <div class="opts"><sc-for list="{{ options }}" as="o" hint-placeholder-count="4"><button type="button" class="{{ o.cls }}" onClick="{{ o.pick }}">{{ o.text }}</button></sc-for></div>
          <div class="end"><p role="status">{{ note }}</p><button type="button" class="key alt" onClick="{{ back }}">回地图</button></div>
        </sc-if>`}
      </main>
      <nav class="dock" aria-label="主导航"><sc-for list="{{ menu }}" as="m" hint-placeholder-count="5"><a href="#me" class="{{ m.cls }}"><svg aria-hidden="true" width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5" stroke-linecap="round" stroke-linejoin="round"><path d="{{ m.icon }}"></path></svg>{{ m.name }}</a></sc-for></nav>
    </div>
  </div>
</div>
</x-dc>
<script type="text/x-dc" data-dc-script data-props='{"$preview":{"width":1280,"height":800}}'>
class Component extends DCLogic {
  constructor(props) { super(props); this.state = { map: ${grow ? 1 : 0}, at: ${grow ? -1 : 3}, added: [], checked: false, quiz: false, choice: -1 }; this.el = null; this.mapRef = (el) => { this.el = el; }; }
  componentDidMount() { this.look(${grow ? 2 : 3}); }
  // Bring a level into view: centred on a phone, with the traveller also visible on a wide screen
  look(i) { const m = this.el; if (!m) return; const [px, py] = this.lands()[this.state.map % 3].plots[i % 6], p = px / 100, tag = m.querySelectorAll(".spot")[i % 6]; m.scrollTop = m.clientWidth > 760 ? 0 : Math.min(m.scrollHeight * py / 100 - m.clientHeight * 0.485, tag ? tag.offsetTop - 192 : 1e4); m.scrollLeft = m.scrollWidth * (m.clientWidth > 760 ? (p < 0.3 ? 0.4 : 0.62) : p) - m.clientWidth / 2; }
  lands() { return ${JSON.stringify(LANDS.map((l) => ({ art: ids[l.art], name: l.name, plots: l.plots })))}; }
  renderVals() {
    const art = ${JSON.stringify(Object.fromEntries(Object.keys(TOP).map((k) => [k, ids['p-' + k]])))}, tops = ${JSON.stringify(TOP)};
    const A = '英语会话起步', B = '旅行英语入门', C = '出行与购物', D = '生活与职场进阶';
    const added = this.state.added, data = [
      ['咖啡店点单', A + '，第 1 关', 'done', '点一杯饮品，说清杯型和是否带走。', ['点饮品', '说杯型', '带走吗'], 'coffee'],
      ['问路', A + '，第 2 关', 'done', '问清楚去火车站怎么走，再道谢。', ['请人帮忙', '问路线', '道谢'], 'directions'],
      ['酒店入住', B + '，第 1 关', 'done', '在前台办理入住，拿到房卡。', ['说明来意', '报姓名', '拿房卡'], 'hotel'],
      ['餐厅点餐', B + '，第 2 关', 'now', '上次已经打过招呼，服务员在等你点餐。', ['打招呼', '点餐', '结账'], 'restaurant'],
      ['机场值机', C + '，第 1 关', 'open', '办理登机，托运行李，再选个座位。', ['办登机', '托运', '选座位'], 'airport'],
      ['买衣服', C + '，第 2 关', 'locked', '先通过“机场值机”，再来挑衣服。', ['说需求', '问尺码', '付款'], 'clothes'],
      ['看医生', D + '，第 1 关', 'open', '说清楚哪里不舒服，听懂医生的建议。', ['说症状', '答问题', '听建议'], 'doctor'],
      ['求职面试', D + '，第 2 关', 'locked', '先通过“看医生”，再来参加面试。', ['自我介绍', '谈经历', '提问'], 'interview'],
      ...added.map(([n, k]) => [n, '', 'new', '', [], k]),
    ];
    const icons = { done: 'M4 11l4 4 8-9', now: 'M6 4l9 6-9 6z', open: 'M6 4l9 6-9 6z', locked: 'M5 9h10v8H5zM7 9V6a3 3 0 0 1 6 0v3', new: 'M10 3v14M3 10h14', plot: 'M4 16l8-8M10 4l6 6' };
    const { map, checked, quiz, choice } = this.state, lands = this.lands(), count = Math.floor(data.length / 6) + 1, land = lands[map % lands.length];
    const [name, path, status, text, tasks] = data[Math.max(0, this.state.at)], filled = status === 'done' ? 3 : status === 'now' ? 1 : 0;
    const places = land.plots.map(([x, y, h], i) => { const n = map * 6 + i, d = data[n]; if (!d && n !== data.length) return null; const k = d ? d[5] : 'plot', st = d ? d[2] : 'plot', size = h * 0.86, on = n === this.state.at; return { name: d ? d[0] : '新情景准备中', art: art[k], x: x + '%', y: y + '%', h: size + '%', z: Math.round(y), top: (y - size * (0.78 - tops[k] / 100) - 1.6) + '%', cls: 'place ' + st + (on ? ' on' : '') + (st === 'new' && n === data.length - 1 ? ' fresh' : ''), spot: 'spot ' + st + (on ? ' on' : ''), move: st === 'now' ? 'bob' : '', icon: icons[st], on, empty: !d, pick: () => { if (!d) return; this.setState({ at: n, quiz: false, choice: -1 }); if (this.el && this.el.clientWidth <= 760) this.look(n); } }; }).filter(Boolean);
    const go = (m) => { const n = data.findIndex((d, i) => Math.floor(i / 6) === m && d[2] !== 'done' && d[2] !== 'locked'); this.setState({ map: m, at: ${grow ? '-1' : 'n < 0 ? m * 6 : n'}, quiz: false, choice: -1 }); setTimeout(() => this.look(${grow ? '2' : 'n < 0 ? 0 : n'}), 0); };
    const answers = ["I'd like the pasta, please.", 'Where is the station?', 'I have a reservation.', 'It is too small for me.'], last = added[added.length - 1], spot = data.length - 1;
    return {
      mapRef: this.mapRef, wheel: (e) => { if (Math.abs(e.deltaY) > Math.abs(e.deltaX)) e.currentTarget.scrollLeft += e.deltaY; },
      land: { art: land.art, name: land.name, alt: land.name + '，情景沿小路排开', count: (map + 1) + ' / ' + count }, places,
      first: map === 0, last: map >= count - 1, prev: () => go(map - 1), next: () => go(map + 1),
      map: !quiz, quiz,
      now: { name, path, text, locked: status === 'locked', action: { done: '再练一次', now: '继续闯关', open: '开始挑战', locked: '还没解锁' }[status], barLabel: '任务完成 ' + filled + ' / 3', tasks: tasks.map((t, i) => ({ name: t, bg: i < filled ? 'var(--on)' : 'var(--off)' })) },
      start: () => { this.setState({ map: 0, at: 3, quiz: true, choice: -1 }); }, back: () => this.setState({ quiz: false, choice: -1 }),
      options: answers.map((t, i) => ({ text: t, cls: 'key opt' + (i === choice ? (i ? ' no' : ' yes') : ''), pick: () => this.setState({ choice: i }) })),
      note: choice < 0 ? '选一句最合适的回答' : choice ? '这句答非所问，再试一次' : "答对了，I'd like 比 I want 更礼貌",
      adds: [['图书馆办证', 'library'], ['火车站买票', 'station'], ['和邻居聊天', ''], ['参观农场', '']].map(([t, k]) => ({ text: t, pick: () => { if (data.length >= 17) return; const used = data.slice(Math.floor(data.length / 6) * 6).map((d) => d[5]), spare = ${JSON.stringify(SPARE)}.find(([h]) => !used.includes(h)); this.setState({ added: [...added, k ? [t, k] : [t, spare[0], spare[1]]], map: Math.floor(data.length / 6) }); setTimeout(() => this.look(data.length), 0); } })),
      grown: !last ? '现在有 8 个情景，下一块空地已经留好' : data.length >= 17 ? '演示到 17 个为止，正式版可以一直加' : '“' + last[0] + '”在第 ' + (Math.floor(spot / 6) + 1) + ' 张地图，第 ' + (spot % 6 + 1) + ' 块地' + (last[2] ? '，自动配了' + last[2] : '，用专属建筑'),
      reset: () => { this.setState({ added: [], map: 1, at: -1 }); setTimeout(() => this.look(2), 0); },
      total: '/ ' + data.length + ' 关', totalLabel: '已通过 3 关，共 ' + data.length + ' 关',
      streak: checked ? 5 : 4, checkText: checked ? '天，已打卡' : '天，去打卡', checkLabel: checked ? '连续打卡 5 天，今天已打卡' : '连续打卡 4 天，点这里打卡', check: () => this.setState({ checked: true }),
      menu: [['闯关', 'M3 6l6-2 6 2 6-2v14l-6 2-6-2-6 2zM9 4v14M15 6v14'], ['情景', 'M4 5h16v11H11l-5 4v-4H4z'], ['生词本', 'M5 4h11a3 3 0 0 1 3 3v13H8a3 3 0 0 1-3-3zM9 9h6'], ['纠错', 'M4 20l1-5L16 4l4 4L9 19zM13 7l4 4'], ['记录', 'M5 20v-7M12 20V5M19 20v-10']].map(([n, icon], i) => ({ name: n, icon, cls: i ? '' : 'sel' })),
    };
  }
}
</script>
</body>
</html>
`
fs.mkdirSync(out, { recursive: true }); fs.writeFileSync(`${out}/Grow.dc.html`, page(true))
