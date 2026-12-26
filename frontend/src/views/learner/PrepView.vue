<template>
  <div class="prep">
    <PrepBook :scenario-id="scenarioId" :level="level" :start-text="before ? `先过「${before}」` : starting ? '正在打开…' : `开始练习 ${level}`" :start-disabled="starting || Boolean(before)" back-text="返回情景"
      @close="router.push(`/scenarios/${scenarioId}`)" @start="start" />
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { createInstance } from '../../api/learning'
import { levelBefore, studyMap } from '../../api/study'
import { DIFFICULTIES, usualDifficulty } from '../../world/difficulty'
import PrepBook from './PrepBook.vue'

/** The same book as on the map, for learners who come from the list of scenarios. */
const route = useRoute()
const router = useRouter()
const scenarioId = Number(route.params.scenarioId)
const starting = ref(false)
/** A locked level can be prepared, but not practised. */
const before = ref<string>()
/** Chosen on the postcard. */
const level = DIFFICULTIES.find((item) => item === route.query.level) ?? usualDifficulty('A2')

// The server checks it again, so nothing is lost when the map cannot be loaded.
onMounted(() => studyMap().then((chapters) => { before.value = levelBefore(chapters, scenarioId) }, () => {}))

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
