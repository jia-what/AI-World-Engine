<template>
  <span class="stars" role="img" :aria-label="`${value} 星，满分 5 星`" :style="{ '--size': `${size}px`, '--gap': `${GAP}px` }">
    <svg v-for="n in 5" :key="n" viewBox="0 0 26 26" aria-hidden="true" :style="{ '--n': n }">
      <path :d="STAR" fill="#eadfc4" />
      <path v-if="part(n)" class="lit" :d="STAR" fill="#f2b632" :style="{ clipPath: `inset(0 ${100 - part(n)}% 0 0)` }" />
      <path :d="STAR" fill="none" stroke="#2b1f18" stroke-width="2.4" stroke-linejoin="round" />
    </svg>
  </span>
</template>

<script setup lang="ts">
/** One to five stars. An average also fills a part of a star. */
const props = withDefaults(defineProps<{ value: number; size?: number }>(), { size: 26 })
const GAP = 3
const STAR = 'M13 2.4l3.2 6.9 7.5.9-5.6 5.1 1.5 7.4-6.6-3.7-6.6 3.7 1.5-7.4L2.3 10.2l7.5-.9z'
const part = (n: number) => Math.round(Math.min(1, Math.max(0, props.value - n + 1)) * 100)
</script>

<style scoped>
.stars { display: inline-flex; gap: var(--gap); vertical-align: middle }
svg { width: var(--size); height: var(--size); overflow: visible }
.lit { transform-origin: 50% 50%; animation: pop 0.42s calc(var(--n) * 90ms + 0.25s) cubic-bezier(0.2, 2.2, 0.4, 1) backwards }
@keyframes pop { from { opacity: 0; transform: scale(0.2) rotate(-40deg) } }
@media (prefers-reduced-motion: reduce) { .lit { animation: none } }
</style>
