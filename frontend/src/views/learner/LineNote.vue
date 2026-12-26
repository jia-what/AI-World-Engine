<template>
  <button v-if="!note" type="button" class="toon-link" :disabled="disabled" @click="emit('ask')">{{ busy ? '正在点评…' : '点评这句' }}</button>
  <div v-else class="note">
    <template v-if="note.changed">
      <MistakeTag :type="note.errorType" /><b lang="en">{{ note.correctedText }}</b>
      <button v-if="canSpeak" type="button" class="toon-link" :aria-label="`朗读：${note.correctedText}`" @click="speak(note.correctedText)">朗读</button>
      <span v-if="note.inReview" class="kept">已加入<RouterLink to="/review/sentences">句子复习</RouterLink></span>
      <button v-else type="button" class="toon-link" @click="emit('keep')">加入复习</button>
    </template>
    <b v-else>{{ note.source === 'mock' ? '没有检查出问题' : '这句话不需要修改' }}</b>
    <p>{{ note.explanation }}<small v-if="note.source === 'mock'">模拟结果</small></p>
  </div>
</template>

<script setup lang="ts">
import type { LineComment } from '../../api/coach'
import { canSpeak, speak } from '../../utils/speech'
import MistakeTag from '../../world/MistakeTag.vue'

/** The coach's remark on one thing the learner said, or the button that asks for it. */
defineProps<{ note?: LineComment; busy: boolean; disabled: boolean }>()
const emit = defineEmits<{ ask: []; keep: [] }>()
</script>

<style scoped>
.note { flex: 1 1 100%; display: flex; flex-wrap: wrap; align-items: center; gap: 4px 12px; padding: 8px 14px; background: #e9f0cf; border-radius: 14px }
.note b { font-size: 17px; overflow-wrap: anywhere }
.note p { flex: 1 1 100%; margin: 0; font-size: 15px; font-weight: 600 }
.note small { margin-left: 8px; padding: 0 7px; font-size: 13px; color: var(--soft); border: 1.5px solid currentColor; border-radius: 8px }
.kept { font-size: 15px; color: #41682a }
.kept a { text-decoration: underline; text-underline-offset: 3px }
</style>
