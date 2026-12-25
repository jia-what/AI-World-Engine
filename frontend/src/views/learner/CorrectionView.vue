<template>
  <section class="page-card correction">
    <h1 class="page-title">句子纠错</h1>
    <p class="page-desc">输入一句英文，查看建议表达和修改说明。</p>

    <form class="correction-form" @submit.prevent="submit">
      <label for="correction-text">英文原句</label>
      <el-input
        id="correction-text"
        v-model="text"
        type="textarea"
        :rows="3"
        :maxlength="500"
        :disabled="submitting"
        placeholder="输入你想修改的英文句子"
        show-word-limit
        @input="submitError = ''"
      />
      <div class="form-actions">
        <el-button text type="primary" :disabled="submitting" @click="fillExample">填入示例句</el-button>
        <el-button type="primary" native-type="submit" :loading="submitting" :disabled="!text.trim()">
          开始纠错
        </el-button>
      </div>
      <p v-if="submitError" class="error" role="alert">{{ submitError }}</p>
    </form>

    <div aria-live="polite">
      <article v-if="result" class="correction-result">
        <header class="section-heading">
          <h2>本次纠错</h2>
          <el-tag v-if="result.source === 'mock'" type="info" size="small">模拟结果</el-tag>
        </header>
        <dl class="comparison">
          <div>
            <dt>英文原句</dt>
            <dd lang="en">{{ result.originalText }}</dd>
          </div>
          <div>
            <dt>建议表达</dt>
            <dd lang="en" class="suggestion">{{ result.correctedText }}</dd>
          </div>
          <div class="explanation">
            <dt>修改说明</dt>
            <dd>{{ result.explanation }}</dd>
          </div>
        </dl>
        <p v-if="result.inReview" class="in-review">
          已加入<RouterLink to="/review">今日复习</RouterLink>，可在下方历史中移出。
        </p>
      </article>
    </div>

    <section class="correction-history" aria-labelledby="correction-history-title">
      <h2 id="correction-history-title">纠错历史</h2>
      <p v-if="historyLoading && !history.length" role="status">正在加载记录…</p>
      <div v-if="historyError" class="form-actions">
        <p class="error" role="alert">纠错历史加载失败。</p>
        <el-button text type="primary" :disabled="historyLoading" @click="loadHistory()">重新加载</el-button>
      </div>
      <p v-if="!historyLoading && !historyError && !history.length" class="empty">还没有纠错记录。</p>
      <details v-for="item in history" :key="item.id" class="history-item">
        <summary>
          <span lang="en">{{ item.originalText }}</span>
          <time :datetime="item.createdAt">{{ formatTime(item.createdAt) }}</time>
        </summary>
        <p lang="en" class="suggestion">{{ item.correctedText }}</p>
        <p>{{ item.explanation }}</p>
        <div class="history-actions">
          <el-tag v-if="item.source === 'mock'" type="info" size="small">模拟结果</el-tag>
          <el-button text type="primary" size="small" :loading="switchingId === item.id"
            :disabled="switchingId !== null" @click="toggleReview(item)">
            {{ item.inReview ? '移出复习' : '加入复习' }}
          </el-button>
        </div>
      </details>
      <el-button
        v-if="nextBeforeId !== null"
        text type="primary"
        :loading="historyLoading"
        @click="loadHistory(nextBeforeId)"
      >
        查看更早的记录
      </el-button>
    </section>
  </section>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { listCorrections, setCorrectionReview, submitCorrection, type SentenceCorrection } from '../../api/corrections'

const text = ref('')
const submitError = ref('')
const submitting = ref(false)
const result = ref<SentenceCorrection | null>(null)
const history = ref<SentenceCorrection[]>([])
const nextBeforeId = ref<number | null>(null)
const historyLoading = ref(false)
const historyError = ref(false)
const switchingId = ref<number | null>(null)
let pending: { clientRequestId: string; text: string } | null = null
let historyRequest = 0

onMounted(() => loadHistory())

function fillExample() {
  text.value = 'I has a reservation.'
  submitError.value = ''
}

async function submit() {
  const original = text.value.trim()
  if (submitting.value || !original) return
  if (!/[a-zA-Z]/.test(original)) {
    submitError.value = '请输入包含英文字母的句子。'
    return
  }

  submitting.value = true
  submitError.value = ''
  result.value = null
  try {
    if (pending?.text !== original) {
      pending = { clientRequestId: crypto.randomUUID(), text: original }
    }
    result.value = (await submitCorrection(pending)).data
    pending = null
    void loadHistory()
  } catch (error) {
    const failure = error as Error & { code?: string }
    submitError.value = failure.code === 'AI_UNAVAILABLE'
      ? '暂时无法完成纠错。原句已保留，可以再试一次。'
      : failure.message || '纠错请求失败，请重试。'
  } finally {
    submitting.value = false
  }
}

async function loadHistory(beforeId: number | null = null) {
  const request = ++historyRequest
  historyLoading.value = true
  historyError.value = false
  try {
    const { data } = await listCorrections(beforeId)
    if (request !== historyRequest) return
    history.value = beforeId === null ? data.items : [...history.value, ...data.items]
    nextBeforeId.value = data.nextBeforeId
  } catch {
    if (request === historyRequest) historyError.value = true
  } finally {
    if (request === historyRequest) historyLoading.value = false
  }
}

async function toggleReview(item: SentenceCorrection) {
  if (item.inReview) {
    const confirmed = await ElMessageBox.confirm(
      '移出后，这句话已有的复习进度会清除。', '移出复习？',
      { type: 'warning', confirmButtonText: '移出', cancelButtonText: '取消' },
    ).then(() => true, () => false)
    if (!confirmed) return
  }
  switchingId.value = item.id
  try {
    await setCorrectionReview(item.id, !item.inReview)
    item.inReview = !item.inReview
    if (result.value?.id === item.id) result.value.inReview = item.inReview
  } catch (error) {
    ElMessage.error(error instanceof Error ? error.message : '操作失败，请重试')
  } finally {
    switchingId.value = null
  }
}

function formatTime(value: string) {
  return new Date(value).toLocaleString('zh-CN')
}
</script>

<style scoped>
.correction h2 {
  margin: 0;
  color: #17365d;
  font-size: 18px;
}

.correction-form > label {
  display: block;
  margin-bottom: 8px;
  color: #334155;
  font-weight: 600;
}

.form-actions,
.section-heading {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}

.form-actions {
  margin-top: 12px;
}

.correction-result {
  margin-top: 24px;
  padding: 18px;
  border: 1px solid #c8d9e8;
  border-left: 4px solid #386792;
  border-radius: 8px;
  background: #f6f9fc;
}

.comparison {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 16px 24px;
  margin: 16px 0 0;
}

.comparison dt,
.history-item time {
  color: #52667e;
  font-size: 13px;
}

.comparison dd {
  margin: 4px 0 0;
  overflow-wrap: anywhere;
  white-space: pre-wrap;
}

.suggestion {
  color: #1a583f;
  font-weight: 600;
}

.explanation {
  grid-column: 1 / -1;
}

.correction-history {
  margin-top: 28px;
  padding-top: 20px;
  border-top: 1px solid #e2e8f0;
}

.history-item {
  padding: 12px 0;
  border-bottom: 1px solid #e2e8f0;
  overflow-wrap: anywhere;
}

.history-item summary {
  cursor: pointer;
}

.history-item time {
  display: block;
  margin: 4px 0 0 16px;
}

.history-item p {
  margin: 8px 0 0 16px;
  white-space: pre-wrap;
}

.history-actions {
  display: flex;
  align-items: center;
  gap: 8px;
  margin: 8px 0 0 16px;
}

.in-review {
  margin: 14px 0 0;
  color: #52667e;
  font-size: 14px;
}

.error {
  color: #a82020;
}

.empty {
  color: #52667e;
}

@media (max-width: 540px) {
  .comparison {
    grid-template-columns: 1fr;
  }
}
</style>
