<template>
  <div class="levels">
    <div v-for="row in rows" :key="row.name" class="row" role="group" :aria-label="row.name">
      <p><b>{{ row.name }}</b><small>{{ row.about }}</small></p>
      <div class="steps">
        <button v-for="(word, level) in LOUDNESS" :key="word" type="button" data-sound="none" :aria-pressed="row.level.value === level" @click="set(row, level)">{{ word }}</button>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import type { Ref } from 'vue'
import { effectLevel, LOUDNESS, musicLevel } from '../sound/desk'
import { play } from '../sound/effects'

/** How loud the effects and the music are. In a conversation there is no music to set. */
const props = defineProps<{ effectsOnly?: boolean }>()

type Row = { name: string; about: string; level: Ref<number> }
const rows: Row[] = [
  { name: '音效', about: '按键、走路、答题的声音', level: effectLevel },
  { name: '音乐', about: '每座小岛一首，复习时换一首安静的', level: musicLevel },
].slice(0, props.effectsOnly ? 1 : 2)

function set(row: Row, level: number) {
  row.level.value = level
  // Heard at the new strength.
  play('task')
}
</script>

<style scoped>
.levels { display: grid; gap: 12px }
.row { display: flex; flex-wrap: wrap; align-items: center; justify-content: space-between; gap: 10px 16px; padding: 12px 16px; background: #fffdf6; border: 2.5px solid var(--ink); border-radius: 16px 14px 17px 13px }
p { flex: 1 1 150px; margin: 0; line-height: 1.4 }
b { font-size: 18px; font-weight: 900 }
small { display: block; font-size: 15px; font-weight: 600; color: var(--soft) }
.steps { display: flex; gap: 6px }
.steps button { width: 44px; height: 44px; font-size: 17px; font-weight: 900; color: var(--ink); background: #fffaf0; border: 2.5px solid var(--ink); border-radius: 13px 11px 14px 10px }
.steps button:hover { background: #f6e3ae }
.steps button[aria-pressed='true'] { color: #fff8e6; background: var(--blue) }
</style>
