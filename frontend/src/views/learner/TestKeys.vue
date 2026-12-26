<template>
  <div class="keys">
    <template v-if="unfinished && asking">
      <p role="alert">放弃后，这次已经答的题会清掉{{ level ? `，上次的结果 ${level} 会保留` : '' }}。</p>
      <button type="button" class="toon-key" :disabled="busy" @click="asking = false">不放弃</button>
      <button type="button" class="toon-key sure" :disabled="busy" @click="$emit('quit')">确定放弃</button>
    </template>
    <template v-else>
      <button type="button" class="toon-key" :class="{ 'is-go': !level, alone: !unfinished }" :disabled="busy" @click="$emit('start')">{{ unfinished ? '继续上次的测试' : level ? '重新测试' : '起飞' }}</button>
      <button v-if="unfinished" type="button" class="toon-key" :class="{ 'is-go quit': !level }" :disabled="busy" @click="asking = true">放弃测试</button>
    </template>
  </div>
</template>

<script setup lang="ts">
import { ref, watch } from 'vue'

/** Starts, resumes or gives up a level test. `level` is the result of an earlier one. */
const props = defineProps<{ unfinished: boolean; busy: boolean; level?: string }>()
defineEmits<{ start: []; quit: [] }>()
const asking = ref(false)
watch(() => props.unfinished, () => { asking.value = false })
</script>

<style scoped>
.keys { display: grid; grid-template-columns: 1fr 1fr; gap: 14px; margin-top: 18px }
.keys p, .alone { grid-column: 1 / -1 }
.keys p { margin: 0; font-size: max(17px, calc(18 * var(--u, 1px))); font-weight: 900 }
.sure { color: #fff8e6; background-color: var(--red) }
.quit.quit { color: var(--ink); text-shadow: none; background-color: #f6e3ae }
@media (max-width: 420px) { .keys { gap: 10px } .keys .toon-key { font-size: 16px; letter-spacing: 0 } }
</style>
