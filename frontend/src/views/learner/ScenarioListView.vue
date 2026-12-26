<template>
  <div class="toon yard">
    <Transition name="light"><LivePicture :key="land" class="land" :name="land" :paused="shown !== null" /></Transition>
    <div class="content" :inert="shown !== null">
      <header>
        <h1>情景明信片</h1>
        <p>翻过来看看背面，喜欢就走进照片里聊一聊。红标是建议难度，出发前可以自己换</p>
        <div v-if="chapters.length > 1 || mine" class="chapters" role="group" aria-label="章节">
          <button v-for="one in chapters" :key="one.chapter" type="button" class="toon-key" :class="{ 'is-on': one === chapter }" :aria-pressed="one === chapter" @click="open = one.chapter">
            <ToonIcon v-if="one.chapter === MINE" name="pen" :size="20" :weight="2.4" />{{ one.title }}<small>{{ one.cards.length }} 张</small>
          </button>
        </div>
      </header>

      <p v-if="loading" class="toon-panel news" role="status">正在挂明信片…</p>
      <section v-else-if="error" class="toon-card news">
        <p role="alert">{{ error }}</p>
        <button type="button" class="toon-key" @click="load">重新加载</button>
      </section>
      <p v-else-if="!items.length && !mine" class="toon-panel news">还没有发布的情景</p>

      <main v-else ref="lines" :style="{ '--cols': cols }">
        <div v-for="(row, r) in rows" :key="`${chapter?.chapter}-${r}`" class="row">
          <svg viewBox="0 0 100 60" preserveAspectRatio="none" aria-hidden="true">
            <path d="M0 10Q50 58 100 10" /><path class="twist" d="M0 10Q50 58 100 10" />
          </svg>
          <div v-for="(item, i) in row" :key="item?.scenarioId ?? 'note'" class="spot" :style="hang(r, i, row.length)">
            <img class="peg" :src="picture('peg')" alt="" draggable="false" />
            <RouterLink v-if="item" :to="`/scenarios/${item.scenarioId}`" class="card" :class="{ away: shown === item.scenarioId }" :data-card="item.scenarioId">
              <img :src="picture(roomOf(item.place, item.room, item.scenarioId).replace('room-', 'card-'))" alt="" draggable="false" />
              <i v-if="before(item.scenarioId) || ownOf(item.scenarioId)?.open === false" class="shut" role="img" :aria-label="before(item.scenarioId) ? '还没解锁' : '已下架'"><ToonIcon name="lock" :size="21" :weight="3" /></i>
              <strong>{{ item.title }}</strong><b :aria-label="`建议难度 ${item.difficulty}`">{{ item.difficulty }}</b>
            </RouterLink>
            <button v-else-if="chapter?.chapter === MINE" type="button" class="card note" :disabled="noNew !== ''" @click="old = undefined; writing = true">
              <strong>{{ mine!.items.length ? '再写一张' : '写一张自己的' }}</strong><span>{{ noNew || '一句话，变成一次对话' }}</span>
            </button>
            <RouterLink v-else to="/level-test" class="card note"><strong>不知道从哪张开始？</strong><span>坐热气球测一测</span></RouterLink>
          </div>
        </div>
      </main>
    </div>

    <TravelBars :inert="shown !== null" />
    <ScenarioCard v-if="shown !== null" ref="big" :key="shown" :scenario-id="shown" :item="find(shown)" :own="ownOf(shown)" :can-rewrite="mine?.open" :before="before(shown)"
      :origin="origin" @close="router.push('/scenarios')" @rewrite="old = ownOf(shown); writing = true" @removed="afterRemoval" />
    <WriteScenario v-if="writing && mine" :shelf="mine" :old="old" @close="writing = false" @written="afterWriting" />
  </div>
</template>

<script setup lang="ts">
import { computed, nextTick, onMounted, onUnmounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { listScenarios, type ScenarioItem } from '../../api/learning'
import { myScenarios, type OwnScenario, type OwnShelf } from '../../api/myScenarios'
import { levelBefore, studyMap, type Chapter } from '../../api/study'
import { useAuthStore } from '../../stores/auth'
import { hourOf, inLight } from '../../world/lands'
import LivePicture from '../../world/LivePicture.vue'
import { picture } from '../../world/pictures'
import { roomOf } from '../../world/places'
import ToonIcon from '../../world/ToonIcon.vue'
import TravelBars from '../../world/TravelBars.vue'
import ScenarioCard from './ScenarioCard.vue'
import WriteScenario from './WriteScenario.vue'

const route = useRoute()
const router = useRouter()

const loading = ref(true)
const error = ref('')
const items = ref<ScenarioItem[]>([])
/** Visitors have no map of their own, so nothing looks locked to them. */
const map = ref<Chapter[]>([])
const before = (id: number) => levelBefore(map.value, id)
async function load() {
  loading.value = true
  error.value = ''
  const known = useAuthStore().isAuthenticated
  if (known) void studyMap().then((chapters) => { map.value = chapters }, () => {})
  try {
    const own = known ? loadMine() : null
    items.value = (await listScenarios()).data?.items ?? []
    await own
  } catch (e) {
    error.value = e instanceof Error ? e.message : '加载失败'
  } finally {
    loading.value = false
  }
}

// ---- what the learner has written
/** Stands for the group of the learner's own cards. */
const MINE = -1
const shelf = ref<OwnShelf | null>(null)
/** Nothing to show while new ones are not allowed and there are no old ones. */
const mine = computed(() => (shelf.value && (shelf.value.open || shelf.value.items.length) ? shelf.value : null))
const noNew = computed(() => {
  const { open: allowed, items: kept, limit, left } = mine.value!
  return !allowed ? '现在不能写新的' : kept.length >= limit ? `最多存 ${limit} 张，先删一张` : left ? '' : '今天写完了，明天再来'
})
const writing = ref(false)
/** The one that is written again */
const old = ref<OwnScenario>()
const ownOf = (id: number | null) => shelf.value?.items.find((item) => item.scenarioId === id)
const find = (id: number) => ownOf(id) ?? items.value.find((item) => item.scenarioId === id)
const loadMine = () => myScenarios().then((data) => { shelf.value = data }, () => {})
async function afterWriting(item: OwnScenario) {
  await loadMine()
  writing.value = false
  void router.push(`/scenarios/${item.scenarioId}`)
}
async function afterRemoval() {
  await router.push('/scenarios')
  await loadMine()
}

// ---- one chapter at a time, in its own light
const chapters = computed(() => {
  const all: { chapter: number; title: string; cards: ScenarioItem[] }[] = []
  for (const item of items.value) {
    const n = item.chapter ?? 0
    const same = all.find((one) => one.chapter === n)
    if (same) same.cards.push(item)
    else all.push({ chapter: n, title: item.chapterTitle ?? '还没上地图', cards: [item] })
  }
  if (mine.value) all.push({ chapter: MINE, title: '我的', cards: mine.value.items })
  return all
})
const open = ref<number>()
const chapter = computed(() => chapters.value.find((one) => one.chapter === open.value) ?? chapters.value[0])
const land = computed(() => inLight('landB0', hourOf(Math.max(0, (chapter.value?.chapter ?? 1) - 1))))
/** Turns to the chapter in which a card hangs. */
async function turnTo(id: number) {
  const item = find(id)
  if (item) open.value = ownOf(id) ? MINE : item.chapter ?? 0
  await nextTick()
}

// ---- the lines
const width = ref(window.innerWidth)
const cols = computed(() => (width.value < 620 ? 2 : width.value < 900 ? 3 : width.value < 1200 ? 4 : 5))
/** The empty place after the last card holds the note. */
const rows = computed(() => {
  const all = [...(chapter.value?.cards ?? []), null]
  return Array.from({ length: Math.ceil(all.length / cols.value) }, (_, r) => all.slice(r * cols.value, (r + 1) * cols.value))
})
/** How far the line sags there, and a slightly different tilt and rhythm for every card. */
function hang(r: number, i: number, count: number) {
  const u = (i + 0.5 + (cols.value - count) / 2) / cols.value
  const n = r * 7 + i * 3
  return {
    '--sag': `${(10 + 96 * u * (1 - u)).toFixed(1)}px`,
    '--tilt': `${(((n * 37) % 11) / 11 * 4.4 - 2.2 + (0.5 - u) * 2).toFixed(2)}deg`,
    '--late': `${(r * 0.12 + i * 0.07).toFixed(2)}s`,
    '--beat': `${3.4 + ((n * 13) % 7) * 0.28}s`,
  }
}

// ---- the address says which card is taken down
const wanted = computed(() => (route.name === 'scenarios' && route.params.scenarioId ? Number(route.params.scenarioId) : null))
const shown = ref<number | null>(null)
const big = ref<InstanceType<typeof ScenarioCard>>()
const lines = ref<HTMLElement>()
const cardOf = (id: number | null) => lines.value?.querySelector<HTMLElement>(`[data-card='${id}']`)
const origin = () => cardOf(shown.value)?.getBoundingClientRect()

watch(wanted, async (id) => {
  if (route.name !== 'scenarios') return
  if (id !== null) {
    await turnTo(id)
    shown.value = id
    return
  }
  const last = shown.value
  await big.value?.leave()
  // Another card may have been chosen while this one was on its way back.
  if (wanted.value !== null || shown.value !== last) return
  shown.value = null
  await nextTick()
  cardOf(last)?.focus({ preventScroll: true })
})

const measure = () => { width.value = window.innerWidth }
onMounted(async () => {
  window.addEventListener('resize', measure)
  await load()
  await nextTick()
  if (wanted.value !== null) {
    await turnTo(wanted.value)
    cardOf(wanted.value)?.scrollIntoView({ block: 'center' })
    shown.value = wanted.value
  }
})
onUnmounted(() => window.removeEventListener('resize', measure))
</script>

<style scoped>
.yard { min-height: 100vh; min-height: 100dvh; overflow: clip; background: #d9a24c }
.land { position: fixed; inset: 0; z-index: -1; width: 100%; height: 100%; object-fit: cover; object-position: 50% 30% }
.light-enter-active, .light-leave-active { transition: opacity 0.7s }
.light-enter-from, .light-leave-to { opacity: 0 }
.content { padding: 24px 0 130px }
header { text-align: center; color: #fff7e2; font-weight: 900 }
h1 { margin: 0; font-size: 46px; line-height: 1.2; font-weight: 900; letter-spacing: 0.08em; -webkit-text-stroke: 9px #2b1f18; paint-order: stroke fill }
header p { margin: 2px 0 0; font-size: 18px; -webkit-text-stroke: 5px #2b1f18; paint-order: stroke fill }
.chapters { display: flex; flex-wrap: wrap; justify-content: center; gap: 14px; margin-top: 14px }
.chapters .toon-key { display: flex; align-items: center; justify-content: center; width: auto; min-width: 132px; padding: 0 18px; font-size: 20px; color: var(--ink); background-color: #fffaf0 }
.chapters svg { margin-right: 7px }
.chapters small { margin-left: 8px; font-size: 15px }
.chapters .is-on { background-color: var(--yellow) }
.news { width: max-content; max-width: 90vw; margin: 60px auto; padding: 0 22px }
.news.toon-card { padding: 24px 32px 30px; text-align: center }
.news.toon-card p { margin: 0 0 16px }

.row { --gap: clamp(12px, 2vw, 34px); position: relative; display: flex; justify-content: center; gap: var(--gap); padding: 0 clamp(14px, 3.4vw, 90px); margin-top: 10px }
.row svg { position: absolute; left: 0; top: 0; width: 100%; height: 60px; fill: none; overflow: visible; filter: drop-shadow(0 7px 3px #2b1f1840) }
.row path { stroke: var(--ink); stroke-width: 9.5; vector-effect: non-scaling-stroke }
.row .twist { stroke: #dcb877; stroke-width: 5; stroke-dasharray: 6 1 }
.spot { position: relative; flex: 0 1 min(330px, calc((100% - var(--gap) * (var(--cols) - 1)) / var(--cols))); min-width: 0; padding-top: 22px; margin-top: var(--sag); transform-origin: 50% 0; rotate: var(--tilt); animation: drop 0.9s var(--late) backwards cubic-bezier(0.3, 1.5, 0.5, 1), sway var(--beat) calc(var(--late) + 0.9s) ease-in-out infinite alternate }
@keyframes drop { from { opacity: 0; transform: translateY(-26px) rotate(13deg) } }
@keyframes sway { to { transform: rotate(1.7deg) } }
.peg { position: absolute; left: 50%; top: -17px; z-index: 1; width: 30px; margin-left: -15px; pointer-events: none }

.card { position: relative; display: block; padding: 10px 10px 0; background: #fffaf0 var(--paper); background-blend-mode: multiply; border: 3px solid var(--ink); border-radius: 9px 11px 8px 10px; box-shadow: 0 5px 0 var(--ink), 0 16px 20px #2b1f184d; transition: transform 0.35s cubic-bezier(0.2, 2, 0.4, 1) }
.card img { display: block; width: 100%; aspect-ratio: 1.5; object-fit: cover; border: 2.5px solid var(--ink); border-radius: 5px }
.card strong { display: block; padding: 5px 2px 8px; font-size: clamp(17px, 1.6vw, 24px); font-weight: 900; line-height: 1.35; text-align: center }
.card b { position: absolute; right: -9px; top: -9px; display: grid; place-items: center; width: 46px; height: 46px; font-size: 17px; font-weight: 900; color: #fff7e2; background: var(--red); border: 3px solid var(--ink); border-radius: 50%; transform: rotate(9deg) }
.shut { position: absolute; left: -9px; top: -9px; display: grid; place-items: center; width: 42px; height: 42px; background: #f6e3ae; border: 3px solid var(--ink); border-radius: 14px 12px 15px 11px; transform: rotate(-6deg) }
/* The rule for the washing lines would stretch it. */
.card .shut svg { position: static; width: 21px; height: 21px; filter: none }
.card:hover { transform: translateY(5px) rotate(-1.4deg) scale(1.04) }
.away { visibility: hidden }
.note { display: grid; align-content: center; min-height: 128px; padding: 14px; text-align: center; background-color: var(--yellow) }
.note { width: 100% }
.note:disabled { background-color: #e6dcc4; cursor: default }
.note strong { padding: 0 }
.note span { font-size: 16px; font-weight: 900; color: #1f5075; text-decoration: underline; text-underline-offset: 4px }

@media (max-width: 760px) {
  .content { padding-top: 76px }
  h1 { font-size: 34px; -webkit-text-stroke-width: 7px }
  header p { padding: 0 16px; font-size: 15px; -webkit-text-stroke-width: 4px }
  .chapters { gap: 8px; margin-top: 10px }
  .chapters .toon-key { min-width: 0; padding: 0 12px; font-size: 17px }
  .card { padding: 7px 7px 0 }
  .card b { width: 38px; height: 38px; font-size: 15px }
  .peg { width: 25px; margin-left: -12px; top: -13px }
}
@media (prefers-reduced-motion: reduce) {
  .spot { animation: none }
  .card, .light-enter-active, .light-leave-active { transition: none }
}
</style>
