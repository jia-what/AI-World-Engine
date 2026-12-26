<template>
  <form @submit.prevent="save">
    <div class="sheet editor-top">
      <h1>预习素材：{{ material.title }}</h1>
      <el-button :disabled="saving" @click="emit('cancel')">取消</el-button>
      <el-button type="primary" native-type="submit" :loading="saving">保存素材</el-button>
      <p v-if="error" class="problem" role="alert">{{ error }}</p>
    </div>

    <section class="sheet">
      <div class="tabs" role="group" aria-label="素材类型">
        <button v-for="group in groups" :key="group.kind" type="button" :aria-pressed="shown === group" @click="shown = group">
          {{ group.name }}<b>{{ rows[group.kind].length }}</b>
        </button>
        <p>学习者开始对话前，会看到适合自己难度的内容。三类一起保存，保存后立即生效。</p>
      </div>
      <p v-if="!rows[shown.kind].length" class="empty">还没有{{ shown.name }}。</p>
      <div v-for="(row, index) in rows[shown.kind]" :key="row.id" class="row">
        <b class="number">{{ index + 1 }}</b>
        <div class="fields" :class="shown.kind">
          <label v-for="field in shown.fields" :key="field.key">
            <span>{{ field.label }}</span>
            <el-input v-model="row[field.key]" size="large" :aria-label="`第 ${index + 1} 条${field.label}`" :maxlength="field.max" :disabled="saving" />
          </label>
          <label>
            <span>适合难度</span>
            <el-select v-model="row.band" size="large" :disabled="saving" :empty-values="[undefined]" :aria-label="`第 ${index + 1} 条适合难度`">
              <el-option label="全部" :value="null" />
              <el-option v-for="band in BANDS" :key="band.key" :label="`${band.name} ${band.range}`" :value="band.key" />
            </el-select>
          </label>
        </div>
        <div class="row-actions">
          <button type="button" :disabled="saving || !index" :aria-label="`第 ${index + 1} 条上移`" @click="move(shown.kind, index, -1)"><ToonIcon name="up" :size="18" :weight="3.5" /></button>
          <button type="button" :disabled="saving || index === rows[shown.kind].length - 1" :aria-label="`第 ${index + 1} 条下移`" @click="move(shown.kind, index, 1)"><ToonIcon name="down" :size="18" :weight="3.5" /></button>
          <button type="button" class="out" :disabled="saving" :aria-label="`移除第 ${index + 1} 条`" @click="rows[shown.kind].splice(index, 1)"><ToonIcon name="close" :size="17" :weight="3.5" /></button>
        </div>
      </div>
      <el-button class="add" size="large" :disabled="saving || rows[shown.kind].length >= MAX_ROWS" @click="add(shown.kind)">
        <ToonIcon name="plus" :size="19" />{{ rows[shown.kind].length >= MAX_ROWS ? `${shown.name}最多 ${MAX_ROWS} 条` : `添加${shown.name}` }}
      </el-button>
    </section>
  </form>
</template>

<script setup lang="ts">
import { reactive, ref, shallowRef } from 'vue'
import { savePrepMaterial, type PrepItem, type PrepKind, type PrepMaterial } from '../../api/prep'
import ToonIcon from '../../world/ToonIcon.vue'
import { BANDS } from './bands'

const props = defineProps<{ material: PrepMaterial }>()
const emit = defineEmits<{ cancel: []; saved: [] }>()

type Row = { id: number; content: string; meaning: string; note: string; band: string | null }
type Field = { key: 'content' | 'meaning' | 'note'; label: string; max: number }

const MAX_ROWS = 20
const groups: { kind: PrepKind; name: string; fields: Field[] }[] = [
  { kind: 'word', name: '词汇', fields: [
    { key: 'content', label: '英文单词或短语', max: 64 },
    { key: 'meaning', label: '中文释义', max: 200 },
    { key: 'note', label: '例句（选填）', max: 500 },
  ] },
  { kind: 'sentence', name: '句型', fields: [
    { key: 'content', label: '英文句子', max: 300 },
    { key: 'meaning', label: '中文意思', max: 200 },
    { key: 'note', label: '用法说明（选填）', max: 500 },
  ] },
  { kind: 'culture', name: '文化提示', fields: [
    { key: 'content', label: '标题', max: 100 },
    { key: 'note', label: '内容', max: 500 },
  ] },
]

let nextId = 0
const toRow = (item?: PrepItem): Row => ({
  id: nextId++, content: item?.content ?? '', meaning: item?.meaning ?? '', note: item?.note ?? '',
  band: item?.band ?? null,
})
const rowsOf = (kind: PrepKind) => props.material.items.filter((item) => item.kind === kind).map(toRow)
const rows = reactive<Record<PrepKind, Row[]>>({
  word: rowsOf('word'), sentence: rowsOf('sentence'), culture: rowsOf('culture'),
})
const shown = shallowRef(groups[0])
const saving = ref(false)
const error = ref('')

function add(kind: PrepKind) {
  rows[kind].push(toRow())
}

function move(kind: PrepKind, index: number, step: -1 | 1) {
  const [row] = rows[kind].splice(index, 1)
  rows[kind].splice(index + step, 0, row)
}

async function save() {
  if (saving.value) return
  saving.value = true
  error.value = ''
  try {
    // The server checks every field and names the row that needs a change.
    const items = groups.flatMap(({ kind }) => rows[kind].map(({ content, meaning, note, band }) => ({
      kind, content, meaning: kind === 'culture' ? null : meaning, note, band,
    })))
    await savePrepMaterial(props.material.scenarioId, props.material.revision, items)
    emit('saved')
  } catch (failure) {
    error.value = failure instanceof Error ? failure.message : '素材保存失败'
  } finally {
    saving.value = false
  }
}
</script>

<style scoped>
section { padding: 16px 20px 20px }
.tabs { display: flex; flex-wrap: wrap; align-items: center; gap: 10px; margin-bottom: 8px }
.tabs p { margin: 0 0 0 8px; font-size: 16px; color: var(--soft) }
.tabs button { display: flex; align-items: center; gap: 9px; height: 44px; padding: 0 9px 0 17px; font-size: 18px; font-weight: 900; background: #fffaf0; border: 3px solid var(--ink); border-radius: 17px 15px 18px 14px }
.tabs button:hover { background: #f6e9c4 }
.tabs [aria-pressed='true'], .tabs [aria-pressed='true']:hover { background: var(--yellow) }
.tabs b { min-width: 28px; line-height: 26px; color: #fff7e2; background: var(--ink); border-radius: 10px }
.empty { margin: 0; padding: 20px 0; font-size: 17px; color: var(--soft) }
.row { display: flex; align-items: flex-end; gap: 14px; padding: 14px 0 }
.row + .row { border-top: 2px solid #e2d5b4 }
.number { flex: none; min-width: 34px; margin-bottom: 4px; line-height: 32px; text-align: center; background: #ece2c6; border-radius: 11px }
.fields { flex: 1; min-width: 0; display: grid; gap: 10px 14px }
.fields.word { grid-template-columns: 1fr 1fr 2fr 150px }
.fields.sentence { grid-template-columns: 1.6fr 1.2fr 1.2fr 150px }
.fields.culture { grid-template-columns: 1fr 2.6fr 150px }
label { display: grid; gap: 4px }
label span { font-size: 15px; color: var(--soft) }
.row-actions { flex: none; display: flex; gap: 7px; margin-bottom: 2px }
.row-actions button { display: grid; place-items: center; width: 38px; height: 36px; background: #fffaf0; border: 2.5px solid var(--ink); border-radius: 11px 10px 12px 9px }
.row-actions button:hover:not(:disabled) { background: var(--yellow) }
.row-actions .out { color: #fff7e2; background: var(--red) }
.row-actions .out:hover:not(:disabled) { background: #a03325 }
.row-actions button:disabled { opacity: 0.35 }
.add { margin-top: 10px }
.add svg { margin-right: 7px }

/* The names of the columns stand over the first row only. */
@media (min-width: 1001px) { .row + .row label span { display: none } .row { padding: 9px 0 } }
@media (max-width: 1000px) {
  .row { flex-wrap: wrap; align-items: flex-start }
  .fields.word, .fields.sentence, .fields.culture { grid-template-columns: 1fr }
  .row-actions { width: 100%; justify-content: flex-end }
}
@media (max-width: 760px) {
  section { padding: 13px 14px 16px }
  .tabs { gap: 7px }
  .tabs button { height: 42px; gap: 6px; padding: 0 7px 0 12px; font-size: 16px }
  .tabs p { margin: 0; font-size: 15px }
}
</style>
