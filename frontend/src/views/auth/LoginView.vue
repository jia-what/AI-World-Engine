<template>
  <div class="toon gate" :class="{ gone: departing }">
    <!-- The country behind the ticket is the first map, so signing in only moves the camera. -->
    <div ref="world" class="world" aria-hidden="true">
      <LivePicture class="land" name="landA0" fine />
      <img class="cloud a" :src="picture('cloud-a')" alt="" draggable="false" />
      <img class="cloud b" :src="picture('cloud-b')" alt="" draggable="false" />
      <img class="balloon" :src="picture('balloon')" alt="" draggable="false" />
      <img ref="station" class="station" :src="picture('p-station')" alt="" draggable="false" />
    </div>
    <i ref="light" class="light" aria-hidden="true" />

    <div class="front" :inert="departing">
      <header>
        <h1>AI 情景英语</h1>
        <p>走进每一栋房子，用英语聊上一会儿</p>
      </header>

      <form class="ticket" :class="{ torn: departing }" novalidate aria-label="登录" @submit.prevent="onSubmit">
        <div ref="ticket" class="halves">
          <div class="half large">
            <div class="face paper">
              <div class="route">
                <strong>中文</strong>
                <svg viewBox="0 0 200 34" aria-hidden="true"><path d="M4 25h192" /><path class="train" d="M76 21V9h13v12M89 12h23v9M80 9V5M72 21h44M95 12v9M104 12v9M120 21h-4" /><circle cx="82" cy="24" r="3.4" /><circle cx="97" cy="24" r="3.4" /><circle cx="109" cy="24" r="3.4" /></svg>
                <strong lang="en">English</strong>
              </div>
              <label>
                <span>用户名 <small lang="en" aria-hidden="true">PASSENGER</small></span>
                <input ref="nameField" v-model="username" name="username" autocomplete="username" maxlength="32" />
              </label>
              <label>
                <span>密码 <small lang="en" aria-hidden="true">PASSWORD</small></span>
                <span class="secret">
                  <input ref="wordField" v-model="password" name="password" :type="shown ? 'text' : 'password'" autocomplete="current-password" maxlength="64" />
                  <button type="button" :aria-pressed="shown" @click="shown = !shown">{{ shown ? '隐藏' : '显示' }}</button>
                </span>
              </label>
              <label for="login-captcha">图形验证码 <small lang="en" aria-hidden="true">CHECK</small></label>
              <div class="check">
                <input id="login-captcha" ref="checkField" v-model="captcha" autocomplete="off" autocapitalize="characters" spellcheck="false" maxlength="4" />
                <CaptchaPicture ref="check" />
              </div>
              <div class="foot">
                <p class="note" :class="{ bad: error }" role="status">{{ error || notice }}</p>
                <RouterLink to="/reset-password">忘记密码？</RouterLink>
              </div>
            </div>
          </div>
          <div class="half stub">
            <div class="face paper">
              <dl aria-hidden="true">
                <div><dt>日期</dt><dd>{{ today }}</dd></div>
                <div><dt>座位</dt><dd>靠窗</dd></div>
              </dl>
              <i class="code" aria-hidden="true" />
              <button type="submit" class="toon-key is-go" :disabled="loading">{{ departing ? '出发！' : loading ? '正在检票…' : '登录' }}</button>
            </div>
          </div>
        </div>
      </form>

      <nav aria-label="其他入口">
        <RouterLink v-if="open" class="toon-panel is-yellow" to="/register">第一次来？注册</RouterLink>
        <span v-else class="toon-panel shut">现在不开放注册</span>
        <RouterLink class="toon-panel" to="/scenarios">先看看有哪些情景</RouterLink>
      </nav>
    </div>
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { signUpOpen } from '../../api/account'
import { play } from '../../sound'
import { useAuthStore } from '../../stores/auth'
import LivePicture from '../../world/LivePicture.vue'
import { passage } from '../../world/passage'
import { picture } from '../../world/pictures'
import { PLACES } from '../../world/places'
import CaptchaPicture from './CaptchaPicture.vue'

const auth = useAuthStore()
const router = useRouter()
const route = useRoute()
const calm = window.matchMedia('(prefers-reduced-motion: reduce)').matches

const newcomer = typeof history.state?.newcomer === 'string' ? history.state.newcomer : ''
const username = ref(newcomer)
const password = ref('')
const captcha = ref('')
const shown = ref(false)
const loading = ref(false)
const departing = ref(false)
const error = ref('')
const notice = ref(!newcomer ? '' : history.state.renewed ? '新密码设好了，输入它就可以出发。' : '护照办好了，输入密码就可以出发。')
const today = new Date().toLocaleDateString('zh-CN', { year: 'numeric', month: '2-digit', day: '2-digit' }).replace(/\//g, '.')

const world = ref<HTMLElement>()
const station = ref<HTMLElement>()
const light = ref<HTMLElement>()
const ticket = ref<HTMLElement>()
const nameField = ref<HTMLInputElement>()
const wordField = ref<HTMLInputElement>()
const checkField = ref<HTMLInputElement>()
const check = ref<InstanceType<typeof CaptchaPicture>>()

function refuse(message: string, field?: HTMLInputElement) {
  error.value = message
  play('no')
  field?.focus()
  if (!calm) ticket.value?.animate({ transform: ['none', 'translateX(-11px) rotate(-0.6deg)', 'translateX(9px) rotate(0.5deg)', 'translateX(-5px)', 'none'] }, 380)
}

async function onSubmit() {
  if (loading.value || departing.value) return
  error.value = ''
  if (!username.value.trim()) return refuse('请填写用户名', nameField.value)
  if (!password.value) return refuse('请填写密码', wordField.value)
  if (captcha.value.trim().length < 4) return refuse('请填写图片里的 4 位验证码', checkField.value)
  loading.value = true
  try {
    await auth.login({ username: username.value.trim(), password: password.value, captchaId: check.value?.id ?? '', captcha: captcha.value.trim() })
  } catch (e) {
    loading.value = false
    captcha.value = ''
    void check.value?.reload()
    const { code } = e as Error & { code?: string }
    return refuse(e instanceof Error ? e.message : '登录失败', code === 'CAPTCHA_WRONG' ? checkField.value : wordField.value)
  }
  const to = typeof route.query.redirect === 'string' ? route.query.redirect : '/study'
  departing.value = true
  import('../learner/StudyView.vue').catch(() => {})
  if (!calm) await depart()
  // The map opens out of the same light.
  passage.lit = router.resolve(to).name === 'study'
  await router.replace(to)
}

/** The stub is torn off, then the camera goes through the door of the station. */
async function depart() {
  play('tear')
  play('door', 0.75)
  play('light', 1.05)
  const land = world.value!.getBoundingClientRect()
  const house = station.value!.getBoundingClientRect()
  const [x, y] = PLACES.station.door.map((part, i) => (i ? house.top + house.height * part / 100 : house.left + house.width * part / 100))
  const [dx, dy] = [window.innerWidth / 2 - x, window.innerHeight / 2 - y]
  const reach = Math.hypot(window.innerWidth, window.innerHeight) / 184
  const length = { duration: 1250, delay: 260, fill: 'both' as const }
  world.value!.style.transformOrigin = `${x - land.left}px ${y - land.top}px`
  const push = world.value!.animate(
    { transform: ['none', `translate(${dx}px, ${dy}px) scale(4.6)`] }, { ...length, easing: 'cubic-bezier(0.6, 0.02, 0.85, 0.5)' })
  light.value!.animate([
    { opacity: 0, transform: `translate(${x}px, ${y}px) scale(0.05)` },
    { opacity: 0, transform: `translate(${x + dx * 0.4}px, ${y + dy * 0.4}px) scale(0.1)`, offset: 0.5 },
    { opacity: 1, transform: `translate(${x + dx * 0.62}px, ${y + dy * 0.62}px) scale(0.4)`, offset: 0.66 },
    { opacity: 1, transform: `translate(${x + dx}px, ${y + dy}px) scale(${reach * 1.15})` },
  ], length)
  // A hidden browser tab may never finish an animation.
  await Promise.race([push.finished, new Promise((resolve) => setTimeout(resolve, 2200))])
}

const open = ref(true)
onMounted(() => signUpOpen().then((answer) => { open.value = answer }))
onMounted(() => (newcomer ? wordField : nameField).value?.focus())
</script>

<style scoped>
.gate { height: 100vh; height: 100dvh; overflow: hidden; background: #7fa648 }

.world {
  --zoom: 1.5;
  --at: 29vw;
  --down: 71vh;
  --w: calc(max(100vw, 200vh) * var(--zoom));
  /* The plot of the map that the station stands on, and the size of the station */
  --x: 0.4683;
  --y: 0.6806;
  --tall: 41.22%;
  position: absolute;
  left: calc(var(--at) - var(--w) * var(--x));
  top: calc(var(--down) - var(--w) * var(--y) / 2);
  width: var(--w);
  aspect-ratio: 2;
}
.world img { position: absolute }
.world .land { inset: 0; width: 100%; height: 100% }
.world .station { left: calc(var(--x) * 100%); top: calc(var(--y) * 100%); height: var(--tall); transform: translate(-50%, -78%) }
.world .balloon { left: 39.5%; top: 23%; height: 21%; animation: float 9s ease-in-out infinite alternate }
.world .cloud { opacity: 0.93 }
.cloud.a { left: 46%; top: 19%; width: 11%; animation: pass 60s linear infinite alternate }
.cloud.b { left: 64%; top: 25%; width: 7%; animation: pass 44s linear infinite alternate-reverse }
@keyframes float { to { transform: translate(26px, -30px) rotate(1.6deg) } }
@keyframes pass { to { transform: translateX(70%) } }

.light { position: absolute; left: -200px; top: -200px; z-index: 420; width: 400px; height: 400px; background: radial-gradient(closest-side, #ffefc2 46%, #ffdf96b3 60%, #ffcf6b00); opacity: 0; pointer-events: none }

.front { position: absolute; inset: 0; display: flex; flex-direction: column; align-items: center; justify-content: center; gap: 22px; padding: 24px 5vw 24px 46vw; overflow: auto }
.front > * { flex: none }
.front::before, .front::after { content: ''; margin: auto }
.gone .front > :not(.ticket) { opacity: 0; transition: opacity 0.2s }
h1 { margin: 0; font-size: clamp(44px, 5.2vw, 78px); line-height: 1.15; font-weight: 900; letter-spacing: 0.08em; white-space: nowrap; color: #fff7e2; -webkit-text-stroke: 10px #2b1f18; paint-order: stroke fill }
header p { margin: 6px 0 0; text-align: center; font-size: 19px; font-weight: 900; color: #fff7e2; -webkit-text-stroke: 5px #2b1f18; paint-order: stroke fill }

/* Two pieces of paper with round notches where they are joined. The shadows draw the outline around the cut shape. */
.halves { display: flex; width: min(660px, 49vw) }
.half { filter: drop-shadow(3px 0 0 #2b1f18) drop-shadow(-3px 0 0 #2b1f18) drop-shadow(0 3px 0 #2b1f18) drop-shadow(0 -3px 0 #2b1f18) drop-shadow(0 6px 0 #2b1f18) }
.face { --cut: #0000 17px, #000 17.5px; height: 100%; -webkit-mask-composite: source-in; mask-composite: intersect }
.large { flex: 1; min-width: 0 }
.large .face { padding: 20px 30px 18px 28px; border-radius: 20px 0 0 18px; -webkit-mask-image: radial-gradient(circle at 100% 0, var(--cut)), radial-gradient(circle at 100% 100%, var(--cut)); mask-image: radial-gradient(circle at 100% 0, var(--cut)), radial-gradient(circle at 100% 100%, var(--cut)) }
.stub { width: 206px; margin-left: -3px }
.stub .face { display: flex; flex-direction: column; gap: 14px; padding: 20px 22px 26px 24px; background-color: var(--yellow); border-left: 3px dashed #2b1f1899; border-radius: 0 18px 20px 0; -webkit-mask-image: radial-gradient(circle at 0 0, var(--cut)), radial-gradient(circle at 0 100%, var(--cut)); mask-image: radial-gradient(circle at 0 0, var(--cut)), radial-gradient(circle at 0 100%, var(--cut)) }
.torn .large { transform: translate(-60px, -46px) rotate(-7deg); opacity: 0; transition: transform 0.55s 0.12s ease-in, opacity 0.3s 0.32s }
.torn .stub { transform: translate(70px, 120px) rotate(24deg); opacity: 0; transition: transform 0.55s cubic-bezier(0.3, 0, 0.8, 0.6), opacity 0.25s 0.32s; transform-origin: 0 100% }

.route { display: flex; align-items: center; gap: 14px; padding-bottom: 12px; border-bottom: 2.5px solid #2b1f1830; font-size: 25px }
.route strong { font-weight: 900 }
.route svg { flex: 1; min-width: 0; height: 34px; fill: #c9452d; stroke: var(--ink); stroke-width: 2.4; stroke-linecap: round; stroke-linejoin: round }
.route path { fill: none }
.route .train { fill: #e2a93f }
label { display: block; margin-top: 13px }
label > span, label[for] { font-size: 16px; font-weight: 900 }
label small { margin-left: 6px; font-size: 14px; font-weight: 700; letter-spacing: 0.08em; color: #8a6a44 }
input { width: 100%; height: 48px; margin-top: 3px; padding: 0 14px; font: inherit; font-size: 19px; color: var(--ink); background: #fffdf5; border: 3px solid var(--ink); border-radius: 15px 13px 16px 12px; box-shadow: inset 0 3px 0 #2b1f1814 }
.gate input:focus-visible { outline: 3px solid var(--red); outline-offset: 1px }
.secret { position: relative; display: block }
.secret input { padding-right: 70px }
.secret button { position: absolute; right: 8px; top: 11px; height: 32px; padding: 0 10px; font-size: 15px; font-weight: 900; color: #1f5075; border-radius: 10px }
.secret button:hover { background: #f6d98799 }
.gate .secret button:focus-visible { outline: 3px solid #1f5075; outline-offset: 0 }
.check { display: flex; gap: 10px; margin-top: 3px }
.check input { flex: 1; min-width: 0; margin: 0; letter-spacing: 0.2em }
.foot { display: flex; align-items: flex-start; justify-content: space-between; gap: 14px; margin-top: 10px; font-size: 16px; font-weight: 900 }
.foot a { flex: none; color: #1f5075; text-decoration: underline; text-underline-offset: 4px }
.foot a:focus-visible { outline: 3px solid var(--red); outline-offset: 2px }
.note { min-height: 24px; margin: 0; color: #46692c }
.note.bad { color: #a8301b }
dl { display: grid; gap: 8px; margin: 0 }
dt { font-size: 14px; color: #6d5434 }
dd { margin: 0; font-size: 19px; font-weight: 900; line-height: 1.25 }
.code { flex: 1; min-height: 44px; background: repeating-linear-gradient(90deg, #2b1f18 0 3px, #0000 3px 5px, #2b1f18 5px 6px, #0000 6px 10px, #2b1f18 10px 14px, #0000 14px 16px, #2b1f18 16px 18px, #0000 18px 23px) }

nav { display: flex; flex-wrap: wrap; justify-content: center; gap: 12px }
nav a, .shut { height: 50px; padding: 0 18px }

@media (max-width: 1000px) {
  /* The station stands above the ticket, on a plot further up the hill. */
  .world { --zoom: 1.52; --at: 60vw; --down: 25vh; --x: 0.7528; --y: 0.4701; --tall: 18% }
  .world .balloon { left: 68.6%; top: 32.5%; height: 10% }
  .world .cloud { display: none }
  .front { padding: 18px 16px }
  .front::before { margin-top: max(0px, 100dvh - 684px - 6vh) }
  .halves { width: min(620px, 100%) }
  .ticket { width: min(620px, 100%) }
}
@media (max-width: 620px) {
  .world { --down: 22vh; --tall: 17% }
  .front { gap: 14px }

  h1 { font-size: 42px; -webkit-text-stroke-width: 8px }
  header p { font-size: 16px; -webkit-text-stroke-width: 4px }
  .halves { flex-direction: column; width: 100% }
  .large .face { padding: 16px 20px 12px; border-radius: 20px 18px 0 0; -webkit-mask-image: radial-gradient(circle at 0 100%, var(--cut)), radial-gradient(circle at 100% 100%, var(--cut)); mask-image: radial-gradient(circle at 0 100%, var(--cut)), radial-gradient(circle at 100% 100%, var(--cut)) }
  .stub { width: 100%; margin: -3px 0 0 }
  .stub .face { gap: 10px; padding: 14px 20px 22px; border-left: 0; border-top: 3px dashed #2b1f1899; border-radius: 0 0 18px 20px; -webkit-mask-image: radial-gradient(circle at 0 0, var(--cut)), radial-gradient(circle at 100% 0, var(--cut)); mask-image: radial-gradient(circle at 0 0, var(--cut)), radial-gradient(circle at 100% 0, var(--cut)) }
  dl { grid-template-columns: 1fr 1fr }
  .code { display: none }
  .route { font-size: 21px }
  nav a { height: 46px; padding: 0 14px }
}
@media (min-width: 1001px) and (max-height: 640px) {
  .front { gap: 14px }
  h1 { font-size: 44px }
}
@media (prefers-reduced-motion: reduce) {
  .world img { animation: none }
}
</style>
