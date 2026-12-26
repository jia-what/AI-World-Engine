<template>
  <figure>
    <svg viewBox="0 0 240 214" role="img" :aria-label="`${label}：${value === null ? '暂无数据' : `${value}%`}`">
      <circle cx="120" cy="116" r="95" fill="#2b1f18" /><circle cx="120" cy="112" r="95" fill="#d9a441" stroke="#2b1f18" stroke-width="4" />
      <circle cx="120" cy="112" r="81" fill="#fffaf0" stroke="#2b1f18" stroke-width="3" />
      <g v-for="mark in 21" :key="mark" :transform="`rotate(${(mark - 1) * 12 - 120} 120 112)`">
        <path :d="mark % 4 === 1 ? 'M120 37v14' : 'M120 37v8'" stroke="#2b1f18" :stroke-width="mark % 4 === 1 ? 4 : 2" stroke-linecap="round" />
      </g>
      <text v-for="n in 6" :key="n" :x="120 + 46 * Math.sin(angle((n - 1) * 20))" :y="117 - 47 * Math.cos(angle((n - 1) * 20))">{{ (n - 1) * 20 }}</text>
      <g class="needle" :style="{ transform: `rotate(${(shown ?? 0) * 2.4 - 120}deg)` }"><path d="M120 44l6 66h-12zM114 110h12l-3 24h-6z" fill="#c9452d" stroke="#2b1f18" stroke-width="2.5" stroke-linejoin="round" /></g>
      <circle cx="120" cy="112" r="11" fill="#d9a441" stroke="#2b1f18" stroke-width="3.5" />
      <text class="value" x="120" y="172">{{ value === null ? '—' : `${value}%` }}</text>
    </svg>
    <figcaption>{{ label }}<small>{{ note }}</small></figcaption>
  </figure>
</template>

<script setup lang="ts">
import { onMounted, ref, watch } from 'vue'

/** A dial from 0 to 100. The needle starts at rest and swings to the value. */
const props = defineProps<{ label: string; value: number | null; note: string }>()
const shown = ref<number | null>(0)
const angle = (value: number) => ((value * 2.4 - 120) * Math.PI) / 180
onMounted(() => setTimeout(() => { shown.value = props.value }, 250))
watch(() => props.value, (value) => { shown.value = value })
</script>

<style scoped>
figure { margin: 0; text-align: center }
svg { display: block; width: 100%; filter: drop-shadow(0 8px 6px #2b1f1859) }
text { font-size: 13.5px; font-weight: 900; fill: #2b1f18; text-anchor: middle }
.value { font-size: 25px }
.needle { transform-origin: 120px 112px; transition: transform 1.3s cubic-bezier(0.25, 1.7, 0.45, 1) }
figcaption { font-size: 19px; font-weight: 900 }
figcaption small { display: block; font-size: 15px; font-weight: 700 }
@media (prefers-reduced-motion: reduce) { .needle { transition: none } }
</style>
