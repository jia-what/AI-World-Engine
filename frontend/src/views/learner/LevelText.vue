<template>
  <p v-if="kind === 'cloze'" class="cloze" lang="en">
    <template v-for="(piece, i) in body.split(/\[(\d)\]/)" :key="i">
      <template v-if="i % 2 === 0">{{ piece }}</template>
      <button v-else-if="now !== undefined" type="button" class="gap" :class="{ now: now === +piece - 1, filled: words[+piece - 1] }"
        :aria-label="`第 ${piece} 空，${words[+piece - 1] ?? '未填'}`" :aria-current="now === +piece - 1 || undefined" @click="$emit('pick', +piece - 1)">{{ words[+piece - 1] ?? piece }}</button>
      <strong v-else>{{ words[+piece - 1] ?? `（${piece}）` }}</strong>
    </template>
  </p>
  <p v-else-if="kind === 'notice'" class="note" lang="en">{{ body }}</p>
  <dl v-else lang="en">
    <div v-for="(line, i) in body.split('\n')" :key="i">
      <dt>{{ line.startsWith('W') ? 'Woman' : 'Man' }}</dt>
      <dd>{{ line.slice(3) }}</dd>
    </div>
  </dl>
</template>

<script setup lang="ts">
import type { LevelKind } from '../../api/levelTest'

/** A text of the level test: with gaps, as a note, or the script of a dialogue. */
withDefaults(defineProps<{
  kind: LevelKind
  body: string
  /** What stands in the gaps; empty ones show their number. */
  words?: (string | undefined)[]
  /** The gap being filled. Without it the text is only shown. */
  now?: number
}>(), { words: () => [], now: undefined })
defineEmits<{ pick: [gap: number] }>()
</script>

<style scoped>
.cloze, .note { margin: 0; font-size: 18px; line-height: 1.75; font-weight: 600 }
.cloze strong { text-decoration: underline 2px var(--on); text-underline-offset: 4px }
.gap { min-width: 46px; padding: 0 9px; line-height: 1.45; font-weight: 900; color: var(--soft); background: #fffaf0; border: 2.5px dashed #a08a68; border-radius: 10px 8px 11px 7px }
.gap.filled { color: var(--ink); border-style: solid; border-color: var(--on) }
.gap.now { color: var(--ink); background: var(--yellow); border: 2.5px solid var(--ink) }
/* A letter that came by air mail. */
.note { padding: 20px 20px 14px; white-space: pre-line; line-height: 1.5; border: 2.5px solid var(--ink); border-radius: 6px;
  background: repeating-linear-gradient(115deg, var(--red) 0 13px, #fffaf0 13px 23px, var(--blue) 23px 36px, #fffaf0 36px 46px) 0 0 / 100% 9px no-repeat #fffaf0; box-shadow: 0 4px 0 #2b1f1833 }
dl { margin: 0; font-size: 16px }
dl div { display: grid; grid-template-columns: 68px 1fr }
dt { color: var(--soft) }
dd { margin: 0 }
@media (min-width: 901px) {
  .cloze, .note { font-size: calc(21 * var(--u)) }
  .cloze { line-height: 1.68 }
  dl { font-size: calc(18 * var(--u)) }
  dl div { grid-template-columns: calc(80 * var(--u)) 1fr }
}
@media (max-width: 900px) {
  .cloze { font-size: 16.5px; line-height: 1.6 }
  .note { padding: 17px 14px 9px; font-size: 16.5px }
  .gap { padding: 0 6px; min-width: 38px; line-height: 1.35 }
}
</style>
