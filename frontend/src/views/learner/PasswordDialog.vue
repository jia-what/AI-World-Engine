<template>
  <ToonDialog label="修改密码" @close="$emit('close')">
    <h2>修改密码</h2>
    <form novalidate @submit.prevent="save">
      <!-- Tells a password manager whose password this is. -->
      <input class="who" type="text" autocomplete="username" :value="auth.username" readonly tabindex="-1" aria-hidden="true" />
      <label>现在的密码<input v-model="current" class="toon-field" type="password" autocomplete="current-password" maxlength="64" /></label>
      <label>新密码<input v-model="next" class="toon-field" type="password" autocomplete="new-password" maxlength="64" placeholder="6–64 位" /></label>
      <label>再输一次新密码<input v-model="again" class="toon-field" type="password" autocomplete="new-password" maxlength="64" /></label>
      <p class="bad" role="alert">{{ failure }}</p>
      <button type="submit" class="toon-key is-go" :disabled="saving">{{ saving ? '正在修改…' : '确定修改' }}</button>
      <p class="hint">改好后这里保持登录，其他设备需要用新密码重新登录。</p>
    </form>
  </ToonDialog>
</template>

<script setup lang="ts">
import { ref } from 'vue'
import { ElMessage } from 'element-plus'
import { changePassword } from '../../api/management'
import { useAuthStore } from '../../stores/auth'
import ToonDialog from '../../world/ToonDialog.vue'

const emit = defineEmits<{ close: [] }>()
const auth = useAuthStore()
const current = ref('')
const next = ref('')
const again = ref('')
const failure = ref('')
const saving = ref(false)

async function save() {
  if (saving.value) return
  failure.value = !current.value ? '请输入现在的密码'
    : next.value.length < 6 ? '新密码至少 6 位'
      : next.value === current.value ? '新密码不能和现在的一样'
        : next.value !== again.value ? '两次输入的新密码不一样' : ''
  if (failure.value) return
  saving.value = true
  try {
    auth.renew(await changePassword(current.value, next.value))
    emit('close')
    ElMessage.success('密码已修改')
  } catch (e) {
    failure.value = e instanceof Error ? e.message : '修改失败，请重试'
  } finally {
    saving.value = false
  }
}
</script>

<style scoped>
h2 { margin: 0; font-size: 28px; font-weight: 900 }
.who { position: absolute; width: 1px; height: 1px; padding: 0; border: 0; opacity: 0; pointer-events: none }
label { display: block; margin-top: 12px; font-weight: 900 }
.bad { min-height: 24px; margin: 10px 0; font-weight: 900; color: #a03325 }
.hint { margin: 18px 0 0; font-size: 16px; color: var(--soft) }
</style>
