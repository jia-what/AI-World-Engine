<template>
  <QuestionEditor v-if="editing" :unit="selected" @cancel="editing = false" @saved="afterSave" />
  <section v-else>
    <AdminHead title="题库管理" note="水平测试从这里抽题，一篇短文算一组。做过的只能停用。" scene="room-interview" :focus="42">
      <el-button type="primary" @click="edit(null)"><ToonIcon name="plus" :size="20" />新建题目</el-button>
      <el-button @click="importing = true">导入</el-button>
      <el-button :loading="exporting" @click="exportAll">导出</el-button>
    </AdminHead>
    <FilterBar v-model:filter="filter" v-model:keyword="keyword" :options="FILTERS" :counts="data?.counts ?? null" placeholder="搜索题目或短文" />
    <div class="narrow">
      <div role="group" aria-label="题型">
        <button v-for="key in ([undefined, ...KINDS] as const)" :key="key" type="button" :aria-pressed="kind === key" @click="kind = key">{{ key ? QUESTION_KINDS[key].name : '全部题型' }}</button>
      </div>
      <div role="group" aria-label="难度">
        <button v-for="key in [undefined, ...LEVELS]" :key="key" type="button" :data-level="key" :aria-pressed="level === key" @click="level = key">{{ key ?? '全部难度' }}</button>
      </div>
    </div>
    <div v-if="error" class="problem" role="alert">{{ error }}<el-button @click="load()">重新加载</el-button></div>

    <div v-if="data && !data.items.length" class="sheet nothing">
      <p>没有符合条件的题目</p>
      <el-button @click="showAll">查看全部题目</el-button>
    </div>
    <ul v-else-if="data" class="units" :class="{ 'is-loading': loading }">
      <li v-for="unit in data.items" :key="unit.ref" class="sheet unit" :class="{ off: !unit.active, long: unit.kind === 'cloze' }" :data-level="unit.level">
        <header>
          <span class="level">{{ unit.level }}</span><b>{{ QUESTION_KINDS[unit.kind].name }}</b>
          <span v-if="!unit.active" class="state">已停用</span>
          <span class="score" :title="unit.answers ? `答了 ${unit.answers} 题次，答对 ${unit.correct}` : undefined">{{ score(unit) }}</span>
        </header>
        <div class="body" lang="en">
          <p v-if="unit.kind === 'cloze'" class="text">
            <template v-for="(part, i) in parts(unit)" :key="i"><mark v-if="part.answer !== undefined">{{ part.answer }}</mark><template v-else>{{ part.text }}</template></template>
          </p>
          <template v-else>
            <ul v-if="unit.kind === 'dialogue'" class="talk">
              <li v-for="(line, i) in unit.body!.split('\n')" :key="i"><i lang="zh">{{ line.startsWith('W:') ? '女' : '男' }}</i>{{ line.slice(2) }}</li>
            </ul>
            <p v-else-if="unit.body" class="text">{{ unit.body }}</p>
            <p class="ask">{{ unit.questions[0]?.prompt }}</p>
            <ul class="options">
              <li v-for="(option, i) in unit.questions[0]?.options" :key="i" :class="{ right: i === unit.questions[0].answer }">
                <ToonIcon v-if="i === unit.questions[0].answer" name="check" :size="16" :weight="4" />{{ option }}<span v-if="i === unit.questions[0].answer" class="sr" lang="zh">（正确答案）</span>
              </li>
            </ul>
          </template>
        </div>
        <footer>
          <el-button :disabled="busy" @click="edit(unit)">编辑</el-button>
          <el-button v-if="unit.active" :disabled="busy" @click="setActive(unit, false)">停用</el-button>
          <el-button v-else type="success" :disabled="busy" @click="setActive(unit, true)">启用</el-button>
          <el-button v-if="!unit.tests" type="danger" plain :disabled="busy" @click="drop(unit)">删除</el-button>
        </footer>
      </li>
    </ul>
    <PageNumbers class="pages" :page="page" :pages="pages" :busy="loading" @go="load" />
    <QuestionImport v-if="importing" @close="importing = false" @stored="afterImport" />
  </section>
</template>

<script setup lang="ts">
import { ref, watch } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { download } from '../../api/http'
import { deleteQuestion, listQuestions, useQuestionInTests, type ManagedUnit, type QuestionFilter, type QuestionKind } from '../../api/questions'
import PageNumbers from '../../components/PageNumbers.vue'
import { QUESTION_KINDS } from '../../world/questions'
import ToonIcon from '../../world/ToonIcon.vue'
import AdminHead from './AdminHead.vue'
import FilterBar from './FilterBar.vue'
import QuestionEditor from './QuestionEditor.vue'
import QuestionImport from './QuestionImport.vue'
import { useEditorScroll } from './useEditorScroll'
import { useList } from './useList'

const FILTERS = [['all', '全部'], ['active', '在用'], ['stopped', '已停用']] as const
const KINDS = Object.keys(QUESTION_KINDS) as QuestionKind[]
const LEVELS = ['A1', 'A2', 'B1', 'B2', 'C1']
const kind = ref<QuestionKind>()
const level = ref<string>()
const { data, page, pages, filter, keyword, loading, error, load } = useList<ManagedUnit, QuestionFilter>(
  (query) => listQuestions({ ...query, kind: kind.value, level: level.value }))
watch([kind, level], () => load(1))

const selected = ref<ManagedUnit | null>(null)
const editing = ref(false)
const importing = ref(false)
const exporting = ref(false)
const busy = ref(false)
useEditorScroll(() => editing.value)

const score = (unit: ManagedUnit) => (!unit.tests ? '还没人做过'
  : `${unit.tests} 次测试${unit.answers ? `，答对 ${Math.round(unit.correct / unit.answers * 100)}%` : ''}`)

/** The text with the right answers in its gaps */
const parts = (unit: ManagedUnit) => (unit.body ?? '').split(/\[(\d+)]/).map((text, i) => {
  const question = i % 2 ? unit.questions[Number(text) - 1] : undefined
  return { text, answer: i % 2 ? question?.options[question.answer] ?? '…' : undefined }
})

function showAll() {
  kind.value = level.value = undefined
  keyword.value = ''
  filter.value = 'all'
}

function edit(unit: ManagedUnit | null) {
  selected.value = unit
  editing.value = true
}

function afterSave(replaced: boolean) {
  editing.value = false
  ElMessage.success(replaced ? '改好的题已存为新题，旧题停用保留' : '题目已保存')
  void load(selected.value && !replaced ? page.value : 1)
}

function afterImport(questions: number) {
  importing.value = false
  ElMessage.success(`已导入 ${questions} 道题`)
  void load(1)
}

async function run(action: () => Promise<void>) {
  busy.value = true
  try {
    await action()
    await load()
  } catch (failure) {
    ElMessage.error(failure instanceof Error ? failure.message : '操作失败，请重试')
  } finally {
    busy.value = false
  }
}

const setActive = (unit: ManagedUnit, active: boolean) => run(async () => {
  await useQuestionInTests(unit.ref, active)
  ElMessage.success(active ? '已启用，之后的测试会抽到' : '已停用，之后的测试不再抽到')
})

async function drop(unit: ManagedUnit) {
  const sure = await ElMessageBox.confirm('这组题还没有人做过，可以删除。删除后不能恢复。', '删除这组题？',
    { type: 'warning', confirmButtonText: '删除', cancelButtonText: '取消' }).then(() => true, () => false)
  if (sure) {
    await run(async () => {
      await deleteQuestion(unit.ref)
      ElMessage.success('题目已删除')
    })
  }
}

async function exportAll() {
  exporting.value = true
  try {
    await download('/admin/questions/export', `水平测试题库-${new Date().toLocaleDateString('sv')}.xlsx`, {
      filter: filter.value === 'all' ? undefined : filter.value, keyword: keyword.value.trim() || undefined, kind: kind.value, level: level.value,
    })
  } catch (failure) {
    ElMessage.error((failure as Error).message)
  } finally {
    exporting.value = false
  }
}
</script>

<style scoped>
.narrow { display: flex; flex-wrap: wrap; gap: 10px 26px; margin: -4px 0 18px }
.narrow > div { display: flex; flex-wrap: wrap; gap: 7px }
.narrow button { height: 38px; padding: 0 13px; font-size: 16px; font-weight: 900; background: #fffaf0; border: 2.5px solid #a8977d; border-radius: 13px 11px 14px 10px }
.narrow button:hover { border-color: var(--ink) }
.narrow [aria-pressed='true'] { background: var(--yellow); border-color: var(--ink); box-shadow: 0 3px 0 var(--ink) }
.narrow [data-level][aria-pressed='true'] { background: var(--level) }

.units { display: grid; grid-template-columns: repeat(auto-fill, minmax(min(100%, 380px), 1fr)); grid-auto-flow: dense; gap: 20px 18px; margin: 0; padding: 0; list-style: none }
.unit { display: flex; flex-direction: column; overflow: hidden }
.unit header { display: flex; align-items: center; gap: 10px; padding: 9px 16px; font-size: 17px; background: var(--level); border-bottom: 3px solid var(--ink) }
.unit header .level { background: #fffaf0 }
.score { margin-left: auto; font-size: 15px }
.body { flex: 1; padding: 13px 18px 15px; font-size: 17px; line-height: 1.5; overflow-wrap: anywhere }
.body p, .body ul { margin: 0; padding: 0; list-style: none }
.text { white-space: pre-line }
.text mark { padding: 0 6px; font-weight: 900; color: #345c20; background: #dcebc9; border-radius: 7px }
.talk li { position: relative; padding: 2px 0 2px 34px }
.talk i { position: absolute; left: 0; top: 5px; width: 25px; font-size: 14px; font-style: normal; font-weight: 900; line-height: 21px; text-align: center; background: #ece2c6; border-radius: 8px }
.body p.ask { font-weight: 900 }
.body * + .ask { margin-top: 10px; padding-top: 10px; border-top: 2px solid #e2d5b4 }
.body .options { display: flex; flex-wrap: wrap; gap: 7px; margin-top: 9px }
.options li { display: flex; align-items: center; gap: 5px; padding: 1px 11px; background: #f3e8cd; border-radius: 11px }
.options .right { font-weight: 900; color: #345c20; background: #dcebc9 }
.options svg { flex: none }
.unit footer { display: flex; gap: 9px; padding: 11px 14px 13px; background: #f8efd8; border-top: 3px solid var(--ink) }
.unit footer .el-button { flex: 1; height: 38px; font-size: 16px }
.off header { background: #d8cfba }
.off .body { color: var(--soft) }
.pages { margin-top: 26px }
.sr { position: absolute; width: 1px; height: 1px; overflow: hidden; clip-path: inset(50%) }

@media (min-width: 1080px) { .unit.long { grid-column: span 2 } }
@media (max-width: 760px) {
  .narrow { gap: 9px; margin-bottom: 14px }
  .narrow button { height: 36px; padding: 0 10px }
  .units { gap: 15px }
}
</style>
