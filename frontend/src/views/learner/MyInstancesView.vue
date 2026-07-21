<template>
  <div class="page-card">
    <h1 class="page-title">我的学习</h1>
    <p class="page-desc">继续未完成的情景，或查看已完成记录。</p>

    <div class="toolbar">
      <el-radio-group v-model="statusFilter" size="small" @change="load">
        <el-radio-button value="">全部</el-radio-button>
        <el-radio-button value="active">进行中</el-radio-button>
        <el-radio-button value="paused">已暂停</el-radio-button>
        <el-radio-button value="completed">已完成</el-radio-button>
      </el-radio-group>
      <el-button type="primary" @click="$router.push('/scenarios')">去选情景</el-button>
    </div>

    <el-skeleton v-if="loading" :rows="4" animated />
    <el-empty v-else-if="!items.length" description="暂无学习实例" />
    <div v-else class="instance-list">
      <div v-for="item in items" :key="item.instanceId" class="instance-item">
        <div>
          <h3>{{ item.scenarioTitle || '情景' }}</h3>
          <p>
            实例 #{{ item.instanceId }} ·
            <el-tag size="small">{{ item.lifecycleStatus }}</el-tag>
          </p>
          <p class="meta">最近互动：{{ formatTime(item.lastInteractedAt || item.startedAt) }}</p>
        </div>
        <el-button type="primary" @click="$router.push(`/instances/${item.instanceId}`)">
          {{ item.lifecycleStatus === 'completed' ? '查看' : '继续' }}
        </el-button>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { listInstances } from '../../api/learning'

const loading = ref(true)
const statusFilter = ref('')
const items = ref<
  {
    instanceId: number
    scenarioTitle?: string
    lifecycleStatus?: string
    lastInteractedAt?: string
    startedAt?: string
  }[]
>([])

onMounted(() => load())

async function load() {
  loading.value = true
  try {
    const res = await listInstances(statusFilter.value || undefined)
    items.value = res.data?.items || []
  } catch (e) {
    ElMessage.error(e instanceof Error ? e.message : '加载失败')
  } finally {
    loading.value = false
  }
}

function formatTime(value?: string) {
  if (!value) return '—'
  try {
    return new Date(value).toLocaleString()
  } catch {
    return value
  }
}
</script>

<style scoped>
.toolbar {
  display: flex;
  flex-wrap: wrap;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 16px;
}
.instance-list {
  display: grid;
  gap: 12px;
}
.instance-item {
  display: flex;
  justify-content: space-between;
  gap: 16px;
  padding: 14px 16px;
  border: 1px solid #e2e8f0;
  border-radius: 10px;
}
.instance-item h3 {
  margin: 0 0 6px;
}
.instance-item p {
  margin: 0 0 4px;
  color: #64748b;
}
.meta {
  font-size: 13px;
}
</style>
