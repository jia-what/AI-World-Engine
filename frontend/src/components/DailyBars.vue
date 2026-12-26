<template>
  <figure>
    <figcaption>{{ title }}<span aria-live="polite">{{ picked ? `${picked.date.slice(5)}：${picked.value} ${unit}` : peak ? `最多的一天 ${peak} ${unit}` : '这段时间没有记录' }}</span></figcaption>
    <div class="plot" role="group" :aria-label="`${title}，每日${unit}数`" @mouseleave="picked = null">
      <span v-for="(point, i) in points" :key="point.date" class="slot" tabindex="0" role="img" :aria-label="`${point.date}：${point.value} ${unit}`"
        @mouseenter="picked = point" @click="picked = point" @focus="picked = point" @blur="picked = null">
        <span class="column">
          <small v-if="points.length <= 7 && point.value">{{ point.value }}</small>
          <i v-if="point.value" :style="{ height: `${(point.value / peak) * 100}%`, background: color }" />
        </span>
        <span class="date" :class="{ last: points.length > 7 && i === points.length - 1 }">{{ mark(point, i) }}</span>
      </span>
    </div>
  </figure>
</template>

<script setup lang="ts">
import { computed, ref } from 'vue'

type Point = { date: string; value: number }
const props = defineProps<{ title: string; unit: string; color: string; points: Point[] }>()
const picked = ref<Point | null>(null)
const peak = computed(() => Math.max(0, ...props.points.map((point) => point.value)))

/** Every day of a week, but only every seventh of a month, counted back from today. */
function mark(point: Point, i: number) {
  const back = props.points.length - 1 - i
  if (!back) return '今天'
  return props.points.length <= 7 || back % 7 === 0 ? point.date.slice(5) : ''
}
</script>

<style scoped>
figure { margin: 0 }
figcaption { display: flex; flex-wrap: wrap; align-items: baseline; justify-content: space-between; gap: 2px 18px; font-size: 21px; font-weight: 900 }
figcaption span { font-size: 16px; font-weight: 700; color: var(--soft) }
.plot { display: flex; margin-top: 8px }
.slot { flex: 1; min-width: 0; border-radius: 8px 8px 0 0 }
.slot:hover, .slot:focus-visible { outline: none; background: #2b1f1814 }
.column { display: flex; flex-direction: column; align-items: center; justify-content: flex-end; height: 190px; padding: 24px 2px 0; border-bottom: 2px solid #a8977d }
.column small { margin-top: -24px; font-size: 16px; font-weight: 900; line-height: 24px }
.column i { flex: none; width: 100%; max-width: 38px; min-height: 4px; border-radius: 5px 5px 0 0 }
.date { display: block; height: 26px; font-size: 15px; line-height: 26px; color: var(--soft); text-align: center; white-space: nowrap }
/* The last one is wider than its bar and grows to the left. */
.last { direction: rtl }
@media (max-width: 760px) { .column { height: 140px } .date { font-size: 14px } }
</style>
