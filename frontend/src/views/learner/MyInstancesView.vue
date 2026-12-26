<template>
  <ScenePage room="room-platform" title="我的学习" lead="每次练习都是一班车，没到站的可以接着坐">
    <section class="board" aria-labelledby="board-title" :aria-busy="loading">
      <header>
        <h2 id="board-title" class="hidden">情景练习记录</h2>
        <dl v-if="statistics">
          <div v-for="metric in metrics" :key="metric.field">
            <dt>{{ metric.label }}</dt>
            <dd :aria-label="String(statistics[metric.field])"><i v-for="(digit, i) in String(statistics[metric.field]).padStart(3, '0')" :key="i" class="flap" aria-hidden="true">{{ digit }}</i></dd>
          </div>
        </dl>
        <p v-else-if="!statisticsLoading" role="alert">学习统计加载失败。<button type="button" class="tab" @click="loadStatistics">重试</button></p>
        <RouterLink class="toon-key" to="/scenarios">去选情景</RouterLink>
      </header>
      <div class="controls">
        <div class="tabs" role="group" aria-label="按练习状态筛选">
          <button v-for="[value, label] in filters" :key="value" type="button" class="tab" :aria-pressed="statusFilter === value" @click="filter(value)">{{ label }}</button>
        </div>
        <PageNumbers v-if="size" class="turn" aria-label="练习记录分页" :page="page" :pages="Math.ceil(total / size)" :busy="loading" @go="loadPage" />
      </div>

      <div ref="lines" class="lines" :style="{ minHeight: room.narrow ? undefined : `${size * line}px` }">
      <p v-if="historyError" class="message" role="alert">练习记录加载失败。<button type="button" class="tab" @click="loadPage(page)">重试</button></p>
      <p v-else-if="loading && !items.length" class="message" role="status">正在翻牌…</p>
      <p v-else-if="!items.length" class="message">暂无符合条件的练习记录</p>
      <ul v-else :class="{ dim: loading }">
        <li v-for="(item, r) in items" :key="item.instanceId">
          <span class="when" :aria-label="formatTime(moment(item))"><i v-for="(char, c) in clock(moment(item))" :key="c" class="flap" :class="{ gap: char === ' ' }" aria-hidden="true">{{ face(char, r, c) }}</i></span>
          <strong :aria-label="`${item.scenarioTitle || '情景'}，${item.level} 难度`">
            <template v-if="(item.scenarioTitle || '').length <= cells"><i v-for="(char, c) in (item.scenarioTitle || '情景').padEnd(cells)" :key="c" class="flap" :class="{ blank: char === ' ' }" aria-hidden="true">{{ face(char, r, c + 6) }}</i></template>
            <i v-else class="flap long" aria-hidden="true">{{ item.scenarioTitle }}</i>
            <i class="flap grade" aria-hidden="true">{{ item.level }}</i>
          </strong>
          <span class="flap state" :class="item.passed === false ? 'missed' : item.lifecycleStatus">{{ item.passed === false ? '完成，未过关' : statusLabels[item.lifecycleStatus] || '未知状态' }}</span>
          <span class="actions">
            <button v-if="unfinished(item)" type="button" class="tab" :disabled="busyId !== null" @click="leaving = item">放弃</button>
            <button type="button" class="tab" :class="{ go: unfinished(item) }" :disabled="busyId !== null" @click="openInstance(item)">{{ unfinished(item) ? '继续' : '查看' }}</button>
          </span>
        </li>
      </ul>

      </div>
    </section>

    <ToonDialog v-if="leaving" label="放弃练习" @close="leaving = null">
      <h2>放弃「{{ leaving.scenarioTitle || '情景' }}」？</h2>
      <p>放弃后不能继续这次练习，对话记录仍会保留。</p>
      <div class="two">
        <button type="button" class="toon-key" :disabled="busyId !== null" @click="abandon(leaving)">放弃练习</button>
        <button type="button" class="toon-key" @click="leaving = null">先不放弃</button>
      </div>
    </ToonDialog>
  </ScenePage>
</template>

<script setup lang="ts">
import { computed, onMounted, onUnmounted, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import {
  changeLifecycle, getLearningStatistics, LIFECYCLE_LABELS as statusLabels, listInstances,
  type LearningInstance, type LearningStatistics,
} from '../../api/learning'
import PageNumbers from '../../components/PageNumbers.vue'
import { samePlace, useRoom } from '../../world/room'
import ScenePage from '../../world/ScenePage.vue'
import ToonDialog from '../../world/ToonDialog.vue'

const router = useRouter()

const metrics = [
  { field: 'totalInstances', label: '情景练习' },
  { field: 'completedInstances', label: '完成练习' },
  { field: 'correctionCount', label: '句子纠错' },
] as const
const filters = [['', '全部'], ['active', '进行中'], ['paused', '已暂停'], ['completed', '已完成'], ['abandoned', '已放弃']] as const

const timeFormatter = new Intl.DateTimeFormat('zh-CN', { dateStyle: 'medium', timeStyle: 'short' })
const statistics = ref<LearningStatistics | null>(null)
const statisticsLoading = ref(true)
const loading = ref(true)
const historyError = ref(false)
const statusFilter = ref('')
const items = ref<LearningInstance[]>([])
const page = ref(1)
const total = ref(0)
const busyId = ref<number | null>(null)
const leaving = ref<LearningInstance | null>(null)
let historyRequest = 0

onMounted(loadStatistics)

// ---- as many lines as fit on the screen; the board itself never grows beyond it
const lines = ref<HTMLElement>()
const room = useRoom(lines, () => 134)
/** On a small screen an entry takes two rows. */
const line = computed(() => (room.width && window.innerWidth <= 960 ? 108 : 54))
/** Zero until the board is measured. */
const size = computed(() => (!room.width ? 0 : room.narrow ? 6 : Math.min(20, Math.max(4, Math.floor(room.height / line.value)))))
watch(size, (now, before) => { if (now) void loadPage(before ? samePlace(page.value, before, now) : 1) })

const unfinished = (item: LearningInstance) => ['active', 'paused'].includes(item.lifecycleStatus)
const moment = (item: LearningInstance) => item.completedAt || item.lastInteractedAt || item.startedAt

// ---- the flaps: every one runs through a few others before it stops, from left to right
const POOL = '车站英语机场餐厅酒店问路咖啡听说读写0123456789'
const calm = window.matchMedia('(prefers-reduced-motion: reduce)').matches
const tick = ref(99)
let timer = 0
const cells = 8
const face = (char: string, row: number, col: number) =>
  (tick.value >= 3 + row * 0.7 + col * 0.8 || char === ' ' ? char : POOL[(row * 7 + col * 5 + tick.value * 3) % POOL.length])

function flip() {
  clearInterval(timer)
  if (calm) return
  tick.value = 0
  timer = window.setInterval(() => {
    if (++tick.value > 38) clearInterval(timer)
  }, 45)
}
onUnmounted(() => clearInterval(timer))

async function openInstance(item: LearningInstance) {
  busyId.value = item.instanceId
  try {
    if (item.lifecycleStatus === 'paused') await changeLifecycle(item.instanceId, 'resume')
    await router.push(`/instances/${item.instanceId}`)
  } catch (e) {
    ElMessage.error(e instanceof Error ? e.message : '无法继续练习')
    await loadPage(page.value)
  } finally {
    busyId.value = null
  }
}

async function abandon(item: LearningInstance) {
  busyId.value = item.instanceId
  try {
    await changeLifecycle(item.instanceId, 'abandon')
    ElMessage.success('已放弃这次练习')
  } catch (e) {
    ElMessage.error(e instanceof Error ? e.message : '放弃失败')
  } finally {
    busyId.value = null
    leaving.value = null
    await loadPage(page.value)
  }
}

async function loadStatistics() {
  statisticsLoading.value = true
  try {
    statistics.value = (await getLearningStatistics()).data
  } catch {
    statistics.value = null
  } finally {
    statisticsLoading.value = false
  }
}

function filter(status: string) {
  statusFilter.value = status
  void loadPage(1)
}

async function loadPage(targetPage: number) {
  const request = ++historyRequest
  page.value = targetPage
  loading.value = true
  historyError.value = false
  try {
    const data = await listInstances({ status: statusFilter.value || undefined, page: targetPage, size: size.value })
    if (request !== historyRequest) return
    items.value = data.items
    total.value = data.total
    flip()
  } catch {
    if (request === historyRequest) historyError.value = true
  } finally {
    if (request === historyRequest) loading.value = false
  }
}

function formatTime(value?: string) {
  if (!value) return '—'
  const date = new Date(value)
  return Number.isNaN(date.getTime()) ? value : timeFormatter.format(date)
}

/** 12/26 09:05, always eleven flaps wide. */
function clock(value?: string) {
  const date = new Date(value || '')
  if (Number.isNaN(date.getTime())) return '--/-- --:--'
  const two = (n: number) => String(n).padStart(2, '0')
  return `${two(date.getMonth() + 1)}/${two(date.getDate())} ${two(date.getHours())}:${two(date.getMinutes())}`
}
</script>

<style scoped>
.board { position: relative; width: min(1080px, 100%); margin: 32px auto 0; padding: 18px 26px 16px; color: #f8efd9; background: #2f3336 linear-gradient(#ffffff12, #0000 90px); border: 4px solid var(--ink); border-radius: 18px 16px 19px 15px; box-shadow: inset 0 0 0 7px #3d6358, inset 0 0 0 10px var(--ink), 0 8px 0 var(--ink), 0 22px 34px #2b1f1866 }
/* The two rods it hangs from */
.board::before, .board::after { content: ''; position: absolute; bottom: 100%; z-index: -1; width: 12px; height: 260px; background: #3d6358; border: 3px solid var(--ink) }
.board::before { left: 12% }
.board::after { right: 12% }
.board :focus-visible { outline-color: #ffe08a }
.hidden { position: absolute; width: 1px; height: 1px; overflow: hidden; clip-path: inset(50%) }
header { display: flex; flex-wrap: wrap; align-items: center; justify-content: space-between; gap: 12px 24px; padding: 6px 6px 0 }
header p { margin: 0 }
dl { display: flex; flex-wrap: wrap; gap: 10px 34px; margin: 0 }
dl div { display: flex; align-items: center; gap: 10px }
dt { font-size: 17px }
dd { display: flex; margin: 0 }
header .toon-key { width: auto; padding: 0 22px; color: var(--ink) }
.controls { display: flex; flex-wrap: wrap; align-items: center; justify-content: space-between; gap: 10px 20px; margin: 14px 6px 12px }
.tabs { display: flex; flex-wrap: wrap; gap: 8px }
.turn { color: var(--ink) }
.turn :deep(span.number) { color: #f8efd9 }
.tab { height: 38px; padding: 0 15px; font-size: 16px; font-weight: 900; background: #4a5054; border: 2.5px solid #15110e; border-radius: 9px 8px 10px 7px; box-shadow: 0 3px 0 #15110e }
.tab:hover:not(:disabled) { background: #5c6368 }
.tab:active:not(:disabled) { transform: translateY(3px); box-shadow: none }
.tab:disabled { opacity: 0.55 }
.tab[aria-pressed='true'], .tab.go { color: var(--ink); background: #f6d06a }
.message { margin: 0; padding: 44px 10px; font-size: 19px; text-align: center }
.message .tab { margin-left: 10px }

ul { margin: 0; padding: 0; list-style: none; transition: opacity 0.2s }
.dim { opacity: 0.6 }
li { display: grid; grid-template-columns: auto minmax(0, 1fr) 150px 152px; align-items: center; gap: 22px; height: 54px; padding: 0 6px; border-top: 2px solid #15110e }
li:nth-child(even) { background: #ffffff08 }
.when, strong { display: flex; min-width: 0 }
/* One flap: two halves with the hinge line between them */
.flap { display: inline-grid; place-items: center; width: 34px; height: 42px; margin-right: 3px; font-size: 24px; font-style: normal; font-weight: 900; line-height: 1; white-space: pre; background: linear-gradient(#454a4e 0 48.5%, #101010 48.5% 51.5%, #383c40 51.5%); border-radius: 5px; box-shadow: 0 2px 0 #100c0a }
.when .flap, dd .flap { width: 22px; height: 36px; margin-right: 2px; font-size: 20px; color: #ffd97a }
.when .gap { width: 10px; background: none; box-shadow: none }
.flap.long { display: block; width: auto; min-width: 0; padding: 0 12px; overflow: hidden; line-height: 42px; text-overflow: ellipsis }
/* After .flap.long and the narrower flaps of a title, so it keeps its own width */
strong .flap.grade { flex: none; width: 44px; margin-left: auto; font-size: 20px; color: #a6d0dc }
.state { width: 100%; font-size: 18px }
.active { color: #ffd97a }
.paused { color: #a6d0dc }
.completed { color: #b9dc8f }
.missed { color: #ffb29b }
.abandoned { color: #cfc6b8 }
.actions { display: flex; justify-content: flex-end; gap: 8px }

.toon-card h2 { margin: 0; padding-right: 44px; font-size: 25px; font-weight: 900 }
.toon-card p { font-size: 18px }
.two { display: grid; grid-template-columns: 1fr 1fr; gap: 16px }

@media (max-width: 1100px) {
  .blank { display: none }
  li { grid-template-columns: auto minmax(0, 1fr) 130px 152px; gap: 14px }
  strong .flap { width: 30px; font-size: 22px }
  .flap.long { width: auto }
}
@media (max-width: 960px) {
  .board { margin-top: 34px; padding: 18px 16px 20px }
  dl { gap: 8px 18px }
  li { grid-template-columns: minmax(0, 1fr) auto; gap: 8px 10px; height: 108px; padding: 12px 2px }
  .when { order: 3 }
  .actions { order: 4 }
  .state { justify-self: end; width: 122px; font-size: 16px; height: 36px; margin: 0 }
  strong .flap { width: 27px; height: 36px; margin-right: 2px; font-size: 20px }
  .flap.long { width: auto; line-height: 36px }
  .when .flap { width: 15px; height: 30px; margin-right: 1px; font-size: 16px }
  .when .gap { width: 7px }
}
@media (max-width: 480px) {
  dl { justify-content: space-between; gap: 8px; width: 100% }
  dl div { display: grid; justify-items: center; gap: 2px }
  header .toon-key { width: 100% }
  dt { font-size: 16px }
  .tab { padding: 0 11px }
  strong .flap { width: 23px; font-size: 18px }
  .flap.long { width: auto }
}
</style>
