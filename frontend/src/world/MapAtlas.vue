<template>
  <div class="atlas" role="dialog" aria-modal="true" aria-label="地图总览" @keydown.esc="emit('close')">
    <div class="chart">
      <picture>
        <source media="(max-width: 760px)" :srcset="picture('atlas-tall')" />
        <img :src="picture('atlas')" alt="" draggable="false" />
      </picture>
      <button v-for="(pin, i) in pins" :key="pin.map" type="button" class="pin" :class="`pin${i}`" @click="emit('go', pin.map)">
        <b>{{ mapName(pin.map) }}<small>{{ pin.levels.length ? `${pin.done} / ${pin.levels.length} 关` : '准备中' }}</small></b>
        <span v-if="pin.levels.length" class="toon-bar"><i v-for="level in pin.levels" :key="level.key" :class="{ done: level.state === 'done' }" /></span>
        <em v-if="pin.map === current">你在这里</em>
      </button>
    </div>
    <div class="head">
      <button ref="back" type="button" class="toon-panel is-yellow" @click="emit('close')"><ToonIcon name="back" :size="22" :weight="3" />回地图</button>
      <div v-if="regions > 1" class="toon-panel">
        <button type="button" :disabled="!region" aria-label="前面的地图" @click="region--"><ToonIcon name="left" :weight="3.4" /></button>
        {{ region + 1 }} / {{ regions }}
        <button type="button" :disabled="region === regions - 1" aria-label="后面的地图" @click="region++"><ToonIcon name="right" :weight="3.4" /></button>
      </div>
      <div class="toon-panel"><strong>{{ levels.filter((level) => level.state === 'done').length }}</strong>/ {{ levels.length }} 关已通过</div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { LANDS_PER_REGION, mapCount, mapName } from './lands'
import type { Level } from './levels'
import { picture } from './pictures'
import ToonIcon from './ToonIcon.vue'

const props = defineProps<{ levels: Level[]; current: number }>()
const emit = defineEmits<{ go: [map: number]; close: [] }>()

const back = ref<HTMLButtonElement>()
const region = ref(Math.floor(props.current / LANDS_PER_REGION))
const regions = computed(() => Math.ceil(mapCount(props.levels.length) / LANDS_PER_REGION))
const pins = computed(() => Array.from({ length: LANDS_PER_REGION }, (_, i) => region.value * LANDS_PER_REGION + i)
  .filter((map) => map < mapCount(props.levels.length))
  .map((map) => {
    const levels = props.levels.filter((level) => level.map === map)
    return { map, levels, done: levels.filter((level) => level.state === 'done').length }
  }))

onMounted(() => back.value?.focus({ preventScroll: true }))
</script>

<style scoped>
.atlas { position: absolute; inset: 0; z-index: 330; overflow: hidden; background: #5b9fb8; animation: open 0.38s cubic-bezier(0.3, 0.9, 0.4, 1) }
@keyframes open { from { opacity: 0; transform: scale(1.12) } }
.chart { position: absolute; left: 50%; top: 50%; width: max(100vw, 160vh); aspect-ratio: 1.6; transform: translate(-50%, -50%) }
.chart img { display: block; width: 100%; height: 100% }

.pin {
  position: absolute;
  min-width: 190px;
  padding: 9px 18px 12px;
  text-align: left;
  background: #fff7e2 var(--paper);
  background-blend-mode: multiply;
  border: 3.5px solid var(--ink);
  border-radius: 20px 17px 21px 16px;
  box-shadow: 0 5px 0 var(--ink), 0 14px 22px #2b1f1840;
  transform: translate(-50%, -50%);
  transition: transform 0.35s cubic-bezier(0.2, 2.2, 0.4, 1);
}
.pin0 { left: 16.7%; top: 87.5% }
.pin1 { left: 50%; top: 47% }
.pin2 { left: 83.3%; top: 87.5% }
/* A flat window cuts the picture off at the bottom; the signs stay inside. */
.pin0, .pin2 { top: min(87.5%, calc(50% + 50vh - 66px)) }
/* The island above the sign can be clicked too. */
.pin::before { content: ''; position: absolute; left: -70px; right: -70px; bottom: 100%; height: min(26vh, 230px) }
.pin:hover { transform: translate(-50%, -56%) }
.pin:active { transform: translate(-50%, -46%) scale(1.03, 0.94) }
.pin b { display: flex; justify-content: space-between; align-items: baseline; gap: 14px; font-size: 21px; font-weight: 900; white-space: nowrap }
.pin small { font-size: 15px; color: var(--soft) }
.pin .toon-bar { margin-top: 5px; gap: 4px }
.pin .toon-bar i { height: 11px }
.pin em { position: absolute; right: 14px; top: -19px; padding: 1px 10px; font-style: normal; font-size: 14px; font-weight: 900; color: #fff8e6; background: var(--red); border: 2.5px solid var(--ink); border-radius: 11px 9px 12px 8px }

.head { position: absolute; left: 26px; right: 26px; top: 20px; display: flex; flex-wrap: wrap; justify-content: space-between; gap: 10px; pointer-events: none }
.head > * { pointer-events: auto }
.head button:disabled { opacity: 0.35 }

@media (max-width: 760px) {
  .chart { width: max(100vw, 46.154vh); aspect-ratio: 0.46154 }
  .pin { min-width: 168px; padding: 7px 14px 10px }
  .pin0 { left: 41%; top: min(92%, calc(50% + 50vh - 60px)) }
  .pin1 { left: 60%; top: 59.5% }
  .pin2 { left: 43%; top: 32.6% }
  .pin b { font-size: 19px }
  .pin::before { height: 17vh }
  .head { left: 12px; right: 12px; top: 14px }
}
@media (prefers-reduced-motion: reduce) {
  .atlas { animation: none }
  .pin { transition: none }
}
</style>
