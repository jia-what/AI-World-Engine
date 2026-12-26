<template>
  <ScenePage room="room-parlour" title="今日复习" :lead="lead">
    <div class="middle">
      <p v-if="loading" class="toon-panel wait" role="status">正在看看今天有什么…</p>
      <section v-else-if="!summary" class="toon-card note">
        <p role="alert">{{ error }}</p>
        <button type="button" class="toon-key" @click="load">重新加载</button>
      </section>
      <section v-else-if="!both" class="toon-card note">
        <h2>{{ planned ? '今天的都复习完了' : '还没有要复习的内容' }}</h2>
        <p>{{ planned ? done : '种一个生词，或者改一句英文，它们会按计划回来。' }}</p>
        <div class="two">
          <RouterLink class="toon-key" to="/vocabulary">去生词本</RouterLink>
          <RouterLink class="toon-key" to="/corrections">去纠错</RouterLink>
        </div>
      </section>
      <nav v-else class="ways" aria-label="选择复习内容">
        <RouterLink class="toon-card way" to="/vocabulary?water=1">
          <span class="window">
            <span class="view"><LivePicture class="room" name="room-greenhouse" /></span>
            <img class="thing plant" :src="plantOf(1, 3)" alt="" /><img class="thing can" :src="picture('can')" alt="" />
          </span>
          <strong>生词</strong><span class="count"><b>{{ summary.words }}</b> 盆待浇水</span>
          <span class="toon-key is-water">去浇水</span>
        </RouterLink>
        <RouterLink class="toon-card way" to="/review/sentences">
          <span class="window">
            <span class="view"><LivePicture class="room" name="room-baggage" /></span>
            <img class="thing case" :src="picture('case-a')" alt="" /><img class="thing book" :src="picture('notebook')" alt="" />
          </span>
          <strong>句子</strong><span class="count"><b>{{ summary.sentences }}</b> 句待复习</span>
          <span class="toon-key">去取行李</span>
        </RouterLink>
      </nav>
    </div>
  </ScenePage>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { getReviewSummary, type ReviewSummary } from '../../api/review'
import { plantOf } from '../../world/growth'
import LivePicture from '../../world/LivePicture.vue'
import { picture } from '../../world/pictures'
import ScenePage from '../../world/ScenePage.vue'

/** Shows what is due today. With only one kind there is nothing to choose, so it leads straight on. */
const router = useRouter()
const summary = ref<ReviewSummary | null>(null)
const loading = ref(true)
const error = ref('')
const both = computed(() => Boolean(summary.value?.words && summary.value.sentences))
const planned = computed(() => Boolean(summary.value?.nextDate || summary.value?.reviewedCount))
const lead = computed(() => (!both.value ? '' : summary.value!.reviewedCount ? `今天已复习 ${summary.value!.reviewedCount} 次，接着去哪边？` : '先去哪一边？'))
const done = computed(() => {
  const { reviewedCount, nextDate } = summary.value!
  const tomorrow = new Date(Date.now() + 86_400_000).toLocaleDateString('sv-SE', { timeZone: 'Asia/Shanghai' })
  const [, month, day] = (nextDate ?? '').split('-').map(Number)
  const next = nextDate ? `下次复习是${nextDate === tomorrow ? '明天' : ` ${month} 月 ${day} 日`}。` : ''
  return (reviewedCount ? `今天复习了 ${reviewedCount} 次。` : '') + next
})

async function load() {
  loading.value = true
  error.value = ''
  try {
    const data = await getReviewSummary()
    if (data.words && !data.sentences) return await router.replace('/vocabulary?water=1')
    if (data.sentences && !data.words) return await router.replace('/review/sentences')
    summary.value = data
  } catch (e) {
    error.value = e instanceof Error ? e.message : '请稍后重试'
  }
  loading.value = false
}
onMounted(load)
</script>

<style scoped>
.middle { flex: 1; display: grid; place-items: center; padding: 18px 0 }
.wait { padding: 0 22px }
.note { width: min(520px, 100%); padding: 28px 34px 36px; text-align: center }
h2 { margin: 0 0 6px; font-size: 27px; font-weight: 900 }
.note p { margin: 0 0 20px; font-size: 18px }
.two { display: grid; grid-template-columns: 1fr 1fr; gap: 16px }

.ways { display: grid; grid-template-columns: 1fr 1fr; gap: 40px; width: min(1040px, 100%) }
.way { position: relative; display: grid; grid-template-columns: auto 1fr; align-items: baseline; gap: 0 16px; padding: 18px 22px 28px; transition: transform 0.3s cubic-bezier(0.2, 2, 0.4, 1) }
.way:hover { transform: translateY(-8px) }
.way:nth-child(1):hover { transform: translateY(-8px) rotate(-0.8deg) }
.way:nth-child(2):hover { transform: translateY(-8px) rotate(0.8deg) }
.way:active { transform: translateY(2px) scale(0.99) }
.way:focus-visible { outline: 4px solid var(--blue); outline-offset: 5px }
/* A window into the room; the things in front of it stand on its sill. */
.window { grid-column: 1 / -1; position: relative }
.view { display: block; height: min(300px, 38vh); overflow: hidden; border: 4px solid var(--ink); border-radius: 14px 12px 15px 11px }
.room { display: block; width: 100%; height: 100%; object-fit: cover; transition: transform 0.6s cubic-bezier(0.2, 0.8, 0.3, 1) }
.way:hover .room { transform: scale(1.07) }
.thing { position: absolute; bottom: 0; filter: drop-shadow(0 6px 5px #2b1f1866); transition: transform 0.45s cubic-bezier(0.2, 2, 0.4, 1); transform-origin: 50% 100% }
.plant { left: 9%; width: 32% }
.can { right: 7%; width: 40% }
.case { left: 8%; width: 42% }
.book { right: 8%; width: 32% }
.way:hover .can { transform: rotate(9deg) translateY(-8px) }
.way:hover .plant { transform: scale(1.06, 1.08) }
.way:hover .case { transform: rotate(-4deg) }
.way:hover .book { transform: rotate(6deg) translateY(-6px) }
strong { margin-top: 20px; font-size: 32px; font-weight: 900 }
.count { font-size: 21px; text-align: right }
.count b { font-size: 34px; font-weight: 900; color: #a03325 }
.way .toon-key { grid-column: 1 / -1; margin-top: 12px }
.is-water { background-color: #a6d0dc }

@media (max-width: 760px) {
  .middle { padding: 10px 0 }
  .ways { grid-template-columns: minmax(0, 1fr); gap: 18px }
  .way { grid-template-columns: auto 1fr auto; align-items: center; gap: 0 12px; padding: 12px 14px 18px }
  .view { height: clamp(92px, 50dvh - 238px, 220px) }
  .plant { left: 12%; width: 25% }
  .can { right: 14%; width: 30% }
  .case { left: 12%; width: 29% }
  .book { right: 16%; width: 25% }
  strong { margin-top: 8px; font-size: 24px }
  .count { margin-top: 8px; font-size: 17px; text-align: left }
  .count b { font-size: 25px }
  .way .toon-key { grid-column: auto; width: auto; margin-top: 8px; padding: 0 14px; font-size: 17px }
}
@media (prefers-reduced-motion: reduce) { .way, .room, .thing { transition: none } }
</style>
