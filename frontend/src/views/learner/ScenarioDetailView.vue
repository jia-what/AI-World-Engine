<template>
  <div class="page-card">
    <el-button text type="primary" @click="$router.push('/scenarios')">← 返回列表</el-button>
    <el-skeleton v-if="loading" :rows="6" animated />
    <template v-else-if="detail">
      <h1 class="page-title">{{ detail.title }}</h1>
      <p class="page-desc">{{ detail.summary }}</p>
      <el-descriptions :column="1" border>
        <el-descriptions-item label="难度">{{ detail.difficulty }}</el-descriptions-item>
        <el-descriptions-item label="主题">{{ detail.topic }}</el-descriptions-item>
        <el-descriptions-item label="你的角色">{{ detail.learnerRole }}</el-descriptions-item>
        <el-descriptions-item label="AI 角色">{{ detail.aiRole }}</el-descriptions-item>
        <el-descriptions-item label="沟通目标">{{ detail.communicationGoal }}</el-descriptions-item>
        <el-descriptions-item label="背景">{{ detail.background }}</el-descriptions-item>
      </el-descriptions>
      <div class="actions">
        <el-button type="primary" :loading="creating" @click="startLearning">
          {{ auth.isAuthenticated ? '开始练习' : '登录后开始练习' }}
        </el-button>
      </div>
    </template>
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { createInstance, getScenario, type ScenarioDetail } from '../../api/learning'
import { useAuthStore } from '../../stores/auth'

const auth = useAuthStore()
const route = useRoute()
const router = useRouter()
const loading = ref(true)
const creating = ref(false)
const detail = ref<ScenarioDetail | null>(null)

onMounted(async () => {
  try {
    const res = await getScenario(String(route.params.scenarioId))
    detail.value = res.data
  } catch (e) {
    ElMessage.error(e instanceof Error ? e.message : '加载失败')
  } finally {
    loading.value = false
  }
})

async function startLearning() {
  if (!auth.isAuthenticated) {
    await router.push({ name: 'login', query: { redirect: route.fullPath } })
    return
  }
  creating.value = true
  try {
    const res = await createInstance(Number(route.params.scenarioId))
    const instanceId = res.data?.instanceId
    if (instanceId) {
      router.push(`/instances/${instanceId}`)
      return
    }
    ElMessage.warning(res.error?.message || '创建失败')
  } catch (e) {
    ElMessage.error(e instanceof Error ? e.message : '创建失败')
  } finally {
    creating.value = false
  }
}
</script>

<style scoped>
.actions {
  margin-top: 20px;
}
</style>
