<template>
  <form class="editor" @submit.prevent="save">
    <h2>{{ details ? '编辑情景' : '新建情景' }}</h2>
    <div class="fields">
      <label v-for="field in fields" :key="field.key" :class="{ wide: field.multiline }">
        <span>{{ field.label }}</span>
        <el-input v-model="content[field.key]" :type="field.multiline ? 'textarea' : 'text'"
          :rows="3" :maxlength="field.max" :disabled="saving" />
      </label>
      <label>
        <span>难度</span>
        <el-select v-model="content.difficulty" :disabled="saving" aria-label="难度">
          <el-option v-for="level in levels" :key="level" :label="level" :value="level" />
        </el-select>
      </label>
      <div class="place wide">
        <img :src="picture(content.place ? `p-${placeKey(content.place)}` : 'p-plot')" alt="" />
        <label>
          <span>地点（闯关地图上的建筑）</span>
          <el-select v-model="content.place" :disabled="saving" :empty-values="[undefined]" aria-label="地点">
            <el-option v-if="!details" label="自动分配一种通用小屋" :value="null" />
            <el-option-group v-for="group in placeGroups" :key="group.label" :label="group.label">
              <el-option v-for="[key, place] in group.places" :key="key" :label="place.name" :value="key">
                <span class="choice"><img :src="picture(`p-${key}`)" alt="" loading="lazy" />{{ place.name }}</span>
              </el-option>
            </el-option-group>
          </el-select>
        </label>
      </div>
    </div>

    <details class="configuration">
      <summary>规则与完成条件</summary>
      <p>任务编号要在初始状态与完成条件中保持一致。规则中的 taskLabels 是学习者看到的任务名称，按数组顺序显示；taskExamples 是没有 AI 时提示用的英文例句。模拟模式可在规则中为每项必做任务指定关键词。</p>
      <label v-for="field in configurations" :key="field.key">
        <span>{{ field.label }}</span>
        <textarea v-model="config[field.key]" :disabled="saving" maxlength="12000" :spellcheck="false" />
      </label>
    </details>

    <p v-if="error" class="error" role="alert">{{ error }}</p>
    <div class="actions">
      <el-button :disabled="saving" @click="emit('cancel')">取消</el-button>
      <el-button type="primary" native-type="submit" :loading="saving">
        {{ details ? '保存为新版本' : '保存草稿' }}
      </el-button>
    </div>
  </form>
</template>

<script setup lang="ts">
import { reactive, ref } from 'vue'
import { saveScenario, type ScenarioDetails, type ScenarioDraft } from '../../api/management'
import { picture } from '../../world/pictures'
import { placeKey, PLACES } from '../../world/places'

const props = defineProps<{ details: ScenarioDetails | null }>()
const emit = defineEmits<{ cancel: []; saved: [created: boolean] }>()

const base: ScenarioDraft = {
  versionId: null, title: '', summary: '', difficulty: 'A2', topic: '', background: '',
  learnerRole: '', aiRole: '', communicationGoal: '', openingText: '',
  rules: {
    language: 'en',
    mustStayInRole: true,
    taskLabels: [{ key: 'achievedGoal', label: '达成沟通目标' }],
    taskExamples: { achievedGoal: 'Thank you for your help.' },
    taskDescriptions: { achievedGoal: 'The learner accomplished the communication goal.' },
    demoKeywords: { achievedGoal: ['thank you'] },
  },
  initialState: { taskProgress: { achievedGoal: false }, facts: {}, completionStatus: 'in_progress' },
  completionRules: { requiredFlags: ['achievedGoal'], maxExtraTurns: 2 },
  place: null,
}

const placeGroups = [
  { label: '专用建筑', places: Object.entries(PLACES).filter(([, place]) => !place.common) },
  { label: '通用小屋', places: Object.entries(PLACES).filter(([, place]) => place.common) },
]
const levels = ['A1', 'A2', 'B1', 'B2', 'C1', 'C2']
type TextField = 'title' | 'topic' | 'learnerRole' | 'aiRole' | 'summary'
  | 'background' | 'communicationGoal' | 'openingText'

const fields: ReadonlyArray<{ key: TextField; label: string; max: number; multiline?: boolean }> = [
  { key: 'title', label: '情景名称', max: 128 },
  { key: 'topic', label: '主题', max: 64 },
  { key: 'learnerRole', label: '学习者角色', max: 128 },
  { key: 'aiRole', label: 'AI 角色', max: 128 },
  { key: 'summary', label: '简介', max: 512, multiline: true },
  { key: 'background', label: '背景', max: 4000, multiline: true },
  { key: 'communicationGoal', label: '沟通目标', max: 512, multiline: true },
  { key: 'openingText', label: '英文开场', max: 1500, multiline: true },
]

const configurations = [
  { key: 'rules', label: '情景规则（JSON）' },
  { key: 'initialState', label: '初始状态（JSON）' },
  { key: 'completionRules', label: '完成条件（JSON）' },
] as const

const content = reactive({ ...(props.details?.draft ?? base) })
const config = reactive({
  rules: JSON.stringify(content.rules, null, 2),
  initialState: JSON.stringify(content.initialState, null, 2),
  completionRules: JSON.stringify(content.completionRules, null, 2),
})
const saving = ref(false)
const error = ref('')

function parseObject(text: string, label: string): Record<string, unknown> {
  try {
    const value: unknown = JSON.parse(text)
    if (value && typeof value === 'object' && !Array.isArray(value)) {
      return value as Record<string, unknown>
    }
  } catch {
    // Use the field label in the error below.
  }
  throw new Error(`${label}必须填写合法的 JSON 对象。`)
}

async function save() {
  if (saving.value) return
  error.value = ''
  saving.value = true
  try {
    const payload = { ...content }
    for (const field of fields) {
      const value = content[field.key].trim()
      if (!value) throw new Error(`请填写${field.label}。`)
      payload[field.key] = value
    }
    for (const field of configurations) {
      payload[field.key] = parseObject(config[field.key], field.label)
    }
    await saveScenario(props.details?.scenarioId ?? null, payload)
    emit('saved', props.details === null)
  } catch (failure) {
    error.value = failure instanceof Error ? failure.message : '情景保存失败'
  } finally {
    saving.value = false
  }
}
</script>

<style scoped>
h2 { color: #17365d; margin: 0 0 16px; font-size: 18px; }
.fields { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 12px 16px; }
label { display: grid; gap: 5px; color: #334155; }
label span { font-weight: 550; }
.wide { grid-column: 1 / -1; }
.place { display: flex; align-items: center; gap: 16px; }
.place > img { width: 88px; height: 88px; border-radius: 10px; background: #e6eed6; }
.place label { flex: 1; max-width: 360px; }
.choice { display: flex; align-items: center; gap: 10px; }
.choice img { width: 32px; height: 32px; }
.configuration { margin: 18px 0; padding: 12px; border: 1px solid #dbe6f0; border-radius: 8px; }
.configuration summary { color: #17365d; cursor: pointer; font-weight: 600; }
.configuration p { color: #486078; font-size: 14px; }
.configuration label + label { margin-top: 12px; }
.configuration textarea {
  width: 100%;
  min-height: 122px;
  resize: vertical;
  padding: 8px;
  border: 1px solid #bacbdc;
  border-radius: 6px;
  background: #f6f9fc;
  color: #17365d;
  font: 13px/1.45 Consolas, monospace;
}
.actions { display: flex; justify-content: flex-end; }
.error { color: #a82020; }
@media (max-width: 560px) { .fields { grid-template-columns: 1fr; } }
</style>
