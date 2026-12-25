<template>
  <form @submit.prevent="save">
    <h2>预习素材：{{ material.title }}</h2>
    <p class="hint">学习者开始对话前会看到这些内容，保存后立即生效，不影响进行中的练习。</p>

    <section v-for="group in groups" :key="group.kind" :aria-label="group.name">
      <div class="group-title">
        <h3>{{ group.name }}（{{ rows[group.kind].length }}/{{ MAX_ROWS }}）</h3>
        <el-button :disabled="saving || rows[group.kind].length >= MAX_ROWS" @click="add(group.kind)">
          添加{{ group.name }}
        </el-button>
      </div>
      <p v-if="!rows[group.kind].length" class="hint">还没有{{ group.name }}。</p>
      <div v-for="(row, index) in rows[group.kind]" :key="row.id" class="row">
        <span class="number">{{ index + 1 }}</span>
        <div class="fields">
          <el-input v-for="field in group.fields" :key="field.key" v-model="row[field.key]"
            :class="{ wide: field.wide }" :placeholder="field.label" :aria-label="`第 ${index + 1} 条${field.label}`"
            :maxlength="field.max" :disabled="saving" />
        </div>
        <div class="row-actions">
          <el-button link :disabled="saving || !index" @click="move(group.kind, index, -1)">上移</el-button>
          <el-button link :disabled="saving || index === rows[group.kind].length - 1"
            @click="move(group.kind, index, 1)">下移</el-button>
          <el-button link type="danger" :disabled="saving" @click="rows[group.kind].splice(index, 1)">移除</el-button>
        </div>
      </div>
    </section>

    <p v-if="error" class="error" role="alert">{{ error }}</p>
    <div class="actions">
      <el-button :disabled="saving" @click="emit('cancel')">取消</el-button>
      <el-button type="primary" native-type="submit" :loading="saving">保存素材</el-button>
    </div>
  </form>
</template>

<script setup lang="ts">
import { reactive, ref } from 'vue'
import { savePrepMaterial, type PrepItem, type PrepKind, type PrepMaterial } from '../../api/prep'

const props = defineProps<{ material: PrepMaterial }>()
const emit = defineEmits<{ cancel: []; saved: [] }>()

type Row = { id: number; content: string; meaning: string; note: string }
type Field = { key: 'content' | 'meaning' | 'note'; label: string; max: number; wide?: boolean }

const MAX_ROWS = 20
const groups: { kind: PrepKind; name: string; fields: Field[] }[] = [
  { kind: 'word', name: '词汇', fields: [
    { key: 'content', label: '英文单词或短语', max: 64 },
    { key: 'meaning', label: '中文释义', max: 200 },
    { key: 'note', label: '例句（选填）', max: 500, wide: true },
  ] },
  { kind: 'sentence', name: '句型', fields: [
    { key: 'content', label: '英文句子', max: 300, wide: true },
    { key: 'meaning', label: '中文意思', max: 200 },
    { key: 'note', label: '用法说明（选填）', max: 500 },
  ] },
  { kind: 'culture', name: '文化提示', fields: [
    { key: 'content', label: '标题', max: 100, wide: true },
    { key: 'note', label: '内容', max: 500, wide: true },
  ] },
]

let nextId = 0
const toRow = (item?: PrepItem): Row => ({
  id: nextId++, content: item?.content ?? '', meaning: item?.meaning ?? '', note: item?.note ?? '',
})
const rowsOf = (kind: PrepKind) => props.material.items.filter((item) => item.kind === kind).map(toRow)
const rows = reactive<Record<PrepKind, Row[]>>({
  word: rowsOf('word'), sentence: rowsOf('sentence'), culture: rowsOf('culture'),
})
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
    const items = groups.flatMap(({ kind }) => rows[kind].map(({ content, meaning, note }) => ({
      kind, content, meaning: kind === 'culture' ? null : meaning, note,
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
h2 { color: #17365d; margin: 0; font-size: 18px }
h3 { color: #17365d; margin: 0; font-size: 16px }
.hint { color: #52667e; font-size: 14px; margin: 8px 0 }
section { margin-top: 20px; padding-top: 16px; border-top: 1px solid #dbe6f0 }
.group-title { display: flex; align-items: center; justify-content: space-between; gap: 12px; margin-bottom: 8px }
.row { display: flex; align-items: flex-start; gap: 10px; padding: 10px 0 }
.row + .row { border-top: 1px dashed #dbe6f0 }
.number { min-width: 20px; line-height: 32px; color: #52667e }
.fields { flex: 1; min-width: 0; display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 8px }
.wide { grid-column: 1 / -1 }
.row-actions { flex-shrink: 0; line-height: 32px }
.row-actions .el-button { margin: 0 0 0 8px }
.actions { display: flex; justify-content: flex-end; margin-top: 20px }
.error { color: #a82020 }
@media (max-width: 640px) {
  .row { flex-wrap: wrap }
  .fields { grid-template-columns: 1fr }
  .row-actions { width: 100%; text-align: right }
}
</style>
