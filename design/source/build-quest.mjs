// Writes the whole learner flow as one page: map, walking, signposts, overview, preparation book, the way into the restaurant, conversation, summary.
// Two boards come out of it: Blend (opens on the map) and Prep (opens on the preparation book).
import fs from 'node:fs'
const [out, idsFile, sqlDir] = process.argv.slice(2), here = import.meta.dirname, read = (f) => fs.readFileSync(f, 'utf8').replace(/^\uFEFF/, '')
const ids = JSON.parse(read(idsFile)), geo = JSON.parse(read(`${here}/geo.json`)), src = read(`${here}/build-map.mjs`), css = new Function(src.slice(src.indexOf('const paper ='), src.indexOf('const svg =')) + ';return css')()
const part = (t, a, b) => { const i = t.indexOf(a), j = t.indexOf(b, i); if (i < 0 || j < 0) throw new Error('part missing: ' + a.slice(0, 50)); return t.slice(i, j) }
const swap = (t, list) => { for (const [a, b] of list) { if (!t.includes(a)) throw new Error('text missing: ' + a.slice(0, 60)); t = t.replaceAll(a, b) } return t }
const id = (k) => { if (!ids[k]) throw new Error('no picture: ' + k); return '/_blob/' + ids[k] }
const enter = read(`${out}/Enter.dc.html`), walk = read(`${out}/Walk.dc.html`)

// ---- levels: the project's eight scenarios, then samples that show the generic houses
const TOP = { coffee: 23, directions: 39.6, hotel: 5.9, inn: 30.4, airport: 25, clothes: 20, doctor: 25.5, interview: 13, library: 24, station: 19.8, house: 35.9, thatch: 34.5, cabin: 28.3, mill: 21, row: 15.9, market: 31.9, plot: 65.3 }
const A = '英语会话起步', B = '旅行英语入门', C = '出行与购物', D = '生活与职场进阶', X = '示例情景'
const LEVELS = [
  ['咖啡店点单', A + '，第 1 关', 'done', '点一杯饮品，说清杯型和是否带走。', ['点饮品', '说杯型', '带走吗'], 'coffee', 'coffee-shop-order'],
  ['问路', A + '，第 2 关', 'done', '问清楚去火车站怎么走，再道谢。', ['请人帮忙', '问路线', '道谢'], 'directions', 'asking-directions'],
  ['酒店入住', B + '，第 1 关', 'done', '在前台办理入住，拿到房卡。', ['说明来意', '报姓名', '拿房卡'], 'hotel', 'hotel'],
  ['餐厅点餐', B + '，第 2 关', 'now', '走进 Bella Pasta 吃顿午饭，点一份餐，再把账结了。', ['打招呼', '点餐', '结账'], 'inn', 'restaurant'],
  ['机场值机', C + '，第 1 关', 'open', '办理登机，托运行李，再选个座位。', ['办登机', '托运', '选座位'], 'airport', 'airport-check-in'],
  ['买衣服', C + '，第 2 关', 'locked', '先通过“机场值机”，再来挑衣服。', ['说需求', '问尺码', '付款'], 'clothes', 'clothes-shopping'],
  ['看医生', D + '，第 1 关', 'open', '说清楚哪里不舒服，听懂医生的建议。', ['说症状', '答问题', '听建议'], 'doctor', 'doctor-visit'],
  ['求职面试', D + '，第 2 关', 'locked', '先通过“看医生”，再来参加面试。', ['自我介绍', '谈经历', '提问'], 'interview', 'job-interview'],
  ['图书馆办证', X, 'open', '办一张借书证，问清楚能借多久。', ['说来意', '填信息', '问期限'], 'library'],
  ['火车站买票', X, 'open', '买一张去伦敦的往返票。', ['说地点', '选车次', '付款'], 'station'],
  ['集市买菜', X, 'open', '挑几样水果，问价再还价。', ['问价', '挑选', '付款'], 'market'],
  ['租房看房', X, 'locked', '看一套公寓，问清楚租金和押金。', ['约时间', '问租金', '谈条件'], 'row'],
  ['和邻居聊天', X, 'open', '刚搬来，和邻居打个招呼。', ['问好', '介绍自己', '约下次'], 'house'],
  ['参观农场', X, 'open', '跟着主人参观磨坊，问几个问题。', ['问好', '提问', '道谢'], 'mill'],
  ['乡村民宿', X, 'open', '办入住，问问早餐和周边。', ['办入住', '问早餐', '问路线'], 'thatch'],
  ['租滑雪板', X, 'locked', '租一套装备，说清楚身高和鞋码。', ['说需求', '报尺码', '付押金'], 'cabin'],
]
const LANDS = [['landA0', '湖畔绿野', 'A', 'green'], ['landB0', '红叶山谷', 'B', 'red'], ['landC0', '雪原小镇', 'C', 'snow']].map(([art, name, k, wind]) => {
  const g = geo[k], stand = g.stand.map(([, , u], i) => { const [hx, hy, h] = g.plots[i], x = hx + 0.0929 * h * 0.86, y = hy + 0.0973 * h * 0.86; let b = 0, m = 1e9; for (let q = 24 * (i + 1) - 6; q <= Math.min(144, 24 * (i + 1) + 10); q++) { const d = ((g.way[q][0] - x) * 2) ** 2 + (g.way[q][1] - y) ** 2; if (d < m) { m = d; b = q } } return [b, +(x - g.way[b][0]).toFixed(2), +(y - g.way[b][1]).toFixed(2)] })
  return { art, name, wind, plots: g.plots, way: g.way, stand }
})

// ---- preparation material, read from the project's own seed scripts
const PREP = {}
for (const f of ['20261225-scenario-prep.sql', '20261225-more-scenarios.sql']) { let n = -1; const t = read(`${sqlDir}/${f}`), text = (s) => (s === 'NULL' ? '' : s.slice(1, -1).replaceAll("''", "'")); for (const m of t.matchAll(/ROW\((?:'([\w-]+)', )?(\d+), '(word|sentence|culture)', ('(?:[^']|'')*'), (NULL|'(?:[^']|'')*'), (NULL|'(?:[^']|'')*')\)/g)) { if (!m[1] && m[2] === '1') n++; (PREP[m[1] || ['hotel', 'restaurant'][n]] ??= []).push([m[3][0], text(m[4]), text(m[5]), text(m[6])]) } }
for (const l of LEVELS) if (l[6] && !(PREP[l[6]]?.length > 8)) throw new Error('no preparation for ' + l[0])

const ICON = { done: 'M4 11l4 4 8-9', now: 'M6 4l9 6-9 6z', open: 'M6 4l9 6-9 6z', locked: 'M5 9h10v8H5zM7 9V6a3 3 0 0 1 6 0v3' }
const mark = (d, s = 16, w = 3.2) => `<svg aria-hidden="true" width="${s}" height="${s}" viewBox="0 0 20 20" fill="none" stroke="currentColor" stroke-width="${w}" stroke-linecap="round" stroke-linejoin="round"><path d="${d}"></path></svg>`
const svg = (d, s = 24, w = 2.5, fill = 'none') => `<svg aria-hidden="true" width="${s}" height="${s}" viewBox="0 0 24 24" fill="${fill}" stroke="currentColor" stroke-width="${w}" stroke-linecap="round" stroke-linejoin="round"><path d="${d}"></path></svg>`
const SOUND = 'M4 9.5v5h4l5 4v-13l-5 4zM16.5 9a4 4 0 0 1 0 6M19 6.5a8 8 0 0 1 0 11', BACK = 'M14 5l-7 7 7 7M8 12h12'
const more = part(enter, '.app .walk{overflow:hidden}', '</style>') + `
.map{touch-action:none;cursor:grab}.set{position:absolute;inset:0}.app .place.locked img{filter:saturate(.4) brightness(.93)}
.app .away .none{}.away .spot,.away .hud{opacity:0!important;pointer-events:none}.away .hud *{pointer-events:none!important}.app.trip .post{opacity:0}
.hero{position:absolute;transform:translate(-50%,-78%);aspect-ratio:1;pointer-events:none;overflow:hidden;transform-origin:50% 78%}.hero img{position:absolute;left:0;top:0;height:100%;width:1700%;max-width:none;visibility:hidden}.hero .w{width:100%}
.app .post{position:absolute;aspect-ratio:1;height:19%;transform:translate(-50%,-78%);pointer-events:none;font-weight:900;font-size:calc(var(--ph)*.0205);line-height:1;color:#3a2519;transition:opacity .2s}.post img{display:block;width:100%;height:100%;transition:transform .4s cubic-bezier(.2,2.2,.4,1);transform-origin:50% 78%}.post span{position:absolute;left:0;right:6%;top:35%;transform:translateY(-50%) rotate(1deg);text-align:center;white-space:nowrap}.post i{position:absolute;left:10%;right:8%;top:20%;bottom:18%;pointer-events:auto}.post.back img{transform:scaleX(-1)}.post.back span{left:6%;right:0;transform:translateY(-50%) rotate(-1deg)}.post:hover img{filter:brightness(1.07)}.post:active img{transform:scale(1.05,.93)}.post.back:active img{transform:scale(-1.05,.93)}
.store{display:none}.wind{position:absolute;inset:0;width:100%;height:100%;z-index:250;pointer-events:none}
.arrive{position:absolute;left:0;right:0;top:19%;z-index:360;margin:0;text-align:center;font-size:clamp(46px,7vw,84px);line-height:1.1;font-weight:900;letter-spacing:.14em;text-indent:.14em;color:#fff7e2;-webkit-text-stroke:10px #2b1f18;paint-order:stroke fill;opacity:0;pointer-events:none}
.app .name{display:flex;align-items:center;gap:8px;padding:4px 8px;border-radius:12px}.app .name:hover{background:#f6d98799}
.atlas{position:absolute;inset:0;z-index:330;overflow:hidden;background:#5b9fb8}.chart{position:absolute;left:50%;top:50%;transform:translate(-50%,-50%);width:max(100vw,160vh);aspect-ratio:1.6}.chart>img{display:block;width:100%;height:100%}.chart .tall{display:none}
.app .pin{position:absolute;transform:translate(-50%,-50%);min-width:190px;padding:9px 18px 12px;text-align:left;background-color:#fff7e2;background-image:var(--paper);background-blend-mode:multiply;border:3.5px solid #2b1f18;border-radius:20px 17px 21px 16px;box-shadow:0 5px 0 #2b1f18,0 14px 22px #2b1f1840;transition:transform .35s cubic-bezier(.2,2.2,.4,1)}.app .pin:hover{transform:translate(-50%,-56%)}.app .pin:active{transform:translate(-50%,-46%) scale(1.03,.94)}.pin::before{content:'';position:absolute;left:-70px;right:-70px;bottom:100%;height:min(26vh,230px)}
.pin b{display:flex;justify-content:space-between;align-items:baseline;gap:14px;font-size:21px;font-weight:900;white-space:nowrap}.pin small{font-size:15px;color:var(--soft)}.pin .bar{margin-top:5px;gap:4px}.pin .bar i{flex:1;height:11px;margin:0}.pin em{position:absolute;right:14px;top:-19px;padding:1px 10px;font-style:normal;font-size:14px;font-weight:900;color:#fff8e6;background:#c9452d;border:2.5px solid #2b1f18;border-radius:11px 9px 12px 8px}
.over-head{position:absolute;left:26px;right:26px;top:20px;display:flex;justify-content:space-between;gap:10px;pointer-events:none}.over-head>*{pointer-events:auto}.app .over-head button.panel{background-color:#f6d987;font-weight:900}
.book{position:absolute;inset:0;z-index:340;overflow:hidden;background:#a9713f}.desk{position:absolute;left:50%;top:50%;transform:translate(-50%,-50%);width:min(max(100vw,160vh),187vh);aspect-ratio:1.6;container-type:inline-size;perspective:2400px}.desk>img{position:absolute;inset:0;width:100%;height:100%}.desk .tall{display:none}
.app .out{position:absolute;left:max(26px,calc(50% - 50vw + 26px));top:max(20px,calc(50% - 50vh + 20px));z-index:6;background-color:#f6d987;font-weight:900}
.tabs{position:absolute;left:54%;top:5.1%;width:35.5%;height:7.4%;display:flex;gap:1.2%;z-index:1}.app .tab{flex:1;padding-bottom:.4cqw;font-size:max(15px,1.4cqw);font-weight:900;color:#fff8e6;border:max(2.5px,.22cqw) solid #2b1f18;border-bottom:0;border-radius:1cqw .9cqw 0 0;background-color:var(--c);background-image:var(--paper);background-blend-mode:multiply;transform:translateY(16%);transition:transform .25s cubic-bezier(.2,1.8,.4,1)}.app .tab:hover{transform:translateY(8%)}.app .tab.sel{transform:none}
.page{position:absolute;top:18.4%;height:65.6%;z-index:3;display:flex;flex-direction:column;font-size:max(14px,1.32cqw)}.page.left{left:12.6%;width:33%}.page.right{left:54.6%;width:33%}.page p,.page h1,.page h2{margin:0}
.page h1{font-size:2.5cqw;line-height:1.2;font-weight:900;letter-spacing:.06em}.page .sub{font-size:max(14px,1.2cqw);color:var(--soft);margin-bottom:.9cqw}
.items{list-style:none;margin:0;padding:0;display:flex;flex-direction:column;gap:.35cqw}.app .item{position:relative;display:flex;align-items:baseline;justify-content:space-between;gap:1cqw;width:100%;padding:.42cqw 1cqw;text-align:left;border-radius:1cqw .8cqw 1.1cqw .7cqw;border:max(2px,.18cqw) solid transparent}.app .item b{font-size:1.5cqw;font-weight:900}.item span{color:var(--soft);font-weight:700;white-space:nowrap}.app .item:hover{background:#f6d98766}.app .item.sel{background:#f6d987;border-color:#2b1f18}.item.sel span{color:var(--ink)}.item u{text-decoration:none;color:#4d7a31;margin-left:.5cqw}.items.long .item b{font-size:1.36cqw;line-height:1.35;font-weight:700}
.todo{margin-top:auto;padding:1cqw 1.2cqw;border:max(2px,.16cqw) dashed #c9a468;border-radius:1.2cqw}.todo h2{font-size:1.3cqw;font-weight:900}.todo ul{margin:.3cqw 0 0;padding-left:1.5cqw;font-weight:600}
.big{display:flex;align-items:center;justify-content:space-between;gap:1cqw;margin-top:1.6cqw}.big h2{font-size:4.5cqw;line-height:1.08;font-weight:900;text-wrap:balance;overflow-wrap:anywhere}.big h2.m{font-size:3.4cqw}.big h2.s{font-size:2.35cqw;line-height:1.28;font-weight:700}.mean{font-size:2cqw;margin-top:.8cqw!important;font-weight:900}
.eg{display:flex;align-items:center;gap:1cqw;margin-top:1.8cqw;padding:1cqw 1.2cqw;background:#ffffff8c;border-left:.45cqw solid #58a9c4;border-radius:.4cqw 1cqw 1cqw .4cqw}.eg p{flex:1;font-size:1.65cqw;line-height:1.4}.eg mark{background:linear-gradient(transparent 55%,#f4c95a 55%);color:inherit}.use{margin-top:1.4cqw!important;font-size:1.5cqw;font-weight:600;line-height:1.7}
.step{display:flex;gap:1cqw;margin-top:auto}.app .step .key{flex:1 1 0;width:auto;min-width:0;height:3.9cqw;min-height:40px;font-size:max(15px,1.35cqw);margin-bottom:7px}.app .step .add{flex:1.5 1 0;background-color:#cfe3a4}.app .step .add:disabled{filter:none;opacity:1;background:none;border-color:transparent;box-shadow:none;color:#4d7a31}
.pips{display:flex;gap:.5cqw;margin:.4cqw 0 0}.pips i{flex:1;height:1.05cqw;border:max(2px,.18cqw) solid #2b1f18;border-radius:.6cqw;background:var(--off)}.pips i.y{background:var(--on)}.pips i.n{background:#d9664a}.pips i.at{background:#f6d987}
.ask2{margin:auto 0;padding-bottom:3cqw;text-align:center}.ask2 .sub{margin-bottom:1cqw}.ask2 h2{font-size:4cqw;line-height:1.2;font-weight:900;text-wrap:balance}.ask2 h2.s{font-size:2.6cqw;line-height:1.4}
.picks{display:flex;flex-direction:column;gap:1.35cqw}.app .picks .opt{min-height:4.5cqw;font-size:1.6cqw;padding:.5cqw 1.6cqw}.told{min-height:4.6cqw;margin-top:1.5cqw!important;font-weight:700;line-height:1.55}.told em{font-style:normal;font-weight:600}
.score{font-size:6cqw;font-weight:900;line-height:1}.miss{list-style:none;margin:1cqw 0 0;padding:0;overflow:auto}.miss li{display:flex;align-items:center;justify-content:space-between;gap:1cqw;padding:.45cqw 0;border-bottom:2px dashed #d9bd86;font-size:1.4cqw}
.leaf{position:absolute;left:50%;top:12.7%;width:41.3%;height:76.6%;z-index:5;visibility:hidden;pointer-events:none;transform-origin:0 50%;background:linear-gradient(90deg,#d9bd8c,#f7e8c8 12%,#fbf1da 70%,#f1ddb4);border-radius:0 .6cqw .6cqw 0;box-shadow:0 0 2cqw #2b1f1855}
.app .start{position:absolute;z-index:6;left:auto;right:7.6%;top:87.6%;width:17.5%;height:max(50px,4.7cqw);font-size:max(18px,1.75cqw)}
@media(max-width:760px){.chart{width:max(100vw,46.154vh);aspect-ratio:.46154}.chart .wide,.desk .wide{display:none}.chart .tall,.desk .tall{display:block}.app .pin{min-width:168px;padding:7px 14px 10px;left:var(--tx)!important;top:var(--ty)!important}.pin b{font-size:19px}.pin::before{height:17vh}.over-head{left:12px;right:12px;top:14px}.app .post{height:15%;font-size:calc(var(--ph)*.0162)}
.desk{left:0;top:0;transform:none;width:100%;height:100%;aspect-ratio:auto;display:flex;flex-direction:column;padding:29cqw 7.5cqw 92px;--u:1cqw}.desk{container-type:normal}.book{container-type:inline-size}.desk .tall{height:auto;top:0}.book{background:#f8ebc9}.app .out{left:12px;top:12px;height:48px}.tabs{position:static;order:0;width:100%;height:42px;flex:none;gap:6px}.app .tab{font-size:15px;border:2.5px solid #2b1f18;border-radius:12px;transform:none!important;padding:0;opacity:.72}.app .tab.sel{opacity:1;box-shadow:0 0 0 3px #f6d987}.page{position:static!important;width:auto!important;height:auto;font-size:15px;z-index:2}.page.right{order:1;flex:none;padding-top:14px}.page.left{order:2;flex:1;min-height:0;overflow:auto;margin-top:12px;padding-top:10px;border-top:2px dashed #cdb27a}.page.left h1,.page.left .sub{display:none}.quiz .page.left{order:1;flex:none;border:0;margin:0;overflow:visible}.quiz .page.right{order:2;flex:1}.quiz .page.left .sub{display:block;font-size:15px;margin:0}
.items{gap:2px}.app .item{padding:5px 10px;border-radius:12px}.app .item b{font-size:17px}.items.long .item b{font-size:16px}.big{margin-top:2px}.big h2{font-size:38px}.big h2.m{font-size:32px}.big h2.s{font-size:23px;min-height:2.56em}.mean{font-size:20px;margin-top:4px!important}.eg{margin-top:10px;padding:8px 12px;gap:10px}.eg p{font-size:17px;min-height:2.8em}.use{font-size:16px;margin-top:8px!important;line-height:1.55}.app .step{margin-top:12px;gap:10px}.app .step .key{height:44px;font-size:15px}.pips{margin:12px 0 0;gap:5px}.pips i{height:11px}.ask2{padding:18px 0}.ask2 h2{font-size:32px}.ask2 h2.s{font-size:22px}.picks{gap:13px}.app .picks .opt{min-height:50px;font-size:17px;padding:6px 14px}.told{margin-top:14px!important;min-height:4.6em}.score{font-size:56px}.miss li{font-size:16px;padding:6px 0}.todo{margin-top:14px;padding:10px 14px}.todo h2{font-size:16px}.todo ul{padding-left:20px}.leaf{display:none}.app .start{position:fixed;left:7.5cqw;right:7.5cqw;top:auto;bottom:22px;width:auto;height:54px;font-size:20px}}
`
const LAST = LEVELS.length
const plot = (land, m) => land.plots.map(([x, y, h0], i) => { const n = m * 6 + i, l = LEVELS[n]; if (!l && n !== LAST) return ''; const k = l ? l[5] : 'plot', h = h0 * 0.86, top = (y - h * (0.78 - TOP[k] / 100) - 1.6).toFixed(2); return l ? `
        <button type="button" tabindex="-1" aria-hidden="true" class="{{ l${n}.cls }}" onClick="{{ l${n}.pick }}" style="left:${x}%;top:${y}%;height:${h.toFixed(2)}%;z-index:${Math.round(y)}"><img src="${id('p-' + k)}" alt="" draggable="false"><i></i></button>
        <button type="button" class="{{ l${n}.spot }}" onClick="{{ l${n}.pick }}" aria-pressed="{{ l${n}.on }}" style="left:${x}%;top:${top}%"><span class="{{ l${n}.move }}"><span class="tag">${mark('{{ l' + n + '.icon }}')}${l[0]}</span></span></button>` : `
        <div class="place plot" style="left:${x}%;top:${y}%;height:${h.toFixed(2)}%;z-index:${Math.round(y)}"><img src="${id('p-plot')}" alt="" draggable="false"></div>
        <div class="spot plot" style="left:${x}%;top:${top}%"><span class="tag">新情景准备中</span></div>` }).join('')
const post = (to, back, x, y) => `
        <button type="button" class="post${back ? ' back' : ''}" onClick="{{ to${to} }}" aria-label="沿路走去${LANDS[to].name}" style="left:${x}%;top:${y}%;z-index:${Math.round(y)}"><img src="${id('post')}" alt="" draggable="false"><span>${LANDS[to].name}</span><i></i></button>`
const set = (land, m) => `
      <div class="set" ref="{{ set${m} }}"><img class="land" decoding="sync" src="${id(land.art)}" alt="${land.name}，情景沿小路排开" draggable="false">${plot(land, m)}${m < 2 ? post(m + 1, false, 35, 55.5) : ''}${m ? post(m - 1, true, 6.4, 86) : ''}
      </div>`
const PINS = [[16.7, 87.5, 41, 92], [50, 47, 60, 59.5], [83.3, 87.5, 43, 32.6]]
const talk = part(enter, '  <sc-if value="{{ talking }}"', '  <sc-if value="{{ moving }}"')
const page = (title, start) => `<!doctype html>
<html lang="zh-CN">
<head>
<meta charset="utf-8">
<title>${title}</title>
<script src="./support.js"></script>
</head>
<body>
<x-dc>
<helmet>
<link rel="stylesheet" href="https://fonts.googleapis.com/css2?family=Fraunces:opsz,wght@9..144,700;9..144,900&family=Noto+Serif+SC:wght@600;700;900&display=swap">
<style>
${css}${more}</style>
</helmet>
<div class="{{ cls }}">
  <div class="map walk" ref="{{ mapRef }}" onWheel="{{ wheel }}">
    <div class="pano" ref="{{ panoRef }}">${LANDS.map(set).join('')}
      <div class="hero" ref="{{ heroRef }}"><img class="w" src="${id('wait')}" alt="" draggable="false"><img class="r" src="${id('walk-r')}" alt="" draggable="false"><img class="l" src="${id('walk-l')}" alt="" draggable="false"></div>
    </div>
  </div>
  <div class="stage" ref="{{ stageRef }}" aria-hidden="true">
    <div class="room" ref="{{ roomRef }}"><img src="${id('inn-room')}" alt="" draggable="false"><div class="fire"></div></div>
    <video class="film" ref="{{ inRef }}" src="${id('fly-in')}" preload="auto" tabindex="-1"></video>
    <video class="film" ref="{{ outRef }}" src="${id('fly-out')}" preload="auto" tabindex="-1"></video>
    <div class="veil" ref="{{ veilRef }}"></div>
  </div>
  <div class="store" ref="{{ storeRef }}" aria-hidden="true">${['blown', 'bank-red', 'bank-green', 'drift'].map((k) => `<img src="${id(k)}" alt="">`).join('')}</div>
  <canvas class="wind" ref="{{ windRef }}" aria-hidden="true"></canvas>
  <div class="hud">
    <header>
      <a href="#me" class="panel me" aria-label="我的资料，当前水平 A2">${svg('M5 21V3M5 4h15v10h-7l-3 3v-3H5', 28, 2, '#f6d987')}<strong>A2</strong></a>
      <div class="panel where"><button type="button" class="turn" onClick="{{ prev }}" disabled="{{ first }}" aria-label="上一张地图">${svg('M15 5l-7 7 7 7', 20, 3.4)}</button><button type="button" class="name" onClick="{{ openAtlas }}" aria-label="{{ whereLabel }}"><b>{{ place }}</b>${svg('M3 6l6-2 6 2 6-2v14l-6 2-6-2-6 2zM9 4v14M15 6v14', 20, 2.2)}</button><button type="button" class="turn" onClick="{{ next }}" disabled="{{ last }}" aria-label="下一张地图">${svg('M9 5l7 7-7 7', 20, 3.4)}</button></div>
      <div class="stats">
        <button type="button" class="panel stat" onClick="{{ checkIn }}" aria-label="{{ checkLabel }}">${svg('M12 2c1 4 6 6 6 12a6 6 0 0 1-12 0c0-3 2-4 2-7 2 1 3 2 3 4 1-2 1-5 1-9z', 26, 1.8, '#e8742c')}<strong>{{ streak }}</strong><span class="w">{{ checkText }}</span></button>
        <a href="#me" class="panel stat">${svg('M8 3h12v15H8zM8 6L4 7l2 14 10-1v-2', 26, 1.8, '#58a9c4')}<strong>{{ due }}</strong><span class="w">待复习</span></a>
        <a href="#me" class="panel stat">${svg('M7 3h10v6a5 5 0 0 1-10 0zM7 5H3c0 4 2 5 4 5M17 5h4c0 4-2 5-4 5M12 14v4M8 21h8l-1-3H9z', 26, 1.8, '#eab53d')}<strong>{{ won }}</strong><span class="w">/ ${LAST} 关</span></a>
      </div>
    </header>
    <div class="foot">
      <main class="card">
        <div class="info"><p class="path">{{ now.path }}</p><h1>{{ now.name }}</h1><p role="status">{{ now.text }}</p><div class="bar" role="img" aria-label="{{ now.bar }}"><sc-for list="{{ now.tasks }}" as="t" hint-placeholder-count="3"><span><i style="background-color: {{ t.bg }}"></i>{{ t.short }}</span></sc-for></div></div>
        <div class="acts"><button type="button" class="key go" onClick="{{ enter }}" disabled="{{ now.shut }}">{{ now.action }}</button><button type="button" class="key alt" onClick="{{ openPrep }}" disabled="{{ now.bare }}">{{ now.prep }}</button></div>
      </main>
      <nav class="dock" aria-label="主导航">${[['闯关', 'M3 6l6-2 6 2 6-2v14l-6 2-6-2-6 2zM9 4v14M15 6v14'], ['情景', 'M4 5h16v11H11l-5 4v-4H4z'], ['生词本', 'M5 4h11a3 3 0 0 1 3 3v13H8a3 3 0 0 1-3-3zM9 9h6'], ['纠错', 'M4 20l1-5L16 4l4 4L9 19zM13 7l4 4'], ['记录', 'M5 20v-7M12 20V5M19 20v-10']].map(([n, d], i) => `<a href="#me"${i ? '' : ' class="sel" aria-current="page"'}>${svg(d)}${n}</a>`).join('')}</nav>
    </div>
  </div>
  <p class="arrive" ref="{{ titleRef }}" aria-hidden="true">{{ place }}</p>
  <sc-if value="{{ atlas }}" hint-placeholder-val="{{ false }}">
  <div class="atlas" role="dialog" aria-label="地图总览">
    <div class="chart" ref="{{ chartRef }}"><img class="wide" src="${id('atlas')}" alt="" draggable="false"><img class="tall" src="${id('atlas-tall')}" alt="" draggable="false">${PINS.map(([x, y, tx, ty], m) => `
      <button type="button" class="pin" onClick="{{ g${m}.go }}" style="left:${x}%;top:${y}%;--tx:${tx}%;--ty:${ty}%"><b>${LANDS[m].name}<small>{{ g${m}.text }}</small></b><span class="bar"><sc-for list="{{ g${m}.bits }}" as="b" hint-placeholder-count="6"><i style="background-color: {{ b.bg }}"></i></sc-for></span><sc-if value="{{ g${m}.here }}" hint-placeholder-val="{{ false }}"><em>你在这里</em></sc-if></button>`).join('')}
    </div>
    <div class="over-head"><button type="button" class="panel" onClick="{{ shutAtlas }}">${svg(BACK, 22, 3)}回地图</button><div class="panel"><strong>{{ won }}</strong>/ ${LAST} 关已通过</div></div>
  </div>
  </sc-if>
  <sc-if value="{{ prepping }}" hint-placeholder-val="{{ ${start} }}">
  <div class="{{ prep.cls }}" ref="{{ bookRef }}" role="dialog" aria-label="{{ prep.label }}">
    <div class="desk"><img class="wide" src="${id('desk')}" alt="" draggable="false"><img class="tall" src="${id('pad')}" alt="" draggable="false">
      <button type="button" class="panel out" onClick="{{ shutPrep }}">${svg(BACK, 22, 3)}回地图</button>
      <div class="tabs" role="tablist" aria-label="预习内容"><sc-for list="{{ prep.tabs }}" as="t" hint-placeholder-count="4"><button type="button" role="tab" aria-selected="{{ t.on }}" class="{{ t.cls }}" style="--c: {{ t.c }}" onClick="{{ t.go }}">{{ t.name }}</button></sc-for></div>
      <section class="page left" ref="{{ leftRef }}">
        <h1>{{ prep.name }}</h1><p class="sub">{{ prep.sub }}</p>
        <sc-if value="{{ prep.browse }}" hint-placeholder-val="{{ true }}"><ul class="{{ prep.list }}"><sc-for list="{{ prep.items }}" as="i" hint-placeholder-count="8"><li><button type="button" class="{{ i.cls }}" onClick="{{ i.go }}" aria-pressed="{{ i.on }}"><b lang="{{ prep.lang }}">{{ i.text }}</b><span>{{ i.mean }}<u>{{ i.kept }}</u></span></button></li></sc-for></ul></sc-if>
        <sc-if value="{{ prep.culture }}" hint-placeholder-val="{{ false }}"><div class="todo"><h2>对话里要做到</h2><ul><sc-for list="{{ prep.tasks }}" as="t" hint-placeholder-count="3"><li>{{ t.name }}</li></sc-for></ul></div></sc-if>
        <sc-if value="{{ prep.asking }}" hint-placeholder-val="{{ false }}"><div class="pips" role="img" aria-label="{{ quiz.where }}"><sc-for list="{{ quiz.pips }}" as="p" hint-placeholder-count="6"><i class="{{ p.cls }}"></i></sc-for></div><div class="ask2"><p class="sub">{{ quiz.ask }}</p><h2 class="{{ quiz.size }}">{{ quiz.text }}</h2></div></sc-if>
        <sc-if value="{{ prep.scored }}" hint-placeholder-val="{{ false }}"><div class="ask2"><p class="sub">一次答对</p><p class="score">{{ quiz.score }}</p><p>{{ quiz.cheer }}</p></div></sc-if>
      </section>
      <section class="page right" ref="{{ rightRef }}">
        <sc-if value="{{ prep.browse }}" hint-placeholder-val="{{ true }}">
          <p class="sub">{{ d.no }}</p><div class="big"><h2 class="{{ d.size }}" lang="{{ prep.lang }}">{{ d.text }}</h2><sc-if value="{{ d.spoken }}" hint-placeholder-val="{{ true }}"><button type="button" class="round" onClick="{{ d.say }}" aria-label="朗读" title="朗读">${svg(SOUND, 26, 2.4)}</button></sc-if></div>
          <sc-if value="{{ d.spoken }}" hint-placeholder-val="{{ true }}"><p class="mean">{{ d.mean }}</p></sc-if>
          <sc-if value="{{ d.word }}" hint-placeholder-val="{{ true }}"><div class="eg"><p lang="en">{{ d.a }}<mark>{{ d.b }}</mark>{{ d.c }}</p><button type="button" class="link" onClick="{{ d.sayNote }}">朗读</button></div></sc-if>
          <sc-if value="{{ d.usage }}" hint-placeholder-val="{{ false }}"><p class="use">{{ d.note }}</p></sc-if>
          <div class="step"><button type="button" class="key alt" onClick="{{ d.prev }}" disabled="{{ d.first }}">上一个</button><button type="button" class="key alt" onClick="{{ d.next }}" disabled="{{ d.last }}">下一个</button><sc-if value="{{ d.word }}" hint-placeholder-val="{{ true }}"><button type="button" class="key alt add" onClick="{{ d.keep }}" disabled="{{ d.kept }}">{{ d.keepText }}</button></sc-if></div>
        </sc-if>
        <sc-if value="{{ prep.asking }}" hint-placeholder-val="{{ false }}">
          <div class="picks"><sc-for list="{{ quiz.opts }}" as="o" hint-placeholder-count="4"><button type="button" class="{{ o.cls }}" onClick="{{ o.go }}" lang="{{ quiz.lang }}">{{ o.text }}</button></sc-for></div>
          <p class="told" role="status">{{ quiz.told }}<br><em lang="en">{{ quiz.extra }}</em></p>
          <div class="step"><button type="button" class="key alt" onClick="{{ quiz.next }}" disabled="{{ quiz.wait }}">{{ quiz.nextText }}</button></div>
        </sc-if>
        <sc-if value="{{ prep.scored }}" hint-placeholder-val="{{ false }}">
          <p class="sub">{{ quiz.missHead }}</p><ul class="miss"><sc-for list="{{ quiz.miss }}" as="m" hint-placeholder-count="0"><li><span lang="en">{{ m.text }}</span><button type="button" class="link" onClick="{{ m.keep }}" disabled="{{ m.kept }}">{{ m.label }}</button></li></sc-for></ul>
          <div class="step"><button type="button" class="key alt" onClick="{{ quiz.again }}">再来一组</button></div>
        </sc-if>
      </section>
      <div class="leaf" ref="{{ leafRef }}" aria-hidden="true"></div>
      <button type="button" class="key go start" onClick="{{ enter }}" disabled="{{ now.shut }}">{{ now.action }}</button>
    </div>
  </div>
  </sc-if>
${talk}  <sc-if value="{{ catching }}" hint-placeholder-val="{{ false }}"><button type="button" class="catch" onClick="{{ skip }}"><span>点一下跳过</span></button></sc-if>
</div>
</x-dc>
<script type="text/x-dc" data-dc-script data-props='{"$preview":{"width":1280,"height":800}}'>
class Component extends DCLogic {
  constructor(props) {
    super(props);
    this.state = { ...this.fresh(), scene: 'map', moving: false, passed: false, due: 6, map: 0, at: 3, checked: false, atlas: false, prep: ${start ? 3 : -1}, tab: 0, pick: 0, seen: {}, saved: {}, quiz: null };
    this.film = null; this.trip = null; this.walk = null; this.queue = null; this.q = this.lands()[0].stand[3][0]; this.base = null; this.aim = null; this.lean = this.leanTo = ${start ? 1 : 0}; this.face = 1; this.past = 0;
    this.job = 0; this.timers = []; this.draft = ''; this.shown = 0; this.pics = {}; this.calm = window.matchMedia('(prefers-reduced-motion: reduce)').matches; this.dust = this.scatter();
    const keep = (k, then) => (el) => { this[k] = el; if (el && then) then(el); };
    const draw = () => this.show(performance.now()), film = (el) => { el.muted = true; el.playsInline = true; draw(); };
    this.refs = { mapRef: keep('map', (el) => { this.grab(el); draw(); }), panoRef: keep('pano', draw), heroRef: keep('hero', draw), set0: keep('s0', draw), set1: keep('s1', draw), set2: keep('s2', draw), windRef: keep('wind'), titleRef: keep('title', draw), storeRef: keep('store'), stageRef: keep('stage', draw), roomRef: keep('room', draw), inRef: keep('filmIn', film), outRef: keep('filmOut', film), veilRef: keep('veil', draw), lineRef: keep('lineEl', () => this.paint()), fieldRef: keep('field', (el) => { if (el.value !== this.draft) el.value = this.draft; }),
      bookRef: keep('book', (el) => { if (this.opening) { this.opening = false; this.play(el, [{ transform: 'translateY(100%)' }, { transform: 'none' }], 480); } }), leftRef: keep('left'), rightRef: keep('right'), leafRef: keep('leaf'), chartRef: keep('chart', (el) => { if (this.opening) { this.opening = false; this.play(el.parentElement, [{ opacity: 0, transform: 'scale(1.12)' }, { opacity: 1, transform: 'none' }], 380); } }) };
  }
${part(enter, '  fresh() {', '  componentDidMount() {')}  componentDidMount() {
    if (this.store) ['blown', 'red', 'green', 'snow'].forEach((k, i) => { const im = this.store.children[i], take = () => createImageBitmap(im).then((bit) => { this.pics[k] = bit; this.warm = [...(this.warm || []), bit]; }).catch(() => { this.pics[k] = im; }); if (im.complete && im.naturalWidth) take(); else im.addEventListener('load', take, { once: true }); });
    // Have the hidden maps and the room ready, so nothing stalls when they appear
    for (const el of [this.map, this.stage]) if (el) el.querySelectorAll('img').forEach((im) => im.decode && im.decode().catch(() => {}));
    const tick = (now) => { this.job = requestAnimationFrame(tick); this.step(now); }; this.job = requestAnimationFrame(tick);
  }
  componentWillUnmount() { cancelAnimationFrame(this.job); clearInterval(this.pen); this.timers.forEach(clearTimeout); if (window.speechSynthesis) speechSynthesis.cancel(); }
  later(f, ms) { this.timers.push(setTimeout(f, ms)); }
  play(el, frames, ms, more) { if (el && el.animate && !this.calm) return el.animate(frames, { duration: ms, easing: 'cubic-bezier(.3,.9,.4,1)', ...more }); }

  // ---- what is where
  lands() { return this.world || (this.world = ${JSON.stringify(LANDS.map(({ name, wind, plots, way, stand }) => ({ name, wind, plots, way, stand })))}); }
  stops() { return this.lands(); }
  levels() { return this.all || (this.all = ${JSON.stringify(LEVELS.map(([name, path, st, text, tasks, , code]) => ({ name, path, st, text, tasks, code: code || '' })))}); }
  notes() { return this.book0 || (this.book0 = ${JSON.stringify(PREP)}); }
  st(n) { const p = this.state.passed; return p && n === 3 ? 'done' : p && n === 4 ? 'now' : this.levels()[n].st; }
  busy() { return !!(this.film || this.queue || (this.trip && !this.trip.done)); }

  // ---- looking around the map
  rest(n) { const m = this.lands()[Math.floor(n / 6)].plots[n % 6], p = m[0] / 100; return { x: this.map && this.map.clientWidth <= 760 ? p : p < 0.3 ? 0.4 : 0.62, y: (m[1] + 5.2) / 100 }; }
  slide(dx) { if (this.busy() || !this.map || !this.aim) return; const W = this.map.clientWidth, PW = this.wide || W, half = W / 2 / PW; this.aim = { ...this.aim, x: Math.min(1 - half, Math.max(half, Math.min(1 - half, Math.max(half, this.aim.x)) + dx / PW)) }; }
  grab(el) {
    if (el.held) return; el.held = true; let from = null;
    el.addEventListener('pointerdown', (e) => { from = { x: e.clientX, far: false }; });
    el.addEventListener('pointermove', (e) => { if (!from) return; if (!e.buttons) { from = null; return; } const dx = e.clientX - from.x; if (!from.far && Math.abs(dx) < 7) return; from.far = true; from.x = e.clientX; this.slide(-dx); if (this.aim) this.base = { ...this.aim }; this.pulled = performance.now(); });
    for (const k of ['pointerup', 'pointercancel']) el.addEventListener(k, () => { from = null; });
  }
  choose(n) { if (this.busy() || performance.now() - (this.pulled || -1e4) < 160) return; this.setState({ at: n }); this.aim = this.rest(n); if (this.st(n) !== 'locked') this.stroll(n % 6); }
  // He walks along the road to the house that was picked
  stroll(k) { const to = this.lands()[this.state.map].stand[k][0], d = Math.abs(to - this.q); if (d < 0.01) return; if (this.calm) { this.q = to; return; } this.walk = { from: this.q, to, start: performance.now(), last: Math.min(2.3, Math.max(0.55, d / 26)) }; }
  first(m) { const list = [0, 1, 2, 3, 4, 5].map((i) => m * 6 + i).filter((n) => n < ${LAST} && this.st(n) !== 'locked'), open = list.find((n) => this.st(n) !== 'done'); return open === undefined ? list[list.length - 1] : open; }
  // One map to the next: the camera closes in, the next season's wind covers the change
  travel(to) {
    if (this.busy() || to < 0 || to > 2) return; if (to === this.state.map) { this.setState({ atlas: false }); return; }
    const n = this.first(to), q1 = this.lands()[to].stand[n % 6][0]; this.walk = null;
    if (this.calm) { this.q = q1; this.base = this.aim = null; this.setState({ atlas: false, map: to, at: n }); return; }
    this.trip = { from: this.state.map, to, n, q0: this.q, q1, dir: to > this.state.map ? 1 : -1, start: performance.now(), swapped: false, done: false }; this.setState({ atlas: false, moving: true });
  }

  // ---- into the restaurant and out again: one shot each way, filmed in the same landscape as the map
  enter() { if (this.busy() || this.state.at !== 3) return; if (this.state.summary) { this.draft = ''; this.setState(this.fresh()); } this.hush(); this.closeBook(); this.aim = this.rest(3); this.stroll(3); this.setState({ moving: true }); this.queue = () => this.go('room'); }
  go(to) {
    if (this.film || this.state.scene === to) return; this.hush();
    if (this.calm) { this.arrive(to); return; }
    const m = this.film = { to, film: null, start: null, last: to === 'room' ? 3.3 : 2 }; this.setState({ moving: true, paused: false, logging: false, listening: false });
    // If the film cannot play here, the map simply fades into the room
    const plain = () => { if (this.film === m && m.start === null) { m.plain = true; m.last = 0.7; m.start = performance.now(); } };
    const f = to === 'room' ? this.filmIn : this.filmOut; m.film = f; f.onplaying = () => { if (this.film === m && m.start === null) m.start = performance.now() - f.currentTime * 1000; }; if (f.currentTime) f.currentTime = 0; requestAnimationFrame(() => requestAnimationFrame(() => { if (this.film !== m || m.start !== null) return; const p = f.play(); if (p) p.catch(plain); })); this.later(plain, 1500);
  }
  arrive(to) { this.setState({ scene: to, moving: false, paused: false, logging: false }); if (to === 'room') this.write(); else if (this.state.passed && !this.cheered) { this.cheered = true; this.later(() => { if (this.state.scene === 'map' && this.state.at === 3 && this.state.prep < 0 && !this.state.atlas) this.choose(4); }, 1100); } }
  skip() { if (this.queue) { this.walk = null; this.q = this.lands()[0].stand[3][0]; this.base = { ...this.aim }; this.lean = 0; } else if (this.film) this.film.start = -1e12; else if (this.trip) this.trip.start = Math.min(this.trip.start, performance.now() - 3400); }

  // ---- the clock
  step(now) {
    const dt = Math.min(0.05, (now - (this.past || now)) / 1000); this.past = now;
    const m = this.film; if (m && m.start !== null) { let s = (now - m.start) / 1000; if (!m.plain && !m.film.ended && Math.abs(s - m.film.currentTime) > 0.06 && s < 1e5) { m.start = now - m.film.currentTime * 1000; s = m.film.currentTime; } if (s >= m.last) { this.film = null; m.film.pause(); this.later(() => { if (!this.film) m.film.currentTime = 0; }, 200); this.arrive(m.to); } }
    const t = this.trip; if (t) { const s = (now - t.start) / 1000; if (s >= 1.6 && !t.swapped) { t.swapped = true; this.q = t.q1; this.setState({ map: t.to, at: t.n }); this.aim = this.rest(t.n); this.base = { ...this.aim }; } if (s >= 3.4 && !t.done) { t.done = true; this.setState({ moving: false }); } if (s >= 4.6) this.trip = null; }
    const w = this.walk; if (w) { const s = Math.min(1, (now - w.start) / 1000 / w.last), e = s < 0.5 ? 2 * s * s : 1 - 2 * (1 - s) * (1 - s); this.face = w.to > w.from ? 1 : -1; this.q = w.from + (w.to - w.from) * (0.35 * e + 0.65 * s); if (s >= 1) { this.q = w.to; this.walk = null; } }
    if (this.aim && this.base) { const e = this.calm ? 1 : 1 - Math.exp(-dt * 8.5); for (const k of ['x', 'y']) { const d = this.aim[k] - this.base[k]; this.base[k] = Math.abs(d) < 0.0006 ? this.aim[k] : this.base[k] + d * e; } }
    if (this.lean !== this.leanTo) { const d = this.leanTo - this.lean, e = this.calm ? 1 : dt / 0.5; this.lean = Math.abs(d) <= e ? this.leanTo : this.lean + Math.sign(d) * e; }
    if (this.queue && !this.walk && !this.lean && this.base && this.base.x === this.aim.x && this.base.y === this.aim.y) { const f = this.queue; this.queue = null; f(); }
    this.show(now);
  }
  ${part(walk, 'ease(a, b, x)', '\n')}
  // A point on the road: x, y, how large one step looks there, and whether trees hide it
  point(m, q) { const { way, stand } = this.lands()[m], i = Math.min(way.length - 2, Math.max(0, Math.floor(q))), f = q - i, p = way[i].map((v, k) => v + (way[i + 1][k] - v) * f); for (const [n, dx, dy] of stand) { const w = this.ease(5, 0, Math.abs(q - n)); p[0] += dx * w; p[1] += dy * w; } return p; }

  // Draws one moment: camera, traveller, wind and film all follow from the clock
  show(now) {
    const { map, pano, hero, stage, room, filmIn, filmOut, veil, title, state: S } = this; if (!map || !pano || !hero || !stage || !room || !filmIn || !filmOut || !veil || !this.s0 || !this.s1 || !this.s2) return;
    if (!this.aim) this.aim = this.rest(S.at); if (!this.base) this.base = { ...this.aim };
    const W = map.clientWidth, H = map.clientHeight, narrow = W <= 760, soft = (a, b, x) => { const t = Math.min(1, Math.max(0, (x - a) / (b - a))); return t * t * (3 - 2 * t); }, clamp = (n, lo, hi) => Math.min(Math.max(n, lo), Math.max(lo, hi));
    const mh = H * (narrow ? 1.38 : 1), PW = Math.max(mh * 2, W), PH = PW / 2, X = clamp(W / 2 - this.base.x * PW, W - PW, 0), Y = clamp(narrow ? H * 0.455 - this.base.y * PH : (H - PH) / 2, H - PH, 0); this.wide = PW;
    [this.s0, this.s1, this.s2].forEach((el, i) => { el.style.visibility = i === S.map ? 'visible' : 'hidden'; });
    const t = this.trip, s = t ? (now - t.start) / 1000 : 9, v = 11; let q = this.q, dir = this.face, still = !this.walk, beat = now / 1000;
    if (t && s < 1.6) { q += t.dir * Math.max(0, s < 0.25 ? (v * s * s) / 0.5 : v * (s - 0.125)); dir = t.dir; still = false; } else if (t && s < 3.35) { const r = 3.35 - s; q -= t.dir * (r < 0.35 ? (v * r * r) / 0.7 : v * (r - 0.175)); dir = t.dir; still = false; }
    const [x, y, u, hid] = this.point(S.map, q), right = this.point(S.map, q + dir * 0.8)[0] >= x, gust = t ? this.ease(0.75, 1.35, s) * (1 - this.ease(1.9, 2.8, s)) : 0;
    hero.style.left = x + '%'; hero.style.top = y + '%'; hero.style.height = (u * 4.66).toFixed(2) + '%'; hero.style.zIndex = Math.round(y); hero.style.opacity = (1 - Math.min(1, Math.max(0, hid))).toFixed(2); hero.style.transform = 'translate(-50%,-78%) rotate(' + ((right ? 6 : -6) * gust).toFixed(2) + 'deg)';
    const [a, b, c] = hero.children; a.style.visibility = still ? 'visible' : 'hidden'; b.style.visibility = !still && right ? 'visible' : 'hidden'; c.style.visibility = !still && !right ? 'visible' : 'hidden'; if (!still) (right ? b : c).style.transform = 'translateX(' + (-(Math.floor(beat * 27) % 16) * 100) / 17 + '%)';
    // Closing in: on the traveller while he changes maps, on the house while the book is open
    const k = t ? this.ease(0, 0.95, s) * (1 - this.ease(1.95, 3.4, s)) : this.ease(0, 1, this.lean), home = this.lands()[S.map].plots[S.at % 6], far = t ? Math.min(narrow ? 2.4 : 3, (narrow ? 3.9 : 4.9) / u) : 1.6, Z = Math.pow(far, k), fx = ((t ? x : home[0]) / 100) * PW, fy = ((t ? y - u * 1.6 : home[1] - 8) / 100) * PH, bx = W / 2 - X, by = H / 2 - Y;
    const cx = clamp(bx + (fx - bx) * k, W / 2 / Z, PW - W / 2 / Z), cy = clamp(by + (fy - by) * k, H / 2 / Z, PH - H / 2 / Z);
    pano.style.width = PW + 'px'; pano.style.height = PH + 'px'; pano.style.setProperty('--ph', PH + 'px'); pano.style.transform = 'translate(' + (W / 2 - cx * Z).toFixed(2) + 'px,' + (H / 2 - cy * Z).toFixed(2) + 'px) scale(' + Z.toFixed(4) + ')';
    if (title) { const o = t ? this.ease(2.35, 2.8, s) * (1 - this.ease(3.8, 4.35, s)) : 0; title.style.opacity = o.toFixed(3); title.style.transform = 'translateY(' + ((1 - this.ease(2.35, 2.95, s)) * 18).toFixed(1) + 'px)'; }
    // The film starts exactly over the map as shown, and ends exactly over the picture of the room
    const m = this.film, inn = S.scene === 'room', fs = m && m.start !== null ? Math.max(0, (now - m.start) / 1000) : 0, pw = Math.max(W, H * 16 / 9), ph = pw * 9 / 16, x1 = (W - pw) / 2; room.style.width = pw + 'px'; room.style.height = ph + 'px'; room.style.transform = 'translate(' + x1.toFixed(2) + 'px,0)';
    const live = m && !m.plain && m.start !== null, goIn = m && m.to === 'room', left = m ? m.last - fs : 0; stage.style.visibility = inn || (m && m.start !== null) ? 'visible' : 'hidden'; stage.style.background = m ? 'none' : ''; veil.style.opacity = inn && !m ? 1 : 0;
    room.style.opacity = !m ? 1 : m.start === null ? (inn ? 1 : 0) : m.plain ? (goIn ? soft(0, m.last, fs) : 1 - soft(0, m.last, fs)) : goIn ? soft(0.24, 0.02, left) : 1 - soft(0, 0.14, fs);
    for (const f of [filmIn, filmOut]) { const on = live && f === m.film; f.style.visibility = on ? 'visible' : 'hidden'; if (!on) continue;
      const g = goIn ? soft(0, 1.7, fs) : 1 - soft(0.3, m.last - 0.05, fs), at = (p, r) => p + (r - p) * g, L = at(X + PW / 9, x1), T = at(Y, 0), R = at(X + PW, x1 + pw), D = at(Y + PH, ph); f.style.width = (R - L).toFixed(2) + 'px'; f.style.height = (D - T).toFixed(2) + 'px'; f.style.transform = 'translate(' + L.toFixed(2) + 'px,' + T.toFixed(2) + 'px)'; f.style.opacity = goIn ? soft(0, 0.16, fs) : soft(0.02, 0.26, left); }
    if (!this.calm) { const off = inn || m || S.atlas || (S.prep >= 0 && this.lean === 1); if (!off) this.blow(now, s, W, H); else if (!this.clear && this.wind) this.wind.getContext('2d').clearRect(0, 0, 1e4, 1e4); this.clear = off; }
  }
${swap(part(walk, '  // The same scatter of leaves', '  ease(a, b, x)'), [])}${swap(part(walk, '  blow(now, s, W, H) {', '  renderVals() {'), [['this.move', 'this.trip'], ['this.state.at]', 'this.state.map]']])}
${part(enter, '  // ---- the conversation', '  renderVals() {')}
  // ---- the preparation book
  openPrep(n) { if (this.busy() || !this.levels()[n].code) return; this.opening = true; this.leanTo = 1; this.setState({ prep: n, tab: 0, pick: 0, quiz: null, seen: { ...this.state.seen, [n]: true } }); }
  closeBook() { if (this.state.prep < 0) return; this.leanTo = 0; if (window.speechSynthesis) speechSynthesis.cancel(); const run = this.play(this.book, [{ transform: 'none' }, { transform: 'translateY(100%)' }], 330, { easing: 'cubic-bezier(.6,0,.9,.5)', fill: 'forwards' }), end = () => { if (!this.leanTo) this.setState({ prep: -1 }); }; if (run) this.later(end, 320); else end(); }
  kind(t) { return this.notes()[this.levels()[this.state.prep].code].filter((i) => i[0] === 'wsc'[t]); }
  turn(tab, pick, next) {
    const S = this.state, on = tab > S.tab || (tab === S.tab && pick >= S.pick); this.setState({ tab, pick, ...next }); if (tab === S.tab && !next) return;
    if (this.map.clientWidth <= 760) { for (const el of [this.left, this.right]) this.play(el, [{ opacity: 0, transform: 'translateX(' + (on ? 26 : -26) + 'px)' }, { opacity: 1, transform: 'none' }], 260); return; }
    const a = { visibility: 'visible', opacity: 1, transform: 'rotateY(0deg)' }, b = { visibility: 'visible', opacity: 1, transform: 'rotateY(-168deg)', offset: 0.9 }, c = { visibility: 'visible', opacity: 0, transform: 'rotateY(-180deg)' }; this.play(this.leaf, on ? [a, b, c] : [c, { ...b, offset: 0.1 }, a], 560, { easing: 'cubic-bezier(.4,.1,.4,1)' }); if (!on) this.play(this.leaf, [a, { ...a, opacity: 0 }], 120, { delay: 560 });
  }
  save(w) { if (!this.state.saved[w]) this.setState({ saved: { ...this.state.saved, [w]: true }, due: this.state.due + 1 }); }
  // Warm-up questions are made from the same words and sentences, so a new scenario needs no extra material
  quizFor(round) {
    let s = 77 + this.state.prep * 131 + round * 977; const r = () => (s = (s * 16807) % 2147483647) / 2147483647, mix = (l) => { const a = [...l]; for (let i = a.length - 1; i > 0; i--) { const j = Math.floor(r() * (i + 1)); [a[i], a[j]] = [a[j], a[i]]; } return a; };
    const words = mix(this.kind(0)), lines = mix(this.kind(1)), spare = this.notes()[this.state.prep === 3 ? 'hotel' : 'restaurant'].filter((i) => i[0] === 's'), pack = (i, from, k, ask, lang) => ({ ask, lang, text: i[k === 1 ? 2 : 1], right: i[k], item: i, opts: mix([i, ...mix(from.filter((o) => o !== i && o[k] !== i[k])).slice(0, 3)]).map((o) => o[k]) });
    return { round, i: 0, tries: [], miss: [], done: false, list: [pack(words[0], words, 1, '用英语怎么说', 'en'), pack(words[1], words, 2, '是什么意思', 'zh'), pack(lines[0], lines.length > 3 ? lines : [...lines, ...spare], 1, '这句话怎么说', 'en'), pack(words[2], words, 1, '用英语怎么说', 'en'), pack(words[3], words, 2, '是什么意思', 'zh'), pack(lines[1], lines.length > 3 ? lines : [...lines, ...spare], 1, '这句话怎么说', 'en')] };
  }
  prepVals() {
    const S = this.state, none = () => {}, blank = { tabs: [], items: [], tasks: [], name: '', sub: '', label: '', cls: 'book', list: 'items', lang: 'en', browse: false, culture: false, asking: false, scored: false }; if (S.prep < 0) return { prepping: false, prep: blank, d: {}, quiz: { pips: [], opts: [], miss: [] } };
    const L = this.levels()[S.prep], T = S.tab, Q = S.quiz, list = T < 3 ? this.kind(T) : [], it = list[S.pick] || ['w', '', '', ''], hit = it[0] === 'w' ? it[3].toLowerCase().indexOf(it[1].toLowerCase()) : -1, q = Q && Q.list[Math.min(Q.i, 5)], solved = q && Q.tries.includes(q.right), good = Q ? 6 - Q.miss.length : 0;
    const counts = [this.kind(0).length + ' 个单词，先认个脸熟', this.kind(1).length + ' 句常用的话，开口就能用', '去之前，先了解一点当地习惯', Q && Q.done ? '热身结束' : '热身题，第 ' + (Q ? Q.i + 1 : 1) + ' / 6 题'];
    return { prepping: true,
      prep: { ...blank, name: L.name, label: L.name + '，预习', sub: counts[T], cls: 'book' + (T === 3 ? ' quiz' : ''), list: T ? 'items long' : 'items', lang: T === 2 ? 'zh' : 'en', browse: T < 3, culture: T === 2, asking: T === 3 && !!Q && !Q.done, scored: T === 3 && !!Q && Q.done, tasks: L.tasks.map((name) => ({ name })),
        tabs: [['单词', '#c9452d'], ['句型', '#2c6690'], ['小知识', '#5f7f35'], ['热身题', '#a8641c']].map(([name, c], i) => ({ name, c, on: i === T, cls: 'tab' + (i === T ? ' sel' : ''), go: () => { if (i !== this.state.tab) this.turn(i, 0, { quiz: i === 3 ? this.quizFor(0) : null }); } })),
        items: list.map((i, n) => ({ text: i[1], mean: i[0] === 'w' ? i[2] : '', kept: S.saved[i[1]] ? '✓' : '', on: n === S.pick, cls: 'item' + (n === S.pick ? ' sel' : ''), go: () => this.setState({ pick: n }) })) },
      d: { no: ['单词 ', '句型 ', '小知识 '][T] + (S.pick + 1) + ' / ' + list.length, text: it[1], size: it[0] === 'w' ? (it[1].length > 11 ? 'm' : '') : it[0] === 's' ? 's' : 'm', mean: it[2], spoken: it[0] !== 'c', word: it[0] === 'w', usage: it[0] !== 'w' && !!it[3], note: it[3], a: hit < 0 ? it[3] : it[3].slice(0, hit), b: hit < 0 ? '' : it[3].slice(hit, hit + it[1].length), c: hit < 0 ? '' : it[3].slice(hit + it[1].length), say: () => this.say(it[1]), sayNote: () => this.say(it[3]),
        first: !S.pick, last: S.pick >= list.length - 1, prev: () => this.setState({ pick: Math.max(0, S.pick - 1) }), next: () => this.setState({ pick: Math.min(list.length - 1, S.pick + 1) }), kept: !!S.saved[it[1]], keep: () => this.save(it[1]), keepText: S.saved[it[1]] ? '已在生词本' : '加入生词本' },
      quiz: !q ? { pips: [], opts: [], miss: [], next: none, again: none } : { where: '第 ' + (Q.i + 1) + ' 题，共 6 题', ask: q.ask, text: q.text, size: q.text.length > 9 ? 's' : '', lang: q.lang, pips: Q.list.map((o, i) => ({ cls: i < Q.i || (i === Q.i && solved) || Q.done ? (Q.miss.includes(o.item) ? 'n' : 'y') : i === Q.i ? 'at' : '' })),
        opts: q.opts.map((o) => ({ text: o, cls: 'key opt' + (Q.tries.includes(o) ? (o === q.right ? ' yes' : ' no') : ''), go: () => { if (solved || Q.tries.includes(o)) return; const ok = o === q.right; this.setState({ quiz: { ...Q, tries: [...Q.tries, o], miss: ok || Q.miss.includes(q.item) ? Q.miss : [...Q.miss, q.item] } }); if (ok && q.lang === 'en') this.say(o); } })),
        told: solved ? '答对了' : Q.tries.length ? '不是这个，再选一次' : '', extra: solved && q.item[0] === 'w' ? q.item[3] : '', wait: !solved, nextText: Q.i === 5 ? '看结果' : '下一题', next: () => { const n = Q.i + 1; if (n > 5) this.turn(3, 0, { quiz: { ...Q, done: true } }); else this.setState({ quiz: { ...Q, i: n, tries: [] } }); }, again: () => this.turn(3, 0, { quiz: this.quizFor(Q.round + 1) }),
        score: good + ' / 6', cheer: good === 6 ? '全对，直接去对话吧' : good > 3 ? '基本掌握了，可以去对话了' : '再看一遍单词会更稳', missHead: Q.miss.length ? '再看看这几个' : '没有答错的题', miss: Q.miss.map((i) => ({ text: i[1], kept: i[0] !== 'w' || !!S.saved[i[1]], label: i[0] !== 'w' ? '常用句' : S.saved[i[1]] ? '已在生词本' : '加入生词本', keep: () => this.save(i[1]) })) } };
  }

  renderVals() {
${part(enter, '    const S = this.state, inRoom', '    return {')}    const all = this.levels(), at = S.at, L = all[at], st = this.st(at), me = at === 3, won = all.filter((_, i) => this.st(i) === 'done').length, on = 'var(--on)', off = 'var(--off)', midway = me && started && !S.summary;
    const goals = names.map(([k, short]) => ({ short, cls: g[k] ? 'ok' : '', said: g[k] ? '已完成' : '待完成', bg: g[k] || full ? on : off })), tasks = me ? goals : L.tasks.map((short) => ({ short, bg: st === 'done' ? on : off }));
    const vals = Object.fromEntries(all.map((l, i) => { const k = this.st(i), sel = i === at; return ['l' + i, { cls: 'place ' + k + (sel ? ' on' : ''), spot: 'spot ' + k + (sel ? ' on' : ''), on: sel, move: k === 'now' ? 'bob' : '', icon: ${JSON.stringify(ICON)}[k], pick: () => this.choose(i) }]; }));
    this.lands().forEach((_, m) => { const list = all.map((_, i) => i).filter((i) => Math.floor(i / 6) === m), n = list.filter((i) => this.st(i) === 'done').length; vals['g' + m] = { text: n + ' / ' + list.length + ' 关', here: m === S.map, bits: list.map((i) => ({ bg: this.st(i) === 'done' ? on : off })), go: () => this.travel(m) }; vals['to' + m] = () => { if (performance.now() - (this.pulled || -1e4) > 160) this.travel(m); }; });
    return {
      ...this.refs, ...vals, ...this.prepVals(), catching: S.moving, cls: 'app' + (S.moving ? (this.trip && !this.trip.done ? ' away' : ' trip') : '') + (S.scene === 'room' ? ' room-in' : ''),
      wheel: (e) => this.slide(Math.abs(e.deltaY) > Math.abs(e.deltaX) ? e.deltaY : e.deltaX), place: this.lands()[S.map].name, whereLabel: this.lands()[S.map].name + '，打开地图总览', first: S.map === 0, last: S.map === 2, prev: () => this.travel(S.map - 1), next: () => this.travel(S.map + 1),
      atlas: S.atlas, openAtlas: () => { if (this.busy()) return; this.opening = true; this.setState({ atlas: true }); }, shutAtlas: () => this.setState({ atlas: false }),
      due: S.due, won, streak: S.checked ? 5 : 4, checkText: S.checked ? '天，已打卡' : '天，去打卡', checkLabel: S.checked ? '连续打卡 5 天，今天已打卡' : '连续打卡 4 天，点这里打卡', checkIn: () => this.setState({ checked: true }),
      now: { name: L.name, path: L.path, tasks, bar: '任务完成 ' + tasks.filter((t) => t.bg === on).length + ' / 3', text: midway ? '进度已保存，服务员还在等你。' : me && S.passed ? '已经通过，还可以再来练习。' : at === 4 && S.passed ? '餐厅点餐通过了，下一站去机场。' : L.text, shut: !me, action: midway ? '继续闯关' : me ? (S.passed ? '再练一次' : '开始闯关') : st === 'locked' ? '还没解锁' : '室内待制作', bare: !L.code, prep: !L.code ? '暂无预习' : S.seen[at] ? '再看预习' : '先预习' },
      openPrep: () => this.openPrep(at), shutPrep: () => this.closeBook(), enter: () => this.enter(), leave: () => this.go('map'), skip: () => this.skip(), goals,
${part(enter, '      talking: inRoom', '    };\n  }\n}\n</script>')}    };
  }
}
</script>
</body>
</html>
`
fs.writeFileSync(`${out}/Blend.dc.html`, page('首页 闯关地图', false)); fs.writeFileSync(`${out}/Prep.dc.html`, page('预习页', true))
