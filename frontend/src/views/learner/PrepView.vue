<template>
  <div class="prep">
    <PrepBook :scenario-id="scenarioId" :level="level" :start-text="starting ? '正在打开…' : `开始练习 ${level}`" :start-disabled="starting" back-text="返回情景"
      @close="router.push(`/scenarios/${scenarioId}`)" @start="start" />
  </div>
</template>

<script setup lang="ts">
import { ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { createInstance } from '../../api/learning'
import { DIFFICULTIES, usualDifficulty } from '../../world/difficulty'
import PrepBook from './PrepBook.vue'

/** The same book as on the map, for learners who come from the list of scenarios. */
const route = useRoute()
const router = useRouter()
const scenarioId = Number(route.params.scenarioId)
const starting = ref(false)
/** Chosen on the postcard. */
const level = DIFFICULTIES.find((item) => item === route.query.level) ?? usualDifficulty('A2')

async function start() {
  if (starting.value) return
  starting.value = true
  try {
    const { data } = await createInstance(scenarioId, level)
    await router.push(`/instances/${data.instanceId}`)
  } catch (e) {
    ElMessage.error(e instanceof Error ? e.message : '开始练习失败，请重试')
  } finally {
    starting.value = false
  }
}
</script>

<style scoped>
.prep { position: relative; height: 100vh; height: 100dvh; min-height: 520px }
</style>
