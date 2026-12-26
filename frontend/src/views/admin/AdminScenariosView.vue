<template>
  <ScenarioEditor v-if="editing" :details="selected" :start="blank" @cancel="editing = false" @saved="afterSave" />
  <ScenarioStart v-else-if="starting" @cancel="starting = false" @drafted="afterDraft" @blank="fillIn" />
  <PrepEditor v-else-if="material" :material="material" @cancel="material = null" @saved="afterPrepSave" />
  <OwnScenarioSheet v-else-if="reading" :details="reading" :busy="updating" :error="actionError" @close="closeOwn" @down="switchOwn('archived')" @up="switchOwn('published')" />
  <section v-else>
    <AdminHead title="情景管理" note="每个情景是地图上的一座房子，发布后学习者才能看到。" scene="room-hotel" :focus="38">
      <el-button type="primary" :disabled="updating" @click="starting = true"><ToonIcon name="plus" :size="20" />新建情景</el-button>
    </AdminHead>
    <FilterBar v-model:filter="filter" v-model:keyword="keyword" :options="FILTERS" :counts="data?.counts ?? null" placeholder="搜索名称或主题" />
    <div v-if="error || actionError" class="problem" role="alert">
      {{ error || actionError }}
      <el-button v-if="error" @click="load()">重新加载</el-button>
    </div>

    <div v-if="data && !data.items.length" class="sheet nothing">
      <p>{{ keyword.trim() ? `没有找到和“${keyword.trim()}”有关的情景` : filter === 'own' ? '还没有学习者写过自己的情景' : '这里还没有情景' }}</p>
      <el-button v-if="keyword || filter !== 'all'" @click="showAll">查看全部情景</el-button>
    </div>
    <ul v-else-if="data" class="cards" :class="{ 'is-loading': loading }">
      <li v-for="row in data.items" :key="row.scenarioId" class="sheet card" :class="`is-${row.publishStatus}`" :data-level="row.difficulty">
        <div class="ground"><img :src="picture(`p-${placeKey(row.place)}`)" alt="" loading="lazy" /><span class="level">{{ row.difficulty }}</span></div>
        <div class="about">
          <h2 :title="row.title">{{ row.title }}</h2>
          <p class="line">
            <span class="state" :class="STATES[row.publishStatus]?.tone">{{ STATES[row.publishStatus]?.name ?? row.publishStatus }}</span>
            <span v-if="row.owner" class="ai">{{ row.owner }} 写的</span>
            <span v-else-if="row.generated" class="ai">AI 生成</span>
          </p>
          <p class="facts">
            <span>练过 <b>{{ row.practices }}</b> 次</span>
            <span :class="{ lacking: !row.prepItems && !row.owner }">{{ row.prepItems ? `预习 ${row.prepItems} 条` : '还没有预习' }}</span>
            <span v-if="row.versionNumber && row.versionNumber > 1">第 {{ row.versionNumber }} 版</span>
          </p>
        </div>
        <div v-if="row.owner" class="actions is-own">
          <el-button :disabled="updating" :aria-label="`查看「${row.title}」`" @click="readOwn(row.scenarioId)">查看</el-button>
          <el-button v-if="row.publishStatus === 'published'" type="danger" plain :disabled="updating" :aria-label="`下架「${row.title}」`" @click="takeDown(row)">下架</el-button>
          <el-button v-else type="success" :disabled="updating" :aria-label="`恢复「${row.title}」`" @click="setStatus(row, 'published')">恢复</el-button>
        </div>
        <div v-else class="actions">
          <el-button :disabled="updating" :aria-label="`编辑「${row.title}」`" @click="edit(row.scenarioId)">编辑</el-button>
          <el-button :disabled="updating || !row.versionId" :aria-label="`「${row.title}」的预习素材`" @click="editPrep(row.scenarioId)">预习素材</el-button>
          <el-button v-if="row.publishStatus === 'published'" type="danger" plain :disabled="updating" :aria-label="`下架「${row.title}」`" @click="takeDown(row)">下架</el-button>
          <el-button v-else type="success" :disabled="updating" :aria-label="`发布「${row.title}」`" @click="publish(row)">{{ row.publishStatus === 'archived' ? '重新发布' : '发布' }}</el-button>
          <el-button v-if="row.publishStatus === 'draft' && !row.practices" class="drop" type="danger" plain :disabled="updating" :aria-label="`删除草稿「${row.title}」`" @click="drop(row)">删除草稿</el-button>
        </div>
      </li>
    </ul>
    <PageNumbers class="pages" :page="page" :pages="pages" :busy="loading" @go="load" />
  </section>
</template>

<script setup lang="ts">
import { ref } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  changeScenarioStatus, deleteScenario, getAdminScenario, listAdminScenarios,
  type GeneratedScenario, type ScenarioDetails, type ScenarioStatus, type ScenarioSummary,
} from '../../api/management'
import { getPrepMaterial, type PrepMaterial } from '../../api/prep'
import PageNumbers from '../../components/PageNumbers.vue'
import { picture } from '../../world/pictures'
import { placeKey } from '../../world/places'
import ToonIcon from '../../world/ToonIcon.vue'
import AdminHead from './AdminHead.vue'
import FilterBar from './FilterBar.vue'
import OwnScenarioSheet from './OwnScenarioSheet.vue'
import PrepEditor from './PrepEditor.vue'
import ScenarioEditor from './ScenarioEditor.vue'
import ScenarioStart from './ScenarioStart.vue'
import { useEditorScroll } from './useEditorScroll'
import { useList } from './useList'

const FILTERS = [['all', '全部'], ['draft', '草稿'], ['published', '已发布'], ['archived', '已下架'], ['own', '学习者自建']] as const
const STATES: Record<string, { name: string; tone: string }> = {
  draft: { name: '草稿', tone: 'is-wait' },
  published: { name: '已发布', tone: 'is-on' },
  archived: { name: '已下架', tone: '' },
}

// The statistics page links here with a filter or a name.
const { query } = useRoute()
const { data, page, pages, filter, keyword, loading, error, load } = useList<ScenarioSummary, ScenarioStatus>(listAdminScenarios, {
  filter: (['draft', 'published', 'archived', 'own'] as const).find((status) => status === query.status),
  keyword: typeof query.keyword === 'string' ? query.keyword : '',
})
const selected = ref<ScenarioDetails | null>(null)
const editing = ref(false)
const starting = ref(false)
/** Name and building of a scenario that is filled in by hand */
const blank = ref<{ title: string; place: string | null }>()
const material = ref<PrepMaterial | null>(null)
const updating = ref(false)
const actionError = ref('')
/** Written by a learner: only to be read */
const reading = ref<ScenarioDetails | null>(null)
useEditorScroll(() => editing.value || !!reading.value || starting.value || !!material.value)

function showAll() {
  keyword.value = ''
  filter.value = 'all'
}

function fillIn(title: string, place: string | null) {
  blank.value = { title, place }
  selected.value = null
  starting.value = false
  editing.value = true
}

function afterDraft(result: GeneratedScenario) {
  ElMessage.success(result.sample
    ? '已存为草稿。这是固定示例，和你写的内容无关'
    : `已存为草稿，含 ${result.prepCount} 条预习内容，请逐项检查`)
  selected.value = result.scenario
  starting.value = false
  editing.value = true
  void load(1)
}

const confirm = (text: string, title: string, button: string) =>
  ElMessageBox.confirm(text, title, { type: 'warning', confirmButtonText: button, cancelButtonText: '取消' }).then(() => true, () => false)

async function publish(row: ScenarioSummary) {
  if (row.generated && row.publishStatus === 'draft' && !await confirm(
    '这个情景由 AI 生成。发布后学习者就能看到，请确认已检查对话内容和预习素材。', '发布 AI 生成的情景？', '已检查，发布')) return
  await setStatus(row, 'published')
}

async function takeDown(row: ScenarioSummary) {
  if (!await confirm(row.owner
    ? `${row.owner} 会看到它被下架，不能再练。以后可以恢复。`
    : row.onMap
    ? '它在大地图上的房子会对学习者隐藏，别的房子不受影响。进行中的练习可以做完，重新发布后房子回到原位。'
    : '学习者会看不到这个情景。进行中的练习不受影响，可以随时重新发布。', `下架「${row.title}」？`, '下架')) return
  await setStatus(row, 'archived')
}

const setStatus = (row: ScenarioSummary, status: 'published' | 'archived') => run(async () => {
  await changeScenarioStatus(row.scenarioId, status)
  ElMessage.success(`「${row.title}」${status === 'archived' ? '已下架' : row.owner ? '已恢复' : row.onMap ? '已发布' : '已发布，去“地图”页给它选个位置'}`)
  await load()
}, '状态更新失败')

async function drop(row: ScenarioSummary) {
  if (!await confirm('对话设置和预习素材会一起删除，不能恢复。', `删除草稿「${row.title}」？`, '删除')) return
  await run(async () => {
    await deleteScenario(row.scenarioId)
    ElMessage.success(`草稿「${row.title}」已删除`)
    await load()
  }, '草稿删除失败')
}

const edit = (id: number) => run(async () => {
  selected.value = await getAdminScenario(id)
  editing.value = true
}, '情景加载失败')

const editPrep = (id: number) => run(async () => {
  material.value = await getPrepMaterial(id)
}, '预习素材加载失败')

const readOwn = (id: number) => run(async () => {
  reading.value = await getAdminScenario(id)
}, '情景加载失败')
const switchOwn = (status: 'published' | 'archived') => run(async () => {
  reading.value = await changeScenarioStatus(reading.value!.scenarioId, status)
  ElMessage.success(status === 'archived' ? '已下架' : '已恢复')
}, '状态更新失败')
function closeOwn() {
  reading.value = null
  void load()
}

async function run(action: () => Promise<void>, fallback: string) {
  updating.value = true
  actionError.value = ''
  try {
    await action()
  } catch (failure) {
    actionError.value = message(failure, fallback)
  } finally {
    updating.value = false
  }
}

function afterPrepSave() {
  material.value = null
  ElMessage.success('预习素材已保存')
  void load()
}

function afterSave(created: boolean) {
  editing.value = false
  ElMessage.success(created ? '草稿已保存' : '新版本已保存')
  if (created) showAll()
  void load(created ? 1 : page.value)
}

function message(failure: unknown, fallback: string) {
  return failure instanceof Error ? failure.message : fallback
}
</script>

<style scoped>
.cards { display: grid; grid-template-columns: repeat(auto-fill, minmax(min(100%, 340px), 1fr)); gap: 20px 18px; margin: 0; padding: 0; list-style: none }
.card { display: grid; grid-template: 1fr auto / 124px 1fr; overflow: hidden }
.ground { position: relative; display: grid; place-items: center; background: var(--level); border-right: 3px solid var(--ink) }
.ground img { width: 122px; height: 122px; object-fit: contain; transition: transform 0.25s }
.card:hover .ground img { transform: scale(1.06) }
.ground .level { position: absolute; left: 8px; top: 8px; background: #fffaf0 }
.about { min-width: 0; padding: 14px 16px 10px }
h2 { margin: 0 0 7px; overflow: hidden; font-size: 21px; font-weight: 900; line-height: 1.35; text-overflow: ellipsis; white-space: nowrap }
.line { display: flex; flex-wrap: wrap; align-items: center; gap: 6px; margin: 0 0 9px }
.ai { padding: 0 9px; font-size: 14px; line-height: 26px; color: #1f5075; background: #dcebf2; border-radius: 13px }
.facts { display: flex; flex-wrap: wrap; gap: 0 14px; margin: 0; font-size: 15px; color: var(--soft) }
.facts b { font-weight: 900; color: var(--ink) }
.lacking { color: #9a3a12; font-weight: 900 }
.actions { grid-column: 1 / -1; display: grid; grid-template-columns: 1fr 1.2fr 1.2fr; gap: 9px; padding: 11px 13px 14px; background: #f8efd8; border-top: 3px solid var(--ink) }
.actions.is-own { grid-template-columns: 1fr 1fr }
.actions .el-button { height: 38px; padding: 0 6px; font-size: 16px }
.actions .drop { grid-column: 1 / -1; height: 34px; font-size: 15px }
.is-archived .ground { background: #d8cfba }
.is-archived .ground img { filter: grayscale(0.85); opacity: 0.75 }
.pages { margin-top: 26px }

@media (prefers-reduced-motion: reduce) { .ground img { transition: none } }
@media (max-width: 760px) {
  .cards { gap: 15px }
  .card { grid-template-columns: 108px 1fr }
  .ground img { width: 104px; height: 104px }
  .about { padding: 11px 12px 8px }
}
</style>
