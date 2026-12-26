<template>
  <div class="next-level">
    <img :src="picture(`p-${placeKey(item.place)}`)" alt="" draggable="false" />
    <p><b>推荐下一关：{{ item.title }}</b><span>{{ item.reason }}</span></p>
    <button type="button" class="toon-key" :class="{ 'is-go': go }" @click="router.push({ name: 'study', query: { go: item.scenarioId } })">去这一关</button>
  </div>
</template>

<script setup lang="ts">
import { useRouter } from 'vue-router'
import type { Recommendation } from '../api/study'
import { picture } from './pictures'
import { placeKey } from './places'

/** The level that fits the learner best at the moment. `go` marks its button as the main one of the page. */
defineProps<{ item: Recommendation; go?: boolean }>()
const router = useRouter()
</script>

<style scoped>
.next-level { display: flex; align-items: center; gap: 8px 18px; padding: 8px 20px 12px 12px; color: var(--ink); background: #d8e8b4 var(--paper); background-blend-mode: multiply; border: 3px solid var(--ink); border-radius: 20px 17px 21px 16px }
img { flex: none; width: 92px; height: 78px; object-fit: contain }
p { flex: 1; min-width: 0; margin: 0 }
b { display: block; font-size: 19px; font-weight: 900 }
span { font-size: 16px; font-weight: 600 }
.toon-key { flex: none; width: 150px; height: 50px; font-size: 18px }
@media (max-width: 760px) {
  .next-level { flex-wrap: wrap; padding: 10px 14px 16px }
  img { width: 62px; height: 54px }
  p { flex: 1 1 200px }
  b { font-size: 18px }
  .toon-key { flex: 1 1 100% }
}
</style>
