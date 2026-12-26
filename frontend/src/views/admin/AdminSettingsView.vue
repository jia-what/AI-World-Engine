<template>
  <section>
    <AdminHead title="系统设置" note="保存后马上生效，不用重启。每次改动都会写进操作日志。" scene="room-greenhouse" :focus="50" />
    <div v-if="error" class="problem" role="alert">{{ error }}<el-button v-if="!form" @click="load">重新加载</el-button></div>
    <form v-if="form && page" class="cards" @submit.prevent="save">
      <fieldset class="sheet" :disabled="saving">
        <legend><ToonIcon name="people" />注册</legend>
        <label class="switch"><input v-model="form.signUpOpen" type="checkbox" role="switch" /><i aria-hidden="true" /><b>{{ form.signUpOpen ? '开放注册' : '关闭注册' }}</b></label>
        <p>{{ form.signUpOpen ? '任何人都可以用邮箱注册账号。' : '新用户不能注册，已有的账号照常登录。' }}</p>
      </fieldset>
      <fieldset class="sheet" :disabled="saving">
        <legend><ToonIcon name="spark" />AI 使用上限</legend>
        <label class="switch"><input v-model="limited" type="checkbox" role="switch" /><i aria-hidden="true" /><b>{{ limited ? '限制次数' : '不限制' }}</b></label>
        <label v-if="limited" class="amount">每人每天最多<input v-model.number="limit" class="toon-field" type="number" min="1" max="10000" required />次</label>
        <p>对话一轮、一次提示、一次纠错都各算一次。用完后当天不能再用 AI，第二天恢复。</p>
      </fieldset>
      <fieldset v-if="form.ownScenarios !== undefined" class="sheet" :disabled="saving">
        <legend><ToonIcon name="pen" />学习者自建情景</legend>
        <label class="switch"><input v-model="form.ownScenarios" type="checkbox" role="switch" /><i aria-hidden="true" /><b>{{ form.ownScenarios ? '可以自己写' : '不能写新的' }}</b></label>
        <label v-if="form.ownScenarios" class="amount">每人每天最多<input v-model.number="form.ownDaily" class="toon-field" type="number" min="1" max="20" required />个</label>
        <p>{{ form.ownScenarios ? '学习者写一句话，AI 写成只有本人能练的情景。' : '已经写好的还能继续练。' }}在“情景管理”的“学习者自建”里可以查看和下架。</p>
      </fieldset>
      <fieldset class="sheet" :disabled="saving">
        <legend><ToonIcon name="flag" />新账号的每日目标</legend>
        <label class="amount">每天对话<input v-model.number="form.dailyTurns" class="toon-field" type="number" min="1" max="100" required />轮</label>
        <label class="amount">每天复习<input v-model.number="form.dailyReviews" class="toon-field" type="number" min="1" max="100" required />项</label>
        <p>只用于以后注册的账号。学习者可以在个人资料里改成自己的。</p>
      </fieldset>
      <div class="sheet">
        <h2><ToonIcon name="lock" />服务状态</h2>
        <dl>
          <div><dt>AI 模型</dt><dd><span class="state" :class="page.aiModel ? 'is-on' : 'is-wait'">{{ page.aiModel ?? '演示模式' }}</span></dd></div>
          <div><dt>发信邮箱</dt><dd><span class="state" :class="page.mailReady ? 'is-on' : 'is-wait'">{{ page.mailReady ? '已设置' : '还没设置' }}</span></dd></div>
        </dl>
        <p>密钥和邮箱授权码只写在服务器的本地配置里，这里看不到也改不了。{{ page.mailReady ? '' : '没有邮箱时，验证码只写进后端日志。' }}</p>
      </div>
      <div class="save">
        <el-button type="primary" native-type="submit" size="large" :loading="saving" :disabled="!changed">{{ changed ? '保存设置' : '没有改动' }}</el-button>
        <el-button v-if="changed" size="large" :disabled="saving" @click="show(page)">撤销改动</el-button>
      </div>
    </form>
  </section>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { getSettings, saveSettings, type SettingsPage, type SystemSettings } from '../../api/management'
import ToonIcon from '../../world/ToonIcon.vue'
import AdminHead from './AdminHead.vue'

const page = ref<SettingsPage | null>(null)
const form = ref<SystemSettings | null>(null)
/** The number stays in its field while the limit is off. */
const limited = ref(true)
const limit = ref(200)
const saving = ref(false)
const error = ref('')
const next = computed(() => form.value && { ...form.value, aiDailyLimit: limited.value ? limit.value : 0 })
const changed = computed(() => JSON.stringify(next.value) !== JSON.stringify(page.value?.settings))

function show(answer: SettingsPage) {
  page.value = answer
  form.value = { ...answer.settings }
  limited.value = answer.settings.aiDailyLimit > 0
  if (limited.value) limit.value = answer.settings.aiDailyLimit
}

async function load() {
  error.value = ''
  try {
    show(await getSettings())
  } catch (failure) {
    error.value = failure instanceof Error ? failure.message : '设置加载失败'
  }
}

async function save() {
  if (saving.value) return
  saving.value = true
  error.value = ''
  try {
    show(await saveSettings(next.value!))
    ElMessage.success('设置已保存，马上生效')
  } catch (failure) {
    error.value = failure instanceof Error ? failure.message : '设置保存失败'
  } finally {
    saving.value = false
  }
}
onMounted(load)
</script>

<style scoped>
.cards { display: grid; grid-template-columns: repeat(auto-fit, minmax(min(100%, 440px), 1fr)); gap: 20px 18px }
fieldset { min-width: 0; margin: 0 }
.sheet { padding: 18px 22px 20px }
legend { float: left; width: 100%; padding: 0 }
legend, h2 { display: flex; align-items: center; gap: 10px; margin: 0 0 14px; font-size: 21px; font-weight: 900 }
legend + * { clear: both }
p { margin: 12px 0 0; font-size: 16px; color: var(--soft) }
.amount { display: flex; align-items: center; gap: 11px; margin-top: 12px; font-size: 18px; font-weight: 900 }
legend + .amount { margin-top: 0 }
.amount input { width: 122px; text-align: center }
.switch { position: relative; display: inline-flex; align-items: center; gap: 13px; font-size: 18px; cursor: pointer }
.switch input { position: absolute; inset: 0; width: 100%; height: 100%; margin: 0; opacity: 0; cursor: inherit }
.switch i { position: relative; width: 66px; height: 36px; background: #d8cfba; border: 3px solid var(--ink); border-radius: 19px; transition: background 0.2s }
.switch i::after { content: ''; position: absolute; left: 3px; top: 3px; width: 24px; height: 24px; background: #fffaf0; border: 2.5px solid var(--ink); border-radius: 50%; transition: transform 0.2s }
.switch input:checked + i { background: var(--on) }
.switch input:checked + i::after { transform: translateX(30px) }
.switch input:focus-visible + i { outline: 3px solid var(--blue); outline-offset: 2px }
dl { display: grid; gap: 11px; margin: 0 }
dl div { display: flex; align-items: center; gap: 14px }
dt { min-width: 86px; font-size: 18px; font-weight: 900 }
dd { margin: 0 }
.save { grid-column: 1 / -1; display: flex; gap: 12px }
.save .el-button { height: 48px; padding: 0 26px; font-size: 18px }
@media (prefers-reduced-motion: reduce) { .switch i, .switch i::after { transition: none } }
</style>
