<template>
  <!-- The browser's own dialog keeps the focus inside and closes with Esc. -->
  <dialog ref="box" class="toon toon-card" :aria-label="label" @cancel.prevent="emit('close')" @mousedown.self="emit('close')">
    <div class="inside">
      <slot />
      <button type="button" class="toon-round shut" aria-label="关闭" @click="emit('close')"><ToonIcon name="close" :size="22" :weight="3" /></button>
    </div>
  </dialog>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import ToonIcon from './ToonIcon.vue'

/** Shown for as long as it exists: use it with v-if. */
defineProps<{ label: string }>()
const emit = defineEmits<{ close: [] }>()
const box = ref<HTMLDialogElement>()
onMounted(() => box.value?.showModal())
</script>

<style scoped>
dialog { position: fixed; width: min(500px, calc(100vw - 28px)); max-height: calc(100dvh - 28px); margin: auto; padding: 0; overflow: auto; color: var(--ink); animation: come 0.35s cubic-bezier(0.2, 1.6, 0.4, 1) }
dialog::backdrop { background: #2b1f1899 }
.inside { padding: 28px 30px 32px }
.shut { position: absolute; right: 16px; top: 16px; width: 42px; height: 42px }
@keyframes come { from { opacity: 0; transform: translateY(40px) scale(0.92) } }
@media (max-width: 760px) { .inside { padding: 22px 20px 26px } }
@media (prefers-reduced-motion: reduce) { dialog { animation: none } }
</style>
