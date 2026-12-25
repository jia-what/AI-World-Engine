<template>
  <section class="page-card">
    <h1 class="page-title">水平测试</h1>
    <el-skeleton v-if="loading" :rows="5" animated />
    <el-result v-else-if="error" icon="warning" title="加载失败" :sub-title="error">
      <template #extra><el-button @click="load">重新加载</el-button></template>
    </el-result>

    <form v-else-if="paper" @submit.prevent="submit">
      <p class="page-desc">不确定的题可以留空，不用猜，这样推荐更准确。</p>
      <fieldset v-for="(question, i) in paper.questions" :key="question.number" :disabled="submitting">
        <legend>{{ question.number }}. <span lang="en">{{ question.prompt }}</span></legend>
        <label v-for="(option, index) in question.options" :key="index" lang="en">
          <input v-model="answers[i]" type="radio" :name="`question-${question.number}`" :value="index" />
          {{ option }}
        </label>
        <el-button v-if="answers[i] !== null" link size="small" @click="answers[i] = null">清除选择</el-button>
      </fieldset>
      <div class="actions">
        <span role="status">已答 {{ answered }} / {{ answers.length }} 题</span>
        <el-button type="primary" native-type="submit" :loading="submitting">提交</el-button>
      </div>
    </form>

    <template v-else>
      <p class="page-desc">共 20 道选择题，A1 到 B2 每级 5 题，大约 8 分钟。结果只用来推荐内容，不会锁定任何情景。</p>
      <el-button :type="result ? 'default' : 'primary'" :loading="starting" @click="start">
        {{ unfinished ? '继续上次的测试' : result ? '重新测试' : '开始测试' }}
      </el-button>

      <template v-if="result">
        <h2>你的水平：{{ result.level }}</h2>
        <p>答对 {{ result.correct }} / {{ result.total }} 题 · {{ new Date(result.finishedAt).toLocaleString('zh-CN') }}</p>
        <ul class="scores">
          <li v-for="score in result.scores" :key="score.level">
            <strong>{{ score.level }}</strong> {{ score.correct }} / {{ score.total }}
            <el-tag :type="score.passed ? 'success' : 'info'" size="small">{{ score.passed ? '通过' : '未通过' }}</el-tag>
          </li>
        </ul>
        <p class="note">每级答对 60% 算通过，水平取从 A1 起连续通过的最高一级。这是练习用的参考结果，不等于正式考试成绩。</p>

        <h2>推荐从这里开始</h2>
        <ul>
          <li v-for="path in result.paths" :key="path.id">
            <RouterLink to="/study">学习路线：{{ path.title }}（{{ path.difficulty }}）</RouterLink>
          </li>
          <li v-for="scenario in result.scenarios" :key="scenario.id">
            <RouterLink :to="`/scenarios/${scenario.id}`">情景：{{ scenario.title }}（{{ scenario.difficulty }}）</RouterLink>
          </li>
        </ul>

        <details>
          <summary>查看答案和解析</summary>
          <ol>
            <li v-for="question in result.questions" :key="question.number">
              <p lang="en">{{ question.prompt }}</p>
              <p>
                <template v-if="question.chosen !== question.answer">
                  你的答案：<span lang="en">{{ question.chosen === null ? '未作答' : question.options[question.chosen] }}</span>；
                </template>
                正确答案：<strong lang="en">{{ question.options[question.answer] }}</strong>
                <el-tag v-if="question.chosen === question.answer" type="success" size="small">答对</el-tag>
              </p>
              <p class="note">{{ question.explanation }}</p>
            </li>
          </ol>
        </details>
      </template>
    </template>
  </section>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getLevelOverview, startLevelTest, submitLevelTest, type LevelQuestion, type LevelResult } from '../../api/levelTest'

const loading = ref(true)
const error = ref('')
const starting = ref(false)
const submitting = ref(false)
const unfinished = ref(false)
const result = ref<LevelResult | null>(null)
const paper = ref<{ testId: number; questions: LevelQuestion[] } | null>(null)
const answers = ref<(number | null)[]>([])
const answered = computed(() => answers.value.filter((answer) => answer !== null).length)

async function load() {
  loading.value = true
  error.value = ''
  try {
    const overview = await getLevelOverview()
    unfinished.value = overview.unfinished
    result.value = overview.latest
  } catch (e) {
    error.value = e instanceof Error ? e.message : '请稍后重试'
  } finally {
    loading.value = false
  }
}

async function start() {
  starting.value = true
  try {
    const started = await startLevelTest()
    answers.value = started.questions.map(() => null)
    paper.value = started
  } catch (e) {
    ElMessage.error(e instanceof Error ? e.message : '无法开始测试，请重试')
  } finally {
    starting.value = false
  }
}

async function submit() {
  if (submitting.value || !paper.value) return
  const blank = answers.value.length - answered.value
  if (blank) {
    const confirmed = await ElMessageBox.confirm(`还有 ${blank} 题没有作答，按不会处理。`, '提交测试？',
      { confirmButtonText: '提交', cancelButtonText: '继续作答' }).then(() => true, () => false)
    if (!confirmed) return
  }
  submitting.value = true
  try {
    result.value = await submitLevelTest(paper.value.testId, answers.value)
    paper.value = null
    unfinished.value = false
    window.scrollTo(0, 0)
  } catch (e) {
    ElMessage.error(e instanceof Error ? e.message : '提交失败，答案还在，请重试')
  } finally {
    submitting.value = false
  }
}

onMounted(load)
</script>

<style scoped>
h2 {
  margin: 24px 0 8px;
  font-size: 18px;
}
fieldset {
  margin: 0 0 18px;
  padding: 0;
  border: 0;
}
legend {
  margin-bottom: 6px;
  font-weight: 600;
}
fieldset label {
  display: block;
  padding: 4px 0;
  cursor: pointer;
}
.actions {
  display: flex;
  align-items: center;
  gap: 16px;
}
.scores {
  display: flex;
  flex-wrap: wrap;
  gap: 8px 20px;
  padding: 0;
  list-style: none;
}
.note {
  color: #52667e;
  font-size: 14px;
}
summary {
  margin-top: 20px;
  cursor: pointer;
}
</style>
