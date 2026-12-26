<template>
  <button v-if="canSpeak" type="button" class="speak" :aria-label="`朗读：${text}`" @click="speak(text)">
    <ToonIcon name="sound" :size="22" />
  </button>
</template>

<script setup lang="ts">
import { onBeforeUnmount } from 'vue'
import { canSpeak, speak, stopSpeaking } from '../utils/speech'
import ToonIcon from '../world/ToonIcon.vue'

defineProps<{ text: string }>()

onBeforeUnmount(stopSpeaking)
</script>

<style scoped>
.speak { display: inline-grid; place-items: center; width: 40px; height: 40px; margin-left: 8px; vertical-align: middle; background: var(--yellow); border: 3px solid var(--ink); border-radius: 14px 12px 15px 11px; box-shadow: 0 3px 0 var(--ink) }
.speak:active { transform: translateY(3px); box-shadow: none }
</style>
