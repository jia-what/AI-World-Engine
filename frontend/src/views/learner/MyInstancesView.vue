<template>
  <div class="page-card">
    <h1 class="page-title">我的学习</h1>
    <p class="page-desc">查看练习进度，或继续上次的情景对话。</p>

    <section class="overview" aria-labelledby="overview-title" :aria-busy="statisticsLoading">
      <h2 id="overview-title">学习统计</h2>
      <el-skeleton v-if="statisticsLoading" :rows="2" animated />
      <dl v-else-if="statistics" class="statistics">
        <div v-for="metric in metrics" :key="metric.field" class="metric">
          <dt>{{ metric.label }}</dt>
          <dd>{{ statistics[metric.field].toLocaleString('zh-CN') }}</dd>
        </div>
      </dl>
      <div v-else class="load-error" role="alert">
        <span>学习统计加载失败。</span>
        <el-button text type="primary" @click="loadStatistics">重试</el-button>
      </div>
    </section>

    <section aria-labelledby="history-title" :aria-busy="loading">
      <div class="toolbar">
        <h2 id="history-title">情景练习记录</h2>
        <el-button type="primary" @click="$router.push('/scenarios')">去选情景</el-button>
      </div>
      <el-radio-group
        v-model="statusFilter"
        class="status-filter"
        size="small"
        aria-label="按练习状态筛选"
        @change="loadPage(1)"
      >
        <el-radio-button value="">全部</el-radio-button>
        <el-radio-button value="active">进行中</el-radio-button>
        <el-radio-button value="paused">已暂停</el-radio-button>
        <el-radio-button value="completed">已完成</el-radio-button>
        <el-radio-button value="abandoned">已放弃</el-radio-button>
      </el-radio-group>

      <el-skeleton v-if="loading" :rows="4" animated />
      <div v-else-if="historyError" class="load-error" role="alert">
        <span>练习记录加载失败。</span>
        <el-button text type="primary" @click="loadPage(page)">重试</el-button>
      </div>
      <el-empty v-else-if="!items.length" description="暂无符合条件的练习记录" />
      <div v-else class="instance-list">
        <article v-for="item in items" :key="item.instanceId" class="instance-item">
          <div>
            <h3>{{ item.scenarioTitle || '情景' }}</h3>
            <p><el-tag size="small" type="info">{{ statusLabels[item.lifecycleStatus] || '未知状态' }}</el-tag></p>
            <p class="meta">最近互动：{{ formatTime(item.lastInteractedAt || item.startedAt) }}</p>
            <p v-if="item.completedAt" class="meta">完成时间：{{ formatTime(item.completedAt) }}</p>
          </div>
          <el-button type="primary" @click="$router.push(`/instances/${item.instanceId}`)">
            {{ item.lifecycleStatus === 'active' || item.lifecycleStatus === 'paused' ? '继续' : '查看' }}
          </el-button>
        </article>
      </div>

      <nav v-if="page > 1 || hasMore" class="pagination" aria-label="练习记录分页">
        <el-button :disabled="page <= 1 || loading" @click="loadPage(page - 1)">上一页</el-button>
        <span aria-live="polite">第 {{ page }} 页</span>
        <el-button :disabled="!hasMore || loading" @click="loadPage(page + 1)">下一页</el-button>
      </nav>
    </section>
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { getLearningStatistics, listInstances, type LearningInstance, type LearningStatistics } from '../../api/learning'

const metrics = [
  { field: 'totalInstances', label: '情景练习' },
  { field: 'completedInstances', label: '已完成情景' },
  { field: 'correctionCount', label: '句子纠错' },
] as const

const statusLabels: Record<string, string> = {
  active: '进行中',
  paused: '已暂停',
  completed: '已完成',
  abandoned: '已放弃',
}

const timeFormatter = new Intl.DateTimeFormat('zh-CN', { dateStyle: 'medium', timeStyle: 'short' })
const statistics = ref<LearningStatistics | null>(null)
const statisticsLoading = ref(true)
const loading = ref(true)
const historyError = ref(false)
const statusFilter = ref('')
const items = ref<LearningInstance[]>([])
const page = ref(1)
const hasMore = ref(false)
let historyRequest = 0

onMounted(() => {
  void loadStatistics()
  void loadPage(1)
})

async function loadStatistics() {
  statisticsLoading.value = true
  try {
    statistics.value = (await getLearningStatistics()).data
  } catch {
    statistics.value = null
  } finally {
    statisticsLoading.value = false
  }
}

async function loadPage(targetPage: number) {
  const request = ++historyRequest
  page.value = targetPage
  loading.value = true
  historyError.value = false
  try {
    const { data } = await listInstances(statusFilter.value || undefined, targetPage)
    if (request !== historyRequest) return
    items.value = data.items
    hasMore.value = data.hasMore
  } catch {
    if (request === historyRequest) {
      historyError.value = true
      hasMore.value = false
    }
  } finally {
    if (request === historyRequest) loading.value = false
  }
}

function formatTime(value?: string) {
  if (!value) return '—'
  const date = new Date(value)
  return Number.isNaN(date.getTime()) ? value : timeFormatter.format(date)
}
</script>

<style scoped>
h2 {
  margin: 0;
  color: #17365d;
  font-size: 18px;
}

.overview {
  margin-bottom: 24px;
  padding-bottom: 20px;
  border-bottom: 1px solid #e2e8f0;
}

.statistics {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 12px;
  margin: 12px 0 0;
}

.metric {
  padding: 12px 14px;
  border: 1px solid #dbe6f0;
  border-radius: 8px;
  background: #f6f9fc;
}

.metric dt {
  color: #486078;
  font-size: 14px;
}

.metric dd {
  margin: 2px 0 0;
  color: #17365d;
  font-size: clamp(22px, 4vw, 32px);
  font-weight: 650;
  font-variant-numeric: tabular-nums;
  overflow-wrap: anywhere;
}

.toolbar,
.pagination {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 12px;
}

.toolbar {
  justify-content: space-between;
  margin-bottom: 12px;
}

.status-filter {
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
  color: #52667e;
}

.meta,
.pagination {
  font-size: 13px;
}

.pagination {
  justify-content: center;
  margin-top: 20px;
}

.load-error {
  color: #a82020;
}

@media (max-width: 480px) {
  .metric {
    padding: 8px;
  }
}
</style>
