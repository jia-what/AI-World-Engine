<template>
  <ToonDialog label="导入题目" @close="busy || emit('close')">
    <h2>导入题目</h2>
    <p>按模板填好 Excel 再上传。会先检查一遍，全部没问题才能导入。</p>
    <button type="button" class="toon-link" @click="template">下载模板（带四种题型的例子）</button>

    <label class="pick" :class="{ over }" @dragover.prevent="over = true" @dragleave="over = false" @drop.prevent="drop">
      <input ref="field" type="file" accept=".xlsx" :disabled="busy" @change="choose(field?.files?.[0])" />
      <ToonIcon name="file" :size="34" :weight="2" />
      <strong>{{ file?.name ?? '选择 Excel 文件' }}</strong>
      <span>{{ file ? '点这里换一个文件' : '也可以拖到这里。.xlsx 格式，最多 500 行' }}</span>
    </label>

    <div role="status">
      <p v-if="busy && !check">正在检查…</p>
      <p v-else-if="error" class="bad">{{ error }}</p>
      <template v-else-if="check?.problems.length">
        <p class="bad">有 {{ check.problems.length }} 处要改，还没有导入任何题目。在 Excel 里改好后重新选择文件。</p>
        <ul><li v-for="(problem, i) in check.problems" :key="i"><b>第 {{ problem.row }} 行</b>{{ problem.text }}</li></ul>
      </template>
      <p v-else-if="check" class="good"><ToonIcon name="check" :size="20" :weight="3.6" />检查通过：{{ check.units }} 组，共 {{ check.questions }} 道题</p>
    </div>
    <button v-if="check && !check.problems.length" type="button" class="toon-key is-go" :disabled="busy" @click="store">{{ busy ? '正在导入…' : '导入题库' }}</button>
  </ToonDialog>
</template>

<script setup lang="ts">
import { ref } from 'vue'
import { download } from '../../api/http'
import { importQuestions, type ImportCheck } from '../../api/questions'
import ToonDialog from '../../world/ToonDialog.vue'
import ToonIcon from '../../world/ToonIcon.vue'

const emit = defineEmits<{ close: []; stored: [questions: number] }>()
const field = ref<HTMLInputElement>()
const file = ref<File>()
const check = ref<ImportCheck | null>(null)
const busy = ref(false)
const over = ref(false)
const error = ref('')

async function send(save: boolean) {
  busy.value = true
  error.value = ''
  try {
    check.value = await importQuestions(file.value!, save)
    // The bank may have changed since the check.
    if (save && !check.value.problems.length) emit('stored', check.value.questions)
  } catch (failure) {
    // A file that was saved again after it was chosen cannot be read any more and has to be chosen anew.
    check.value = null
    error.value = failure instanceof Error ? failure.message : '文件没有传上去，请重试'
  } finally {
    busy.value = false
    if (field.value) field.value.value = ''
  }
}
const store = () => send(true)

function choose(next?: File) {
  if (!next || busy.value) return
  file.value = next
  check.value = null
  error.value = !next.name.toLowerCase().endsWith('.xlsx') ? '请选择 .xlsx 格式的 Excel 文件' : next.size > 2 * 1024 * 1024 ? '文件太大，最多 2 MB' : ''
  if (!error.value) void send(false)
}

function drop(event: DragEvent) {
  over.value = false
  choose(event.dataTransfer?.files[0])
}

async function template() {
  await download('/admin/questions/template', '题库导入模板.xlsx').catch((failure: Error) => { error.value = failure.message })
}
</script>

<style scoped>
h2 { margin: 0 50px 4px 0; font-size: 26px; font-weight: 900 }
p { margin: 0 0 12px }
.pick { position: relative; display: grid; justify-items: center; gap: 2px; margin: 18px 0 16px; padding: 20px; text-align: center; background: #fffaf0; border: 3px dashed #a8977d; border-radius: 20px 17px 21px 16px; cursor: pointer }
.pick:hover, .pick.over { background: #f6e3ae; border-color: var(--ink) }
.pick:focus-within { outline: 3px solid var(--blue); outline-offset: 2px }
.pick input { position: absolute; inset: 0; width: 100%; height: 100%; opacity: 0; cursor: inherit }
.pick strong { max-width: 100%; font-size: 19px; overflow-wrap: anywhere }
.pick span { font-size: 15px; color: var(--soft) }
.bad { font-weight: 900; color: #8f2b1e }
.good { display: flex; align-items: center; gap: 8px; font-size: 18px; font-weight: 900; color: #345c20 }
ul { max-height: 260px; margin: 0; padding: 0; overflow-y: auto; list-style: none; background: #fffaf0; border: 2.5px solid #cdbb90; border-radius: 14px }
li { display: flex; gap: 12px; padding: 7px 14px; font-size: 16px }
li + li { border-top: 2px solid #e2d5b4 }
li b { flex: none; min-width: 70px }
</style>
