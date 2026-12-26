<template>
  <div class="proof">
    <template v-if="!sentTo">
      <template v-if="purpose">
        <label :for="field">图形验证码 <small>填对才能发送邮件</small></label>
        <div class="row">
          <input :id="field" ref="captchaField" v-model="captcha" class="toon-field" autocomplete="off" autocapitalize="characters" spellcheck="false" maxlength="4" @keydown.enter.prevent="send" />
          <CaptchaPicture ref="picture" />
        </div>
      </template>
      <button type="button" class="toon-key post" :disabled="sending" @click="send">{{ sending ? '正在发送…' : '发送邮箱验证码' }}</button>
    </template>
    <template v-else>
      <label :for="field">邮箱验证码 <small>{{ note }}</small></label>
      <div class="row">
        <input :id="field" ref="codeField" v-model="code" class="toon-field code" inputmode="numeric" autocomplete="one-time-code" maxlength="6" />
        <button type="button" class="toon-link again" :disabled="wait > 0" @click="again">{{ wait > 0 ? `${wait} 秒后可重发` : '重新发送' }}</button>
      </div>
    </template>
  </div>
</template>

<script setup lang="ts">
import { computed, nextTick, onUnmounted, ref, useId, watch } from 'vue'
import { sendAddressCode, sendCode, type CodePurpose } from '../../api/account'
import CaptchaPicture from './CaptchaPicture.vue'

/**
 * Proves that a mailbox belongs to the learner: first the picture, then the six digits from the mail.
 * Without a purpose the learner is signed in already, and no picture is needed.
 */
const props = defineProps<{ email: string; purpose?: CodePurpose }>()
const emit = defineEmits<{ problem: [message: string] }>()
const code = defineModel<string>({ required: true })

const PAUSE = 60
/** The server does not tell whether an address belongs to an account, so for a new password neither can this. */
const note = computed(() => {
  if (props.purpose === 'reset') return mailed.value ? '绑定过这个邮箱才会收到，10 分钟内有效' : '绑定过这个邮箱，后端日志里才有'
  return mailed.value ? '已经寄出，10 分钟内有效' : '还没配置发信邮箱，验证码在后端日志里'
})
const field = useId()
const captcha = ref('')
const sending = ref(false)
const sentTo = ref('')
const mailed = ref(true)
const wait = ref(0)
const picture = ref<InstanceType<typeof CaptchaPicture>>()
const captchaField = ref<HTMLInputElement>()
const codeField = ref<HTMLInputElement>()
let clock: number | undefined

// A code belongs to one address.
watch(() => props.email.trim(), (email) => { if (sentTo.value && email !== sentTo.value) again() })

function again() {
  sentTo.value = ''
  captcha.value = ''
  code.value = ''
}

async function send() {
  if (sending.value) return
  const email = props.email.trim()
  emit('problem', '')
  if (!/^\S+@\S+\.\S+$/.test(email)) return emit('problem', '请先填写有效的邮箱')
  if (props.purpose && captcha.value.trim().length < 4) {
    emit('problem', '请填写图片里的 4 位验证码')
    return captchaField.value?.focus()
  }
  sending.value = true
  try {
    mailed.value = props.purpose ? await sendCode(props.purpose, email, picture.value?.id ?? '', captcha.value.trim()) : await sendAddressCode(email)
    sentTo.value = email
    count()
    await nextTick()
    codeField.value?.focus()
  } catch (e) {
    emit('problem', e instanceof Error ? e.message : '验证码没有发出去，请重试')
    captcha.value = ''
    void picture.value?.reload()
    captchaField.value?.focus()
  } finally {
    sending.value = false
  }
}

function count() {
  clearInterval(clock)
  wait.value = PAUSE
  clock = window.setInterval(() => { if (--wait.value <= 0) clearInterval(clock) }, 1000)
}
onUnmounted(() => clearInterval(clock))
</script>

<style scoped>
.proof { margin-top: 11px }
label { font-weight: 900 }
small { margin-left: 4px; font-size: 14px; font-weight: 600; color: var(--soft) }
.row { display: flex; align-items: center; gap: 10px; margin-top: 2px }
.toon-field { flex: 1; min-width: 0; height: 48px; letter-spacing: 0.18em }
.code { font-size: 21px; font-weight: 900; letter-spacing: 0.3em }
.post { height: 44px; margin: 10px 0 7px }
.again { height: 40px }
.again:disabled { color: var(--soft) }
</style>
