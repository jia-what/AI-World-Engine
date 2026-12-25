<template>
  <nav class="dock" aria-label="主导航">
    <RouterLink v-for="[to, icon, name] in LINKS" :key="to" :to="to" :class="{ here: route.path.startsWith(to) }">
      <ToonIcon :name="icon" />{{ name }}
    </RouterLink>
  </nav>
</template>

<script setup lang="ts">
import { useRoute } from 'vue-router'
import ToonIcon from './ToonIcon.vue'

const LINKS = [
  ['/study', 'map', '闯关'],
  ['/scenarios', 'talk', '情景'],
  ['/vocabulary', 'book', '生词本'],
  ['/corrections', 'pen', '纠错'],
  ['/my-learning', 'chart', '记录'],
] as const
const route = useRoute()
</script>

<style scoped>
.dock { display: flex; gap: 4px; padding: 8px; background: var(--blue) var(--paper); background-blend-mode: multiply; border: 4px solid var(--ink); border-radius: 28px 24px 30px 23px / 24px 29px 23px 28px; box-shadow: 0 7px 0 var(--ink), 0 18px 30px #2b1f1840; pointer-events: auto }
.dock a { display: flex; flex-direction: column; align-items: center; justify-content: center; gap: 2px; width: 62px; height: 60px; font-size: 14px; color: #fff7e2; border-radius: 17px 15px 18px 14px }
.dock a:hover { background: #ffffff24 }
.dock .here { background: var(--yellow); color: var(--ink); box-shadow: inset 0 0 0 2.5px var(--ink) }
.dock .here:hover { background: var(--yellow) }

@media (max-width: 760px) {
  .dock a { width: 60px; height: 56px }
}
</style>
