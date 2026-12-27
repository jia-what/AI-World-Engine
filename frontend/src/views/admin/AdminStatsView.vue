<template>
  <section>
    <AdminHead title="数据统计" note="先看需要留意的事，再点一项数字看每天的变化。" scene="room-study" :focus="34">
      <div class="range" role="group" aria-label="统计时间">
        <button v-for="n in [7, 30]" :key="n" type="button" :aria-pressed="days === n" @click="days = n">近 {{ n }} 天</button>
      </div>
    </AdminHead>
    <div v-if="error" class="problem" role="alert">{{ error }}<el-button @click="load">重新加载</el-button></div>

    <div v-if="report" :class="{ 'is-loading': loading }">
      <div class="figures" role="group" aria-label="选择要看的数据">
        <button v-for="item in figures" :key="item.kind" type="button" class="sheet figure" :aria-pressed="kind === item.kind" @click="kind = item.kind">
          <span class="label"><i :style="{ background: item.color }" />{{ item.title }}</span>
          <strong>{{ item.value }}<small>{{ item.unit }}</small></strong>
          <span v-for="line in item.lines" :key="line" class="detail">{{ line }}</span>
        </button>
      </div>

      <div class="middle">
        <div class="sheet panel">
          <DailyBars :title="`每天的${current.title}`" :unit="current.unit" :color="current.color"
            :points="report.days.map((day) => ({ date: day.date, value: day.counts[kind] }))" />
          <details>
            <summary>查看每日数据表</summary>
            <el-table :data="[...report.days].reverse()" size="small" max-height="320">
              <el-table-column label="日期" prop="date" />
              <el-table-column v-for="item in figures" :key="item.kind" :label="item.title" :prop="`counts.${item.kind}`" />
            </el-table>
          </details>
        </div>
        <div class="sheet panel notices">
          <h2><ToonIcon name="bell" />需要留意</h2>
          <ul v-if="notices.length">
            <li v-for="notice in notices" :key="notice.text"><span>{{ notice.text }}</span><RouterLink v-if="notice.to" class="toon-link" :to="notice.to">去看看</RouterLink></li>
          </ul>
          <p v-else><ToonIcon name="check" :weight="3.5" />目前没有要处理的事</p>
        </div>
      </div>

      <div v-if="kind === 'aiCalls' && report.aiKinds.length" class="sheet panel uses">
        <h2>AI 都用在了哪里<small>近 {{ days }} 天</small></h2>
        <ul class="scenarios">
          <li v-for="row in report.aiKinds" :key="row.kind">
            <strong>{{ USES[row.kind] }}</strong>
            <div class="progress"><span class="bar" aria-hidden="true"><i :style="{ flex: `0 0 ${row.total / report.aiCalls.total * 100}%`, background: '#a8412c' }" /></span></div>
            <p><b>{{ row.total }}</b>次</p>
            <p><b>{{ row.failed }}</b>失败</p>
            <p><b>{{ row.averageLatencyMs === null ? '—' : seconds(row.averageLatencyMs) }}</b>平均等待</p>
            <p><b>{{ row.tokens ? row.tokens.toLocaleString('zh-CN') : '—' }}</b>用量 token</p>
          </li>
        </ul>
      </div>

      <div class="sheet panel">
        <h2>各个情景练得怎么样<small>全部时间，按练习次数排列{{ report.scenarios.length >= 20 ? '，前 20 个' : '' }}</small></h2>
        <p v-if="!report.scenarios.length" class="empty">还没有练习记录。</p>
        <template v-else>
          <ul class="legend"><li v-for="part in PARTS" :key="part.key"><i :style="{ background: part.color }" />{{ part.name }}</li></ul>
          <ul class="scenarios">
            <li v-for="row in shown" :key="row.scenarioId" :data-level="row.difficulty">
              <img :src="picture(`p-${placeKey(row.place)}`)" alt="" loading="lazy" />
              <div class="name"><strong>{{ row.title }}</strong><span class="level">{{ row.difficulty }}</span></div>
              <div class="progress">
                <span class="bar" aria-hidden="true"><i v-for="part in PARTS.filter((p) => amount(row, p.key))" :key="part.key" :style="{ flexGrow: amount(row, part.key), background: part.color }" /></span>
                <span>{{ PARTS.filter((p) => amount(row, p.key)).map((p) => `${p.name} ${amount(row, p.key)}`).join('，') }}</span>
              </div>
              <p><b>{{ percent(row.completed, row.started) }}</b>完成率</p>
              <p><b>{{ (row.turns / row.started).toFixed(1) }}</b>平均轮数</p>
              <p><b>{{ (row.hints / row.started).toFixed(1) }}</b>平均提示</p>
            </li>
          </ul>
          <el-button v-if="report.scenarios.length > SHORT" class="more" @click="all = !all">{{ all ? '收起' : `显示全部 ${report.scenarios.length} 个` }}</el-button>
        </template>
      </div>
      <p class="note">人数和练习只算学习者，不算管理员自己的试用；AI 调用包括管理员的，因为同样有费用。活跃指当天有对话、复习或纠错。演示模式下 AI 调用只有对话，因为提示、纠错和小结都用固定内容。</p>
    </div>
  </section>
</template>

<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { getSiteReport, percent, type ScenarioStats, type SiteReport } from '../../api/analytics'
import DailyBars from '../../components/DailyBars.vue'
import { picture } from '../../world/pictures'
import { placeKey } from '../../world/places'
import ToonIcon from '../../world/ToonIcon.vue'
import AdminHead from './AdminHead.vue'

const SHORT = 6
const PARTS = [
  { key: 'completed', name: '完成', color: '#2f74a8' },
  { key: 'abandoned', name: '放弃', color: '#e0912f' },
  { key: 'open', name: '没练完', color: '#cbbd9b' },
] as const
const USES = { turn: '情景对话', feedback: '学习小结', hint: '提示', correction: '句子纠错', draft: '起草情景', own: '自建情景', review: '复习判断' }
const days = ref(30)
const kind = ref<keyof SiteReport['days'][number]['counts']>('activeUsers')
const report = ref<SiteReport | null>(null)
const loading = ref(false)
const error = ref('')
const all = ref(false)
const shown = computed(() => report.value?.scenarios.slice(0, all.value ? undefined : SHORT) ?? [])

const amount = (row: ScenarioStats, part: (typeof PARTS)[number]['key']) =>
  part === 'open' ? row.started - row.completed - row.abandoned : row[part]
const seconds = (ms: number) => (ms < 1000 ? `${Math.round(ms)} 毫秒` : `${(ms / 1000).toFixed(1)} 秒`)

const figures = computed(() => {
  const { totals, aiCalls, days: list } = report.value!
  return [
    {
      kind: 'activeUsers', title: '活跃用户', unit: '人', color: '#2f74a8', value: totals.activeUsers,
      lines: [`共 ${totals.users} 个学习者，新增 ${totals.newUsers} 个`, totals.disabledUsers ? `停用 ${totals.disabledUsers} 个` : '没有停用的账号'],
    },
    {
      kind: 'started', title: '新开始的练习', unit: '次', color: '#e0912f', value: list.reduce((sum, day) => sum + day.counts.started, 0),
      lines: [`一共练过 ${totals.practices} 次，完成 ${percent(totals.completedPractices, totals.practices)}`, `可练的情景 ${totals.publishedScenarios} 个`],
    },
    {
      kind: 'aiCalls', title: 'AI 调用', unit: '次', color: '#a8412c', value: aiCalls.total,
      lines: aiCalls.total
        ? [`失败 ${aiCalls.failed} 次（${percent(aiCalls.failed, aiCalls.total)}）`, aiCalls.averageLatencyMs === null ? '没有耗时记录' : `平均等 ${seconds(aiCalls.averageLatencyMs)}`]
        : ['这段时间没有调用'],
    },
  ] as const
})
const current = computed(() => figures.value.find((item) => item.kind === kind.value)!)

/** Only what an administrator can act on. */
const notices = computed(() => {
  const { totals, aiCalls, scenarios } = report.value!
  const result: { text: string; to?: { path: string; query: Record<string, string> } }[] = []
  if (aiCalls.failed / aiCalls.total >= 0.05) {
    result.push({ text: `AI 调用有 ${percent(aiCalls.failed, aiCalls.total)} 失败，请检查模型服务。` })
  }
  if (totals.draftScenarios) {
    result.push({ text: `${totals.draftScenarios} 个情景还是草稿，学习者看不到。`, to: { path: '/admin/scenarios', query: { status: 'draft' } } })
  }
  for (const row of scenarios.filter((s) => s.started >= 5 && s.completed / s.started < 0.4).slice(0, 3)) {
    result.push({ text: `「${row.title}」开始了 ${row.started} 次，只完成 ${row.completed} 次，可能太难。`, to: { path: '/admin/scenarios', query: { keyword: row.title } } })
  }
  return result
})
let latest = 0

async function load() {
  const request = ++latest
  loading.value = true
  error.value = ''
  try {
    const result = await getSiteReport(days.value)
    if (request === latest) report.value = result
  } catch (failure) {
    if (request === latest) error.value = failure instanceof Error ? failure.message : '数据加载失败'
  } finally {
    if (request === latest) loading.value = false
  }
}

watch(days, load, { immediate: true })
</script>

<style scoped>
.range { display: flex; padding: 5px; background: #fffaf0; border: 3px solid var(--ink); border-radius: 18px 16px 19px 15px; box-shadow: 0 5px 0 var(--ink) }
.range button { height: 40px; padding: 0 17px; font-size: 17px; font-weight: 900; border-radius: 12px }
.range button:hover { background: #f6e9c4 }
.range [aria-pressed='true'], .range [aria-pressed='true']:hover { color: #fff7e2; background: var(--ink) }
.figures { display: grid; grid-template-columns: repeat(3, minmax(0, 1fr)); gap: 18px; margin-bottom: 20px }
.figure { display: flex; flex-direction: column; align-items: flex-start; padding: 14px 20px 16px; text-align: left; transition: transform 0.15s }
.figure:hover { background: #fff5dc }
.figure[aria-pressed='true'] { background: #f9e3a0 }
.label { display: flex; align-items: center; gap: 9px; font-size: 18px; font-weight: 900 }
.label i, .legend i { width: 15px; height: 15px; border-radius: 4px }
.figure strong { font-size: 44px; font-weight: 900; line-height: 1.2 }
.figure small { margin-left: 6px; font-size: 18px }
.detail { font-size: 16px; line-height: 1.5; color: #574636 }
.middle { display: grid; grid-template-columns: minmax(0, 2fr) minmax(280px, 1fr); gap: 18px; margin-bottom: 20px }
.panel { padding: 16px 20px 18px }
h2 { display: flex; flex-wrap: wrap; align-items: baseline; gap: 2px 14px; margin: 0; font-size: 21px; font-weight: 900 }
h2 small { font-size: 16px; font-weight: 700; color: var(--soft) }
details { margin-top: 8px; font-size: 16px }
summary { width: fit-content; color: #1f5075; cursor: pointer }
.notices h2 { align-items: center; gap: 9px }
.notices ul { margin: 10px 0 0; padding: 0; list-style: none }
.notices li { display: flex; align-items: center; justify-content: space-between; gap: 12px; padding: 11px 0; font-size: 17px }
.notices li + li { border-top: 2px solid #e2d5b4 }
.notices p { display: flex; align-items: center; gap: 9px; margin: 18px 0; font-size: 17px; color: #345c20 }
.empty { margin: 14px 0 4px; font-size: 17px }
.legend { display: flex; flex-wrap: wrap; gap: 4px 20px; margin: 8px 0 4px; padding: 0; font-size: 16px; list-style: none }
.legend li { display: flex; align-items: center; gap: 7px }
.scenarios { margin: 0; padding: 0; list-style: none }
.scenarios li { display: grid; grid-template-columns: 62px minmax(150px, 1fr) minmax(200px, 2fr) repeat(3, 84px); align-items: center; gap: 0 18px; padding: 8px 0 }
.scenarios li + li { border-top: 2px solid #e2d5b4 }
.scenarios img { width: 62px; height: 62px; object-fit: contain }
.uses { margin-bottom: 20px }
.uses li { grid-template-columns: 110px minmax(120px, 1fr) repeat(2, 70px) 110px 120px }
.uses strong { font-size: 18px; font-weight: 900 }
.uses .bar { margin: 0; background: #ece0c2 }
.name { display: flex; align-items: center; gap: 10px; min-width: 0 }
.name strong { font-size: 18px; font-weight: 900; line-height: 1.3 }
.progress { font-size: 15px; color: var(--soft) }
.bar { display: flex; gap: 2px; height: 16px; margin-bottom: 3px; overflow: hidden; border-radius: 5px }
.bar i { flex: 1 1 0; min-width: 4px }
.scenarios p { margin: 0; font-size: 15px; line-height: 1.3; text-align: center; color: var(--soft) }
.scenarios p b { display: block; font-size: 20px; font-weight: 900; color: var(--ink) }
.more { margin-top: 12px }
.note { margin: 16px 4px 0; font-size: 15px; color: #40352a }

@media (max-width: 1000px) {
  .middle { grid-template-columns: 1fr }
}
@media (max-width: 760px) {
  .range button { height: 36px; padding: 0 13px; font-size: 16px }
  .figures { grid-template-columns: 1fr; gap: 12px; margin-bottom: 15px }
  .figure { display: grid; grid-template-columns: 1fr auto; padding: 11px 16px 12px }
  .figure strong { grid-row: 1; grid-column: 2; font-size: 31px }
  .detail { grid-column: 1 / -1; font-size: 15px }
  .middle { gap: 14px; margin-bottom: 15px }
  .panel { padding: 13px 15px 15px }
  .scenarios li { grid-template-columns: 54px repeat(3, 1fr); gap: 6px 10px; padding: 11px 0 }
  .scenarios img { width: 54px; height: 54px }
  .name { grid-column: 2 / -1 }
  .progress { grid-column: 1 / -1 }
  .scenarios p:first-of-type { grid-column: 1 / 3 }
  .uses li { grid-template-columns: repeat(4, 1fr) }
  .uses strong { grid-column: 1 / -1 }
  .uses .scenarios p:first-of-type { grid-column: auto }
}
</style>
