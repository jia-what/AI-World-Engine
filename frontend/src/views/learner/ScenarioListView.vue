<template>
  <div class="toon yard">
    <img class="land" :src="picture('landB0')" alt="" draggable="false" />
    <div class="content" :inert="shown !== null">
      <header>
        <h1>情景明信片</h1>
        <p>翻过来看看背面，喜欢就走进照片里聊一聊</p>
      </header>

      <p v-if="loading" class="toon-panel news" role="status">正在挂明信片…</p>
      <section v-else-if="error" class="toon-card news">
        <p role="alert">{{ error }}</p>
        <button type="button" class="toon-key" @click="load">重新加载</button>
      </section>
      <p v-else-if="!items.length" class="toon-panel news">还没有发布的情景</p>

      <main v-else ref="lines" :style="{ '--cols': cols }">
        <div v-for="(row, r) in rows" :key="r" class="row">
          <svg viewBox="0 0 100 60" preserveAspectRatio="none" aria-hidden="true">
            <path d="M0 10Q50 58 100 10" /><path class="twist" d="M0 10Q50 58 100 10" />
          </svg>
          <div v-for="(item, i) in row" :key="item?.scenarioId ?? 'note'" class="spot" :style="hang(r, i, row.length)">
            <img class="peg" :src="picture('peg')" alt="" draggable="false" />
            <RouterLink v-if="item" :to="`/scenarios/${item.scenarioId}`" class="card" :class="{ away: shown === item.scenarioId }" :data-card="item.scenarioId">
              <img :src="picture(roomOf(item.place).replace('room-', 'card-'))" alt="" draggable="false" />
              <strong>{{ item.title }}</strong><b>{{ item.difficulty }}</b>
            </RouterLink>
            <RouterLink v-else to="/level-test" class="card note"><strong>不知道从哪张开始？</strong><span>坐热气球测一测</span></RouterLink>
          </div>
        </div>
      </main>
    </div>

    <TravelBars :inert="shown !== null" />
    <ScenarioCard v-if="shown !== null" ref="big" :key="shown" :scenario-id="shown" :item="items.find((item) => item.scenarioId === shown)"
      :origin="origin" @close="router.push('/scenarios')" />
  </div>
</template>

<script setup lang="ts">
import { computed, nextTick, onMounted, onUnmounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { listScenarios, type ScenarioItem } from '../../api/learning'
import { picture } from '../../world/pictures'
import { roomOf } from '../../world/places'
import { useToonStyle } from '../../world/toon'
import TravelBars from '../../world/TravelBars.vue'
import ScenarioCard from './ScenarioCard.vue'

useToonStyle()
const route = useRoute()
const router = useRouter()

const loading = ref(true)
const error = ref('')
const items = ref<ScenarioItem[]>([])
async function load() {
  loading.value = true
  error.value = ''
  try {
    items.value = (await listScenarios()).data?.items ?? []
  } catch (e) {
    error.value = e instanceof Error ? e.message : '加载失败'
  } finally {
    loading.value = false
  }
}

// ---- the lines
const width = ref(window.innerWidth)
const cols = computed(() => (width.value < 620 ? 2 : width.value < 900 ? 3 : width.value < 1200 ? 4 : 5))
/** The empty place after the last card holds the note. */
const rows = computed(() => {
  const all = [...items.value, null]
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
    cardOf(wanted.value)?.scrollIntoView({ block: 'center' })
    shown.value = wanted.value
  }
})
onUnmounted(() => window.removeEventListener('resize', measure))
</script>

<style scoped>
.yard { min-height: 100vh; min-height: 100dvh; overflow: clip; background: #d9a24c }
.land { position: fixed; inset: 0; z-index: -1; width: 100%; height: 100%; object-fit: cover; object-position: 50% 30% }
.content { padding: 24px 0 130px }
header { text-align: center; color: #fff7e2; font-weight: 900 }
h1 { margin: 0; font-size: 46px; line-height: 1.2; font-weight: 900; letter-spacing: 0.08em; -webkit-text-stroke: 9px #2b1f18; paint-order: stroke fill }
header p { margin: 2px 0 0; font-size: 18px; -webkit-text-stroke: 5px #2b1f18; paint-order: stroke fill }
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
.card:hover { transform: translateY(5px) rotate(-1.4deg) scale(1.04) }
.away { visibility: hidden }
.note { display: grid; align-content: center; min-height: 128px; padding: 14px; text-align: center; background-color: var(--yellow) }
.note strong { padding: 0 }
.note span { font-size: 16px; font-weight: 900; color: #1f5075; text-decoration: underline; text-underline-offset: 4px }

@media (max-width: 760px) {
  .content { padding-top: 76px }
  h1 { font-size: 34px; -webkit-text-stroke-width: 7px }
  header p { padding: 0 16px; font-size: 15px; -webkit-text-stroke-width: 4px }
  .card { padding: 7px 7px 0 }
  .card b { width: 38px; height: 38px; font-size: 15px }
  .peg { width: 25px; margin-left: -12px; top: -13px }
}
@media (prefers-reduced-motion: reduce) {
  .spot { animation: none }
  .card { transition: none }
}
</style>
