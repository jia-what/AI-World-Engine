<template>
  <section class="page-card">
    <div class="range">
      <h1 class="page-title">学习分析</h1>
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

      <h2>最容易忘的内容</h2>
      <p v-if="!report.weakItems.length" class="note">复习时还没有选过「忘记了」。</p>
      <el-table v-else :data="report.weakItems" size="small">
        <el-table-column label="内容" min-width="160">
          <template #default="{ row }"><span lang="en">{{ row.text }}</span></template>
        </el-table-column>
        <el-table-column label="释义 / 原句" prop="detail" min-width="160" />
        <el-table-column label="忘记次数" prop="forgotten" width="90" />
        <el-table-column label="复习次数" prop="reviews" width="90" />
      </el-table>

      <h2>各情景练习情况</h2>
      <el-table :data="report.scenarios" size="small" empty-text="还没有练习记录">
        <el-table-column label="情景" prop="title" min-width="150" />
        <el-table-column label="难度" prop="difficulty" width="65" />
        <el-table-column label="练习" prop="started" width="65" />
        <el-table-column label="完成" prop="completed" width="65" />
        <el-table-column label="平均对话轮数" width="115">
          <template #default="{ row }">{{ (row.turns / row.started).toFixed(1) }}</template>
        </el-table-column>
        <el-table-column label="使用提示" prop="hints" width="85" />
      </el-table>
      <p class="note">累计数字和情景表包含全部历史；「已掌握」指预计三周内不会忘的内容。</p>
    </div>
  </section>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import DailyBars from '../../components/DailyBars.vue'
import { getLearnerReport, percent, type LearnerReport } from '../../api/analytics'

const charts = [
  { kind: 'turns', title: '情景对话', unit: '轮' },
  { kind: 'reviews', title: '复习', unit: '次' },
  { kind: 'corrections', title: '句子纠错与点评', unit: '句' },
] as const
const days = ref(30)
const report = ref<LearnerReport | null>(null)
const loading = ref(false)
const error = ref('')
const figures = computed(() => {
  if (!report.value) return []
  const { totals, reviews } = report.value
  return [
    ['完成练习', totals.completedPractices],
    ['完成过的情景', totals.completedScenarios],
    ['累计对话轮数', totals.turns],
    ['累计使用提示', totals.hints],
    ['生词', totals.words],
    ['已掌握 / 复习内容', `${totals.masteredCards} / ${totals.reviewCards}`],
    [`近 ${report.value.days.length} 天记住率`, percent(reviews.remembered, reviews.reviews)],
  ] as const
})
let latest = 0

async function load() {
  const request = ++latest
  loading.value = true
  error.value = ''
  try {
    const result = await getLearnerReport(days.value)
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
