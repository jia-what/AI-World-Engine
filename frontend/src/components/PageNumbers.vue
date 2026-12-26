<template>
  <nav v-if="pages > 1" class="pages">
    <button type="button" class="step" :disabled="page <= 1 || busy" @click="emit('go', page - 1)">上一页</button>
    <template v-for="(number, i) in numbers" :key="i">
      <span v-if="!number" class="number" aria-hidden="true">…</span>
      <button v-else type="button" class="number" :aria-label="`第 ${number} 页`" :aria-current="number === page ? 'page' : undefined" :disabled="busy && number !== page"
        @click="number !== page && emit('go', number)">{{ number }}</button>
    </template>
    <span class="count">{{ page }} / {{ pages }}</span>
    <button type="button" class="step" :disabled="page >= pages || busy" @click="emit('go', page + 1)">下一页</button>
  </nav>
</template>

<script setup lang="ts">
import { computed } from 'vue'

const props = defineProps<{ page: number; pages: number; busy?: boolean }>()
const emit = defineEmits<{ go: [page: number] }>()

/** The first, the last and the pages around this one. 0 stands for a gap. */
const numbers = computed(() => {
  const shown = [...new Set([1, props.page - 1, props.page, props.page + 1, props.pages])]
    .filter((n) => n >= 1 && n <= props.pages).sort((a, b) => a - b)
  return shown.flatMap((n, i) => (i && n - shown[i - 1] > 1 ? [0, n] : [n]))
})
</script>

<style scoped>
.pages { display: flex; flex-wrap: wrap; align-items: center; justify-content: center; gap: 7px; font-size: 17px; font-weight: 900 }
button { min-width: 40px; height: 40px; padding: 0 10px; color: var(--ink); background: #fff7e2; border: 3px solid var(--ink); border-radius: 13px 11px 14px 10px; box-shadow: 0 4px 0 var(--ink); transition: transform 0.12s, box-shadow 0.12s }
button:hover:not(:disabled) { background: #f6e3ae }
button:active:not(:disabled) { transform: translateY(4px); box-shadow: none }
button:disabled { color: #8d7d6a; background: #e9dcc0 }
button[aria-current] { color: #fff8e6; background: var(--red) }
button[aria-current]:hover { background: var(--red) }
.step { padding: 0 14px }
.count { display: none; color: var(--ink); padding: 0 12px; line-height: 34px; background: #fff7e2; border: 3px solid var(--ink); border-radius: 12px }
@media (max-width: 760px) { .number { display: none } .count { display: block } }
</style>
