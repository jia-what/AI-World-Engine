<template>
  <header class="head">
    <LivePicture class="scene" :name="scene" :style="{ objectPosition: `50% ${focus}%` }" />
    <div class="toon-card sign">
      <h1>{{ title }}</h1>
      <p>{{ note }}</p>
    </div>
    <div class="tools"><slot /></div>
  </header>
</template>

<script setup lang="ts">
import LivePicture from '../../world/LivePicture.vue'

/** `focus`: which part of the picture the strip shows, in percent from the top. */
defineProps<{ title: string; note: string; scene: string; focus: number }>()
</script>

<style scoped>
.head { position: relative; display: flex; align-items: flex-end; justify-content: space-between; gap: 16px; min-height: 168px; margin-bottom: 20px; padding: 18px; overflow: hidden; border: 4px solid var(--ink); border-radius: 28px 24px 30px 23px / 24px 29px 23px 28px; box-shadow: 0 6px 0 var(--ink) }
.head > .scene { position: absolute; inset: 0; z-index: -1; width: 100%; height: 100%; object-fit: cover }
.sign { max-width: 560px; padding: 12px 26px 14px; box-shadow: 0 5px 0 var(--ink) }
h1 { margin: 0; font-size: 29px; font-weight: 900; line-height: 1.3 }
p { margin: 2px 0 0; font-size: 16px }
.tools { flex: none; display: flex; flex-wrap: wrap; gap: 12px }
.tools :deep(.el-button) { height: 48px; padding: 0 20px; font-size: 18px }
.tools :deep(.el-button svg) { margin-right: 7px }

@media (max-width: 900px) {
  .head { flex-direction: column; align-items: flex-start; justify-content: flex-end }
}
@media (max-width: 760px) {
  .head { min-height: 0; margin-bottom: 14px; padding: 12px; gap: 12px }
  .sign { padding: 9px 18px 11px }
  h1 { font-size: 23px }
  p { font-size: 15px }
  .tools :deep(.el-button) { height: 44px; padding: 0 14px; font-size: 16px }
}
</style>
