<template>
  <div class="toon table" :style="{ backgroundImage: `url(${picture('chart')})` }">
    <div ref="book" class="book">
      <section class="page paper left" aria-hidden="true">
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
        <div v-if="stamped" class="mark"><b>准予出发</b><span lang="en">DEPARTURE</span><i>{{ today }}</i></div>
      </section>

      <section v-if="!open" class="page paper right closed">
        <h1>现在不开放注册</h1>
        <p>需要账号请联系管理员。已经有账号的话，照常登录就行。</p>
        <RouterLink class="toon-key" to="/login">去登录</RouterLink>
      </section>
      <form v-else class="page paper right" novalidate aria-label="注册" @submit.prevent="onSubmit">
        <h1>办一本新护照</h1>
        <label>
          <span>用户名</span>
          <input ref="nameField" v-model="username" name="username" autocomplete="username" maxlength="32" :aria-invalid="wrong === 'username'" aria-describedby="name-hint" />
          <small id="name-hint">3 到 32 个字符</small>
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
        <button type="submit" class="toon-key is-go" :disabled="loading || stamped">{{ stamped ? '护照办好了' : loading ? '正在办理…' : '盖章，注册' }}</button>
        <p class="other">已经有护照？<RouterLink to="/login">去登录</RouterLink></p>
      </form>
    </div>
    <img ref="stamp" class="stamp" :src="picture('stamp')" alt="" draggable="false" />
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, onUnmounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { signUpOpen } from '../../api/account'
import { useAuthStore } from '../../stores/auth'
import { picture } from '../../world/pictures'
import { useToonStyle } from '../../world/toon'
import MailProof from './MailProof.vue'

useToonStyle()
const auth = useAuthStore()
const router = useRouter()
const calm = window.matchMedia('(prefers-reduced-motion: reduce)').matches

const username = ref('')
const email = ref('')
const code = ref('')
const password = ref('')
const shown = ref(false)
const loading = ref(false)
const stamped = ref(false)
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
const stamp = ref<HTMLElement>()
const nameField = ref<HTMLInputElement>()
const wordField = ref<HTMLInputElement>()
const mailField = ref<HTMLInputElement>()
let alive = true
const wait = (ms: number) => new Promise((resolve) => setTimeout(resolve, calm ? 0 : ms))

function refuse(message: string, field: 'username' | 'password' | 'email' | '') {
  error.value = message
  wrong.value = field
  if (field) ({ username: nameField, password: wordField, email: mailField })[field].value?.focus()
}

async function onSubmit() {
  if (loading.value || stamped.value) return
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
  await press()
  await wait(1100)
  // He may have followed a link in the meantime.
  if (alive) await router.push({ name: 'login', state: { newcomer: name } })
}

/** The stamp comes down on the passport page and leaves its mark. */
async function press() {
  if (calm) {
    stamped.value = true
    return
  }
  const from = stamp.value!.getBoundingClientRect()
  const page = book.value!.querySelector('.left')!.getBoundingClientRect()
  const x = page.left + page.width * 0.66 - (from.left + from.width / 2)
  const y = page.top + page.height * 0.62 - (from.top + from.height * 0.86)
  stamp.value!.animate([
    { transform: 'none', easing: 'cubic-bezier(0.3, 0, 0.3, 1)' },
    { transform: `translate(${x}px, ${y - 90}px) rotate(-10deg) scale(1.16)`, offset: 0.4, easing: 'cubic-bezier(0.7, 0, 1, 0.6)' },
    { transform: `translate(${x}px, ${y}px) rotate(-10deg) scale(1, 0.94)`, offset: 0.55 },
    { transform: `translate(${x}px, ${y}px) rotate(-10deg)`, offset: 0.68, easing: 'cubic-bezier(0.4, 0, 0.4, 1)' },
    { transform: 'none' },
  ], { duration: 1150 })
  await wait(640)
  stamped.value = true
  book.value?.animate({ transform: ['none', 'translateY(7px) rotate(-0.5deg)', 'translateY(-2px)', 'none'] }, 260)
}

onMounted(() => nameField.value?.focus())
onUnmounted(() => { alive = false })
</script>

<style scoped>
.table { display: flex; flex-direction: column; align-items: center; justify-content: center; min-height: 100vh; min-height: 100dvh; padding: 24px 16px; overflow: clip; background: #b9cfc0 center / cover }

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


.mark { position: absolute; left: 41%; top: 52%; display: grid; justify-items: center; padding: 5px 18px 7px; color: #b5341f; border: 4px double #b5341f; border-radius: 12px; transform: rotate(-10deg); mix-blend-mode: multiply; opacity: 0.86; line-height: 1.25 }
.mark b { font-size: 25px; font-weight: 900; letter-spacing: 0.12em }
.mark span { font-size: 14px; letter-spacing: 0.2em }
.mark i { font-size: 15px; font-style: normal }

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
.other { margin: 20px 0 0; text-align: center }
.other a { font-weight: 900; color: #1f5075; text-decoration: underline; text-underline-offset: 4px }

.stamp { position: absolute; right: 2.5vw; bottom: 4vh; z-index: 3; width: clamp(120px, 12vw, 190px); filter: drop-shadow(0 12px 10px #2b1f1866); pointer-events: none }

@media (max-width: 860px) {
  .table { justify-content: flex-start; background-position: 30% center }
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
  .mark { left: auto; right: 10px; top: 30px; padding: 2px 10px 4px }
  .mark b { font-size: 19px }
  h1 { font-size: 23px; margin: 0 }
  label { margin-top: 8px }
  .stamp { right: 10px; bottom: auto; top: 8px; width: 84px; opacity: 0 }
}
@media (min-width: 861px) and (max-height: 640px) {
  .table { padding: 10px 16px }
  .page { padding-block: 14px 16px }
  label { margin-top: 5px }
  .bad { margin: 3px 0 }
  .other { margin-top: 15px }
}
@media (prefers-reduced-motion: reduce) {
  .photo b { animation: none }
}
</style>
