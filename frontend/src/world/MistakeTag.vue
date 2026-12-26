<template>
  <span v-if="type && type in MISTAKES" class="tag">{{ MISTAKES[type] }}</span>
</template>

<script setup lang="ts">
import { MISTAKES } from './skills'

/** What kind of mistake a corrected sentence is about. Sentences from before there were kinds show nothing. */
defineProps<{ type?: string | null }>()
</script>

<style scoped>
.tag { flex: none; display: inline-block; padding: 1px 10px 2px; font-size: 15px; font-weight: 900; line-height: 1.4; white-space: nowrap; color: #7c2414; background: #fbd9c6; border: 2px solid #2b1f18; border-radius: 10px 8px 11px 7px }
</style>
