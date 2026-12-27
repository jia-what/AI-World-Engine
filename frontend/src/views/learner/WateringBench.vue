<template>
  <p v-if="loading" class="toon-panel wait" role="status">正在找缺水的花盆…</p>
  <section v-else-if="error" class="toon-card note">
    <p role="alert">{{ error }}</p>
    <button type="button" class="toon-key" @click="load">重新加载</button>
  </section>
  <section v-else-if="at >= pots.length" class="toon-card note">
    <img :src="picture('can')" alt="" />
    <h2>{{ watered ? '今天都浇好了' : '今天没有缺水的花' }}</h2>
    <p>{{ watered ? `一共浇了 ${watered} 盆${grown ? `，${grown} 盆长大了` : ''}${faded ? `，${faded} 盆蔫了一些，记牢了会再长回来` : ''}。` : '到日子花盆会冒出水滴，那时再来浇。' }}</p>
    <button type="button" class="toon-key is-go" @click="emit('leave')">回到花架</button>
    <ReviewNext after="word" />
  </section>

  <div v-else ref="bench" class="bench">
    <div class="bar">
      <span class="toon-panel" role="status">还有 <strong>{{ left }}</strong> 盆没浇</span>
      <button type="button" class="toon-key" @click="emit('leave')">先回花架</button>
    </div>

    <!-- The words stay hidden until they are watered: they are the answers. -->
    <div class="row" aria-hidden="true">
      <ul :style="{ '--cols': Math.max(3, shelf.length) }">
        <li v-for="(pot, i) in shelf" :key="pot.item.cardId">
          <img :class="{ away: first + i === at }" :src="look(pot)" alt="" draggable="false" />
          <span v-if="pot.next" class="sign"><b lang="en" :class="{ long: pot.word.length > 9 }">{{ pot.word }}</b><small>{{ pot.next }}</small></span>
          <span v-else class="sign blank">?</span>
        </li>
      </ul>
      <img class="plank" :src="picture('plank')" alt="" draggable="false" />
    </div>

    <div class="work">
      <div class="spot" :class="{ pouring }" aria-hidden="true">
        <img class="can" :src="picture('can')" alt="" draggable="false" />
        <img ref="big" class="big" :src="look(pots[at])" alt="" draggable="false" />
        <svg v-for="n in 9" :key="n" class="drop" viewBox="0 0 24 24" :style="{ '--x': ((n * 7) % 9) / 9 - 0.44, '--late': `${0.3 + n * 0.075}s` }"><path d="M12 2.5c4 5.2 6.5 8.3 6.5 12a6.5 6.5 0 0 1-13 0c0-3.7 2.5-6.8 6.5-12z" /></svg>
        <Transition name="tell"><span v-if="news" class="toon-panel news">{{ news }}</span></Transition>
      </div>
      <div class="hold">
        <Transition name="lean">
          <RecallCard v-if="open" :key="pots[at].item.cardId" :item="pots[at].item" placeholder="输入英文，按回车看答案"
            ask="记得怎么样？记得越牢，长得越好" @rated="water" @lost="load" />
        </Transition>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, nextTick, onMounted, onUnmounted, ref } from 'vue'
import { play } from '../../sound'
import { reviewToday, type ReviewItem } from '../../api/review'
import { plantName, plantOf, STAGES } from '../../world/growth'
import { loadPictures, picture } from '../../world/pictures'
import { useRoom } from '../../world/room'
import RecallCard from './RecallCard.vue'
import ReviewNext from './ReviewNext.vue'

/** Reviews the words that are due. One thirsty pot after the other comes down from the shelf. */
const emit = defineEmits<{ leave: [] }>()

type Pot = { item: ReviewItem; stage: number; word: string; next: string }

const calm = window.matchMedia('(prefers-reduced-motion: reduce)').matches
const wait = (ms: number) => new Promise((resolve) => setTimeout(resolve, calm ? 0 : ms))
let alive = true
onUnmounted(() => { alive = false })

const pots = ref<Pot[]>([])
/** The pot that stands in front. */
const at = ref(0)
const left = ref(0)
const watered = ref(0)
const grown = ref(0)
const faded = ref(0)
/** What happened to the plant in front. */
const news = ref('')
const loading = ref(true)
const error = ref('')
const open = ref(false)
const pouring = ref(false)

const bench = ref<HTMLElement>()
const big = ref<HTMLImageElement>()
const room = useRoom(bench, () => 0)
const cols = computed(() => Math.min(10, Math.max(4, Math.floor(room.width / 128))))
const first = computed(() => Math.floor(at.value / cols.value) * cols.value)
const shelf = computed(() => pots.value.slice(first.value, first.value + cols.value))
const look = (pot: Pot) => plantOf(pot.item.itemId, pot.stage)

async function load() {
  loading.value = true
  error.value = ''
  open.value = false
  pouring.value = false
  try {
    const today = await reviewToday('word')
    pots.value = today.items.map((item) => ({ item, stage: item.stage, word: '', next: '' }))
    at.value = 0
    left.value = today.dueCount
  } catch (e) {
    error.value = e instanceof Error ? e.message : '请稍后重试'
    return
  } finally {
    loading.value = false
  }
  await loadPictures(['can', ...pots.value.map((pot) => plantName(pot.item.itemId, pot.stage))])
  await bring()
}

/** The pot hops between its place on the shelf and the place in front. */
function hop(down: boolean) {
  play('set', calm ? 0 : 0.36)
  const mini = bench.value?.querySelectorAll('.row li img')[at.value - first.value]
  if (calm || !big.value || !mini) return
  const small = mini.getBoundingClientRect()
  // A phone has no room for the shelf: the pots come from the side and leave to the other one.
  if (!small.width) {
    const away = down ? '-70vw' : '70vw'
    big.value.animate({ transform: down ? [`translateX(${away})`, 'none'] : ['none', `translateX(${away})`] }, { duration: 380, easing: 'ease-in-out', fill: down ? 'none' : 'forwards' })
    return
  }
  const large = big.value.getBoundingClientRect()
  const x = small.left + small.width / 2 - large.left - large.width / 2
  const y = small.bottom - large.bottom
  const k = small.width / large.width
  const frames = [
    { transform: `translate(${x}px, ${y}px) scale(${k})`, easing: 'cubic-bezier(0.3, 0, 0.6, 1)' },
    { transform: `translate(${x * 0.45}px, ${y * 0.75 - 40}px) scale(${(1 + k) / 2})`, offset: 0.5, easing: 'cubic-bezier(0.4, 0, 0.7, 1)' },
    { transform: 'none' },
  ]
  big.value.animate(down ? frames : frames.map(({ transform }) => ({ transform })).reverse(), { duration: 420, fill: down ? 'none' : 'forwards' })
}

async function bring() {
  // Once for the shelf, once more for the number of pots that fit on it.
  await nextTick()
  await nextTick()
  if (!alive || at.value >= pots.value.length) return
  big.value?.getAnimations().forEach((movement) => movement.cancel())
  hop(true)
  // Whatever the answer will be, the next picture is ready.
  void loadPictures(STAGES.map((_, stage) => plantName(pots.value[at.value].item.itemId, stage)))
  await wait(330)
  if (!alive) return
  open.value = true
  await nextTick()
  if (room.narrow) bench.value?.querySelector('.work')?.scrollIntoView({ block: 'end', behavior: calm ? 'auto' : 'smooth' })
}

const SHADE = 'drop-shadow(0 6px 5px #2b1f1855)'
const UPRIGHT = { transform: 'none', filter: SHADE }
const DROOPING = { transform: 'rotate(4deg) scale(1.05, 0.82)', filter: `saturate(0.35) brightness(0.85) ${SHADE}` }

async function water({ next, answer, stage, forgot }: { next: string; answer: string; stage: number; forgot: boolean }) {
  const pot = pots.value[at.value]
  const change = stage - pot.stage
  open.value = false
  let droop: Animation | undefined
  if (forgot) {
    play('droop')
    // A forgotten word droops first, and the water raises what is left of it.
    if (!calm) droop = big.value?.animate([UPRIGHT, DROOPING], { duration: 420, easing: 'ease-in-out', fill: 'forwards' })
    news.value = change < 0 ? '蔫下去了' : '还没记住'
    await wait(560)
    if (!alive) return
    pot.stage = stage
    if (change < 0) faded.value++
  }
  pouring.value = true
  play('pour')
  watered.value++
  left.value--
  await wait(1150)
  if (!alive) return
  pot.stage = stage
  if (forgot) {
    droop?.cancel()
    if (!calm) big.value?.animate([DROOPING, UPRIGHT], { duration: 380, easing: 'cubic-bezier(0.3, 1.5, 0.5, 1)' })
  } else if (change > 0) {
    grown.value++
    play('grow')
    news.value = `${STAGES[stage]}！`
    if (!calm) big.value?.animate({ transform: ['scale(1.12, 0.8)', 'scale(0.92, 1.14)', 'scale(1.03, 0.97)', 'none'] }, { duration: 520, easing: 'ease-out' })
  }
  await wait(change > 0 ? 950 : forgot ? 420 : 200)
  if (!alive) return
  news.value = ''
  pouring.value = false
  Object.assign(pot, { next, word: answer })
  hop(false)
  await wait(420)
  if (!alive) return
  at.value++
  // The server sends one batch at a time.
  if (at.value >= pots.value.length && left.value > 0) await load()
  else if (at.value >= pots.value.length) play('goal')
  else await bring()
}

onMounted(load)
</script>

<style scoped>
.wait { width: max-content; margin: 60px auto; padding: 0 22px }
.note { width: min(480px, 100%); margin: 40px auto; padding: 26px 32px 34px; text-align: center }
.note img { width: 200px }
.note h2 { margin: 4px 0 0; font-size: 27px; font-weight: 900 }
.note p { margin: 4px 0 20px; font-size: 19px }
.note .toon-key + .toon-key { margin-top: 14px }

.bench { --p: 310px; flex: 1; display: flex; flex-direction: column; width: min(1240px, 100%); margin: 0 auto }
.bar { display: flex; align-items: center; justify-content: center; gap: 14px; margin-top: 10px }
.bar .toon-panel { height: 46px; font-size: 17px }
.bar .toon-key { width: auto; height: 42px; margin-bottom: 4px; padding: 0 18px }

.row { position: relative; width: fit-content; max-width: 100%; margin: 14px auto 0; padding: 0 18px }
ul { display: grid; grid-template-columns: repeat(var(--cols), minmax(0, 118px)); gap: 6px; margin: 0; padding: 0; list-style: none }
li { display: grid; justify-items: center; min-width: 0 }
li img { width: 128px; margin: -8px -20px -8px; transition: filter 0.3s }
li img.away { visibility: hidden }
.sign { display: grid; align-content: center; justify-items: center; width: 100%; height: 48px; padding: 0 6px; line-height: 1.2; background: #fffaf0 var(--paper); background-blend-mode: multiply; border: 3px solid var(--ink); border-radius: 10px 12px 9px 11px; box-shadow: 0 3px 0 var(--ink) }
.sign b, .sign small { max-width: 100%; overflow: hidden; text-overflow: ellipsis; white-space: nowrap }
.sign b { font-size: 17px; font-weight: 900 }
.sign .long { font-size: 15px }
.sign small { font-size: 14px; color: #356021 }
.blank { font-size: 22px; font-weight: 900; color: #2c6690; background-color: #dcebef }
.plank { position: absolute; left: 0; bottom: 8px; z-index: -1; width: 100%; height: 52px; filter: drop-shadow(0 10px 6px #2b1f184d) }

.work { scroll-margin-bottom: 104px; flex: 1; display: grid; grid-template-columns: auto minmax(0, 660px); align-items: end; justify-content: center; gap: 34px; padding-top: 20px }
.hold { display: grid; align-items: end; min-height: 300px }
.spot { position: relative; width: calc(var(--p) * 1.87); height: calc(var(--p) * 1.2) }
.big { position: absolute; right: 0; bottom: 0; z-index: 2; width: var(--p); transform-origin: 50% 100%; filter: drop-shadow(0 6px 5px #2b1f1855) }
/* The rose of the can comes to stand right above the plant. */
.can { position: absolute; left: 0; bottom: 0; z-index: 3; width: calc(var(--p) * 1.1); transform-origin: 50% 60%; transition: transform 0.42s cubic-bezier(0.4, 0, 0.3, 1.25); filter: drop-shadow(0 6px 5px #2b1f1855) }
.pouring .can { transform: translate(17%, -126%) rotate(30deg) }
.drop { position: absolute; left: calc(var(--p) * (1.36 + 0.36 * var(--x))); bottom: calc(var(--p) * 1.24); z-index: 1; width: 22px; opacity: 0 }
.drop path { fill: #63b4d1; stroke: var(--ink); stroke-width: 2 }
.pouring .drop { animation: fall 0.42s var(--late) ease-in 2 }
@keyframes fall { 0% { opacity: 1; transform: none } 85% { opacity: 1 } 100% { opacity: 0; transform: translateY(calc(var(--p) * 0.78)) } }

.lean-enter-active { transition: transform 0.35s cubic-bezier(0.2, 1.5, 0.4, 1), opacity 0.2s }
.lean-leave-active { transition: transform 0.22s ease-in, opacity 0.22s }
.lean-enter-from, .lean-leave-to { opacity: 0; transform: translateX(60px) rotate(2deg) }

.news { position: absolute; right: calc(var(--p) * 0.5); bottom: calc(var(--p) * 1.2); z-index: 4; width: max-content; height: 44px; padding: 0 16px; font-size: 19px; font-weight: 900; transform: translateX(50%) }
.tell-enter-active { transition: transform 0.3s cubic-bezier(0.2, 1.8, 0.4, 1), opacity 0.15s }
.tell-leave-active { transition: opacity 0.2s }
.tell-enter-from { opacity: 0; transform: translateX(50%) translateY(18px) scale(0.7) }
.tell-leave-to { opacity: 0 }

@media (max-height: 850px) and (min-width: 761px) {
  .bench { --p: 250px }
  .row { margin-top: 8px }
  li img { width: 92px; margin-top: -6px }
  .sign { height: 44px }
  .work { padding-top: 10px }
}
@media (max-width: 1040px) and (min-width: 761px) { .bench { --p: 200px } .work { gap: 18px } }
@media (max-width: 760px) {
  .bench { --p: 118px }
  .row { display: none }
  .work { flex: none; grid-template-columns: minmax(0, 1fr); justify-items: center; gap: 14px; padding-top: 34px }
  .hold { width: 100%; align-items: start }
  .drop { width: 15px }
}
@media (prefers-reduced-motion: reduce) {
  .can, .lean-enter-active, .lean-leave-active { transition: none }
  .pouring .drop { animation: none }
}
</style>
