<template>
  <ol class="chapters" aria-label="章节目录">
    <li v-for="(chapter, i) in chapters" :key="i">
      <button type="button" :aria-current="i === current || undefined" @click="emit('go', i)">
        <span>{{ chapterNumber(i) }}</span><b>{{ chapter.title }}</b><small>{{ chapter.note }}</small>
      </button>
    </li>
  </ol>
</template>

<script setup lang="ts">
import { onMounted } from 'vue'
import { chapterNumber } from './lands'

defineProps<{ chapters: { title: string; note: string }[]; current: number }>()
const emit = defineEmits<{ go: [chapter: number] }>()
onMounted(() => document.querySelector('.chapters [aria-current]')?.scrollIntoView({ block: 'nearest' }))
</script>

<style scoped>
.chapters { display: grid; gap: 6px; width: min(330px, calc(100vw - 40px)); max-height: min(400px, 60vh); margin: 0; padding: 10px; overflow-y: auto; list-style: none; background: #fffaf0; border: 3px solid var(--ink); border-radius: 20px 17px 21px 16px; box-shadow: 0 6px 0 var(--ink), 0 16px 26px #2b1f1840 }
button { display: flex; align-items: baseline; gap: 10px; width: 100%; padding: 8px 14px; font-size: 17px; text-align: left; border-radius: 13px 11px 14px 10px }
button:hover { background: #f3ead1 }
[aria-current] { background: var(--yellow) }
[aria-current]:hover { background: var(--yellow) }
span { color: var(--soft) }
b { flex: 1; min-width: 0; font-size: 19px; font-weight: 900 }
small { font-size: 15px; white-space: nowrap }
:focus-visible { outline-color: var(--blue); outline-offset: -2px }
</style>
