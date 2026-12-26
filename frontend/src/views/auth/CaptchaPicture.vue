<template>
  <button type="button" class="picture" :disabled="loading" title="看不清？点一下换一张" @click="reload">
    <img v-if="image" :src="image" alt="图形验证码，点一下换一张" draggable="false" />
    <span v-else>{{ loading ? '…' : '点一下重试' }}</span>
  </button>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { getCaptcha } from '../../api/account'

/** Every answer uses the picture up, right or wrong, so the page asks for the next one with reload(). */
const id = ref('')
const image = ref('')
const loading = ref(false)

async function reload() {
  if (loading.value) return
  loading.value = true
  try {
    const next = await getCaptcha()
    id.value = next.id
    image.value = next.image
  } catch {
    id.value = ''
    image.value = ''
  } finally {
    loading.value = false
  }
}

onMounted(reload)
defineExpose({ id, reload })
</script>

<style scoped>
.picture { flex: none; display: grid; place-items: center; width: 138px; height: 48px; padding: 0; overflow: hidden; font-size: 15px; font-weight: 900; color: #1f5075; background: #fffaf0; border: 3px solid var(--ink); border-radius: 13px 15px 12px 16px }
.picture:hover:not(:disabled) { filter: brightness(0.96) }
.picture:focus-visible { outline: 3px solid var(--red); outline-offset: 1px }
img { display: block; width: 100%; height: 100%; object-fit: cover }
</style>
