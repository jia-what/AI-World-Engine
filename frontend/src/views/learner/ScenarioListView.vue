<template>
  <div class="page-card">
    <h1 class="page-title">学习情景</h1>
    <p class="page-desc">选择一个英语情景开始角色扮演练习。V1 预置 Hotel Check-in 与 Restaurant Ordering。</p>

    <el-skeleton v-if="loading" :rows="4" animated />
    <el-empty v-else-if="!items.length" description="暂无已发布情景（请先导入种子数据）" />
    <div v-else class="scenario-list">
      <div v-for="item in items" :key="item.scenarioId" class="scenario-item">
        <div>
          <h3>{{ item.title }}</h3>
          <p>{{ item.summary }}</p>
          <div class="meta">
            <el-tag size="small">{{ item.difficulty }}</el-tag>
            <el-tag size="small" type="info">{{ item.topic }}</el-tag>
          </div>
        </div>
        <el-button type="primary" @click="$router.push(`/scenarios/${item.scenarioId}`)">
          查看
        </el-button>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { listScenarios, type ScenarioItem } from '../../api/learning'

const loading = ref(true)
const items = ref<ScenarioItem[]>([])

onMounted(async () => {
  try {
    const res = await listScenarios()
    items.value = res.data?.items || []
  } catch (e) {
    ElMessage.error(e instanceof Error ? e.message : '加载失败')
  } finally {
    loading.value = false
  }
})
</script>

<style scoped>
.scenario-list {
  display: grid;
  gap: 16px;
}
.scenario-item {
  display: flex;
  justify-content: space-between;
  gap: 16px;
  padding: 16px;
  border: 1px solid #e2e8f0;
  border-radius: 10px;
}
.scenario-item h3 {
  margin: 0 0 8px;
}
.scenario-item p {
  margin: 0 0 10px;
  color: #64748b;
}
.meta {
  display: flex;
  gap: 8px;
}
</style>
