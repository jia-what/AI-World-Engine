// Writes the board that goes from the map, through the restaurant door, into the conversation.
import fs from 'node:fs'
const [out, idsFile, mapFile] = process.argv.slice(2), ids = JSON.parse(fs.readFileSync(idsFile, 'utf8').replace(/^\uFEFF/, ''))
const src = fs.readFileSync(mapFile, 'utf8'), css = new Function(src.slice(src.indexOf('const paper ='), src.indexOf('const svg =')) + ';return css')()
const IN = 3.3, OUT = 2.0 // seconds, as filmed
const PLACES = [['咖啡店点单', 'coffee', 7.78, 68.19, 46.95, 23, 'done'], ['问路', 'directions', 28, 58.15, 39.94, 39.6, 'done'], ['酒店入住', 'hotel', 46.83, 68.06, 47.93, 5.9, 'done'], ['餐厅点餐', 'restaurant', 64.25, 60.8, 41.94, 30.4, 'now'], ['机场值机', 'airport', 75.28, 47.01, 39.16, 25, 'open'], ['买衣服', 'clothes', 38.89, 45.58, 35.75, 20, 'locked']]
const icon = { done: 'M4 11l4 4 8-9', now: 'M6 4l9 6-9 6z', open: 'M6 4l9 6-9 6z', locked: 'M5 9h10v8H5zM7 9V6a3 3 0 0 1 6 0v3' }
const mark = (d, s = 16, w = 3.2) => `<svg aria-hidden="true" width="${s}" height="${s}" viewBox="0 0 20 20" fill="none" stroke="currentColor" stroke-width="${w}" stroke-linecap="round" stroke-linejoin="round"><path d="${d}"></path></svg>`
const svg = (d, s = 24, w = 2.5, fill = 'none') => `<svg aria-hidden="true" width="${s}" height="${s}" viewBox="0 0 24 24" fill="${fill}" stroke="currentColor" stroke-width="${w}" stroke-linecap="round" stroke-linejoin="round"><path d="${d}"></path></svg>`
const SOUND = 'M4 9.5v5h4l5 4v-13l-5 4zM16.5 9a4 4 0 0 1 0 6M19 6.5a8 8 0 0 1 0 11', MIC = 'M12 3a3 3 0 0 1 3 3v5a3 3 0 0 1-6 0V6a3 3 0 0 1 3-3zM5.5 11a6.5 6.5 0 0 0 13 0M12 17.5V21'
const more = `
.app .walk{overflow:hidden}.app .pano{position:absolute;left:0;top:0;transform-origin:0 0;will-change:transform}.app .pano .place img{transition:none}
.app .pano .place.gone{visibility:hidden}
.wait-here{position:absolute;left:67.6%;top:64.3%;height:10.4%;aspect-ratio:1;transform:translate(-50%,-78%);z-index:100;pointer-events:none}
.stage{position:absolute;inset:0;overflow:hidden;visibility:hidden;background:#3a2519}.stage>*{position:absolute;left:0;top:0;transform-origin:0 0;will-change:transform}
.room img{display:block;width:100%;height:100%}.room{z-index:2}.film{z-index:1;visibility:hidden;object-fit:fill}
.fire{position:absolute;left:74%;top:30%;width:25%;height:40%;background:radial-gradient(closest-side,#ffb04d8c,#ff9a3c33 55%,#ff9a3c00);mix-blend-mode:screen;animation:fire 2.7s ease-in-out infinite}@keyframes fire{0%,100%{opacity:.35}22%{opacity:.75}41%{opacity:.45}63%{opacity:.9}80%{opacity:.5}}
.veil{z-index:5;right:0;bottom:0;pointer-events:none;background:linear-gradient(#2b1f1800 42%,#2b1f1899);opacity:0;transition:opacity .35s}
.app .hud{transition:opacity .25s}.app.trip .hud,.app.room-in .hud{opacity:0;visibility:hidden}.app.trip .pano .spot,.app.room-in .pano .spot{opacity:0}.app .spot{transition:opacity .2s}
.app .catch{position:absolute;inset:0;z-index:400;width:100%;height:100%;display:flex;align-items:flex-end;justify-content:center;padding-bottom:26px}.catch span{padding:4px 14px;border-radius:12px;background:#2b1f18cc;color:#fff7e2;font-size:14px}
.talk{position:absolute;inset:0;z-index:320;display:flex;flex-direction:column;justify-content:space-between;gap:12px;padding:20px 26px 24px;pointer-events:none}
.talk>*{animation:up .42s cubic-bezier(.2,1.4,.4,1) both}.talk>header{animation-name:down}@keyframes up{from{opacity:0;transform:translateY(46px)}}@keyframes down{from{opacity:0;transform:translateY(-46px)}}
.talk header{display:flex;justify-content:space-between;align-items:flex-start;gap:10px}.talk .panel,.talk .key,.talk .box,.talk .strip{pointer-events:auto}.app .talk button.panel{background-color:#f6d987;font-weight:900}.app .talk button.panel:active{transform:translateY(4px);box-shadow:0 1px 0 #2b1f18}
.goals{list-style:none;margin:0;gap:16px;padding:0 18px}.goals li{display:flex;align-items:center;gap:7px;color:var(--soft)}.goals li b{display:grid;place-items:center;width:24px;height:24px;border:2.5px solid #2b1f18;border-radius:8px 7px 9px 6px;background:#fffaf0;color:transparent}.goals li.ok{color:var(--ink)}.goals li.ok b{background:var(--on);color:#fff;animation:stamp .45s cubic-bezier(.2,2.4,.4,1)}@keyframes stamp{from{transform:scale(1.9) rotate(-14deg)}}
.pair{display:flex;gap:10px}
.low{width:100%;max-width:1000px;margin:0 auto;display:flex;flex-direction:column;gap:14px}
.box{position:relative;padding:30px 30px 18px;background-color:#fff7e2;background-image:var(--paper);background-blend-mode:multiply;border:4px solid #2b1f18;border-radius:30px 25px 32px 26px/26px 31px 25px 30px;box-shadow:0 7px 0 #2b1f18,0 20px 34px #2b1f1859}.box::before{content:'';position:absolute;inset:6px;border:1.5px solid #c69d48;border-radius:22px 18px 24px 19px/19px 23px 18px 22px;pointer-events:none}
.who{position:absolute;left:30px;top:-23px;padding:3px 22px 4px;font-size:20px;font-weight:900;color:#fff7e2;background-color:#2c6690;background-image:var(--paper);background-blend-mode:multiply;border:3px solid #2b1f18;border-radius:15px 13px 16px 12px;transform:rotate(-1.5deg)}
.line{display:flex;align-items:flex-start;gap:18px}.line p{flex:1;margin:0;min-height:2.7em;font-size:27px;line-height:1.35;font-weight:700;text-wrap:pretty}.app .round{flex:none;display:grid;place-items:center;width:50px;height:50px;border:3px solid #2b1f18;border-radius:18px 15px 19px 14px;background-color:#f6d987;box-shadow:0 5px 0 #2b1f18;transition:transform .3s cubic-bezier(.2,2.3,.4,1),box-shadow .15s}.app .round:active{transform:translateY(5px) scale(1.04,.88);box-shadow:0 0 0 #2b1f18;transition-duration:.05s}.app .round.on{background-color:#c9452d;color:#fff8e6}
.wait i{display:inline-block;width:11px;height:11px;margin-right:8px;border-radius:50%;background:#2b1f18;animation:hop .9s infinite}.wait i:nth-child(2){animation-delay:.15s}.wait i:nth-child(3){animation-delay:.3s}@keyframes hop{0%,60%,100%{transform:none;opacity:.35}30%{transform:translateY(-7px);opacity:1}}
.mine{display:flex;flex-wrap:wrap;align-items:center;gap:6px 14px;margin-top:10px;padding-top:12px;border-top:2px dashed #cdb27a;font-size:17px}.mine p{margin:0}.mine .said{flex:1 1 260px;font-weight:600}.mine .said span{color:var(--soft);margin-right:8px}.app .link{padding:3px 12px;font-size:15px;font-weight:900;color:#1f5075;border:2.5px solid #1f5075;border-radius:12px 10px 13px 9px;background:#fffaf0}.app .link:hover:not(:disabled){background:#e4eff3}.app .link:disabled{border-color:transparent;color:#4d7a31;background:none}
.fix{flex:1 1 100%;display:flex;flex-wrap:wrap;align-items:center;gap:4px 14px;padding:8px 14px;background:#e9f0cf;border-radius:14px}.fix b{font-size:18px}.fix p{flex:1 1 240px;font-size:15px;font-weight:600}
.strip{display:flex;flex-wrap:wrap;align-items:center;gap:8px 16px;padding:10px 18px;font-size:16px;background-color:#f9e6a8;background-image:var(--paper);background-blend-mode:multiply;border:3px solid #2b1f18;border-radius:20px 17px 21px 16px}.strip p{margin:0;flex:1 1 300px}.strip em{font-style:normal;font-size:18px}.strip.good{background-color:#cfe3a4}.app .strip .key{width:150px;height:46px;font-size:18px;margin-bottom:6px}
.type{display:flex;align-items:center;gap:12px;pointer-events:auto}.type .round{width:58px;height:58px}.field{flex:1;min-width:0;height:58px;padding:0 20px;font:inherit;font-size:19px;color:var(--ink);background:#fffdf6;border:3.5px solid #2b1f18;border-radius:20px 17px 21px 16px;box-shadow:inset 0 3px 0 #2b1f181a}.field::placeholder{color:#7d6c58;font-weight:600}.field:disabled{background:#e9dfc8}
.app .type .key{width:128px;height:56px;flex:none;font-size:18px;margin-bottom:6px}.app .type .send{background-color:#c9452d;color:#fff8e6}
.done-card h1{margin:0;font-size:30px;line-height:1.3;font-weight:900;letter-spacing:.05em}.done-card .top{display:flex;align-items:center;gap:16px}.seal{flex:none;display:grid;place-items:center;width:66px;height:66px;border:4px solid #2b1f18;border-radius:50%;background:var(--on);color:#fff;transform:rotate(-8deg);animation:stamp .5s cubic-bezier(.2,2.4,.4,1)}.done-card .top p{margin:0;font-weight:600}.two{display:grid;grid-template-columns:1fr 1fr;gap:6px 30px;margin:14px 0 18px}.two h2{margin:0 0 2px;font-size:17px;font-weight:900}.two ul{margin:0;padding-left:20px;font-weight:600}.two s{color:var(--soft)}.ends{display:flex;gap:16px;justify-content:flex-end}.app .ends .key{width:200px;height:54px;margin-bottom:4px}
.over{position:absolute;inset:0;z-index:380;display:grid;place-items:center;padding:20px;background:#2b1f1899}.over .box{width:100%;max-width:520px;padding:26px 28px}.over h1{margin:0 0 4px;font-size:26px;font-weight:900}.over p{margin:0 0 16px;font-weight:600}.over .key{height:54px;margin-bottom:16px}.over.side{place-items:stretch end}.over.side .box{max-width:460px;display:flex;flex-direction:column}.log{flex:1;overflow:auto;margin:0 0 16px;padding:0 6px 0 0;list-style:none}.log li{margin-bottom:12px;padding:8px 14px;font-weight:600;background:#fffdf6;border:2px solid #cdb27a;border-radius:14px}.log li.me{margin-left:36px;background:#dcebf0;border-color:#8fb6c6}.log small{display:block;font-size:14px;color:var(--soft)}
.sr{position:absolute;width:1px;height:1px;overflow:hidden;clip-path:inset(50%)}
@media(max-width:760px){.app .card .path{display:none}.app .card .acts{display:flex;flex-direction:row;gap:12px;width:100%}.app .card .acts .key{flex:1;width:auto;min-width:0}.app .spot.on{margin-top:8px}.talk{padding:14px 12px}.talk header{flex-wrap:wrap}.goals{order:3;flex:1 1 100%;justify-content:space-around;height:48px;gap:8px;padding:0 8px;font-size:15px}.box{padding:24px 18px 14px}.who{left:20px;font-size:18px}.line{gap:10px}.line p{font-size:21px;min-height:4.05em}.mine{font-size:16px}.type{flex-wrap:wrap;gap:10px}.field{flex:1 1 100%;font-size:17px;height:54px;order:-1}.app .type .key{flex:1;width:auto;height:50px}.type .round{width:54px;height:54px}.two{grid-template-columns:1fr}.app .ends .key{flex:1;width:auto}.over.side{padding:12px}}
@media(max-height:700px){.line p{min-height:1.35em}}
@media(prefers-reduced-motion:reduce){.talk>*,.fire,.goals li.ok b,.seal,.wait i{animation:none}}`
const building = ([name, art, x, y, h0, top, st]) => { const h = h0 * 0.86, me = art === 'restaurant'; return `
      <div class="place ${me ? '{{ inn.state }} on' : st}" style="left:${x}%;top:${y}%;height:${h.toFixed(2)}%;z-index:${Math.round(y)}"><img src="/_blob/${ids[me ? 'p-inn' : 'p-' + art]}" alt="" draggable="false"></div>
      <div class="spot ${me ? '{{ inn.state }} on' : st}" style="left:${x}%;top:${(y - h * (0.78 - top / 100) - 1.6).toFixed(2)}%"><span class="${me ? '{{ inn.move }}' : ''}"><span class="tag">${me ? mark('{{ inn.icon }}') : mark(icon[st])}${name}</span></span></div>` }
const page = `<!doctype html>
<html lang="zh-CN">
<head>
<meta charset="utf-8">
<title>进餐厅对话</title>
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
    <div class="pano" ref="{{ panoRef }}">
      <img class="land" src="/_blob/${ids.landA0}" alt="湖畔绿野，情景沿小路排开" draggable="false">${PLACES.map(building).join('')}
      <img class="wait-here" src="/_blob/${ids.wait}" alt="" draggable="false">
    </div>
  </div>
  <div class="stage" ref="{{ stageRef }}" aria-hidden="true">
    <div class="room" ref="{{ roomRef }}"><img src="/_blob/${ids['inn-room']}" alt="" draggable="false"><div class="fire"></div></div>
    <video class="film" ref="{{ inRef }}" src="/_blob/${ids['fly-in']}" preload="auto" tabindex="-1"></video>
    <video class="film" ref="{{ outRef }}" src="/_blob/${ids['fly-out']}" preload="auto" tabindex="-1"></video>
    <div class="veil" ref="{{ veilRef }}"></div>
  </div>
  <div class="hud">
    <header>
      <div class="panel me">${svg('M5 21V3M5 4h15v10h-7l-3 3v-3H5', 28, 2, '#f6d987')}<strong>A2</strong></div>
      <div class="panel where"><b>湖畔绿野</b><span>1 / 3</span></div>
      <div class="stats"><div class="panel">${svg('M12 2c1 4 6 6 6 12a6 6 0 0 1-12 0c0-3 2-4 2-7 2 1 3 2 3 4 1-2 1-5 1-9z', 26, 1.8, '#e8742c')}<strong>4</strong><span class="w">天</span></div><div class="panel">${svg('M8 3h12v15H8zM8 6L4 7l2 14 10-1v-2', 26, 1.8, '#58a9c4')}<strong>{{ inn.due }}</strong><span class="w">待复习</span></div><div class="panel">${svg('M7 3h10v6a5 5 0 0 1-10 0zM7 5H3c0 4 2 5 4 5M17 5h4c0 4-2 5-4 5M12 14v4M8 21h8l-1-3H9z', 26, 1.8, '#eab53d')}<strong>{{ inn.passed }}</strong><span class="w">/ 8 关</span></div></div>
    </header>
    <div class="foot">
      <main class="card">
        <div class="info"><p class="path">旅行英语入门，第 2 关</p><h1>餐厅点餐</h1><p role="status">{{ inn.text }}</p><div class="bar" role="img" aria-label="{{ inn.bar }}"><sc-for list="{{ goals }}" as="t" hint-placeholder-count="3"><span><i style="background-color: {{ t.bg }}"></i>{{ t.short }}</span></sc-for></div></div>
        <div class="acts"><button type="button" class="key go" onClick="{{ enter }}">{{ inn.action }}</button><button type="button" class="key alt" onClick="{{ prep }}">先预习</button></div>
      </main>
      <nav class="dock" aria-label="主导航">${[['闯关', 'M3 6l6-2 6 2 6-2v14l-6 2-6-2-6 2zM9 4v14M15 6v14'], ['情景', 'M4 5h16v11H11l-5 4v-4H4z'], ['生词本', 'M5 4h11a3 3 0 0 1 3 3v13H8a3 3 0 0 1-3-3zM9 9h6'], ['纠错', 'M4 20l1-5L16 4l4 4L9 19zM13 7l4 4'], ['记录', 'M5 20v-7M12 20V5M19 20v-10']].map(([n, d], i) => `<a${i ? '' : ' class="sel" aria-current="page"'}>${svg(d)}${n}</a>`).join('')}</nav>
    </div>
  </div>
  <sc-if value="{{ talking }}" hint-placeholder-val="{{ false }}">
  <div class="talk">
    <header>
      <button type="button" class="panel" onClick="{{ leave }}">${svg('M14 5l-7 7 7 7M8 12h12', 22, 3)}回地图</button>
      <ul class="panel goals" aria-label="沟通目标"><sc-for list="{{ goals }}" as="t" hint-placeholder-count="3"><li class="{{ t.cls }}"><b>${mark('M4 11l4 4 8-9', 15, 3.6)}</b>{{ t.short }}<span class="sr">{{ t.said }}</span></li></sc-for></ul>
      <div class="pair"><button type="button" class="panel" onClick="{{ openLog }}">${svg('M4 5h16v11H11l-5 4v-4H4zM8 9h8M8 12h5', 22, 2.4)}<span class="w">对话记录</span></button><button type="button" class="panel" onClick="{{ pause }}">${svg('M8 5v14M16 5v14', 22, 4)}<span class="w">暂停</span></button></div>
    </header>
    <div class="low">
      <sc-if value="{{ chatting }}" hint-placeholder-val="{{ true }}">
        <section class="box" aria-label="对话">
          <span class="who">Waiter</span>
          <div class="line">
            <sc-if value="{{ waiting }}" hint-placeholder-val="{{ false }}"><p class="wait" aria-label="对方正在回应"><i></i><i></i><i></i></p></sc-if>
            <sc-if value="{{ spoken }}" hint-placeholder-val="{{ true }}"><p lang="en" aria-hidden="true" ref="{{ lineRef }}" onClick="{{ finishLine }}"></p></sc-if>
            <button type="button" class="round" onClick="{{ readLine }}" aria-label="朗读这句" title="朗读这句">${svg(SOUND, 26, 2.4)}</button>
          </div>
          <p class="sr" role="status" lang="en">{{ heard }}</p>
          <sc-if value="{{ mine.show }}" hint-placeholder-val="{{ false }}">
            <div class="mine"><p class="said"><span>你说</span><span lang="en" style="color:inherit">{{ mine.text }}</span></p>
              <sc-if value="{{ mine.ask }}" hint-placeholder-val="{{ true }}"><button type="button" class="link" onClick="{{ comment }}">点评这句</button></sc-if>
              <sc-if value="{{ mine.fixed }}" hint-placeholder-val="{{ false }}"><div class="fix"><b lang="en">{{ mine.better }}</b><button type="button" class="link" onClick="{{ readFix }}">朗读</button><button type="button" class="link" onClick="{{ review }}" disabled="{{ mine.kept }}">{{ mine.keep }}</button><p>{{ mine.why }}</p></div></sc-if>
              <sc-if value="{{ mine.fine }}" hint-placeholder-val="{{ false }}"><div class="fix"><p>{{ mine.why }}</p></div></sc-if>
            </div>
          </sc-if>
        </section>
        <sc-if value="{{ hint.show }}" hint-placeholder-val="{{ false }}"><div class="strip" role="status"><p>{{ hint.text }}<br><em lang="en">{{ hint.example }}</em></p><button type="button" class="link" onClick="{{ readHint }}">朗读</button><button type="button" class="link" onClick="{{ useHint }}">填入输入框</button></div></sc-if>
        <sc-if value="{{ reached }}" hint-placeholder-val="{{ false }}"><div class="strip good" role="status"><p>{{ reachedText }}</p><button type="button" class="key go" onClick="{{ finish }}">完成情景</button></div></sc-if>
        <div class="type">
          <button type="button" class="{{ mic.cls }}" onClick="{{ mic.go }}" aria-label="{{ mic.label }}" title="{{ mic.label }}" disabled="{{ closed }}">${svg(MIC, 28, 2.4)}</button>
          <input class="field" lang="en" aria-label="输入你的英文回答" placeholder="{{ placeholder }}" autocomplete="off" maxlength="300" ref="{{ fieldRef }}" onInput="{{ typed }}" onKeyDown="{{ keyed }}" disabled="{{ closed }}">
          <button type="button" class="key alt" onClick="{{ askHint }}" disabled="{{ noHint }}">{{ hintLabel }}</button>
          <button type="button" class="key send" onClick="{{ send }}" disabled="{{ busy }}">发送</button>
        </div>
      </sc-if>
      <sc-if value="{{ summary }}" hint-placeholder-val="{{ false }}">
        <section class="box done-card" aria-label="学习小结">
          <div class="top"><span class="seal">${mark('M4 11l4 4 8-9', 36, 3)}</span><div><h1>餐厅点餐，通过</h1><p>{{ report.head }}</p></div></div>
          <div class="two"><div><h2>做得好的地方</h2><ul><sc-for list="{{ report.good }}" as="g" hint-placeholder-count="2"><li>{{ g.text }}</li></sc-for></ul></div><div><h2>可以改进</h2><ul lang="en"><sc-for list="{{ report.better }}" as="g" hint-placeholder-count="1"><li><s>{{ g.from }}</s> {{ g.to }}</li></sc-for></ul></div></div>
          <div class="ends"><button type="button" class="key alt" onClick="{{ again }}">再练一次</button><button type="button" class="key go" onClick="{{ leave }}">回地图</button></div>
        </section>
      </sc-if>
    </div>
  </div>
  </sc-if>
  <sc-if value="{{ paused }}" hint-placeholder-val="{{ false }}"><div class="over" role="dialog" aria-label="练习已暂停"><div class="box"><h1>练习已暂停</h1><p>{{ pauseText }}</p><button type="button" class="key go" onClick="{{ resume }}">继续练习</button><button type="button" class="key alt" onClick="{{ quit }}">{{ quitText }}</button></div></div></sc-if>
  <sc-if value="{{ logging }}" hint-placeholder-val="{{ false }}"><div class="over side" role="dialog" aria-label="对话记录"><div class="box"><h1>对话记录</h1><ul class="log"><sc-for list="{{ log }}" as="m" hint-placeholder-count="2"><li class="{{ m.cls }}"><small>{{ m.who }}</small><span lang="en">{{ m.text }}</span></li></sc-for></ul><button type="button" class="key alt" onClick="{{ closeLog }}">关闭</button></div></div></sc-if>
  <sc-if value="{{ moving }}" hint-placeholder-val="{{ false }}"><button type="button" class="catch" onClick="{{ skip }}"><span>点一下跳过</span></button></sc-if>
</div>
</x-dc>
<script type="text/x-dc" data-dc-script data-props='{"$preview":{"width":1280,"height":800}}'>
class Component extends DCLogic {
  constructor(props) {
    super(props);
    this.state = { ...this.fresh(), scene: 'map', moving: false, passed: false, prep: false, due: 6 };
    this.move = null; this.job = 0; this.timers = []; this.draft = ''; this.shown = 0; this.calm = window.matchMedia('(prefers-reduced-motion: reduce)').matches;
    const keep = (k, then) => (el) => { this[k] = el; if (el && then) then(el); };
    const draw = () => this.show(performance.now()), film = (el) => { el.muted = true; el.playsInline = true; draw(); };
    this.refs = { mapRef: keep('map', draw), panoRef: keep('pano', draw), stageRef: keep('stage', draw), roomRef: keep('room', draw), inRef: keep('filmIn', film), outRef: keep('filmOut', film), veilRef: keep('veil', draw), lineRef: keep('lineEl', () => this.paint()), fieldRef: keep('field', (el) => { if (el.value !== this.draft) el.value = this.draft; }) };
  }
  fresh() { return { log: [{ me: false, text: 'Good afternoon! Table for one? Here is our menu.' }], goals: { greeted: false, ordered: false, paid: false }, waiting: false, extra: 2, hints: 0, hint: false, note: null, kept: false, fixes: [], listening: false, paused: false, sure: false, logging: false, summary: false }; }
  componentDidMount() { this.onSize = () => this.show(performance.now()); window.addEventListener('resize', this.onSize); this.show(performance.now()); if (this.stage) this.stage.querySelectorAll('img').forEach((im) => im.decode && im.decode().catch(() => {})); }
  componentWillUnmount() { cancelAnimationFrame(this.job); clearInterval(this.pen); this.timers.forEach(clearTimeout); window.removeEventListener('resize', this.onSize); if (window.speechSynthesis) speechSynthesis.cancel(); }
  later(f, ms) { this.timers.push(setTimeout(f, ms)); }

  // ---- the way in and out: one shot each way, filmed in the same landscape as the map
  go(to) {
    if (this.move || this.state.scene === to) return; this.hush();
    if (this.calm) { this.arrive(to); this.show(0); return; }
    const m = this.move = { to, film: null, start: null, asked: performance.now(), last: to === 'room' ? ${IN} : ${OUT} }; this.setState({ moving: true, paused: false, logging: false, listening: false });
    // If the film cannot play here, the map simply fades into the room
    const plain = () => { if (this.move === m && m.start === null) { m.plain = true; m.last = 0.7; m.start = performance.now(); } };
    const f = to === 'room' ? this.filmIn : this.filmOut; m.film = f; f.onplaying = () => { if (this.move === m && m.start === null) m.start = performance.now() - f.currentTime * 1000; }; if (f.currentTime) f.currentTime = 0; requestAnimationFrame(() => requestAnimationFrame(() => { if (this.move !== m || m.start !== null) return; const p = f.play(); if (p) p.catch(plain); })); this.later(plain, 1500);
    const tick = (now) => { this.step(now); if (this.move) this.job = requestAnimationFrame(tick); }; this.job = requestAnimationFrame(tick);
  }
  step(now) {
    const m = this.move; if (m && m.start !== null) { let s = (now - m.start) / 1000; if (!m.plain && !m.film.ended && Math.abs(s - m.film.currentTime) > 0.06 && s < 1e5) { m.start = now - m.film.currentTime * 1000; s = m.film.currentTime; }
      if (s >= m.last) { this.move = null; m.film.pause(); this.later(() => { if (!this.move) m.film.currentTime = 0; }, 200); this.arrive(m.to); } }
    this.show(now);
  }
  arrive(to) { this.setState({ scene: to, moving: false, paused: false, logging: false }); if (to === 'room') this.write(); }
  skip() { if (this.move) this.move.start = -1e12; }
  // Lines the film up: it starts exactly over the map as shown, and ends exactly over the picture of the room.
  show(now) {
    const { map, pano, stage, room, filmIn, filmOut, veil } = this; if (!map || !pano || !stage || !room || !filmIn || !filmOut || !veil) return;
    const m = this.move, inn = this.state.scene === 'room', s = m && m.start !== null ? Math.max(0, (now - m.start) / 1000) : 0, W = map.clientWidth, H = map.clientHeight, narrow = W <= 760, soft = (a, b, x) => { const t = Math.min(1, Math.max(0, (x - a) / (b - a))); return t * t * (3 - 2 * t); }, clamp = (n, lo, hi) => Math.min(Math.max(n, lo), hi);
    const mh = H * (narrow ? 1.38 : 1), PW = Math.max(mh * 2, W), PH = PW / 2, X = clamp(W / 2 - (narrow ? 0.6425 : 0.62) * PW, W - PW, 0), Y = clamp(narrow ? H * 0.455 - 0.66 * PH : (H - PH) / 2, H - PH, 0);
    pano.style.width = PW + 'px'; pano.style.height = PH + 'px'; pano.style.transform = 'translate(' + X.toFixed(2) + 'px,' + Y.toFixed(2) + 'px)';
    const pw = Math.max(W, H * 16 / 9), ph = pw * 9 / 16, x1 = (W - pw) / 2; room.style.width = pw + 'px'; room.style.height = ph + 'px'; room.style.transform = 'translate(' + x1.toFixed(2) + 'px,0)';
    const live = m && !m.plain && m.start !== null, goIn = m && m.to === 'room', left = m ? m.last - s : 0; stage.style.visibility = inn || (m && m.start !== null) ? 'visible' : 'hidden'; stage.style.background = m ? 'none' : ''; veil.style.opacity = inn && !m ? 1 : 0;
    room.style.opacity = !m ? 1 : m.start === null ? (inn ? 1 : 0) : m.plain ? (goIn ? soft(0, m.last, s) : 1 - soft(0, m.last, s)) : goIn ? soft(0.24, 0.02, left) : 1 - soft(0, 0.14, s);
    for (const f of [filmIn, filmOut]) { const on = live && f === m.film; f.style.visibility = on ? 'visible' : 'hidden'; if (!on) continue;
      const k = goIn ? soft(0, 1.7, s) : 1 - soft(0.3, m.last - 0.05, s), at = (a, b) => a + (b - a) * k, L = at(X + PW / 9, x1), T = at(Y, 0), R = at(X + PW, x1 + pw), B = at(Y + PH, ph); f.style.width = (R - L).toFixed(2) + 'px'; f.style.height = (B - T).toFixed(2) + 'px'; f.style.transform = 'translate(' + L.toFixed(2) + 'px,' + T.toFixed(2) + 'px)'; f.style.opacity = goIn ? soft(0, 0.16, s) : soft(0.02, 0.26, left); }
  }

  // ---- the conversation: the same rules as the project's built-in practice replies
  answer(text) {
    const low = ' ' + text.toLowerCase().replace(/[^a-z' ]/g, ' ') + ' ', has = (...w) => w.some((x) => low.includes(' ' + x + ' ')), g = this.state.goals;
    if (!g.greeted && has('hello', 'hi', 'good afternoon', 'table', 'seat', 'menu', 'help')) return ['greeted', 'Welcome to Bella Pasta! Here is the menu. What would you like to order?'];
    if (g.greeted && !g.ordered && has('order', 'pasta', 'pizza', 'salad', 'soup', "i'd like", 'i would like', "i'll have", 'can i have', 'get me')) return ['ordered', "Great choice. Anything to drink? When you're ready, I can bring the bill."];
    if (g.ordered && !g.paid && has('bill', 'check', 'pay', 'card', 'cash', 'thank')) return ['paid', 'Here is your bill. Thank you for dining with us. Have a lovely day!'];
    return [null, !g.greeted ? 'Hi there! Would you like a table for one?' : !g.ordered ? 'What would you like to order today?' : !g.paid ? "Shall I bring the bill when you're ready?" : 'It was a pleasure to have you here. See you again soon!'];
  }
  next() { const g = this.state.goals; return !g.greeted ? ['和服务员打招呼', '先问好，再说几位用餐。', 'Hello. A table for one, please.'] : !g.ordered ? ['点餐', "用 I'd like 开头，说出你想吃的。", "I'd like the tomato pasta, please."] : ['结账付款', '用 Could I have 提出请求，更有礼貌。', 'Could I have the bill, please?']; }
  check(text) {
    let t = text.trim(); const why = [];
    if (/\\bi want\\b/i.test(t)) { t = t.replace(/\\bi want\\b/i, "I'd like"); why.push("点餐时说 I'd like 比 I want 更礼貌"); }
    if (/^give me\\b/i.test(t)) { t = t.replace(/^give me\\b/i, 'Could I have').replace(/[.!]?$/, '?'); why.push('用 Could I have 提出请求，语气更客气'); }
    if (/(^|\\s)i(?=\\s|')/.test(t)) { t = t.replace(/(^|\\s)i(?=\\s|')/g, '$1I'); why.push('I 表示“我”时总是大写'); }
    if (/^[a-z]/.test(t)) { t = t[0].toUpperCase() + t.slice(1); why.push('句子开头要大写'); }
    if (!/[.!?]$/.test(t)) { t += /^(can|could|may|is|are|do|does|what|where|how|would)\\b/i.test(t) ? '?' : '.'; why.push('句末补上标点'); }
    return { changed: t !== text.trim(), better: t, why: why.length ? why.join('；') + '。' : '这句话不需要修改，表达清楚，语气也合适。' };
  }
  text() { const l = this.state.log; for (let i = l.length - 1; i >= 0; i--) if (!l[i].me) return l[i].text; return ''; }
  write() { clearInterval(this.pen); this.shown = this.calm ? 999 : 0; this.paint(); if (!this.calm) this.pen = setInterval(() => { this.shown += 1; this.paint(); if (this.shown >= this.text().length) clearInterval(this.pen); }, 26); }
  paint() { if (this.lineEl) this.lineEl.textContent = this.text().slice(0, this.shown); }
  hush() { clearInterval(this.pen); this.shown = 999; if (window.speechSynthesis) speechSynthesis.cancel(); }
  say(text) { if (!window.speechSynthesis) return; speechSynthesis.cancel(); const u = new SpeechSynthesisUtterance(text); u.lang = 'en-US'; u.rate = 0.92; speechSynthesis.speak(u); }
  fill(text) { this.draft = text; if (this.field) { this.field.value = text; this.field.focus(); } }
  over() { return this.state.goals.paid && this.state.extra <= 0; }
  send() {
    const text = this.draft.trim(); if (!text || this.state.waiting || this.over()) { if (this.field) this.field.focus(); return; }
    const extra = this.state.goals.paid ? this.state.extra - 1 : this.state.extra, [goal, reply] = this.answer(text), run = this.run = {}; this.fill(''); this.hush();
    this.setState({ log: [...this.state.log, { me: true, text }], waiting: true, hint: false, note: null, kept: false, listening: false, extra });
    this.later(() => { if (this.run !== run) return; this.setState({ log: [...this.state.log, { me: false, text: reply }], waiting: false, goals: goal ? { ...this.state.goals, [goal]: true } : this.state.goals }); this.write(); }, 900);
  }
  listen() {
    if (this.state.listening) { this.setState({ listening: false }); return; }
    const turn = this.turn = {}; this.setState({ listening: true }); this.later(() => { if (this.turn !== turn || !this.state.listening) return; this.setState({ listening: false }); this.fill(this.next()[2]); }, 1700);
  }
  restart() { this.run = null; this.turn = null; this.draft = ''; this.setState(this.fresh()); this.write(); }
  finish() { this.hush(); const mine = this.state.log.filter((m) => m.me).map((m) => ({ from: m.text, ...this.check(m.text) })).filter((m) => m.changed).slice(0, 3); this.setState({ summary: true, passed: true, fixes: mine, hint: false }); }

  renderVals() {
    const S = this.state, inRoom = S.scene === 'room' && !S.moving, g = S.goals, names = [['greeted', '打招呼'], ['ordered', '点餐'], ['paid', '结账']], mine = [...S.log].reverse().find((m) => m.me), n = names.filter(([k]) => g[k]).length, [task, tip, example] = this.next(), started = S.log.length > 1, full = S.passed && !(started && !S.summary);
    return {
      ...this.refs, moving: S.moving, cls: 'app' + (S.moving ? ' trip' : '') + (S.scene === 'room' ? ' room-in' : ''),
      inn: { state: S.passed ? 'done' : 'now', move: S.passed ? '' : 'bob', icon: S.passed ? '${icon.done}' : '${icon.now}', due: S.due, passed: S.passed ? 4 : 3, action: started && !S.summary ? '继续闯关' : S.passed ? '再练一次' : '开始闯关', bar: '任务完成 ' + (full ? 3 : n) + ' / 3', text: S.prep ? '预习页还没做，这次先看进门和对话。' : started && !S.summary ? '进度已保存，服务员还在等你。' : S.passed ? '已经通过，还可以再来练习。' : '走进 Bella Pasta 吃顿午饭，点一份餐，再把账结了。' },
      goals: names.map(([k, short]) => ({ short, cls: g[k] ? 'ok' : '', said: g[k] ? '已完成' : '待完成', bg: g[k] || full ? 'var(--on)' : 'var(--off)' })),
      enter: () => { if (this.move) return; if (S.summary) { this.draft = ''; this.setState({ ...this.fresh() }); } this.setState({ prep: false }); this.go('room'); }, prep: () => this.setState({ prep: true }), leave: () => this.go('map'), skip: () => this.skip(),
      talking: inRoom, chatting: !S.summary, summary: S.summary, waiting: S.waiting, spoken: !S.waiting, heard: S.waiting ? '' : this.text(), finishLine: () => { this.hush(); this.paint(); }, readLine: () => this.say(this.text()),
      mine: { show: !!mine, text: mine ? mine.text : '', ask: !S.note, fixed: !!S.note && S.note.changed, fine: !!S.note && !S.note.changed, better: S.note ? S.note.better : '', why: S.note ? S.note.why : '', kept: S.kept, keep: S.kept ? '已加入复习' : '加入复习' },
      comment: () => this.setState({ note: this.check(mine.text) }), review: () => this.setState({ kept: true, due: S.due + 1 }), readFix: () => this.say(S.note.better),
      hint: { show: S.hint && !g.paid, text: '提示：' + task + '。' + tip, example }, askHint: () => { if (!S.hint) this.setState({ hint: true, hints: S.hints + 1 }); }, readHint: () => this.say(example), useHint: () => this.fill(example), hintLabel: S.hints ? '提示 ' + S.hints + ' 次' : '给我提示', noHint: g.paid || S.waiting,
      reached: g.paid && !S.waiting, reachedText: this.over() ? '补充对话已结束，点“完成情景”看小结。' : '沟通目标已达成，还可以再聊 ' + S.extra + ' 轮。', finish: () => this.finish(),
      mic: { cls: S.listening ? 'round on' : 'round', label: S.listening ? '正在听，点击结束' : '语音输入', go: () => this.listen() }, placeholder: S.listening ? '正在听…' : this.over() ? '这次对话已结束' : '用英语回答，按回车发送', closed: this.over(), busy: S.waiting || this.over(),
      typed: (e) => { this.draft = e.target.value; }, keyed: (e) => { const raw = e.nativeEvent || e; if (e.key === 'Enter' && !raw.isComposing) { e.preventDefault(); this.send(); } }, send: () => this.send(),
      paused: S.paused && inRoom, pause: () => { this.hush(); this.paint(); this.setState({ paused: true, sure: false }); }, resume: () => this.setState({ paused: false }), pauseText: S.sure ? '放弃后不能继续这次练习，对话记录仍会保留。' : '进度已保存，可以从现在的位置接着聊。', quitText: S.sure ? '确定放弃' : '放弃练习', quit: () => { if (!S.sure) { this.setState({ sure: true }); return; } this.run = null; this.draft = ''; this.setState(this.fresh()); this.go('map'); },
      logging: S.logging && inRoom, openLog: () => this.setState({ logging: true }), closeLog: () => this.setState({ logging: false }), log: S.log.map((m) => ({ text: m.text, who: m.me ? '你' : 'Waiter', cls: m.me ? 'me' : '' })),
      report: { head: '三个任务都完成了，用了 ' + S.hints + ' 次提示。', good: [{ text: '能主动打招呼，并说清用餐人数' }, { text: '点餐和结账都说得明白' }], better: S.fixes.length ? S.fixes.map((f) => ({ from: f.from, to: '→ ' + f.better })) : [{ from: '', to: '这次没有要改的句子' }] }, again: () => this.restart(),
    };
  }
}
</script>
</body>
</html>
`
fs.writeFileSync(`${out}/Enter.dc.html`, page)
