<template>
  <div class="toon scene">
    <img class="back" :src="picture(room)" alt="" draggable="false" :style="{ objectPosition: focus }" />
    <div class="body">
      <header>
        <h1>{{ title }}</h1>
        <p v-if="lead">{{ lead }}</p>
      </header>
      <slot />
    </div>
    <TravelBars />
  </div>
</template>

<script setup lang="ts">
import { picture } from './pictures'
import { useToonStyle } from './toon'
import TravelBars from './TravelBars.vue'

/** A page with a painted room behind it. `focus` is the part of the picture that stays in view on narrow screens. */
withDefaults(defineProps<{ room: string; title: string; lead?: string; focus?: string }>(), { lead: '', focus: '50% 50%' })
useToonStyle()
</script>

<style scoped>
.scene { min-height: 100vh; min-height: 100dvh; overflow: clip; background: #cfbf9a }
.back { position: fixed; inset: 0; z-index: -1; width: 100%; height: 100%; object-fit: cover }
.body { display: flex; flex-direction: column; min-height: 100vh; min-height: 100dvh; padding: 22px 20px 120px }
header { flex: none; text-align: center; color: #fff7e2; font-weight: 900 }
h1 { margin: 0; font-size: 42px; line-height: 1.2; font-weight: 900; letter-spacing: 0.08em; -webkit-text-stroke: 9px #2b1f18; paint-order: stroke fill }
header p { width: fit-content; margin: 6px auto 0; padding: 3px 18px 5px; font-size: 17px; line-height: 1.4; color: var(--ink); background: #fff7e2; border: 3px solid var(--ink); border-radius: 14px 12px 15px 11px }
@media (max-width: 760px) {
  .body { padding: 74px 12px 104px }
  h1 { font-size: 32px; -webkit-text-stroke-width: 7px }
  header p { font-size: 16px }
}
</style>
