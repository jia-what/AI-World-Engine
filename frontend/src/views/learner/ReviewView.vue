<template>
  <section class="page-card review">
    <h1 class="page-title">今日复习</h1>
    <p class="page-desc">先自己回忆，再对照答案，按记忆程度安排下次复习。</p>

    <el-skeleton v-if="loading" animated :rows="4" />
    <el-result v-else-if="loadError" icon="warning" title="复习内容加载失败" :sub-title="loadError">
      <template #extra><el-button @click="load">重新加载</el-button></template>
    </el-result>

    <el-result v-else-if="!current" icon="success" :title="reviewed ? '今天的复习完成了' : '今天没有要复习的内容'"
      :sub-title="reviewed ? `今天共复习 ${reviewed} 次` : '纠错过的句子和生词会按计划出现在这里'">
      <template #extra>
        <el-button @click="router.push('/corrections')">去纠错</el-button>
        <el-button @click="router.push('/vocabulary')">添加生词</el-button>
      </template>
    </el-result>

    <template v-else>
      <p class="progress" role="status">还剩 {{ due }} 项 · 今天已复习 {{ reviewed }} 次</p>

      <div class="question">
        <template v-if="current.type === 'correction'">
          <span class="kind">改正这句话</span>
          <p lang="en" class="prompt">{{ current.originalText }}</p>
        </template>
        <template v-else>
          <span class="kind">写出对应的单词或短语</span>
          <p class="prompt">{{ current.meaning }}</p>
          <p v-if="current.example" lang="en" class="example">{{ current.example }}</p>
        </template>
      </div>

      <form v-if="!result" @submit.prevent="check(answer.trim())">
        <label for="review-answer">你的答案</label>
        <el-input id="review-answer" ref="answerInput" v-model="answer" :maxlength="1000" :readonly="busy"
          placeholder="输入英文，按回车查看答案" autocomplete="off" spellcheck="false" />
        <div class="actions">
          <el-button type="primary" native-type="submit" :loading="busy" :disabled="!answer.trim()">查看答案</el-button>
          <el-button text :disabled="busy" @click="check('')">想不起来</el-button>
        </div>
      </form>

      <div v-else aria-live="polite">
        <p class="verdict" :class="{ right: result.matched }">
          {{ result.matched ? '回答正确' : answer ? '和参考答案不同' : '看看参考答案' }}
        </p>
        <dl>
          <template v-if="answer && !result.matched">
            <dt>你的答案</dt>
            <dd lang="en">
              <template v-for="(part, i) in parts.answer" :key="i">
                <span v-if="part.same">{{ part.text }}</span><del v-else>{{ part.text }}</del>{{ ' ' }}
              </template>
            </dd>
          </template>
          <dt>参考答案</dt>
          <dd lang="en">
            <template v-for="(part, i) in parts.expected" :key="i">
              <span v-if="part.same || !answer">{{ part.text }}</span><ins v-else>{{ part.text }}</ins>{{ ' ' }}
            </template>
            <SpeakButton :text="result.answer" />
          </dd>
          <template v-if="result.explanation">
            <dt>{{ current.type === 'word' ? '例句' : '修改说明' }}</dt>
            <dd class="explanation">{{ result.explanation }}</dd>
          </template>
        </dl>
        <p v-if="answer && !result.matched && current.type === 'correction'" class="note">
          意思对、表达不同也可以算记住，请自己判断。
        </p>
        <div class="ratings" role="group" aria-label="记忆程度">
          <button v-for="option in ratings" :key="option.value" type="button" :disabled="busy"
            :class="{ suggested: option.value === suggested }" @click="rate(option.value)">
            <strong>{{ option.label }}</strong>
            <span>{{ intervalText(result.intervals[option.value]) }}</span>
          </button>
        </div>
      </div>
    </template>
  </section>
</template>

<script setup lang="ts">
import { computed, nextTick, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, type InputInstance } from 'element-plus'
import { checkAnswer, rateCard, reviewToday, type Rating, type ReviewItem, type ReviewResult } from '../../api/review'
import { compareWords } from '../../utils/compareWords'
import SpeakButton from '../../components/SpeakButton.vue'

const router = useRouter()
const ratings: { value: Rating; label: string }[] = [
  { value: 'again', label: '忘记了' },
  { value: 'hard', label: '有点难' },
  { value: 'good', label: '记住了' },
  { value: 'easy', label: '很简单' },
]
const items = ref<ReviewItem[]>([])
const due = ref(0)
const reviewed = ref(0)
const answer = ref('')
const result = ref<ReviewResult | null>(null)
const loading = ref(true)
const loadError = ref('')
const busy = ref(false)
const answerInput = ref<InputInstance>()

const current = computed<ReviewItem | undefined>(() => items.value[0])
const parts = computed(() => compareWords(answer.value, result.value?.answer || ''))
// Only a hint: the learner decides how well it was remembered.
const suggested = computed<Rating>(() => (result.value?.matched ? 'good' : 'again'))
const intervalText = (days: number) => (days === 1 ? '明天' : `${days} 天后`)

async function showNext() {
  answer.value = ''
  result.value = null
  await nextTick()
  answerInput.value?.focus()
}

async function load() {
  loading.value = true
  loadError.value = ''
  try {
    const today = await reviewToday()
    items.value = today.items
    due.value = today.dueCount
    reviewed.value = today.reviewedCount
  } catch (e) {
    loadError.value = e instanceof Error ? e.message : '请稍后重试'
  } finally {
    loading.value = false
  }
  await showNext()
}

async function check(text: string) {
  if (busy.value || !current.value) return
  busy.value = true
  try {
    result.value = await checkAnswer(current.value.cardId, text)
    answer.value = text
  } catch (e) {
    await recover(e)
  } finally {
    busy.value = false
  }
}

async function rate(rating: Rating) {
  if (busy.value || !current.value) return
  busy.value = true
  try {
    const { cardId, reviewCount } = current.value
    due.value = (await rateCard(cardId, { answer: answer.value, rating, reviewCount })).dueCount
    reviewed.value++
    items.value.shift()
    // The server sends one batch at a time.
    if (!items.value.length && due.value > 0) await load()
    else await showNext()
  } catch (e) {
    await recover(e)
  } finally {
    busy.value = false
  }
}

async function recover(e: unknown) {
  ElMessage.error(e instanceof Error ? e.message : '操作失败，请重试')
  // The card was reviewed or removed in another tab.
  if (['REVIEW_ALREADY_DONE', 'NOT_FOUND'].includes((e as { code?: string }).code || '')) await load()
}

onMounted(load)
</script>

<style scoped>
.progress, .kind, dt, .note { color: #52667e; font-size: 13px }
.progress { margin: 0 0 12px }
.question { padding: 18px; margin-bottom: 20px; border-radius: 8px; background: #eef4ff; overflow-wrap: anywhere }
.prompt { margin: 6px 0 0; font-size: 20px; color: #17365d }
.example { margin: 8px 0 0; color: #475569 }
label { display: block; margin-bottom: 8px; font-weight: 600; color: #334155 }
.actions { margin-top: 12px }
.verdict { margin: 0 0 12px; font-weight: 600; color: #8a4b0b }
.verdict.right { color: #1a583f }
dl { margin: 0 }
dd { margin: 4px 0 14px; font-size: 17px; line-height: 1.6; overflow-wrap: anywhere }
dd.explanation { font-size: 15px }
del { color: #a82020; background: #fdecec }
ins { color: #1a583f; background: #dcf5e7; font-weight: 600; text-decoration: none }
.ratings { display: grid; grid-template-columns: repeat(4, minmax(0, 1fr)); gap: 10px; margin-top: 18px }
.ratings button { display: grid; gap: 4px; padding: 12px 6px; border: 1px solid #c8d9e8; border-radius: 8px;
  background: #fff; color: #17365d; font: inherit; cursor: pointer }
.ratings button:hover:not(:disabled) { background: #f6f9fc; border-color: #386792 }
.ratings button:focus-visible { outline: 2px solid #265e9e; outline-offset: 2px }
.ratings button:disabled { opacity: .6; cursor: default }
.ratings .suggested { border-color: #265e9e; box-shadow: inset 0 0 0 1px #265e9e }
.ratings span { font-size: 13px; color: #52667e }
@media (max-width: 540px) { .ratings { grid-template-columns: repeat(2, minmax(0, 1fr)) } }
</style>
