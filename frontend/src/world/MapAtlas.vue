<template>
  <div class="atlas" role="dialog" aria-modal="true" :aria-label="`${chapterNumber(shown)} ${chapters[shown].title}`" @keydown.esc="listOpen ? (listOpen = false) : emit('close')">
    <Transition :name="forward ? 'next' : 'before'">
      <div :key="shown" class="stage" :class="hourOf(shown)">
        <ChapterMap class="chart" :islands="islands" :tall="narrow" :hour="hourOf(shown)" alt="" :spot-class="(island, plot) => ['spot', islands[island][plot - 1]?.state]">
          <template #spot="{ house }">
            <button v-if="house" type="button" class="grip" :aria-label="`${house.step.title}，${STATES[house.state]}`" @click="emit('visit', house)" />
          </template>
          <template #tag="{ house }">
            <i class="badge" :class="house.state"><ToonIcon :name="ICONS[house.state]" :size="15" :weight="4" /></i>
            <span class="title">{{ house.step.title }}</span>
          </template>
          <template #sign="{ island }">
            <button type="button" class="pin" @click="emit('go', first + island)">
              <b>{{ chapters[shown].islands[island].title }}</b>
              <small>{{ progress[island] }}</small>
              <em v-if="first + island === current">你在这里</em>
            </button>
          </template>
        </ChapterMap>
      </div>
    </Transition>

    <div class="head">
      <button ref="back" type="button" class="toon-panel is-yellow" @click="emit('close')"><ToonIcon name="back" :size="22" :weight="3" /><span class="wide">回小岛</span></button>
      <div class="toon-panel name">
        <button type="button" class="turn" :disabled="!shown" aria-label="上一章" @click="turn(shown - 1)"><ToonIcon name="left" :size="20" :weight="3.4" /></button>
        <button type="button" class="list" :aria-expanded="listOpen" aria-label="章节目录" @click="listOpen = !listOpen">
          {{ chapterNumber(shown) }}<strong>{{ chapters[shown].title }}</strong><ToonIcon name="down" :size="18" :weight="3.4" />
        </button>
        <button type="button" class="turn" :disabled="shown === chapters.length - 1" aria-label="下一章" @click="turn(shown + 1)"><ToonIcon name="right" :size="20" :weight="3.4" /></button>
        <ChapterList v-if="listOpen" class="menu" :chapters="entries" :current="shown" @go="turn" />
      </div>
      <div class="toon-panel won"><strong>{{ passed(levels) }}</strong>/ {{ levels.length }} 关<span class="wide">已通过</span></div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import type { Chapter } from '../api/study'
import ChapterList from './ChapterList.vue'
import ChapterMap from './ChapterMap.vue'
import { chapterNumber, chapterOf, CHART, hourOf, inLight, ISLANDS, PLOTS } from './lands'
import type { Level } from './levels'
import { loadPictures } from './pictures'
import ToonIcon from './ToonIcon.vue'
import { useNarrow } from './useNarrow'

const props = defineProps<{ chapters: Chapter[]; levels: Level[]; current: number }>()
const emit = defineEmits<{ go: [map: number]; visit: [level: Level]; close: [] }>()

const ICONS = { done: 'check', next: 'play', open: 'play', locked: 'lock' } as const
const STATES = { done: '已通过', next: '接着练这一关', open: '可以练习', locked: '还没解锁' }

const narrow = useNarrow()
const back = ref<HTMLButtonElement>()
const listOpen = ref(false)
const shown = ref(chapterOf(props.current))
const forward = ref(true)
/** Map number of its first island */
const first = computed(() => shown.value * ISLANDS)

const passed = (levels: Level[]) => levels.filter((level) => level.state === 'done').length
const on = (map: number) => props.levels.filter((level) => level.map === map)
const islands = computed(() => Array.from({ length: ISLANDS }, (_, i) => {
  const levels = on(first.value + i)
  return Array.from({ length: PLOTS }, (_, slot) => {
    const level = levels.find((item) => item.slot === slot)
    return level ? { ...level, place: level.step.place } : null
  })
}))
const progress = computed(() => Array.from({ length: ISLANDS }, (_, i) => {
  const levels = on(first.value + i)
  return levels.length ? `${passed(levels)} / ${levels.length} 关` : '准备中'
}))
const entries = computed(() => props.chapters.map((chapter, c) => {
  const levels = props.levels.filter((level) => chapterOf(level.map) === c)
  return { title: chapter.title, note: `${passed(levels)} / ${levels.length} 关` }
}))

function turn(to: number) {
  listOpen.value = false
  forward.value = to > shown.value
  shown.value = to
}

// The neighbouring chapters slide in with their picture already there.
watch(shown, (at) => {
  const sea = narrow.value ? CHART.tall.picture : CHART.wide.picture
  void loadPictures([at - 1, at + 1].filter((c) => props.chapters[c]).map((c) => inLight(sea, hourOf(c))))
}, { immediate: true })

onMounted(() => back.value?.focus({ preventScroll: true }))
</script>

<style scoped>
.atlas { position: absolute; inset: 0; z-index: 330; overflow: hidden; animation: open 0.38s cubic-bezier(0.3, 0.9, 0.4, 1) }
@keyframes open { from { opacity: 0; transform: scale(1.12) } }
/* The colours at the edge of the picture: the sea goes on beside the map when the window has another shape. */
.stage { position: absolute; inset: 0; display: grid; place-items: center; background: linear-gradient(#6f9eae, #6399af 12%, #5d9bb5 25%, #4893b6 50%, #3e8cac 75%, #377690) }
.stage.dusk { background: linear-gradient(#a57b8300 30%, #5c496a99), linear-gradient(90deg, #8a6e88 calc(50% - 76vh), #c58983 calc(50% + 76vh)) }
.stage.night { background: linear-gradient(#20376a, #1b3471 25%, #112b70 50%, #112868 75%, #0a1f57) }
.chart { width: min(100vw, 160vh); -webkit-mask: linear-gradient(90deg, #0000, #000 5%, #000 95%, #0000); mask: linear-gradient(90deg, #0000, #000 5%, #000 95%, #0000) }

.next-enter-active, .next-leave-active, .before-enter-active, .before-leave-active { transition: transform 0.55s cubic-bezier(0.6, 0, 0.2, 1) }
.next-enter-from, .before-leave-to { transform: translateX(100%) }
.next-leave-to, .before-enter-from { transform: translateX(-100%) }

.grip { position: absolute; inset: 26% 14% 10%; pointer-events: auto; border-radius: 20px }
.chart :deep(.house) { transition: transform 0.25s cubic-bezier(0.2, 2.2, 0.4, 1) }
.chart :deep(.spot:has(.grip:hover) .house), .chart :deep(.spot:has(.grip:focus-visible) .house) { filter: brightness(1.08); transform: scale(1.06) }
.chart :deep(.spot.locked .house) { filter: saturate(0.4) brightness(0.93) }

.badge { display: grid; place-items: center; width: clamp(27px, 2.1cqw, 42px); height: clamp(27px, 2.1cqw, 42px); background: #fff7e2; border: 2.5px solid var(--ink); border-radius: 50%; box-shadow: 0 2px 0 var(--ink) }
.badge.done { background: #cfe3a4 }
.badge svg { width: 58%; height: 58% }
.badge.next { width: clamp(34px, 2.6cqw, 52px); height: clamp(34px, 2.6cqw, 52px); color: #fff8e6; background: var(--red); animation: bob 1.6s ease-in-out infinite }
.badge.locked { background: #d6cdb6; color: #584d40 }
@keyframes bob { 50% { transform: translateY(-6px) } }
/* The title appears for the house below the mouse. */
.title { position: absolute; left: 50%; bottom: 100%; margin-bottom: 4px; padding: 1px 11px; font-size: clamp(16px, 1.3cqw, 24px); font-weight: 900; white-space: nowrap; background: #fff7e2; border: 2.5px solid var(--ink); border-radius: 12px 10px 13px 9px; transform: translateX(-50%); opacity: 0; transition: opacity 0.12s }
.chart :deep(.spot:has(.grip:hover) + .tag), .chart :deep(.spot:has(.grip:focus-visible) + .tag) { z-index: 220 }
.chart :deep(.spot:has(.grip:hover) + .tag .title), .chart :deep(.spot:has(.grip:focus-visible) + .tag .title) { opacity: 1 }

.pin { position: relative; display: flex; align-items: baseline; gap: 12px; padding: 4px 15px 5px; white-space: nowrap; background: #fff7e2 var(--paper); background-blend-mode: multiply; border: 3px solid var(--ink); border-radius: 17px 14px 18px 13px; box-shadow: 0 4px 0 var(--ink), 0 10px 16px #2b1f1840; transition: transform 0.35s cubic-bezier(0.2, 2.2, 0.4, 1) }
.pin:hover { transform: translateY(-4px) }
.pin:active { transform: translateY(3px) scale(1.03, 0.94) }
.pin b { font-size: clamp(20px, 1.6cqw, 32px); font-weight: 900 }
.pin small { font-size: clamp(15px, 1.15cqw, 23px); color: var(--soft) }
.pin em { position: absolute; right: 10px; top: -19px; padding: 0 9px; font-style: normal; font-size: 14px; font-weight: 900; color: #fff8e6; background: var(--red); border: 2.5px solid var(--ink); border-radius: 11px 9px 12px 8px }

.head { position: absolute; left: 26px; right: 26px; top: 20px; z-index: 5; display: flex; gap: 12px; pointer-events: none }
.head > * { pointer-events: auto }
.name { position: relative; gap: 8px; padding: 0 7px }
.turn { display: grid; place-items: center; width: 38px; height: 38px; background: var(--yellow); border: 2.5px solid var(--ink); border-radius: 13px 11px 14px 10px }
.turn:disabled { background: #e6dcc4; opacity: 0.45 }
.list { display: flex; align-items: center; gap: 9px; padding: 4px 8px; font-size: 17px; white-space: nowrap; border-radius: 12px }
.list:hover { background: #f6d98799 }
.menu { position: absolute; left: 0; top: calc(100% + 12px) }
.won { margin-left: auto }

@media (max-width: 760px) {
  .stage { place-items: start center; overflow-y: auto }
  .chart { width: 100vw; margin-top: 58px; -webkit-mask: linear-gradient(#0000, #000 4%); mask: linear-gradient(#0000, #000 4%) }
  .head { left: 10px; right: 10px; top: 10px; gap: 7px }
  .head .toon-panel { height: 48px }
  .name { padding: 0 4px }
  .name strong { font-size: 19px }
  .list { gap: 5px; padding: 4px 3px; font-size: 15px }
  .turn { width: 32px; height: 34px }
  .won { padding: 0 8px; font-size: 14px }
  .won strong { font-size: 18px }
  .wide { display: none }
  .menu { left: -50px }
  .badge { width: 22px; height: 22px }
  .badge.next { width: 27px; height: 27px }
  .pin { gap: 8px; padding: 2px 11px 3px }
  .pin b { font-size: 17px }
}
@media (prefers-reduced-motion: reduce) {
  .atlas, .badge.next { animation: none }
  .pin, .chart :deep(.house), .next-enter-active, .next-leave-active, .before-enter-active, .before-leave-active { transition: none }
}
</style>
