<template>
  <figure>
    <div class="top">
      <figcaption>每天练了多少</figcaption>
      <ul>
        <li v-for="kind in KINDS" :key="kind.key"><i :style="{ background: kind.color }" />{{ kind.name }}<b>{{ sum(kind.key) }}</b>{{ kind.unit }}</li>
      </ul>
    </div>
    <p class="readout" aria-live="polite">{{ picked ? describe(picked) : peak ? '点某一天看当天的明细' : '这段时间还没有练习' }}</p>
    <div class="plot" role="group" aria-label="每天的练习数量" @mouseleave="picked = null">
      <span v-for="(day, i) in days" :key="day.date" class="slot" tabindex="0" role="img" :aria-label="describe(day)"
        @mouseenter="picked = day" @click="picked = day" @focus="picked = day" @blur="picked = null">
        <span class="column">
          <small v-if="days.length <= 7 && total(day)">{{ total(day) }}</small>
          <span v-if="total(day)" class="bar" :style="{ height: `${(total(day) / peak) * 100}%` }">
            <i v-for="kind in KINDS.filter((k) => day.counts[k.key])" :key="kind.key" :style="{ flexGrow: day.counts[kind.key], background: kind.color }" />
          </span>
        </span>
        <span class="date" :class="{ last: days.length > 7 && i === days.length - 1 }">{{ mark(day, i) }}</span>
      </span>
    </div>
  </figure>
</template>

<script setup lang="ts">
import { computed, ref } from 'vue'
import type { LearnerReport } from '../../api/analytics'

type Day = LearnerReport['days'][number]
const KINDS = [
  { key: 'turns', name: '情景对话', unit: '轮', color: '#2f74a8' },
  { key: 'reviews', name: '复习', unit: '次', color: '#e0912f' },
  { key: 'corrections', name: '句子纠错', unit: '句', color: '#a8412c' },
] as const
const props = defineProps<{ days: Day[] }>()
const picked = ref<Day | null>(null)

const total = (day: Day) => KINDS.reduce((all, kind) => all + day.counts[kind.key], 0)
const peak = computed(() => Math.max(0, ...props.days.map(total)))
const sum = (key: (typeof KINDS)[number]['key']) => props.days.reduce((all, day) => all + day.counts[key], 0)
const describe = (day: Day) => `${day.date.slice(5)}：${total(day) ? KINDS.filter((kind) => day.counts[kind.key]).map((kind) => `${kind.name} ${day.counts[kind.key]} ${kind.unit}`).join('，') : '没有练习'}`
/** Every day of a week, but only every seventh of a month, counted back from today. */
function mark(day: Day, i: number) {
  const back = props.days.length - 1 - i
  if (!back) return '今天'
  return props.days.length <= 7 || back % 7 === 0 ? day.date.slice(5) : ''
}
</script>

<style scoped>
figure { margin: 0 }
.top { display: flex; flex-wrap: wrap; align-items: baseline; justify-content: space-between; gap: 4px 26px }
figcaption { font-size: 23px; font-weight: 900 }
ul { display: flex; flex-wrap: wrap; gap: 4px 26px; margin: 0; padding: 0; font-size: 17px; list-style: none }
li { display: flex; align-items: center; gap: 6px }
li i { width: 15px; height: 15px; border-radius: 4px }
li b { font-size: 20px; font-weight: 900 }
.readout { margin: 4px 0 8px; font-size: 16px; color: var(--soft) }
.plot { display: flex }
.slot { flex: 1; min-width: 0; border-radius: 8px 8px 0 0 }
.slot:hover, .slot:focus-visible { outline: none; background: #2b1f1814 }
.column { display: flex; flex-direction: column; align-items: center; justify-content: flex-end; height: 150px; padding: 24px 2px 0; border-bottom: 2px solid #a8977d }
.column small { margin-top: -22px; font-size: 16px; font-weight: 900; line-height: 22px }
.bar { display: flex; flex-direction: column-reverse; gap: 2px; flex: none; width: 100%; max-width: 38px; min-height: 4px; overflow: hidden; border-radius: 5px 5px 0 0 }
.bar i { flex: 1 1 0; min-height: 3px }
.date { display: block; height: 26px; font-size: 15px; line-height: 26px; color: var(--soft); text-align: center; white-space: nowrap }
/* The last one is wider than its bar and grows to the left. */
.last { direction: rtl }
@media (min-width: 761px) and (max-height: 800px) { .column { height: 128px } }
@media (max-width: 760px) { .date { font-size: 14px } }
</style>
