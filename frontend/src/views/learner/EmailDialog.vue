<template>
  <ToonDialog :label="title" @close="$emit('close')">
    <h2>{{ title }}</h2>
    <form novalidate @submit.prevent="save">
      <label>新邮箱<input v-model="email" class="toon-field" type="email" autocomplete="email" maxlength="128" /></label>
      <MailProof v-model="code" :email="email" @problem="failure = $event" />
      <label>现在的密码<input v-model="password" class="toon-field" type="password" autocomplete="current-password" maxlength="64" /></label>
      <p class="bad" role="alert">{{ failure }}</p>
      <button type="submit" class="toon-key is-go" :disabled="saving">{{ saving ? '正在更换…' : '确定' }}</button>
      <p class="hint">忘记密码时，验证码会寄到这个邮箱。</p>
    </form>
  </ToonDialog>
</template>

<script setup lang="ts">
import { computed, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { changeEmail } from '../../api/account'
import type { Profile } from '../../api/management'
import ToonDialog from '../../world/ToonDialog.vue'
import MailProof from '../auth/MailProof.vue'

const props = defineProps<{ current: string | null }>()
const emit = defineEmits<{ close: []; changed: [profile: Profile] }>()
const title = computed(() => (props.current ? '更换邮箱' : '绑定邮箱'))
const email = ref('')
const code = ref('')
const password = ref('')
const failure = ref('')
const saving = ref(false)

async function save() {
  if (saving.value) return
  failure.value = !email.value.trim() ? '请填写新邮箱' : !/^\s*\d{6}\s*$/.test(code.value) ? '请先发送邮箱验证码，再填写收到的 6 位数字'
    : !password.value ? '请输入现在的密码' : ''
  if (failure.value) return
  saving.value = true
  try {
    emit('changed', await changeEmail(email.value.trim(), code.value.trim(), password.value))
    emit('close')
    ElMessage.success('邮箱已更新')
  } catch (e) {
    failure.value = e instanceof Error ? e.message : '更换失败，请重试'
  } finally {
    saving.value = false
  }
}
</script>

<style scoped>
h2 { margin: 0; font-size: 28px; font-weight: 900 }
label { display: block; margin-top: 12px; font-weight: 900 }
.bad { min-height: 24px; margin: 10px 0; font-weight: 900; color: #a03325 }
.hint { margin: 18px 0 0; font-size: 16px; color: var(--soft) }
</style>
