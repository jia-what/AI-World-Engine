<template>
  <div class="toon study" :class="{ away: map?.moving, leaving }">
    <WorldMap v-if="paths" :key="mapKey" ref="map" :levels="levels" :start="start" :covered="atlasOpen || bookOpen" @ready="onReady" />
    <div v-if="!ready" class="cover">
      <section v-if="error" class="toon-card message">
        <h1>地图没有打开</h1>
        <p role="alert">{{ error }}</p>
        <button type="button" class="toon-key" @click="load">重新加载</button>
      </section>
      <p v-else role="status">正在展开地图…</p>
    </div>

    <div v-show="ready" class="hud" :inert="atlasOpen || bookOpen || calendarOpen || map?.moving">
      <header>
        <div class="menu-box" @keydown.esc="menuOpen = false" @focusout="onMenuBlur">
          <button type="button" class="toon-panel" :aria-expanded="menuOpen" aria-label="我的菜单" @click="menuOpen = !menuOpen">
            <ToonIcon name="flag" :size="28" :weight="2" fill="#f6d987" /><strong>{{ level || '我' }}</strong>
          </button>
          <nav v-if="menuOpen" class="toon-card menu" aria-label="我的菜单">
            <p>{{ auth.username }}</p>
            <RouterLink to="/level-test">{{ level ? `水平测试：${level}` : '水平测试：测一测从哪开始' }}</RouterLink>
            <RouterLink to="/analytics">学习分析</RouterLink>
            <RouterLink to="/profile">个人资料</RouterLink>
            <RouterLink v-if="auth.isAdmin" to="/admin">后台管理</RouterLink>
            <button type="button" @click="logout">退出登录</button>
          </nav>
        </div>
        <div v-if="map" class="toon-panel where">
          <button type="button" class="turn" :disabled="map.map === 0" aria-label="上一张地图" @click="map.travel(map.map - 1)">
            <ToonIcon name="left" :size="20" :weight="3.4" />
          </button>
          <button type="button" class="name" :aria-label="`${mapName(map.map)}，打开地图总览`" @click="atlasOpen = true">
            <b>{{ mapName(map.map) }}</b><ToonIcon name="map" :size="20" :weight="2.2" />
          </button>
          <button type="button" class="turn" :disabled="map.map === map.maps - 1" aria-label="下一张地图" @click="map.travel(map.map + 1)">
            <ToonIcon name="right" :size="20" :weight="3.4" />
          </button>
        </div>
        <div class="stats">
          <button type="button" class="toon-panel" :aria-label="checkinLabel" @click="calendarOpen = true">
            <ToonIcon name="flame" :size="26" :weight="1.8" fill="#e8742c" /><strong>{{ calendar?.streak ?? '–' }}</strong>
            <span class="wide">{{ calendar?.checked ? '天，已打卡' : '天，去打卡' }}</span>
          </button>
          <RouterLink v-if="dueCount !== null" to="/review" class="toon-panel" :aria-label="`${dueCount} 项待复习`">
            <ToonIcon name="cards" :size="26" :weight="1.8" fill="#58a9c4" /><strong>{{ dueCount }}</strong><span class="wide">待复习</span>
          </RouterLink>
          <RouterLink to="/my-learning" class="toon-panel" :aria-label="`已通过 ${won} 关，共 ${levels.length} 关`">
            <ToonIcon name="cup" :size="26" :weight="1.8" fill="#eab53d" /><strong>{{ won }}</strong><span class="wide">/ {{ levels.length }} 关</span>
          </RouterLink>
        </div>
      </header>

      <div class="foot">
        <main class="toon-card level">
          <template v-if="current">
            <div class="info">
              <p class="path"><em v-if="recommended.includes(current.path.id)">推荐</em>{{ current.path.title }}，第 {{ current.step.number }} 关</p>
              <h1>{{ current.step.title }}</h1>
              <p role="status">
                <template v-if="notice">{{ notice }}</template>
                <template v-else-if="current.state === 'locked'">先通过“{{ previousTitle }}”，再来这一关。</template>
                <span v-else lang="en">{{ current.step.goal }}</span>
              </p>
              <ul v-if="current.step.tasks.length" class="toon-bar" aria-label="对话任务">
                <li v-for="task in current.step.tasks" :key="task.label">
                  <i :class="{ done: task.done }" />
                  <span :class="{ sr: current.step.tasks.length > 5 }">{{ task.label }}</span>
                  <span class="sr">{{ task.done ? '已完成' : '待完成' }}</span>
                </li>
              </ul>
            </div>
            <div class="acts">
              <button type="button" class="toon-key is-go" :disabled="current.state === 'locked' || busy" @click="enter">{{ actionText }}</button>
              <button v-if="current.step.hasPrep" type="button" class="toon-key" @click="openBook(current)">先预习</button>
              <button v-if="current.state === 'done'" type="button" class="toon-link" :disabled="busy" @click="lookBack">回看上次对话</button>
            </div>
          </template>
          <template v-else>
            <div class="info">
              <h1>{{ levels.length ? '这里还没有情景' : '还没有开放的路线' }}</h1>
              <p>{{ levels.length ? '新的情景上架后，会沿着这条路排开。' : '可以先到情景列表自由练习。' }}</p>
            </div>
            <div class="acts">
              <button v-if="next" type="button" class="toon-key" @click="map?.goTo(next)">回到当前关卡</button>
              <button v-else type="button" class="toon-key" @click="router.push('/scenarios')">去情景列表</button>
            </div>
          </template>
        </main>
        <nav class="dock" aria-label="主导航">
          <RouterLink to="/study" aria-current="page"><ToonIcon name="map" />闯关</RouterLink>
          <RouterLink to="/scenarios"><ToonIcon name="talk" />情景</RouterLink>
          <RouterLink to="/vocabulary"><ToonIcon name="book" />生词本</RouterLink>
          <RouterLink to="/corrections"><ToonIcon name="pen" />纠错</RouterLink>
          <RouterLink to="/my-learning"><ToonIcon name="chart" />记录</RouterLink>
        </nav>
      </div>
    </div>

    <MapAtlas v-if="atlasOpen && map" :levels="levels" :current="map.map" @close="atlasOpen = false" @go="goToMap" />
    <Transition name="book">
      <PrepBook v-if="bookLevel" :scenario-id="bookLevel.step.scenarioId" :tasks="bookLevel.step.tasks.map((task) => task.label)"
        :start-text="actionText" :start-disabled="bookLevel.state === 'locked' || busy" back-text="回地图"
        @close="closeBook" @start="startFromBook" />
    </Transition>
    <div v-if="calendarOpen" class="shade" @click.self="calendarOpen = false" @keydown.esc="calendarOpen = false">
      <CheckinCalendar :data="calendar" :busy="checking" :error="calendarError" @check-in="attend(true)" @retry="attend()"
        @close="calendarOpen = false" />
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, nextTick, onMounted, onUnmounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { createInstance } from '../../api/learning'
import { getLevelOverview } from '../../api/levelTest'
import { reviewToday } from '../../api/review'
import { attendance, enterStep, studyPaths, type CalendarView, type StudyPath } from '../../api/study'
import { useAuthStore } from '../../stores/auth'
import { mapName } from '../../world/lands'
import { toLevels, type Level } from '../../world/levels'
import MapAtlas from '../../world/MapAtlas.vue'
import { useToonStyle } from '../../world/toon'
import ToonIcon from '../../world/ToonIcon.vue'
import WorldMap from '../../world/WorldMap.vue'
import CheckinCalendar from './CheckinCalendar.vue'
import PrepBook from './PrepBook.vue'

useToonStyle()
const route = useRoute()
const router = useRouter()
const auth = useAuthStore()

const map = ref<InstanceType<typeof WorldMap>>()
const mapKey = ref(0)
const paths = ref<StudyPath[] | null>(null)
const recommended = ref<string[]>([])
const level = ref('')
const dueCount = ref<number | null>(null)
const error = ref('')
/** The pictures of the first map are there. */
const ready = ref(false)
const start = ref(0)
const busy = ref(false)
const leaving = ref(false)
const notice = ref('')
const atlasOpen = ref(false)
const menuOpen = ref(false)

const levels = computed(() => toLevels(paths.value ?? [], recommended.value))
const won = computed(() => levels.value.filter((item) => item.state === 'done').length)
const next = computed(() => levels.value.find((item) => item.state === 'next'))
const current = computed<Level | undefined>(() => levels.value[map.value?.selected ?? -1])
const previousTitle = computed(() => levels.value[(current.value?.index ?? 0) - 1]?.step.title)
const actionText = computed(() => {
  if (current.value?.state === 'locked') return '还没解锁'
  if (current.value?.state === 'done') return '再练一次'
  return current.value?.step.status === 'started' ? '继续闯关' : '开始闯关'
})

const timers: number[] = []
const later = (run: () => void, ms: number) => { timers.push(window.setTimeout(run, ms)) }

// ---- opening the map
// Remembers the house he went into, so that he walks on from there after passing the level.
type Spot = { key: string; passed: boolean }
const spotKey = `awe_map_spot:${auth.userId}`
function takeSpot(): Spot | null {
  try {
    return JSON.parse(sessionStorage.getItem(spotKey) || 'null')
  } catch {
    return null
  } finally {
    sessionStorage.removeItem(spotKey)
  }
}
let walkOn: Level | undefined

async function load() {
  error.value = ''
  ready.value = false
  try {
    // The level test only marks recommended paths; the map works without it.
    const [list, overview] = await Promise.all([studyPaths(), getLevelOverview().catch(() => null)])
    level.value = overview?.latest?.level ?? ''
    recommended.value = overview?.latest?.paths.map((path) => path.id) ?? []
    paths.value = list
  } catch (e) {
    error.value = e instanceof Error ? e.message : '请稍后重试'
    return
  }
  const spot = takeSpot()
  const before = levels.value.find((item) => item.key === spot?.key)
  const opened = levels.value.find((item) => item.step.scenarioId === Number(route.query.prep))
  start.value = (opened ?? before ?? next.value ?? levels.value[0])?.index ?? 0
  walkOn = undefined
  if (before?.state === 'done' && !spot?.passed) {
    const following = levels.value[before.index + 1]
    walkOn = following?.path === before.path ? following : next.value
    notice.value = `“${before.step.title}”通过了，${walkOn ? `下一站：${walkOn.step.title}。` : '全部关卡都已完成！'}`
  }
  mapKey.value++
}

function onReady() {
  ready.value = true
  const target = walkOn
  if (!target) return
  later(async () => {
    if (map.value?.moving || atlasOpen.value || bookOpen.value) return
    const text = notice.value
    await map.value?.goTo(target)
    await nextTick()
    notice.value = text
  }, 1000)
}
watch(() => map.value?.selected, () => { if (ready.value) notice.value = '' })

function goToMap(to: number) {
  atlasOpen.value = false
  void map.value?.travel(to)
}

// ---- going into a house
async function open(request: () => Promise<number>) {
  if (busy.value || !current.value) return
  busy.value = true
  const { key, state } = current.value
  try {
    // The server answers while he is still walking to the door.
    const [id] = await Promise.all([request(), map.value?.approach()])
    sessionStorage.setItem(spotKey, JSON.stringify({ key, passed: state === 'done' } satisfies Spot))
    leaving.value = true
    await new Promise<void>((resolve) => later(resolve, 260))
    await router.push(`/instances/${id}`)
  } catch (e) {
    leaving.value = false
    map.value?.closeIn(false)
    ElMessage.error(e instanceof Error ? e.message : '请稍后重试')
    // An administrator may have changed the path in the meantime.
    paths.value = await studyPaths().catch(() => paths.value)
  } finally {
    busy.value = false
  }
}
function enter() {
  const { path, step, state } = current.value!
  return open(async () => (state === 'done'
    ? (await createInstance(step.scenarioId)).data.instanceId
    : enterStep(path.id, step.scenarioId)))
}
function lookBack() {
  const { path, step } = current.value!
  return open(() => enterStep(path.id, step.scenarioId))
}

// ---- the preparation book has its own address, so the browser's back button closes it
const bookLevel = computed(() => {
  const id = Number(route.query.prep)
  if (!id || !ready.value) return undefined
  return current.value?.step.scenarioId === id ? current.value : levels.value.find((item) => item.step.scenarioId === id)
})
const bookOpen = computed(() => Boolean(bookLevel.value))
let openedHere = false
function openBook(item: Level) {
  openedHere = true
  void router.push({ query: { prep: item.step.scenarioId } })
}
function closeBook() {
  if (openedHere) router.back()
  else void router.replace({ query: {} })
}
watch(bookOpen, (isOpen) => {
  map.value?.closeIn(isOpen)
  if (isOpen) return
  openedHere = false
  // Words saved in the book are due today.
  void loadReview()
})
async function startFromBook() {
  await router.replace({ query: {} })
  // The closing book moves the camera back first, then he sets off.
  await nextTick()
  await enter()
}

// ---- check-in and review
const calendar = ref<CalendarView | null>(null)
const calendarOpen = ref(false)
const calendarError = ref('')
const checking = ref(false)
const checkinLabel = computed(() => (calendar.value
  ? `连续打卡 ${calendar.value.streak} 天，${calendar.value.checked ? '今天已打卡' : '今天还没打卡'}`
  : '每日打卡'))
async function attend(submit = false) {
  if (checking.value) return
  checking.value = true
  calendarError.value = ''
  try {
    calendar.value = await attendance(submit)
    if (submit) ElMessage.success('今天已打卡')
  } catch (e) {
    calendarError.value = e instanceof Error ? e.message : '打卡信息加载失败'
  } finally {
    checking.value = false
  }
}
function onNewDay() {
  const beijing = new Date(Date.now() + 8 * 3600000).toISOString().slice(0, 10)
  if (!document.hidden && calendar.value && beijing !== calendar.value.today) void attend()
}
const loadReview = () => reviewToday().then((today) => { dueCount.value = today.dueCount }, () => {})

// ---- menu
function onMenuBlur(event: FocusEvent) {
  if (!(event.currentTarget as HTMLElement).contains(event.relatedTarget as Node | null)) menuOpen.value = false
}
function logout() {
  auth.logout()
  void router.push({ name: 'login' })
}

let clock: number | undefined
onMounted(() => {
  void load()
  void loadReview()
  void attend()
  clock = window.setInterval(onNewDay, 30000)
  document.addEventListener('visibilitychange', onNewDay)
})
onUnmounted(() => {
  timers.forEach(clearTimeout)
  clearInterval(clock)
  document.removeEventListener('visibilitychange', onNewDay)
})
</script>

<style scoped>
.study { height: 100vh; height: 100dvh; min-height: 520px; overflow: hidden; background: #8fae55 }
.study::after { content: ''; position: absolute; inset: 0; z-index: 500; background: #f5f7fb; opacity: 0; pointer-events: none; transition: opacity 0.25s }
.study.leaving::after { opacity: 1 }
.away :deep(.spot) { opacity: 0; pointer-events: none }
.away .hud { opacity: 0 }

.cover { position: absolute; inset: 0; z-index: 310; display: grid; place-items: center; padding: 20px; font-size: 22px; color: #fff7e2; background: #6d8b3c }
.message { max-width: 420px; padding: 24px 30px 30px; font-size: 16px; color: var(--ink); text-align: center }
.message h1 { margin: 0; font-size: 26px }

.hud { position: absolute; inset: 0; z-index: 300; display: flex; flex-direction: column; justify-content: space-between; padding: 20px 26px 24px; pointer-events: none; transition: opacity 0.25s }
.hud header { display: flex; flex-wrap: wrap; justify-content: space-between; gap: 10px }
.hud .toon-panel, .hud .toon-card, .dock { pointer-events: auto }
.stats { display: flex; gap: 10px }

.menu-box { position: relative }
.menu { position: absolute; left: 0; top: 68px; z-index: 5; display: grid; min-width: 250px; padding: 14px }
.menu p { margin: 0; padding: 2px 12px 8px; color: var(--soft); overflow-wrap: anywhere }
.menu a, .menu button { padding: 8px 12px; font-size: 17px; font-weight: 900; text-align: left; border-radius: 12px }
.menu a:hover, .menu button:hover { background: #f6d98799 }

.where { gap: 10px; padding: 0 7px }
.name { display: flex; align-items: center; gap: 8px; padding: 4px 8px; border-radius: 12px }
.name b { font-size: 18px; font-weight: 900; white-space: nowrap }
.name:hover { background: #f6d98799 }
.turn { display: grid; place-items: center; width: 38px; height: 38px; background: var(--yellow); border: 2.5px solid var(--ink); border-radius: 13px 11px 14px 10px }
.turn:disabled { background: #e6dcc4; opacity: 0.45 }

.foot { display: flex; align-items: flex-end; justify-content: space-between; gap: 22px }
.level { flex: 0 1 620px; display: flex; flex-wrap: wrap; align-items: center; gap: 12px 24px; padding: 18px 24px 24px }
.info { flex: 1 1 290px; min-width: 0 }
.info p { margin: 0; font-weight: 600 }
.info .path { font-size: 15px; font-weight: 700; color: var(--soft) }
.info em { margin-right: 8px; padding: 1px 8px; font-style: normal; font-size: 14px; color: #fff; background: #4d7a31; border-radius: 8px }
.level h1 { margin: 0; font-size: 30px; line-height: 1.25; font-weight: 900; letter-spacing: 0.05em; overflow-wrap: anywhere }
.info ul { margin: 8px 0 0; padding: 0; list-style: none }
.info li { font-size: 13px; line-height: 1.35; color: var(--soft) }
.info li i { margin-bottom: 3px }
.acts { flex: 1 0 178px; display: flex; flex-direction: column; align-items: center; gap: 14px }

.dock { display: flex; gap: 4px; padding: 8px; background: var(--blue) var(--paper); background-blend-mode: multiply; border: 4px solid var(--ink); border-radius: 28px 24px 30px 23px / 24px 29px 23px 28px; box-shadow: 0 7px 0 var(--ink), 0 18px 30px #2b1f1840 }
.dock a { display: flex; flex-direction: column; align-items: center; justify-content: center; gap: 2px; width: 62px; height: 60px; font-size: 14px; color: #fff7e2; border-radius: 17px 15px 18px 14px }
.dock a[aria-current='page'] { background: var(--yellow); color: var(--ink); box-shadow: inset 0 0 0 2.5px var(--ink) }

.shade { position: absolute; inset: 0; z-index: 380; display: grid; place-items: center; padding: 16px; overflow: auto; background: #2b1f1899 }
.sr { position: absolute; width: 1px; height: 1px; overflow: hidden; clip-path: inset(50%) }

.book-enter-active { transition: transform 0.48s cubic-bezier(0.3, 0.9, 0.4, 1) }
.book-leave-active { transition: transform 0.33s cubic-bezier(0.6, 0, 0.9, 0.5) }
.book-enter-from, .book-leave-to { transform: translateY(100%) }

@media (max-width: 960px) {
  .wide { display: none }
}
@media (max-width: 760px) {
  .hud { padding: 14px 12px }
  .where { order: 3; margin: 0 auto; height: 48px; gap: 9px; padding: 0 5px }
  .turn { width: 34px; height: 34px }
  .foot { flex-direction: column; align-items: center; gap: 16px }
  .level { flex: none; width: 100%; padding: 14px 18px 18px }
  .level h1 { font-size: 26px }
  .info .path { font-size: 14px }
  .acts { flex: 1 1 100%; flex-flow: row wrap; justify-content: center; gap: 12px }
  .acts .toon-key { flex: 1 1 40%; width: auto; height: 50px }
  .dock a { width: 60px; height: 56px }
}
@media (max-width: 760px) and (max-height: 740px) {
  .level { padding: 10px 16px 14px; row-gap: 8px }
  .level h1 { font-size: 23px }
  .info p:not(.path) { overflow: hidden; white-space: nowrap; text-overflow: ellipsis }
  .info li { overflow: hidden; white-space: nowrap; text-overflow: ellipsis }
  .acts { gap: 8px 12px }
  .foot { gap: 12px }
}
@media (min-width: 761px) and (max-height: 720px) {
  .hud { padding-block: 14px 18px }
  .level { padding: 12px 22px 18px }
  .level h1 { font-size: 26px }
}
@media (prefers-reduced-motion: reduce) {
  .book-enter-active, .book-leave-active { transition: none }
}
</style>
