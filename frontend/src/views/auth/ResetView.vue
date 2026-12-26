<template>
  <div class="toon desk">
    <img class="room" :src="picture('room-hotel')" alt="" draggable="false" />
    <div class="hanger">
      <main class="tag paper">
        <i class="hole" aria-hidden="true" />
        <svg class="string" viewBox="0 0 270 90" preserveAspectRatio="none" aria-hidden="true"><path d="M0 34C60 82 170 84 256 40" fill="none" stroke="#2b1f18" stroke-width="9" vector-effect="non-scaling-stroke" /><path d="M0 34C60 82 170 84 256 40" fill="none" stroke="#c9452d" stroke-width="4" vector-effect="non-scaling-stroke" /></svg>
        <svg class="key" :class="{ turned: done }" viewBox="0 0 100 190" aria-hidden="true">
          <path d="M43 74h14v100l-7 10-7-10zM57 130h20v12h-8v8h8v14H57z" fill="#e2a93f" stroke="#2b1f18" stroke-width="5" stroke-linejoin="round" />
          <path d="M48 82v84" stroke="#fff0bd" stroke-width="3" stroke-linecap="round" />
          <path fill-rule="evenodd" d="M50 6a36 36 0 1 0 .1 0zM50 26a16 16 0 1 1-.1 0z" fill="#e2a93f" stroke="#2b1f18" stroke-width="5" />
          <path d="M23 40a28 28 0 0 1 16-23" fill="none" stroke="#fff0bd" stroke-width="4" stroke-linecap="round" />
          <path d="M38 78h24v9H38z" fill="#c98a2b" stroke="#2b1f18" stroke-width="4" stroke-linejoin="round" />
        </svg>
        <template v-if="!done">
          <h1>重设密码</h1>
          <p class="lead">钥匙丢了？用注册时的邮箱，在前台配一把新的。</p>
          <form novalidate aria-label="重设密码" @submit.prevent="onSubmit">
            <label>
              <span>注册用的邮箱</span>
              <input ref="mailField" v-model="email" class="toon-field" name="email" type="email" autocomplete="email" maxlength="128" />
            </label>
            <MailProof v-model="code" purpose="reset" :email="email" @problem="error = $event" />
            <label>
              <span>新密码 <small>6 到 64 个字符</small></span>
              <span class="secret">
                <input ref="wordField" v-model="password" class="toon-field" name="password" :type="shown ? 'text' : 'password'" autocomplete="new-password" maxlength="64" />
                <button type="button" :aria-pressed="shown" @click="shown = !shown">{{ shown ? '隐藏' : '显示' }}</button>
              </span>
            </label>
            <p class="bad" role="alert">{{ error }}</p>
            <button type="submit" class="toon-key is-go" :disabled="saving">{{ saving ? '正在配钥匙…' : '换上新密码' }}</button>
          </form>
          <p class="other">想起来了？<RouterLink to="/login">去登录</RouterLink></p>
        </template>
        <div v-else class="ready" role="status">
          <h1>新钥匙配好了</h1>
          <p>你的用户名是</p>
          <strong>{{ done }}</strong>
          <p>其他设备已经退出，要用新密码重新登录。</p>
          <button ref="onward" type="button" class="toon-key is-go" @click="router.push({ name: 'login', state: { newcomer: done, renewed: true } })">去登录</button>
        </div>
      </main>
    </div>
  </div>
</template>

<script setup lang="ts">
import { nextTick, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { resetPassword } from '../../api/account'
import { picture } from '../../world/pictures'
import { useToonStyle } from '../../world/toon'
import MailProof from './MailProof.vue'

useToonStyle()
const router = useRouter()
const email = ref('')
const code = ref('')
const password = ref('')
const shown = ref(false)
const saving = ref(false)
const error = ref('')
/** The name of the account, as soon as it has its new password */
const done = ref('')
const mailField = ref<HTMLInputElement>()
const wordField = ref<HTMLInputElement>()
const onward = ref<HTMLButtonElement>()

async function onSubmit() {
  if (saving.value) return
  error.value = !email.value.trim() ? '请填写注册用的邮箱' : !/^\s*\d{6}\s*$/.test(code.value) ? '请先发送邮箱验证码，再填写收到的 6 位数字'
    : password.value.length < 6 ? '新密码至少要 6 个字符' : ''
  if (error.value) return (email.value.trim() ? wordField : mailField).value?.focus()
  saving.value = true
  try {
    done.value = await resetPassword(email.value.trim(), code.value.trim(), password.value)
    await nextTick()
    onward.value?.focus()
  } catch (e) {
    error.value = e instanceof Error ? e.message : '没有换成，请重试'
  } finally {
    saving.value = false
  }
}

onMounted(() => mailField.value?.focus())
</script>

<style scoped>
.desk { display: flex; min-height: 100vh; min-height: 100dvh; padding: 20px 16px 34px; overflow: clip; background: #8fae98 }
.room { position: fixed; inset: 0; width: 100%; height: 100%; object-fit: cover; object-position: 50% 30% }
.hanger { position: relative; width: min(500px, 100%); margin: auto }
/* The string starts in the hole of the tag, and the key hangs over its shoulder. */
.string { position: absolute; left: 50%; top: 0; width: calc(50% + 14px); height: 90px; pointer-events: none }
.key { position: absolute; right: -52px; top: 14px; width: 88px; filter: drop-shadow(0 9px 5px #2b1f1866); transform: rotate(-9deg); transform-origin: 50% 20%; transition: transform 0.9s cubic-bezier(0.3, 2.6, 0.5, 1); pointer-events: none }
.key.turned { transform: rotate(14deg) }
.tag { position: relative; padding: 68px 42px 28px; border: 4px solid var(--ink); border-radius: 90px 90px 28px 26px / 74px 74px 26px 28px; box-shadow: inset 0 0 0 5px #fff7e2, inset 0 0 0 7px #c9452d, 0 8px 0 var(--ink), 0 26px 40px #2b1f1880 }
.hole { position: absolute; left: 50%; top: 14px; width: 46px; height: 46px; margin-left: -23px; background: #6b4a30; border: 4px solid var(--ink); border-radius: 50%; box-shadow: 0 0 0 5px #e2a93f }
h1 { margin: 6px 0 0; font-size: 32px; font-weight: 900; line-height: 1.3; letter-spacing: 0.06em; text-align: center }
.lead { margin: 0 0 6px; font-size: 17px; text-align: center; color: var(--soft) }
label { display: block; margin-top: 13px }
label > span:first-child { font-weight: 900 }
small { font-size: 14px; font-weight: 600; color: var(--soft) }
.secret { position: relative; display: block }
.secret input { padding-right: 70px }
.secret button { position: absolute; right: 8px; top: 8px; height: 32px; padding: 0 10px; font-size: 15px; font-weight: 900; color: #1f5075; border-radius: 10px }
.secret button:hover { background: #f6d98799 }
.bad { min-height: 24px; margin: 8px 0; font-weight: 900; color: #a8301b }
.other { margin: 20px 0 0; text-align: center }
.other a { font-weight: 900; color: #1f5075; text-decoration: underline; text-underline-offset: 4px }
.ready { padding: 4px 0 10px; font-size: 18px; text-align: center }
.ready p { margin: 14px 0 0 }
.ready strong { display: block; font-size: 36px; line-height: 1.3; font-weight: 900; overflow-wrap: anywhere }
.ready .toon-key { margin-top: 22px }
@media (max-width: 620px) {
  .tag { padding: 66px 22px 24px; border-radius: 60px 60px 24px 22px }
  .string { width: calc(50% - 30px) }
  .key { right: 6px; top: 24px; width: 48px }
  h1 { font-size: 27px }
  .lead { font-size: 16px }
}
@media (prefers-reduced-motion: reduce) { .key { transition: none } }
</style>
