<template>
  <RouterLink v-if="next" class="toon-key" :to="next.to">{{ next.text }}</RouterLink>
  <slot v-else />
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { getReviewSummary, type ReviewItem, type ReviewSummary } from '../../api/review'

/** After one kind of review is finished: the way to the other kind, if something of it is due. */
const props = defineProps<{ after: ReviewItem['type'] }>()
const summary = ref<ReviewSummary | null>(null)
const next = computed(() => {
  if (!summary.value) return null
  const { words, sentences } = summary.value
  if (props.after === 'word') return sentences ? { to: '/review/sentences', text: `还有 ${sentences} 句待复习` } : null
  return words ? { to: '/vocabulary?water=1', text: `还有 ${words} 盆待浇水` } : null
})
onMounted(() => { void getReviewSummary().then((data) => { summary.value = data }, () => {}) })
</script>
