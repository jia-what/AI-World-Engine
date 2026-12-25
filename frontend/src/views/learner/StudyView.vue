<template>
  <div class="study">
    <section class="paths">
      <h1 class="page-title">学习路线</h1>
      <p class="subtitle">按顺序完成情景对话，解锁下一关。</p>
      <el-skeleton v-if="loading" animated :rows="4" />
      <el-result v-else-if="error" icon="warning" title="路线加载失败" :sub-title="error">
        <template #extra><el-button @click="load">重新加载</el-button></template>
      </el-result>
      <el-empty v-else-if="!paths.length" description="暂无开放路线">
        <el-button @click="router.push('/scenarios')">自由练习</el-button>
      </el-empty>
      <article v-for="path in paths" :key="path.id" class="route">
        <header>
          <div class="row">
            <span class="level">{{ path.difficulty }}</span>
            <h2>{{ path.title }}</h2>
            <el-tag v-if="recommended.includes(path.id)" type="success" size="small">推荐</el-tag>
            <span class="count">{{ done(path) }} / {{ path.steps.length }} 关</span>
          </div>
          <progress :value="done(path)" :max="path.steps.length" aria-label="通关进度" />
        </header>
        <ol>
          <li v-for="step in path.steps" :key="step.scenarioId" :class="step.status">
            <span class="marker">{{ step.status === 'done' ? '✓' : step.number }}</span>
            <div>
              <strong>{{ step.title }}</strong>
              <p>{{ step.goal }}</p>
              <RouterLink v-if="step.hasPrep && step.status === 'ready'" class="prep-link"
                :to="{ path: `/scenarios/${step.scenarioId}/prep`, query: { path: path.id } }">先预习词汇和句型 →</RouterLink>
            </div>
            <el-button :type="step.status === 'done' ? 'success' : 'primary'" :plain="step.status === 'done'"
              :disabled="step.status === 'locked' || !!entering" :loading="entering === path.id + ':' + step.number"
              @click="enter(path, step)">{{ labels[step.status] }}</el-button>
          </li>
        </ol>
        <footer v-if="done(path) === path.steps.length">路线已完成！可以回看对话，或在情景列表中重新练习。</footer>
      </article>
      <RouterLink to="/scenarios">去情景列表自由练习 →</RouterLink>
    </section>
    <aside>
      <RouterLink v-if="level !== null" to="/level-test" class="review-link">
        <strong>{{ level ? `我的水平：${level}` : '水平测试' }}</strong>
        <span>{{ level ? '查看结果或重新测试 →' : '不确定从哪开始？测一测 →' }}</span>
      </RouterLink>
      <RouterLink v-if="dueCount !== null" to="/review" class="review-link">
        <strong>今日复习</strong>
        <span>{{ dueCount ? `还有 ${dueCount} 项，去复习 →` : '今天没有待复习内容' }}</span>
      </RouterLink>
      <CheckinCalendar />
    </aside>
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { studyPaths, enterStep, type Step, type StudyPath } from '../../api/study'
import { reviewToday } from '../../api/review'
import { getLevelOverview } from '../../api/levelTest'
import CheckinCalendar from './CheckinCalendar.vue'

const router = useRouter()
const labels = { ready: '开始练习', started: '继续练习', done: '回看对话', locked: '待解锁' }
const paths = ref<StudyPath[]>([])
const loading = ref(true)
const entering = ref('')
const error = ref('')
const dueCount = ref<number | null>(null)
const level = ref<string | null>(null)
const recommended = ref<string[]>([])
const done = (path: StudyPath) => path.steps.filter(s => s.status === 'done').length

async function load() {
  loading.value = true
  error.value = ''
  try {
    paths.value = await studyPaths()
  } catch (e) {
    error.value = e instanceof Error ? e.message : '请稍后重试'
  } finally {
    loading.value = false
  }
}

async function enter(path: StudyPath, step: Step) {
  entering.value = path.id + ':' + step.number
  try {
    const id = await enterStep(path.id, step.scenarioId)
    await router.push('/instances/' + id)
  } catch (e) {
    ElMessage.error(e instanceof Error ? e.message : '请稍后重试')
    await load()
  } finally {
    entering.value = ''
  }
}
onMounted(() => {
  void load()
  // The shortcuts are optional; the route page still works without them.
  getLevelOverview().then(({ latest }) => {
    level.value = latest?.level ?? ''
    recommended.value = latest?.paths.map((path) => path.id) ?? []
  }, () => {})
  reviewToday().then((today) => { dueCount.value = today.dueCount }, () => {})
})
</script>

<style scoped>
.study { display:grid; grid-template-columns:minmax(0,1fr) 310px; gap:24px; align-items:start; color:#17365d }
.review-link { display:grid; gap:4px; margin-bottom:18px; padding:16px 18px; border:1px solid #dee6ef; border-radius:16px; background:white }
.subtitle, li p { color:#60748b; font-size:14px; margin:6px 0 0; line-height:1.6 }
.prep-link { display:inline-block; margin-top:8px }
.subtitle { margin-bottom:20px }
.route { background:white; margin-bottom:18px; border-radius:16px; overflow:hidden; border:1px solid #dee6ef }
header { background:#17365d; color:white; padding:21px 24px }
.row { display:flex; gap:12px; align-items:center }
h2 { font-size:20px; margin:0; overflow-wrap:anywhere }
.level { background:#bdf1df; color:#115246; border-radius:6px; padding:3px 7px; font-weight:bold; font-size:14px }
.count { margin-left:auto; font-size:14px; white-space:nowrap }
progress { width:100%; height:7px; border:0; margin-top:18px; border-radius:6px; display:block; overflow:hidden }
progress::-webkit-progress-bar { background:#456181 }
progress::-webkit-progress-value { background:#78debd }
ol { margin:0; padding:8px 22px; list-style:none }
li { position:relative; display:grid; grid-template-columns:38px minmax(0,1fr) auto; gap:16px; align-items:center; padding:22px 0; overflow-wrap:anywhere }
li:not(:last-child)::before { content:''; position:absolute; left:18px; top:50%; height:100%; width:2px; background:#dce6ef }
.marker { display:grid; place-items:center; position:relative; width:38px; height:38px; border-radius:50%; background:#2665ac; color:white; font-weight:bold; box-shadow:0 0 0 5px white }
.done .marker { background:#147862 }
.locked .marker { color:#526881; background:#e3ebf4 }
.locked strong { color:#65758a }
.locked .el-button { background:#eff3f8; color:#687990; border-color:transparent }
footer { padding:12px 22px; background:#edfaf6; font-size:14px; color:#145b4b }
a { color:#265e9e; font-size:14px; text-decoration:none }
@media(max-width:800px) {
  .study { grid-template-columns:100% }
  li { grid-template-columns:38px minmax(0,1fr); gap:10px }
  li .el-button { grid-column:2; justify-self:start }
  .marker { align-self:start }
  li:not(:last-child)::before { top:40px }
  header,ol { padding-inline:16px }
}
</style>
