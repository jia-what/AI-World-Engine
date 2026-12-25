<template>
  <el-button v-if="canSpeak" link type="primary" size="small" :aria-label="`朗读：${text}`" @click="speak(text)">
    朗读
  </el-button>
</template>

<script setup lang="ts">
import { onBeforeUnmount } from 'vue'
import { canSpeak, speak, stopSpeaking } from '../utils/speech'

defineProps<{ text: string }>()

onBeforeUnmount(stopSpeaking)
</script>
