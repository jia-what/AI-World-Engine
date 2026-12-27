<template>
  <div class="toon study" :class="{ away: map?.moving }">
    <WorldMap v-if="chapters" :key="mapKey" ref="map" :chapters="chapters" :levels="levels" :start="start" :covered="atlasOpen || bookOpen" :emerging="emerging" :recommended="advice?.scenarioId" @ready="onReady" />
    <div v-if="!ready" class="cover" :class="{ lit: emerging }">
      <section v-if="error" class="toon-card message">
        <h1>地图没有打开</h1>
        <p role="alert">{{ error }}</p>
        <button type="button" class="toon-key" @click="load">重新加载</button>
      </section>
      <p v-else role="status">正在展开地图…</p>
    </div>
    <p v-if="waiting" class="hold" role="status">正在进门…</p>

    <div v-show="ready" class="hud" :inert="atlasOpen || bookOpen || calendarOpen || map?.moving">
      <header>
        <div class="mine"><MyMenu /><NoticeBoard :calm="calm" /></div>
        <div v-if="map" class="toon-panel where">
          <button type="button" class="turn" :disabled="map.map === 0" aria-label="上一张地图" @click="map.travel(map.map - 1)">
            <ToonIcon name="left" :size="20" :weight="3.4" />
          </button>
          <button type="button" class="name" :aria-label="`${place}，打开大地图`" @click="atlasOpen = true">
            <b>{{ place }}</b><ToonIcon name="map" :size="20" :weight="2.2" />
          </button>
          <button type="button" class="turn" :disabled="map.map === map.maps - 1" aria-label="下一张地图" @click="map.travel(map.map + 1)">
            <ToonIcon name="right" :size="20" :weight="3.4" />
          </button>
        </div>
        <div class="stats">
          <button type="button" class="toon-panel" :aria-label="checkinLabel" @click="calendarOpen = true">
            <ToonIcon name="flame" :size="26" :weight="1.8" fill="#e8742c" /><strong>{{ calendar?.streak ?? '–' }}</strong>
            <span class="wide">天{{ calendar?.checked ? '，已签到' : '' }}</span>
          </button>
          <template v-if="today && left">
            <p class="toon-panel" role="img" :aria-label="`今天对话 ${today.turns} 轮，目标 ${today.turnGoal} 轮`">
              <ToonIcon :name="left.turns ? 'talk' : 'check'" :size="26" :weight="left.turns ? 1.8 : 3.4" :fill="left.turns ? '#a9cb7f' : 'none'" /><strong>{{ today.turns }}<small>/{{ today.turnGoal }}</small></strong><span class="wide">轮对话</span>
            </p>
            <p class="toon-panel" role="img" :aria-label="`今天复习 ${today.reviews} 项，目标 ${today.reviewGoal} 项，还有 ${today.dueReviews} 项待复习`">
              <ToonIcon :name="left.reviews ? 'cards' : 'check'" :size="26" :weight="left.reviews ? 1.8 : 3.4" :fill="left.reviews ? '#58a9c4' : 'none'" /><strong>{{ today.reviews }}<small>/{{ today.reviewGoal }}</small></strong><span class="wide">项复习</span>
            </p>
          </template>
          <p class="toon-panel won" role="img" :aria-label="`已通过 ${won} 关，共 ${levels.length} 关`">
            <ToonIcon name="cup" :size="26" :weight="1.8" fill="#eab53d" /><strong>{{ won }}</strong><span class="wide">/ {{ levels.length }} 关</span>
          </p>
        </div>
      </header>

      <div class="foot">
        <main class="toon-card level">
          <template v-if="current">
            <div class="info">
              <p class="path">{{ island?.title }}，第 {{ current.step.number }} 关<template v-if="current.step.focus">，多练{{ SKILLS[current.step.focus] }}</template></p>
              <h1>{{ current.step.title }}</h1>
              <p role="status">
                <template v-if="notice">{{ notice }}</template>
                <template v-else-if="current.state === 'locked'">先通过“{{ previousTitle }}”，再来这一关。</template>
                <template v-else-if="restarts">换难度会重新开始。现在的 {{ current.step.level }} 对话会结束，记录还能查看。</template>
                <span v-else lang="en">{{ current.step.goal }}</span>
              </p>
              <p v-if="advice?.skill && advice.scenarioId === current.step.scenarioId && !notice" class="advice"><b>推荐</b>最近{{ SKILLS[advice.skill] }}偏弱，正好多练</p>
              <ul v-if="current.step.tasks.length" class="toon-bar" aria-label="对话任务">
                <li v-for="task in current.step.tasks" :key="task.label">
                  <i :class="{ done: task.done }" />
                  <span :class="{ sr: current.step.tasks.length > 5 }">{{ task.label }}</span>
                  <span class="sr">{{ task.done ? '已完成' : '待完成' }}</span>
                </li>
              </ul>
              <DifficultyPick v-if="current.state !== 'locked'" v-model="difficulty" :passed="current.step.passedLevels" :disabled="busy" />
            </div>
            <div class="acts">
              <button type="button" class="toon-key is-go" :disabled="current.state === 'locked' || busy" @click="enter">{{ actionText }}</button>
              <button v-if="current.step.hasPrep" type="button" class="toon-key" @click="openBook(current)">先预习</button>
              <button v-if="current.state === 'done'" type="button" class="toon-link" :disabled="busy" @click="lookBack">回看上次对话</button>
            </div>
          </template>
          <template v-else>
            <div class="info">
              <h1>{{ levels.length ? '这座岛还没有情景' : '还没有开放的情景' }}</h1>
              <p>{{ levels.length ? '新的情景上架后，会沿着这条路排开。' : '可以先到情景列表自由练习。' }}</p>
            </div>
            <div class="acts">
              <button v-if="next" type="button" class="toon-key" @click="map?.goTo(next)">回到当前关卡</button>
              <button v-else type="button" class="toon-key" @click="router.push('/scenarios')">去情景列表</button>
            </div>
          </template>
        </main>
        <MainDock />
      </div>
    </div>

    <MapAtlas v-if="atlasOpen && map" :chapters="chapters!" :levels="levels" :current="map.map" @close="atlasOpen = false" @go="goToMap" @visit="visit" />
    <Transition name="book">
      <PrepBook v-if="bookLevel" :scenario-id="bookLevel.step.scenarioId" :level="difficulty" :tasks="bookLevel.step.tasks.map((task) => task.label)"
        :start-text="actionText" :start-disabled="bookLevel.state === 'locked' || busy" back-text="回地图"
        @close="closeBook" @start="startFromBook" />
    </Transition>
    <div v-if="calendarOpen" class="shade" @click.self="calendarOpen = false" @keydown.esc="calendarOpen = false">
      <CheckinCalendar :data="calendar" :error="checkinError" @retry="checkIn" @close="calendarOpen = false" />
    </div>
    <FirstSteps v-if="touring" :house="current?.step.title ?? ''" :tested="replaying ? '' : auth.level" :start-text="actionText" :replay="replaying" @done="endTour" />
  </div>
</template>

<script setup lang="ts">
import { computed, nextTick, onMounted, onUnmounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { getLevelOverview } from '../../api/levelTest'
import { getToday, missing, type Today } from '../../api/analytics'
import { finishTour, getProfile } from '../../api/management'
import { enterStep, recommendedLevel, studyMap, type Chapter, type Recommendation } from '../../api/study'
import { island as tune } from '../../sound'
import { useAuthStore } from '../../stores/auth'
import { calendar, checkIn, checkinError } from '../../world/checkin'
import { usualDifficulty } from '../../world/difficulty'
import { chapterNumber, chapterOf, islandAt, landOf } from '../../world/lands'
import { toLevels, type Level } from '../../world/levels'
import MainDock from '../../world/MainDock.vue'
import MapAtlas from '../../world/MapAtlas.vue'
import MyMenu from '../../world/MyMenu.vue'
import { passage } from '../../world/passage'
import { loadPicture } from '../../world/pictures'
import { roomOf } from '../../world/places'
import { SKILLS } from '../../world/skills'
import ToonIcon from '../../world/ToonIcon.vue'
import WorldMap from '../../world/WorldMap.vue'
import CheckinCalendar from './CheckinCalendar.vue'
import DifficultyPick from './DifficultyPick.vue'
import FirstSteps from './FirstSteps.vue'
import NoticeBoard from './NoticeBoard.vue'
import PrepBook from './PrepBook.vue'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()

const map = ref<InstanceType<typeof WorldMap>>()
const mapKey = ref(0)
const chapters = ref<Chapter[] | null>(null)
const today = ref<Today | null>(null)
const left = computed(() => today.value && missing(today.value))
const error = ref('')
/** The pictures of the first map are there. */
const ready = ref(false)
const start = ref(0)
const busy = ref(false)
/** The light covers the map, but the server has not answered yet. */
const waiting = ref(false)
/** He comes back out of a conversation. */
const emerging = ref(passage.lit)
passage.lit = false
const notice = ref('')
/** The map has opened and he is not about to walk on. */
const settled = ref(false)
const calm = computed(() => settled.value && introduced.value && !touring.value && !busy.value && !bookOpen.value && !atlasOpen.value && !calendarOpen.value)
const atlasOpen = ref(false)

const levels = computed(() => toLevels(chapters.value ?? []))
const island = computed(() => (map.value && chapters.value ? islandAt(chapters.value, map.value.map) : undefined))
const place = computed(() => (map.value ? `${chapterNumber(chapterOf(map.value.map))} · ${island.value?.title}` : ''))
watch(() => map.value?.map, (now) => { if (now !== undefined) tune.value = landOf(now) })
const won = computed(() => levels.value.filter((item) => item.state === 'done').length)
const next = computed(() => levels.value.find((item) => item.state === 'next'))
const current = computed<Level | undefined>(() => levels.value[map.value?.selected ?? -1])
const previousTitle = computed(() => levels.value[(current.value?.index ?? 0) - 1]?.step.title)
/** Chosen on this card. A conversation in progress keeps its own difficulty until the learner asks for another. */
const picked = ref('')
const difficulty = computed({
  get: () => picked.value || current.value?.step.level || usualDifficulty('A1'),
  set: (value) => { picked.value = auth.practiceLevel = value },
})
const restarts = computed(() => Boolean(current.value?.step.level) && current.value!.step.level !== difficulty.value)
watch(() => current.value?.key, () => { picked.value = '' })
const actionText = computed(() => {
  if (current.value?.state === 'locked') return '还没解锁'
  if (restarts.value) return '重新开始'
  if (current.value?.step.level) return '继续闯关'
  return current.value?.state === 'done' ? '再练一次' : '开始闯关'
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
const advice = ref<Recommendation | null>(null)

async function load() {
  error.value = ''
  ready.value = false
  try {
    // The level test only suggests a difficulty; the map works without it.
    const [list, overview] = await Promise.all([studyMap(), getLevelOverview().catch(() => null)])
    auth.level = overview?.latest?.level ?? ''
    if (!list.length) {
      error.value = '还没有开放的章节，可以先到情景列表自由练习。'
      return
    }
    chapters.value = list
  } catch (e) {
    error.value = e instanceof Error ? e.message : '请稍后重试'
    return
  }
  const spot = takeSpot()
  const before = levels.value.find((item) => item.key === spot?.key)
  const opened = levels.value.find((item) => item.step.scenarioId === Number(route.query.prep))
  // Chosen on another page. Coming out of a house he walks there, otherwise he is there already.
  const wanted = levels.value.find((item) => item.step.scenarioId === Number(route.query.go) && item.state !== 'locked')
  if (route.query.go) void router.replace({ query: {} })
  // The introduction is about the very first house, however far the learner has come.
  const first = route.query.tour ? levels.value[0] : undefined
  start.value = (first ?? opened ?? before ?? wanted ?? next.value ?? levels.value[0])?.index ?? 0
  walkOn = undefined
  if (before?.state === 'done' && !spot?.passed) {
    const following = levels.value[before.index + 1]
    walkOn = following?.map === before.map ? following : next.value
    notice.value = `“${before.step.title}”通过了，${walkOn ? `下一站：${walkOn.step.title}。` : '全部关卡都已完成！'}`
  }
  if (before && wanted && wanted !== before) {
    walkOn = wanted
    notice.value = `去推荐的下一关：${wanted.step.title}。`
  }
  mapKey.value++
}

function onReady() {
  ready.value = true
  const target = walkOn
  if (!target) {
    later(() => { settled.value = true }, emerging.value ? 2400 : 900)
    return
  }
  later(async () => {
    if (map.value?.moving || atlasOpen.value || bookOpen.value) return
    const text = notice.value
    await map.value?.goTo(target)
    await nextTick()
    notice.value = text
    settled.value = true
  }, emerging.value ? 2100 : 1000)
}
watch(() => map.value?.selected, () => { if (ready.value) notice.value = '' })

function goToMap(to: number) {
  atlasOpen.value = false
  void map.value?.travel(to)
}
function visit(level: Level) {
  atlasOpen.value = false
  void map.value?.goTo(levels.value[level.index])
}

// ---- the introduction: once for a new account, and again from the menu
/** Known to need no introduction, or it is over. */
const introduced = ref(false)
const touring = ref(false)
const replaying = ref(false)
const isNew = getProfile().then((profile) => {
  auth.startLevel = profile.startLevel ?? ''
  return profile.toured === false
}, () => false)
async function introduce() {
  replaying.value = Boolean(route.query.tour)
  if (replaying.value) {
    void router.replace({ query: {} })
    if (current.value?.index !== 0) await map.value?.goTo(levels.value[0])
  } else if (introduced.value || !await isNew || levels.value.some((item) => ['done', 'started'].includes(item.step.status))) {
    introduced.value = true
    return
  }
  touring.value = Boolean(current.value) && !busy.value && !bookOpen.value
  introduced.value = !touring.value
}
watch(() => settled.value && Boolean(route.query.tour || !introduced.value), (now) => { if (now && !touring.value) void introduce() })
function endTour(level: string, go: boolean) {
  touring.value = false
  introduced.value = true
  // If this fails, the introduction simply comes once more.
  finishTour(level).catch(() => {})
  if (go && current.value?.state !== 'locked') void enter()
  // Seen again: back to where he had got to.
  else if (replaying.value && next.value && next.value !== current.value) void map.value?.goTo(next.value)
}

// ---- going into a house
async function open(request: () => Promise<number>) {
  if (busy.value || !current.value) return
  busy.value = true
  const { key, state, step } = current.value
  // Fetched while he is still walking to the door, like the server's answer. The next page reports a failure.
  loadPicture(roomOf(step.place, step.room, step.scenarioId)).catch(() => {})
  import('./InteractionView.vue').catch(() => {})
  const walk = map.value?.goIn().then(() => later(() => { waiting.value = busy.value }, 700))
  try {
    const [id] = await Promise.all([request(), walk])
    sessionStorage.setItem(spotKey, JSON.stringify({ key, passed: state === 'done' } satisfies Spot))
    await router.push(`/instances/${id}`)
  } catch (e) {
    // Let him arrive first, then bring him back out.
    await walk
    waiting.value = false
    void map.value?.comeOut()
    ElMessage.error(e instanceof Error ? e.message : '请稍后重试')
    // An administrator may have moved the house in the meantime.
    const list = await studyMap().catch(() => null)
    if (list?.length && JSON.stringify(list) !== JSON.stringify(chapters.value)) {
      chapters.value = list
      start.value = next.value?.index ?? 0
      mapKey.value++
    }
  } finally {
    busy.value = false
    waiting.value = false
  }
}
function enter() {
  const { scenarioId } = current.value!.step
  return open(() => enterStep(scenarioId, difficulty.value))
}
function lookBack() {
  const { scenarioId } = current.value!.step
  return open(() => enterStep(scenarioId))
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
  void loadToday()
})
async function startFromBook() {
  await router.replace({ query: {} })
  // The closing book moves the camera back first, then he sets off.
  await nextTick()
  await enter()
}

// ---- check-in and review
const calendarOpen = ref(false)
const checkinLabel = computed(() => (calendar.value
  ? `连续签到 ${calendar.value.streak} 天，${calendar.value.checked ? '今天已签到' : '今天还没签到'}，打开日历`
  : '签到日历'))
// A new day begins with the first look at the site after midnight.
watch(() => calendar.value?.today, (day, before) => { if (day && before && day !== before) void loadToday() })
const loadToday = () => getToday().then((data) => { today.value = data }, () => {})

onMounted(() => {
  void load()
  void recommendedLevel().then((item) => { advice.value = item })
  void loadToday()
})
onUnmounted(() => {
  timers.forEach(clearTimeout)
})
</script>

<style scoped>
.study { height: 100vh; height: 100dvh; min-height: 520px; overflow: hidden; background: #8fae55 }
.away :deep(.spot) { opacity: 0; pointer-events: none }
.away .hud { opacity: 0 }

.cover { position: absolute; inset: 0; z-index: 310; display: grid; place-items: center; padding: 20px; font-size: 22px; color: #fff7e2; background: #6d8b3c }
.cover.lit { color: var(--soft); background: #ffefc2 }
.hold { position: absolute; inset: 0; z-index: 430; display: grid; place-items: center; margin: 0; font-size: 22px; color: var(--soft) }
.message { max-width: 420px; padding: 24px 30px 30px; font-size: 16px; color: var(--ink); text-align: center }
.message h1 { margin: 0; font-size: 26px }

.hud { position: absolute; inset: 0; z-index: 300; display: flex; flex-direction: column; justify-content: space-between; padding: 20px 26px 24px; pointer-events: none; transition: opacity 0.25s }
.hud header { display: flex; flex-wrap: wrap; justify-content: space-between; gap: 10px }
.hud .toon-panel, .hud .toon-card { pointer-events: auto }
.mine { display: flex; gap: 10px }
.stats { display: flex; gap: 10px }
.stats p { margin: 0 }
.stats small { font-size: 0.8em; color: var(--soft) }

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
.info .advice { margin-top: 6px; font-size: 16px }
.advice b { margin-right: 8px; padding: 1px 9px 2px; font-size: 15px; color: #fff8e6; background: var(--red); border: 2px solid var(--ink); border-radius: 10px 8px 11px 7px }
.level h1 { margin: 0; font-size: 30px; line-height: 1.25; font-weight: 900; letter-spacing: 0.05em; overflow-wrap: anywhere }
.info ul { margin: 8px 0 0; padding: 0; list-style: none }
.info li { font-size: 13px; line-height: 1.35; color: var(--soft) }
.info li i { margin-bottom: 3px }
.info .pick { margin-top: 14px }
.acts { flex: 1 0 178px; display: flex; flex-direction: column; align-items: center; gap: 14px }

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
  .stats { gap: 6px }
  .stats .toon-panel { gap: 3px; padding: 0 6px }
  .stats strong { font-size: 18px }
  .stats svg { width: 19px; height: 19px }
  .won { display: none }
  /* The bell stands beside the name of the island, because the first row is full. */
  .mine { display: contents }
  .mine :deep(.bell) { order: 4; height: 48px; padding: 0 9px }
  .where { order: 3; margin: 0 auto; height: 48px; gap: 9px; padding: 0 5px }
  .turn { width: 34px; height: 34px }
  .foot { flex-direction: column; align-items: center; gap: 16px }
  .level { flex: none; width: 100%; padding: 14px 18px 18px }
  .level h1 { font-size: 26px }
  .info .path { font-size: 14px }
  .acts { flex: 1 1 100%; flex-flow: row wrap; justify-content: center; gap: 12px }
  .acts .toon-key { flex: 1 1 40%; width: auto; height: 50px }
}
@media (max-width: 760px) and (max-height: 740px) {
  .level { padding: 10px 16px 14px; row-gap: 8px }
  .level h1 { font-size: 23px }
  /* The conversation shows the goal again; here the house needs the room. */
  .info p:has(> [lang='en']) { display: none }
  .info .pick { margin-top: 10px }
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
