<template>
  <section aria-labelledby="stats-title">
    <div class="range">
      <h2 id="stats-title">数据统计</h2>
      <el-radio-group v-model="days" size="small" aria-label="统计时间" @change="load">
        <el-radio-button :value="7">近 7 天</el-radio-button>
        <el-radio-button :value="30">近 30 天</el-radio-button>
      </el-radio-group>
    </div>
    <el-result v-if="error" icon="warning" title="数据加载失败" :sub-title="error">
      <template #extra><el-button @click="load">重新加载</el-button></template>
    </el-result>
    <el-skeleton v-else-if="!report" :rows="6" animated />
    <div v-else v-loading="loading">
      <dl class="figures">
        <div v-for="[label, value] in figures" :key="label"><dt>{{ label }}</dt><dd>{{ value }}</dd></div>
      </dl>
      <div class="charts">
        <DailyBars v-for="chart in charts" :key="chart.kind" :title="chart.title" :unit="chart.unit"
          :points="report.days.map((day) => ({ date: day.date, value: day.counts[chart.kind] }))" />
      </div>
      <details>
        <summary>查看每日数据表</summary>
        <el-table :data="[...report.days].reverse()" size="small" max-height="320">
          <el-table-column label="日期" prop="date" />
          <el-table-column v-for="chart in charts" :key="chart.kind" :label="chart.title" :prop="`counts.${chart.kind}`" />
        </el-table>
      </details>

      <h2>情景使用情况</h2>
      <el-table :data="report.scenarios" size="small" empty-text="还没有练习记录">
        <el-table-column label="情景" prop="title" min-width="150" />
        <el-table-column label="难度" prop="difficulty" width="65" />
        <el-table-column label="练习" prop="started" width="65" />
        <el-table-column label="完成率" width="80">
          <template #default="{ row }">{{ percent(row.completed, row.started) }}</template>
        </el-table-column>
        <el-table-column label="放弃" prop="abandoned" width="65" />
        <el-table-column label="平均轮数" width="90">
          <template #default="{ row }">{{ (row.turns / row.started).toFixed(1) }}</template>
        </el-table-column>
        <el-table-column label="平均提示" width="90">
          <template #default="{ row }">{{ (row.hints / row.started).toFixed(1) }}</template>
        </el-table-column>
      </el-table>
      <p class="note">活跃指当天有对话、复习或纠错。情景表按练习次数列出前 20 个，包含全部历史。AI 调用只统计情景对话。</p>
    </div>
  </section>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import DailyBars from '../../components/DailyBars.vue'
import { getSiteReport, percent, type SiteReport } from '../../api/analytics'

const charts = [
  { kind: 'activeUsers', title: '活跃用户', unit: '人次' },
  { kind: 'started', title: '新开始的练习', unit: '次' },
  { kind: 'aiCalls', title: '对话 AI 调用', unit: '次' },
] as const
const days = ref(30)
const report = ref<SiteReport | null>(null)
const loading = ref(false)
const error = ref('')
const figures = computed(() => {
  if (!report.value) return []
  const { totals, aiCalls } = report.value
  const period = `近 ${report.value.days.length} 天`
  return [
    ['用户总数', totals.users],
    ['停用账号', totals.disabledUsers],
    [`${period}新增用户`, totals.newUsers],
    [`${period}活跃用户`, totals.activeUsers],
    ['已发布情景', totals.publishedScenarios],
    ['练习完成率', percent(totals.completedPractices, totals.practices)],
    [`${period} AI 失败率`, percent(aiCalls.failed, aiCalls.total)],
    [`${period} AI 平均耗时`, aiCalls.averageLatencyMs === null ? '—' : `${Math.round(aiCalls.averageLatencyMs)} ms`],
  ] as const
})
let latest = 0

async function load() {
  const request = ++latest
  loading.value = true
  error.value = ''
  try {
    const result = await getSiteReport(days.value)
    if (request === latest) report.value = result
  } catch (e) {
    if (request === latest) error.value = e instanceof Error ? e.message : '请稍后重试'
  } finally {
    if (request === latest) loading.value = false
  }
}

onMounted(load)
</script>

<style scoped>
.range {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}
.figures {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(130px, 1fr));
  gap: 12px;
  margin: 16px 0 24px;
}
.figures div {
  padding: 12px;
  border: 1px solid #e2e8f0;
  border-radius: 8px;
}
.figures dt,
.note {
  color: #52667e;
  font-size: 13px;
}
.figures dd {
  margin: 4px 0 0;
  font-size: 24px;
  font-weight: 600;
}
.charts {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(240px, 1fr));
  gap: 24px;
}
h2 {
  margin: 28px 0 10px;
  font-size: 18px;
}
details {
  margin-top: 12px;
}
summary {
  cursor: pointer;
}
</style>
