<template>
  <figure>
    <figcaption>{{ title }}<span>共 {{ total }} {{ unit }}</span></figcaption>
    <p class="readout" aria-live="polite">
      {{ picked ? `${picked.date.slice(5)}：${picked.value} ${unit}` : peak ? `单日最多 ${peak} ${unit}` : '这段时间没有记录' }}
    </p>
    <div class="plot" role="group" :aria-label="`${title}，每日${unit}数`" @mouseleave="picked = null">
      <span v-for="point in points" :key="point.date" class="slot" tabindex="0" role="img"
        :aria-label="`${point.date}：${point.value} ${unit}`" @mouseenter="picked = point" @focus="picked = point"
        @blur="picked = null">
        <span class="bar" :style="{ height: peak ? `${(point.value / peak) * 100}%` : '0' }" />
      </span>
    </div>
    <div class="axis"><span>{{ points[0]?.date.slice(5) }}</span><span>{{ points[points.length - 1]?.date.slice(5) }}</span></div>
  </figure>
</template>

<script setup lang="ts">
import { computed, ref } from 'vue'

type Point = { date: string; value: number }
const props = defineProps<{ title: string; unit: string; points: Point[] }>()
const picked = ref<Point | null>(null)
const peak = computed(() => Math.max(0, ...props.points.map((point) => point.value)))
const total = computed(() => props.points.reduce((sum, point) => sum + point.value, 0))
</script>

<style scoped>
figure {
  margin: 0;
}
figcaption {
  display: flex;
  justify-content: space-between;
  font-weight: 600;
}
figcaption span,
.readout,
.axis {
  color: #52667e;
  font-size: 13px;
  font-weight: 400;
}
.readout {
  margin: 2px 0 6px;
}
.plot {
  display: flex;
  height: 110px;
  border-bottom: 1px solid #d5dde6;
}
.slot {
  display: flex;
  flex: 1;
  align-items: flex-end;
  justify-content: center;
  padding: 0 1px;
}
.slot:hover,
.slot:focus-visible {
  outline: none;
  background: #edf2f8;
}
.bar {
  width: 100%;
  max-width: 24px;
  border-radius: 4px 4px 0 0;
  background: #2a78d6;
}
.axis {
  display: flex;
  justify-content: space-between;
  margin-top: 4px;
}
</style>
