<template>
  <ScenePage room="room-baggage" title="句子复习" :lead="lead">
    <div class="stage">
      <p v-if="loading" class="toon-panel wait" role="status">行李正在上转盘…</p>
      <section v-else-if="loadError" class="toon-card note">
        <h2>行李没有送到</h2>
        <p role="alert">{{ loadError }}</p>
        <button type="button" class="toon-key" @click="load">重新加载</button>
      </section>
      <section v-else-if="!current && !held && !running" class="toon-card note">
        <h2>{{ reviewed ? '今天的行李都取完了' : '今天没有要取的行李' }}</h2>
        <p>{{ reviewed ? `今天共复习 ${reviewed} 次，到日子它们会自己转回来。` : '纠错后有修改的句子，会按计划出现在这里。' }}</p>
        <div class="two">
          <RouterLink class="toon-key" to="/corrections">去纠错</RouterLink>
          <ReviewNext after="correction"><RouterLink class="toon-key" to="/study">回地图</RouterLink></ReviewNext>
        </div>
      </section>

      <Transition name="lift">
        <RecallCard v-if="open && current" :key="current.cardId" class="card" :item="current" placeholder="输入英文，按回车打开箱子"
          ask="记得怎么样？选好就挂上行李牌" @rated="rated" @lost="load" />
      </Transition>
    </div>

    <div class="belt" :class="{ running }" aria-hidden="true">
      <div class="top" :style="skin" /><div class="front" :style="skin" />
      <div v-for="bag in bags" :key="bag.id" class="bag" :style="{ '--slot': bag.slot }">
        <img :src="picture(bag.look)" alt="" draggable="false" />
        <b v-if="bag.tag">{{ bag.tag }}</b>
      </div>
    </div>
  </ScenePage>
</template>

<script setup lang="ts">
import { computed, onMounted, onUnmounted, ref } from 'vue'
import { reviewToday, type ReviewItem } from '../../api/review'
import { picture } from '../../world/pictures'
import ScenePage from '../../world/ScenePage.vue'
import { play } from '../../sound'
import RecallCard from './RecallCard.vue'
import ReviewNext from './ReviewNext.vue'

const calm = window.matchMedia('(prefers-reduced-motion: reduce)').matches
const wait = (ms: number) => new Promise((resolve) => setTimeout(resolve, calm ? 0 : ms))
let alive = true
onUnmounted(() => { alive = false })

const items = ref<ReviewItem[]>([])
const due = ref(0)
const reviewed = ref(0)
const loading = ref(true)
const loadError = ref('')

const lead = computed(() => (loading.value || loadError.value ? '' : due.value ? `还剩 ${due.value} 句 · 今天已复习 ${reviewed.value} 次` : ''))
const current = computed<ReviewItem | undefined>(() => items.value[0])

// ---- the belt: the first item waits in the middle, the others queue to its left
const open = ref(false)
const running = ref(false)
/** Still in the middle, with its new tag on. */
const held = ref(false)
const passed = ref<{ item: ReviewItem; tag: string }[]>([])
const skin = { backgroundImage: `url(${picture('belt')})` }
const look = (item: ReviewItem) => ['case-a', 'case-b', 'case-c'][item.cardId % 3]
const bags = computed(() => {
  const back = held.value ? 1 : 0
  return [
    ...items.value.slice(0, 5).map((item, i) => ({ id: item.cardId, look: look(item), slot: -i - back, tag: '' })),
    ...passed.value.map(({ item, tag }, i) => ({ id: item.cardId, look: look(item), slot: i + 1 - back, tag })),
  ]
})

/** The finished item gets its tag, then the belt moves on by one case. */
async function sendOff(tag: string) {
  open.value = false
  held.value = true
  passed.value = [{ item: items.value[0], tag }, ...passed.value.slice(0, 4)]
  items.value.shift()
  play('tag')
  await wait(800)
  running.value = true
  play('belt')
  held.value = false
  await wait(1050)
  running.value = false
}

async function load() {
  loading.value = true
  loadError.value = ''
  open.value = false
  try {
    const today = await reviewToday('correction')
    items.value = today.items
    due.value = today.dueCount
    reviewed.value = today.reviewedCount
  } catch (e) {
    loadError.value = e instanceof Error ? e.message : '请稍后重试'
    return
  } finally {
    loading.value = false
  }
  open.value = true
}

async function rated({ next, dueCount }: { next: string; dueCount: number }) {
  due.value = dueCount
  reviewed.value++
  await sendOff(next)
  if (!alive) return
  // The server sends one batch at a time.
  if (!items.value.length && due.value > 0) await load()
  else if (!items.value.length) play('goal')
  else open.value = true
}

onMounted(load)
</script>

<style scoped>
.stage { position: relative; z-index: 2; flex: 1; display: grid; place-items: end center; padding: 12px 0 calc(var(--belt) + 34px); --belt: 200px }
.wait { padding: 0 22px }
.note { width: min(520px, 100%); padding: 28px 34px 36px; text-align: center }
h2 { margin: 0 0 6px; font-size: 27px; font-weight: 900 }
.note p { margin: 0 0 20px; font-size: 18px }
.two { display: grid; grid-template-columns: 1fr 1fr; gap: 16px; margin-top: 18px }

.card { transform-origin: 50% 100% }
/* The luggage string that ties the card to the case below */
.card::after { content: ''; position: absolute; left: 50%; top: calc(100% + 5px); width: 5px; height: 58px; margin-left: -2px; background: #dcb877; border-inline: 2px solid var(--ink) }
.lift-enter-active { transition: transform 0.45s cubic-bezier(0.2, 1.4, 0.4, 1), opacity 0.2s }
.lift-leave-active { transition: transform 0.28s ease-in, opacity 0.28s }
.lift-enter-from, .lift-leave-to { opacity: 0; transform: translateY(210px) scale(0.24) }

/* The picture is 300 high: slats down to 105, then the front. Everything scales with --k. */
.belt { --k: 0.62; position: absolute; left: 0; right: 0; bottom: 0; overflow: clip visible; height: calc(300px * var(--k)); pointer-events: none }
.top, .front { position: absolute; inset: 0 0 auto; height: calc(105px * var(--k)); background-repeat: repeat-x; background-size: calc(424px * var(--k)) calc(300px * var(--k)) }
.front { inset: auto 0 0; height: calc(195px * var(--k) + 1px); background-position: 0 100% }
/* One case further is exactly one length of the picture, so belt and cases keep the same pace. */
.running .top { animation: roll 1.05s cubic-bezier(0.45, 0, 0.3, 1) }
@keyframes roll { to { background-position-x: calc(424px * var(--k)) } }
.bag { position: absolute; left: 50%; bottom: calc(208px * var(--k)); width: 210px; margin-left: -105px; transform: translateX(calc(var(--slot) * 424px * var(--k))); transition: transform 1.05s cubic-bezier(0.45, 0, 0.3, 1) }
.bag img { display: block; width: 100%; filter: drop-shadow(0 5px 3px #2b1f1840) }
.bag b { position: absolute; right: -26px; top: 48px; padding: 6px 14px 7px 26px; font-size: 21px; font-weight: 900; background: #fffaf0; border: 3px solid var(--ink); border-radius: 18px 6px 6px 18px; transform: rotate(9deg); transform-origin: 0 50%; animation: tie 0.5s cubic-bezier(0.2, 2, 0.4, 1) }
.bag b::before { content: ''; position: absolute; left: 9px; top: 50%; width: 8px; height: 8px; margin-top: -5px; background: var(--red); border: 2px solid var(--ink); border-radius: 50% }
@keyframes tie { from { opacity: 0; transform: rotate(-50deg) scale(0.4) } }

@media (max-width: 760px) {
  .stage { --belt: 120px; padding-top: 8px }
  .belt { --k: 0.5 }
  .bag { width: 130px; margin-left: -65px }
  .bag b { right: -20px; top: 22px; font-size: 17px }
}
@media (min-width: 761px) and (max-height: 800px) {
  .stage { --belt: 144px }
  .belt { --k: 0.52 }
  .bag { width: 170px; margin-left: -85px }
  .card { padding-block: 16px 26px }
}
@media (prefers-reduced-motion: reduce) {
  .bag, .lift-enter-active, .lift-leave-active { transition: none }
  .bag b, .running .top { animation: none }
}
</style>
