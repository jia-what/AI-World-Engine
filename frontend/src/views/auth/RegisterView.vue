<template>
  <div class="toon table">
    <LivePicture class="chart" name="chart" />
    <div ref="book" class="book">
      <section ref="page" class="page paper left" :class="{ waiting: stage === 'stamp' }" aria-hidden="true" @click="putDown">
        <p class="kind">护照<small lang="en">PASSPORT</small></p>
        <div class="holder">
          <div class="photo" :style="{ backgroundImage: `url(${picture('landA0')})` }"><b :key="initial">{{ initial }}</b></div>
          <dl>
            <div><dt>姓名</dt><dd class="name">{{ username.trim() || '………' }}</dd></div>
            <div><dt>身份</dt><dd>英语旅行者</dd></div>
            <div><dt>签发日期</dt><dd>{{ today }}</dd></div>
          </dl>
        </div>
        <p class="lines" lang="en">{{ strip[0] }}<br />{{ strip[1] }}</p>
        <p v-if="stage === 'stamp'" class="here"><span>盖在这一页</span></p>
        <div v-if="mark" class="mark" :style="mark"><b>准予出发</b><span lang="en">DEPARTURE</span><i>{{ today }}</i></div>
      </section>

      <section v-if="!open" class="page paper right closed">
        <h1>现在不开放注册</h1>
        <p>需要账号请联系管理员。已经有账号的话，照常登录就行。</p>
        <RouterLink class="toon-key" to="/login">去登录</RouterLink>
      </section>
      <section v-else-if="stage !== 'form'" class="page paper right closed" aria-live="polite">
        <ol class="steps" aria-label="注册进度"><li v-for="(step, i) in STEPS" :key="step" :class="{ past: i < at, now: i === at }">{{ step }}</li></ol>
        <template v-if="stage === 'stamp'">
          <h1 ref="heading" tabindex="-1">护照办好了，请盖章</h1>
          <p>账号已经建好，还差最后一下：<b>按住印章，拖到{{ narrow ? '上面' : '左边' }}的护照上松手</b>，章就盖在那里。</p>
          <p class="hint" role="status">{{ hint }}</p>
          <button type="button" class="toon-link" @click="press()">不想拖？点这里直接盖</button>
        </template>
        <template v-else>
          <h1>盖好了，准予出发！</h1>
          <p>{{ username.trim() }}，欢迎加入旅行。接下来登录，就能走上地图开始第一关。</p>
          <button ref="onward" type="button" class="toon-key is-go" @click="leave">拿着护照去登录</button>
        </template>
      </section>
      <form v-else class="page paper right" novalidate aria-label="注册" @submit.prevent="onSubmit">
        <h1>办一本新护照</h1>
        <ol class="steps" aria-label="注册进度"><li v-for="(step, i) in STEPS" :key="step" :class="{ past: i < at, now: i === at }">{{ step }}</li></ol>
        <label>
          <span>用户名</span>
          <input ref="nameField" v-model="username" name="username" autocomplete="username" maxlength="32" :aria-invalid="wrong === 'username'" aria-describedby="name-hint" />
          <small id="name-hint">3 到 32 个字符，登录时要用</small>
        </label>
        <label>
          <span>密码</span>
          <span class="secret">
            <input ref="wordField" v-model="password" name="password" :type="shown ? 'text' : 'password'" autocomplete="new-password" maxlength="64" :aria-invalid="wrong === 'password'" aria-describedby="word-hint" />
            <button type="button" :aria-pressed="shown" @click="shown = !shown">{{ shown ? '隐藏' : '显示' }}</button>
          </span>
          <small id="word-hint">6 到 64 个字符</small>
        </label>
        <label>
          <span>邮箱</span>
          <input ref="mailField" v-model="email" name="email" type="email" autocomplete="email" maxlength="128" :aria-invalid="wrong === 'email'" />
        </label>
        <MailProof v-model="code" purpose="register" :email="email" @problem="refuse($event, '')" />
        <p class="bad" role="alert">{{ error }}</p>
        <button type="submit" class="toon-key is-go" :disabled="loading">{{ loading ? '正在办理…' : '提交，去盖章' }}</button>
        <p class="other">已经有护照？<RouterLink to="/login">去登录</RouterLink></p>
      </form>
    </div>
    <button ref="stamp" type="button" class="stamp" :class="[stage, { held }]" :disabled="stage !== 'stamp'" aria-label="拿起印章，给护照盖章"
      @pointerdown="pickUp" @click="onStampClick">
      <span v-if="stage === 'stamp' && !held && !pressing" class="call">拿起我，盖到护照上</span>
      <img :src="picture('stamp')" alt="" draggable="false" />
    </button>
  </div>
</template>

<script setup lang="ts">
import { computed, nextTick, onMounted, onUnmounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { signUpOpen } from '../../api/account'
import { play } from '../../sound'
import { useAuthStore } from '../../stores/auth'
import LivePicture from '../../world/LivePicture.vue'
import { picture } from '../../world/pictures'
import MailProof from './MailProof.vue'

const auth = useAuthStore()
const router = useRouter()
const calm = window.matchMedia('(prefers-reduced-motion: reduce)').matches

const username = ref('')
const email = ref('')
const code = ref('')
const password = ref('')
const shown = ref(false)
const loading = ref(false)
/** The account exists from "stamp" on; what follows is only for the pleasure of it. */
const stage = ref<'form' | 'stamp' | 'done'>('form')
const STEPS = ['填写资料', '验证邮箱', '盖章出发']
const at = computed(() => {
  if (stage.value !== 'form') return stage.value === 'done' ? 3 : 2
  return username.value.trim().length >= 3 && password.value.length >= 6 && /^\S+@\S+\.\S+$/.test(email.value.trim()) ? 1 : 0
})
const open = ref(true)
onMounted(() => signUpOpen().then((answer) => { open.value = answer }))
const error = ref('')
const wrong = ref('')
const today = new Date().toLocaleDateString('zh-CN', { year: 'numeric', month: '2-digit', day: '2-digit' }).replace(/\//g, '.')

const initial = computed(() => [...username.value.trim()][0]?.toUpperCase() ?? '?')
/** The two machine-readable lines at the foot of a real passport. */
const strip = computed(() => {
  const name = username.value.trim().toUpperCase().replace(/[^A-Z0-9]/g, '<')
  return [`P<ENG${name}`, `AWE${today.replace(/\D/g, '')}<A1B2`].map((row) => row.padEnd(34, '<').slice(0, 34))
})

const book = ref<HTMLElement>()
const page = ref<HTMLElement>()
const heading = ref<HTMLElement>()
const onward = ref<HTMLElement>()
const stamp = ref<HTMLElement>()
const nameField = ref<HTMLInputElement>()
const wordField = ref<HTMLInputElement>()
const mailField = ref<HTMLInputElement>()
const wait = (ms: number) => new Promise((resolve) => setTimeout(resolve, calm ? 0 : ms))

function refuse(message: string, field: 'username' | 'password' | 'email' | '') {
  error.value = message
  wrong.value = field
  play('no')
  if (field) ({ username: nameField, password: wordField, email: mailField })[field].value?.focus()
}

async function onSubmit() {
  if (loading.value || stage.value !== 'form') return
  refuse('', '')
  const name = username.value.trim()
  if (name.length < 3) return refuse('用户名至少要 3 个字符', 'username')
  if (!/^[\p{L}\p{N}_-]+$/u.test(name)) return refuse('用户名只能用文字、数字、下划线和短横线', 'username')
  if (password.value.length < 6) return refuse('密码至少要 6 个字符', 'password')
  if (!email.value.trim()) return refuse('请填写邮箱', 'email')
  if (!/^\s*\d{6}\s*$/.test(code.value)) return refuse('请先发送邮箱验证码，再填写收到的 6 位数字', '')
  loading.value = true
  try {
    await auth.register({ username: name, password: password.value, email: email.value.trim(), code: code.value.trim() })
  } catch (e) {
    return refuse(e instanceof Error ? e.message : '注册失败', '')
  } finally {
    loading.value = false
  }
  await handOver()
}

async function handOver() {
  narrow.value = window.innerWidth <= 860
  // The passport keeps its size when the form is gone, so there is room for the stamp.
  if (!narrow.value) book.value!.style.minHeight = `${book.value!.offsetHeight}px`
  stage.value = 'stamp'
  await nextTick()
  // On a phone the passport is above, out of sight by now.
  window.scrollTo({ top: 0, behavior: calm ? 'auto' : 'smooth' })
  heading.value?.focus({ preventScroll: true })
}

// ---- the stamp: dragged onto the passport, or picked up with one click and put down with another
const narrow = ref(false)
const held = ref(false)
const pressing = ref(false)
const hint = ref('')
const mark = ref<Record<string, string> | null>(null)
/** Where the stamp lies on the desk, before it is moved. */
let home = { x: 0, y: 0, width: 0, height: 0 }
let begun = { x: 0, y: 0 }
let dragged = false
let shift = { x: 0, y: 0 }
const TILT = -8
/** How far down in its picture the rubber is */
const FOOT = 0.86

const place = (x: number, y: number, more = '') => `translate(${x}px, ${y}px) rotate(${TILT}deg) ${more}`
function follow(event: PointerEvent) {
  if (!held.value) return
  dragged ||= Math.hypot(event.clientX - begun.x, event.clientY - begun.y) > 8
  shift = { x: event.clientX - home.x - home.width / 2, y: event.clientY - home.y - home.height * 0.45 }
  stamp.value!.style.transform = place(shift.x, shift.y, 'scale(1.1)')
}
function pickUp(event: PointerEvent) {
  if (stage.value !== 'stamp' || pressing.value || held.value) return
  // The page may have been scrolled since.
  const box = stamp.value!.getBoundingClientRect()
  home = { x: box.left, y: box.top, width: box.width, height: box.height }
  begun = { x: event.clientX, y: event.clientY }
  dragged = false
  held.value = true
  hint.value = '拿起来了，移到护照上再松手'
  if (stamp.value!.hasPointerCapture?.(event.pointerId)) stamp.value!.releasePointerCapture(event.pointerId)
  follow(event)
}
function isOver(x: number, y: number) {
  const box = page.value!.getBoundingClientRect()
  return x > box.left && x < box.right && y > box.top && y < box.bottom
}
function letGo(event: PointerEvent) {
  // Without a movement it was a click: the stamp stays in the hand until the next one.
  if (!held.value || pressing.value) return
  if (!dragged) {
    hint.value = '拿起来了，再点一下护照就盖上'
    return
  }
  const foot = footOf()
  if (isOver(event.clientX, event.clientY) || isOver(foot.x, foot.y)) return void press(foot)
  putBack('这里盖不了，要盖在护照那一页上，再试一次')
}
const footOf = () => ({ x: home.x + home.width / 2 + shift.x, y: home.y + home.height * FOOT + shift.y })
function putBack(why: string) {
  held.value = false
  hint.value = why
  const from = stamp.value!.style.transform
  stamp.value!.style.transform = ''
  if (!calm) stamp.value!.animate({ transform: [from, 'none'] }, { duration: 320, easing: 'cubic-bezier(0.3, 0.9, 0.4, 1)' })
}
/** The click that follows the first touch of the page while the stamp is in the hand. */
function putDown(event: MouseEvent) {
  if (stage.value === 'stamp' && held.value && !pressing.value) void press({ x: event.clientX, y: event.clientY })
}
/** Enter or the space bar on the stamp */
function onStampClick(event: MouseEvent) {
  if (event.detail === 0 && !held.value) void press()
}

/** Comes down on the passport and leaves its mark there. Without a point it takes the free space on its own. */
async function press(point?: { x: number; y: number }) {
  if (stage.value !== 'stamp' || pressing.value) return
  pressing.value = true
  const box = page.value!.getBoundingClientRect()
  const from = stamp.value!.style.transform || 'none'
  if (!held.value) {
    const lying = stamp.value!.getBoundingClientRect()
    home = { x: lying.left, y: lying.top, width: lying.width, height: lying.height }
  }
  const to = point ?? { x: box.left + box.width * 0.64, y: box.top + box.height * (narrow.value ? 0.5 : 0.63) }
  // The whole mark has to fit on the page.
  const [w, h] = narrow.value ? [82, 42] : [106, 54]
  to.x = Math.min(Math.max(to.x, box.left + w), box.right - w)
  to.y = Math.min(Math.max(to.y, box.top + h), box.bottom - h)
  const down = { left: `${((to.x - box.left) / box.width) * 100}%`, top: `${((to.y - box.top) / box.height) * 100}%` }
  if (!calm) {
    const x = to.x - home.x - home.width / 2
    const y = to.y - home.y - home.height * FOOT
    stamp.value!.animate([
      { transform: from, easing: 'cubic-bezier(0.3, 0, 0.3, 1)' },
      { transform: place(x, y - 80, 'scale(1.16)'), offset: 0.38, easing: 'cubic-bezier(0.7, 0, 1, 0.6)' },
      { transform: place(x, y, 'scale(1.04, 0.92)'), offset: 0.52 },
      { transform: place(x, y), offset: 0.68, easing: 'cubic-bezier(0.4, 0, 0.4, 1)' },
      { transform: 'none' },
    ], { duration: 1250 })
    stamp.value!.style.transform = ''
    await wait(650)
    book.value?.animate({ transform: ['none', 'translateY(7px) rotate(-0.5deg)', 'translateY(-2px)', 'none'] }, 260)
  } else stamp.value!.style.transform = ''
  play('stamp')
  mark.value = down
  held.value = false
  await wait(620)
  stage.value = 'done'
  pressing.value = false
  await nextTick()
  onward.value?.focus({ preventScroll: true })
}
function leave() {
  void router.push({ name: 'login', state: { newcomer: username.value.trim() } })
}

onMounted(() => {
  window.addEventListener('pointermove', follow)
  window.addEventListener('pointerup', letGo)
  window.addEventListener('pointercancel', cancel)
})
onUnmounted(() => {
  window.removeEventListener('pointermove', follow)
  window.removeEventListener('pointerup', letGo)
  window.removeEventListener('pointercancel', cancel)
})
function cancel() {
  if (held.value && !pressing.value) putBack('没拿稳，再拿一次')
}

onMounted(() => nameField.value?.focus())
</script>

<style scoped>
.table { display: flex; flex-direction: column; align-items: center; justify-content: center; min-height: 100vh; min-height: 100dvh; padding: 24px 16px; overflow: clip; background: #b9cfc0 }
.table > :not(.chart, .stamp) { z-index: 1 }
.chart { position: absolute; inset: 0; object-fit: cover }

.book { position: relative; display: grid; grid-template-columns: 1fr 1fr; width: min(960px, 82vw); padding: 13px; background: #24435c var(--paper); background-blend-mode: multiply; border: 4px solid var(--ink); border-radius: 24px 26px 25px 23px; box-shadow: inset 0 0 0 3px #d9a44199, 0 9px 0 var(--ink), 0 34px 50px #2b1f1873 }
.page { position: relative; min-width: 0; padding: 26px 32px 28px; border: 3px solid var(--ink) }
/* Fine printed waves, as on banknotes */
.page::before { content: ''; position: absolute; inset: 0; z-index: -1; opacity: 0.55; background: url("data:image/svg+xml,%3Csvg xmlns='http://www.w3.org/2000/svg' width='120' height='40' fill='none' stroke='%23d8b774' stroke-width='1'%3E%3Cpath d='M0 10Q15 0 30 10T60 10 90 10 120 10M0 20Q15 10 30 20T60 20 90 20 120 20M0 30Q15 20 30 30T60 30 90 30 120 30M0 40Q15 30 30 40T60 40 90 40 120 40'/%3E%3C/svg%3E"); -webkit-mask-image: linear-gradient(130deg, #000, #0003 60%); mask-image: linear-gradient(130deg, #000, #0003 60%) }
.page { isolation: isolate }
.left { display: flex; flex-direction: column; border-right-width: 1.5px; border-radius: 14px 4px 5px 13px; box-shadow: inset -26px 0 26px -20px #6d543459 }
.right { border-left-width: 1.5px; border-radius: 4px 14px 13px 5px; box-shadow: inset 26px 0 26px -20px #6d543459 }

.kind { display: flex; align-items: baseline; gap: 12px; margin: 0; font-size: 30px; font-weight: 900; letter-spacing: 0.16em; color: #24435c }
.kind small { font-size: 16px; letter-spacing: 0.2em }
.holder { display: flex; gap: 20px; margin-top: 20px }
.photo { flex: none; display: grid; place-items: center; width: 142px; height: 178px; background: center 70% / 620px; border: 3px solid var(--ink); border-radius: 10px 12px 9px 11px; box-shadow: inset 0 0 0 5px #fff9e8 }
.photo b { font-size: 88px; line-height: 1; font-weight: 900; color: #fff7e2; -webkit-text-stroke: 11px var(--ink); paint-order: stroke fill; animation: pop 0.3s cubic-bezier(0.2, 2, 0.4, 1) }
@keyframes pop { from { transform: scale(0.7) } }
dl { display: grid; align-content: start; gap: 11px; min-width: 0; margin: 0 }
dt { font-size: 14px; color: #7a6040 }
dd { margin: 0; font-size: 18px; font-weight: 900; line-height: 1.3 }
.name { max-height: 47px; overflow: hidden; overflow-wrap: anywhere; font-size: 21px; line-height: 1.12 }
.lines { margin: auto 0 0; padding-top: 26px; font: 700 15px/1.6 Consolas, 'Courier New', monospace; letter-spacing: 0.2em; white-space: nowrap; overflow: hidden; color: #4a3a2c }


.mark { position: absolute; display: grid; justify-items: center; padding: 5px 18px 7px; color: #b5341f; border: 4px double #b5341f; border-radius: 12px; transform: translate(-50%, -50%) rotate(-10deg); white-space: nowrap; mix-blend-mode: multiply; opacity: 0.86; line-height: 1.25 }
.mark b { font-size: 25px; font-weight: 900; letter-spacing: 0.12em }
.mark span { font-size: 14px; letter-spacing: 0.2em }
.mark i { font-size: 15px; font-style: normal }

.waiting { cursor: pointer }
.here { position: absolute; inset: 12px; z-index: 1; display: flex; align-items: flex-end; justify-content: center; margin: 0; padding-bottom: 92px; border: 4px dashed #b5341f; border-radius: 12px; pointer-events: none; animation: beckon 1.4s ease-in-out infinite }
.here span { padding: 3px 16px 5px; font-size: 19px; font-weight: 900; color: #fff8e6; background: #b5341f; border-radius: 12px }
@keyframes beckon { 50% { border-color: #b5341f59; background: #f6d06a40 } }

.steps { display: flex; gap: 6px; margin: 0 0 4px; padding: 0; list-style: none; counter-reset: step }
.steps li { flex: 1; counter-increment: step; padding: 3px 4px 4px; font-size: 15px; font-weight: 900; text-align: center; white-space: nowrap; color: #6b5a48; background: #efe3c6; border-radius: 10px }
.steps li::before { content: counter(step) ' ' }
.steps .now { color: var(--ink); background: #f6d06a; box-shadow: 0 0 0 2.5px var(--ink) }
.steps .past { background: #cfe3a4 }
.steps .past::before { content: '✓ ' }
.hint { min-height: 27px; font-weight: 900; color: #a8301b }

h1 { margin: 0 0 8px; font-size: 27px; font-weight: 900; letter-spacing: 0.04em }
label { display: block; margin-top: 11px }
label > span { font-weight: 900 }
label small { font-size: 14px; font-weight: 600; color: var(--soft) }
input { width: 100%; height: 46px; margin-top: 2px; padding: 0 14px; font: inherit; font-size: 18px; color: var(--ink); background: #fffdf5; border: 3px solid var(--ink); border-radius: 14px 12px 15px 11px }
input[aria-invalid='true'] { border-color: #a8301b }
.table input:focus-visible { outline: 3px solid var(--red); outline-offset: 1px }
.secret { position: relative; display: block }
.secret input { padding-right: 70px }
.secret button { position: absolute; right: 8px; top: 9px; height: 32px; padding: 0 10px; font-size: 15px; font-weight: 900; color: #1f5075; border-radius: 10px }
.secret button:hover { background: #f6d98799 }
.table .secret button:focus-visible, .table a:focus-visible { outline: 3px solid #1f5075; outline-offset: 0 }
.bad { min-height: 24px; margin: 8px 0; font-weight: 900; color: #a8301b }
.closed { display: flex; flex-direction: column; justify-content: center; gap: 14px }
.closed p { margin: 0; font-size: 18px }
.closed .steps { margin-bottom: 6px }
.closed h1:focus { outline: 0 }
.closed .toon-link { align-self: flex-start }
.other { margin: 20px 0 0; text-align: center }
.other a { font-weight: 900; color: #1f5075; text-decoration: underline; text-underline-offset: 4px }

.stamp { position: absolute; right: 2.5vw; bottom: 4vh; z-index: 3; width: clamp(120px, 12vw, 190px); padding: 0; touch-action: none; user-select: none; cursor: default }
.stamp img { display: block; width: 100%; filter: drop-shadow(0 12px 10px #2b1f1866) }
.stamp:not(:disabled) { cursor: grab }
.stamp:not(:disabled, .held) img { animation: ready 1.4s ease-in-out infinite }
.stamp.held { cursor: grabbing; pointer-events: none }
@keyframes ready { 0%, 55%, 100% { transform: none } 65% { transform: translateY(-14px) rotate(-6deg) } 78% { transform: translateY(-14px) rotate(6deg) } 90% { transform: none } }
.call { position: absolute; right: 0; bottom: calc(100% + 6px); padding: 6px 16px 8px; font-size: 19px; font-weight: 900; white-space: nowrap; color: #fff8e6; background: var(--red); border: 3px solid var(--ink); border-radius: 15px 13px 16px 12px; box-shadow: 0 4px 0 var(--ink) }

@media (max-width: 860px) {
  .table { justify-content: flex-start }
  .chart { object-position: 30% 50% }
  .book { grid-template-columns: 1fr; width: min(520px, 100%); margin: auto 0; padding: 9px }
  .page { padding: 14px 20px 18px; border-width: 3px }
  .left { border-radius: 14px 14px 4px 4px; border-bottom-width: 1.5px; box-shadow: none }
  .right { border-radius: 4px 4px 14px 14px; border-top-width: 1.5px; box-shadow: none }
  .kind { display: none }
  .holder { margin: 0; gap: 14px }
  .photo { width: 84px; height: 96px; background-size: 400px }
  .photo b { font-size: 50px; -webkit-text-stroke-width: 8px }
  dl { gap: 4px }
  dl div:nth-child(2) { display: none }
  .lines { padding-top: 10px; font-size: 14px }
  .mark { padding: 2px 10px 4px }
  .here { inset: 7px; align-items: flex-start; justify-content: flex-end; padding: 6px }
  .here span { font-size: 16px }
  .closed { min-height: 440px; justify-content: flex-start }
  .mark b { font-size: 19px }
  h1 { font-size: 23px; margin: 0 }
  label { margin-top: 8px }
  /* It lies in the free space below the words, and only when it is needed. */
  .stamp { right: auto; left: calc(50% - 60px); bottom: 58px; width: 120px }
  .stamp.form, .stamp.done { display: none }
  .call { right: 50%; transform: translateX(50%) }
}
@media (min-width: 861px) and (max-height: 640px) {
  .table { padding: 10px 16px }
  .page { padding-block: 14px 16px }
  label { margin-top: 5px }
  .bad { margin: 3px 0 }
  .other { margin-top: 15px }
}
@media (prefers-reduced-motion: reduce) {
  .photo b, .here, .stamp:not(:disabled, .held) img { animation: none }
}
</style>
