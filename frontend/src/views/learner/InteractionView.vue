<template>
  <div class="page-card">
    <div class="header-row">
      <div>
        <h1 class="page-title">{{ title || '情景互动' }}</h1>
        <p class="page-desc">练习 #{{ instanceId }} · {{ LIFECYCLE_LABELS[lifecycleStatus] || '加载中' }}</p>
      </div>
      <div v-if="unfinished">
        <el-button v-if="lifecycleStatus === 'active'" text :loading="switching" :disabled="busy || !!pendingTurn"
          @click="switchLifecycle('pause')">暂停</el-button>
        <el-button text type="danger" :disabled="busy || switching || !!pendingTurn" @click="abandon">放弃练习</el-button>
      </div>
    </div>

    <div v-if="lifecycleStatus === 'paused'" class="epilogue-box locked">
      <strong>练习已暂停</strong>
      <p>进度已保存，可以从上次的位置接着聊。</p>
      <el-button type="primary" :loading="switching" :disabled="busy" @click="switchLifecycle('resume')">继续练习</el-button>
    </div>
    <div v-else-if="lifecycleStatus === 'abandoned'" class="epilogue-box locked">
      <strong>已放弃这次练习</strong>
      <p>对话记录仍可查看，想再练一次可以重新开始。</p>
      <el-button @click="$router.push(`/scenarios/${scenarioId}`)">重新练习</el-button>
    </div>

    <el-button v-if="lifecycleStatus === 'completed'" type="primary" plain @click="$router.push('/study')">
      查看路线进度与打卡
    </el-button>
    <div class="goal-box">
      <strong>沟通目标</strong>
      <p>{{ communicationGoal || '加载中…' }}</p>
    </div>

    <div v-if="taskProgressEntries.length" class="progress-box">
      <strong>任务进度</strong>
      <ul>
        <li v-for="item in taskProgressEntries" :key="item.key">
          <span>{{ item.label }}</span>
          <el-tag size="small" :type="item.value ? 'success' : 'info'">
            {{ item.value ? '已完成' : '待完成' }}
          </el-tag>
        </li>
      </ul>
    </div>

    <div class="chat-box">
      <el-button v-if="hasEarlierEvents" :loading="historyLoading"
        :disabled="loading || sending || completing" @click="loadEarlier">
        加载更早记录
      </el-button>
      <div v-for="(msg, idx) in messages" :key="idx" class="msg" :class="msg.role">
        <div class="role">{{ msg.role === 'user' ? 'You' : aiRole }}</div>
        <div class="text">{{ msg.text }}</div>
        <SpeakButton v-if="msg.role === 'ai'" :text="msg.text" />
        <template v-else>
          <div v-if="comments[msg.sequenceNo]" class="comment">
            <p v-if="comments[msg.sequenceNo].changed" lang="en">
              <strong>{{ comments[msg.sequenceNo].correctedText }}</strong>
              <SpeakButton :text="comments[msg.sequenceNo].correctedText" />
            </p>
            <p v-else>{{ comments[msg.sequenceNo].source === 'mock' ? '没有检查出问题' : '这句话不需要修改' }}</p>
            <p>{{ comments[msg.sequenceNo].explanation }}</p>
            <template v-if="comments[msg.sequenceNo].changed">
              <span v-if="comments[msg.sequenceNo].inReview">已加入<RouterLink to="/review">今日复习</RouterLink></span>
              <el-button v-else link type="primary" size="small" @click="addToReview(comments[msg.sequenceNo])">加入复习</el-button>
            </template>
            <el-tag v-if="comments[msg.sequenceNo].source === 'mock'" type="info" size="small">模拟结果</el-tag>
          </div>
          <el-button v-else link type="primary" size="small" :loading="commenting === msg.sequenceNo"
            :disabled="commenting !== null" @click="comment(msg.sequenceNo)">点评这句</el-button>
        </template>
      </div>
      <el-empty v-if="!messages.length && !loading" description="尚无消息" />
    </div>

    <div v-if="goalBannerVisible" class="epilogue-box" :class="{ locked: !inputEnabled }">
      <strong>{{ inputEnabled ? '沟通目标已达成' : '补充互动已结束' }}</strong>
      <p v-if="inputEnabled">还可以再聊 {{ extraTurnsRemaining }} 轮，之后请点击「完成情景」。</p>
      <p v-else>请点击「完成情景」查看学习反馈。不能再继续对话。</p>
    </div>

    <div v-if="hint" class="hint-box" aria-live="polite">
      <strong>提示：{{ hint.task }}</strong>
      <p>{{ hint.hint }}</p>
      <p v-if="hint.example" lang="en">
        {{ hint.example }}
        <SpeakButton :text="hint.example" />
        <el-button link type="primary" size="small" @click="inputText = hint.example">填入输入框</el-button>
      </p>
    </div>

    <el-input
      v-model="inputText"
      type="textarea"
      :rows="3"
      :disabled="!inputEnabled || !!pendingTurn || sending"
      :placeholder="inputPlaceholder"
      @keydown.ctrl.enter="send"
    />
    <div class="send-row">
      <el-button type="primary" :loading="sending" :disabled="loading || completing || (!inputEnabled && !pendingTurn)" @click="send">
        {{ sending ? '正在确认…' : pendingTurn ? '确认/重试本次提交' : '发送' }}
      </el-button>
      <el-button v-if="dictation.supported" :type="dictation.listening.value ? 'danger' : 'default'"
        :disabled="!inputEnabled || !!pendingTurn || busy" @click="dictation.toggle">
        {{ dictation.listening.value ? '正在听，点击结束' : '语音输入' }}
      </el-button>
      <el-button v-if="!canComplete" :loading="hinting" :disabled="!inputEnabled || !!pendingTurn || busy" @click="askHint">
        给我提示{{ hintCount ? `（已用 ${hintCount} 次）` : '' }}
      </el-button>
      <el-button :loading="loading" :disabled="historyLoading || sending || completing" @click="reload">刷新恢复</el-button>
      <el-button
        v-if="canComplete"
        type="success"
        :loading="completing"
        :disabled="historyLoading || loading || sending || !!pendingTurn"
        @click="completeLearning"
      >
        完成情景
      </el-button>
    </div>

    <p v-if="pendingTurn">这次发言尚未确认结果，重试会继续同一次提交。确认前请勿重复发送新发言。</p>

    <div v-if="lifecycleStatus === 'completed' && !feedbackVisible" class="feedback-box">
      <strong>学习反馈</strong>
      <p>情景已完成，进度已保存。{{ feedback?.status === 'processing' ? '反馈正在生成，可稍后检查。' : '反馈暂未生成成功，可以重试。' }}</p>
      <el-button :loading="feedbackRetrying" @click="recoverFeedback">检查/重新生成反馈</el-button>
    </div>

    <div v-if="feedbackVisible" id="learning-feedback" class="feedback-box">
      <div class="feedback-title">
        <strong>学习反馈</strong>
        <el-tag size="small" type="success">已生成</el-tag>
      </div>
      <p class="feedback-summary">{{ feedback?.goalCompletionSummary || '暂无摘要' }}</p>
      <p v-if="feedback?.disclaimer" class="feedback-disclaimer">{{ feedback.disclaimer }}</p>
      <div v-if="strengthItems.length" class="feedback-section">
        <h3>做得好的地方</h3>
        <ul>
          <li v-for="(item, idx) in strengthItems" :key="'s-' + idx">{{ item }}</li>
        </ul>
      </div>
      <div v-if="improvementItems.length" class="feedback-section">
        <h3>可以改进</h3>
        <ul>
          <li v-for="(item, idx) in improvementItems" :key="'i-' + idx">
            <template v-if="typeof item === 'string'">{{ item }}</template>
            <template v-else>
              <span class="muted">{{ item.original }}</span>
              →
              <span>{{ item.suggestion }}</span>
            </template>
          </li>
        </ul>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, nextTick, onMounted, ref } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { useAuthStore } from '../../stores/auth'
import SpeakButton from '../../components/SpeakButton.vue'
import { useDictation } from '../../utils/speech'
import { commentLine, getCoaching, requestHint, type Hint, type LineComment } from '../../api/coach'
import { setCorrectionReview } from '../../api/corrections'
import {
  changeLifecycle,
  completeInstance,
  LIFECYCLE_LABELS,
  getFeedback,
  retryFeedback,
  getInstance,
  getEarlierEvents,
  submitTurn,
  type LearningFeedback,
  type CommittedEvent,
} from '../../api/learning'

type ImprovementItem = string | { original?: string; suggestion?: string }

const route = useRoute()
const instanceId = String(route.params.instanceId)
const auth = useAuthStore()
const pendingStorageKey = `awe_pending_turn:${auth.userId}:${instanceId}`
type PendingTurn = { clientTurnKey: string; inputText: string }
const pendingTurn = ref<PendingTurn | null>(null)
try {
  const stored = JSON.parse(sessionStorage.getItem(pendingStorageKey) || 'null')
  if (stored && typeof stored.clientTurnKey === 'string' && typeof stored.inputText === 'string') pendingTurn.value = stored
} catch { /* A damaged local draft is not authoritative state. */ }
const inputText = ref('')
const sending = ref(false)
const loading = ref(false)
const completing = ref(false)
const feedbackRetrying = ref(false)
const title = ref('')
const communicationGoal = ref('')
const lifecycleStatus = ref('')
const completionStatus = ref('')
const aiRole = ref('Clerk')
const scenarioId = ref<number | null>(null)
const switching = ref(false)
const taskLabels = ref<{ key: string; label: string }[]>([])
const taskProgress = ref<Record<string, boolean>>({})
type Message = { role: 'user' | 'ai'; text: string; sequenceNo: number }
const messages = ref<Message[]>([])
const hint = ref<Hint | null>(null)
const hintCount = ref(0)
const hinting = ref(false)
const comments = ref<Record<number, LineComment>>({})
const commenting = ref<number | null>(null)
const dictation = useDictation(
  (text) => { inputText.value = [inputText.value.trim(), text].filter(Boolean).join(' ') },
  (message) => ElMessage.warning(message),
)
const feedback = ref<LearningFeedback | null>(null)
const hasEarlierEvents = ref(false)
const nextBeforeSequenceNo = ref<number | null>(null)
const historyLoading = ref(false)

function eventMessages(events: CommittedEvent[]) {
  return events.flatMap((event) => {
    const rows: Message[] = []
    const { sequenceNo } = event
    if (event.inputText) rows.push({ role: 'user', text: event.inputText, sequenceNo })
    if (event.presentationText) rows.push({ role: 'ai', text: event.presentationText, sequenceNo })
    return rows
  })
}

async function loadEarlier() {
  if (historyLoading.value || loading.value || nextBeforeSequenceNo.value === null) return
  historyLoading.value = true
  try {
    const res = await getEarlierEvents(instanceId, nextBeforeSequenceNo.value)
    if (!res.success) throw new Error(res.error?.message || '历史加载失败')
    messages.value = [...eventMessages(res.data.items), ...messages.value]
    hasEarlierEvents.value = res.data.hasMore
    nextBeforeSequenceNo.value = res.data.nextBeforeSequenceNo
  } catch (e) {
    ElMessage.error(e instanceof Error ? e.message : '历史加载失败，请重试')
  } finally {
    historyLoading.value = false
  }
}

const extraTurnsRemaining = ref<number | null>(null)
const canContinue = ref(true)

const taskProgressEntries = computed(() => {
  const named = taskLabels.value.filter(({ key }) => key in taskProgress.value)
  const unnamed = Object.keys(taskProgress.value).filter((key) => !named.some((item) => item.key === key))
  return [...named, ...unnamed.map((key) => ({ key, label: key }))]
    .map((item) => ({ ...item, value: Boolean(taskProgress.value[item.key]) }))
})

const unfinished = computed(() => ['active', 'paused'].includes(lifecycleStatus.value))
const busy = computed(() => loading.value || sending.value || completing.value)

const allTasksDone = computed(
  () =>
    taskProgressEntries.value.length > 0 &&
    taskProgressEntries.value.every((item) => item.value),
)

const canComplete = computed(
  () =>
    unfinished.value &&
    (completionStatus.value === 'ready_to_complete' ||
      completionStatus.value === 'completed' ||
      allTasksDone.value),
)

const inputEnabled = computed(
  () => lifecycleStatus.value === 'active' && canContinue.value,
)

const goalBannerVisible = computed(
  () => canComplete.value && lifecycleStatus.value === 'active',
)

const inputPlaceholder = computed(() =>
  inputEnabled.value
    ? "输入你的英文行动或对话，例如：I'd like to check in."
    : lifecycleStatus.value === 'active' ? '沟通目标已达成，请完成情景'
      : lifecycleStatus.value === 'paused' ? '练习已暂停，点击「继续练习」后可以发言'
        : unfinished.value || !lifecycleStatus.value ? '' : '这次练习已结束',
)

const feedbackVisible = computed(
  () => feedback.value?.status === 'generated',
)

const strengthItems = computed(() => {
  const raw = feedback.value?.strengths
  return Array.isArray(raw) ? raw.map((item) => String(item)) : []
})

const improvementItems = computed(() => {
  const raw = feedback.value?.improvements
  if (!Array.isArray(raw)) return [] as ImprovementItem[]
  return raw as ImprovementItem[]
})

onMounted(() => {
  if (pendingTurn.value) inputText.value = pendingTurn.value.inputText
  reload()
  loadCoaching()
})

async function loadCoaching() {
  try {
    const data = await getCoaching(instanceId)
    hintCount.value = data.hintCount
    comments.value = Object.fromEntries(data.comments.map((item) => [item.sequenceNo, item]))
  } catch {
    // The conversation works without it, and asking again returns the stored result.
  }
}

async function askHint() {
  if (hinting.value) return
  hinting.value = true
  try {
    hint.value = await requestHint(instanceId)
    hintCount.value = hint.value.hintCount
  } catch (e) {
    ElMessage.error(e instanceof Error ? e.message : '暂时无法给出提示，请重试')
  } finally {
    hinting.value = false
  }
}

async function comment(sequenceNo: number) {
  if (commenting.value !== null) return
  commenting.value = sequenceNo
  try {
    comments.value[sequenceNo] = await commentLine(instanceId, sequenceNo)
  } catch (e) {
    ElMessage.error(e instanceof Error ? e.message : '点评失败，请重试')
  } finally {
    commenting.value = null
  }
}

async function addToReview(item: LineComment) {
  try {
    await setCorrectionReview(item.correctionId, true)
    item.inReview = true
  } catch (e) {
    ElMessage.error(e instanceof Error ? e.message : '加入复习失败，请重试')
  }
}

async function recoverFeedback() {
  if (feedbackRetrying.value) return
  feedbackRetrying.value = true
  try {
    const res = await retryFeedback(instanceId)
    if (!res.success) throw new Error(res.error?.message || '反馈恢复失败')
    feedback.value = res.data
  } catch (e) {
    ElMessage.error(e instanceof Error ? e.message : '反馈恢复失败，请稍后再试')
  } finally {
    feedbackRetrying.value = false
  }
}

async function switchLifecycle(action: 'pause' | 'resume' | 'abandon') {
  if (switching.value) return
  switching.value = true
  try {
    await changeLifecycle(instanceId, action)
  } catch (e) {
    ElMessage.error(e instanceof Error ? e.message : '操作失败，请稍后再试')
  } finally {
    // Another tab may have changed the state, so always show what the server holds.
    await reload()
    switching.value = false
  }
}

async function abandon() {
  const confirmed = await ElMessageBox.confirm(
    '放弃后不能继续这次练习，对话记录仍会保留。', '放弃练习？',
    { type: 'warning', confirmButtonText: '放弃练习', cancelButtonText: '取消' },
  ).then(() => true, () => false)
  if (confirmed) await switchLifecycle('abandon')
}

async function reload() {
  loading.value = true
  try {
    const res = await getInstance(instanceId)
    if (!res.success) {
      throw new Error(res.error?.message || '恢复失败')
    }
    const data = res.data
    title.value = data.title || ''
    communicationGoal.value = data.communicationGoal || ''
    lifecycleStatus.value = data.lifecycleStatus || ''
    completionStatus.value = data.completionStatus || ''
    aiRole.value = data.aiRole || 'Clerk'
    scenarioId.value = data.scenarioId
    taskLabels.value = data.taskLabels || []
    taskProgress.value = (data.taskProgress as Record<string, boolean>) || {}
    messages.value = eventMessages(data.recentEvents || [])
    hasEarlierEvents.value = Boolean(data.hasEarlierEvents)
    nextBeforeSequenceNo.value = data.nextBeforeSequenceNo ?? null
    if (data.completionStatus) completionStatus.value = String(data.completionStatus)
    extraTurnsRemaining.value =
      typeof data.extraTurnsRemaining === 'number' ? data.extraTurnsRemaining : extraTurnsRemaining.value
    if (typeof data.canContinue === 'boolean') canContinue.value = data.canContinue
    await loadFeedbackIfNeeded(data.lifecycleStatus)
  } catch (e) {
    ElMessage.error(e instanceof Error ? e.message : '恢复失败')
  } finally {
    loading.value = false
  }
}

async function loadFeedbackIfNeeded(status?: string) {
  if (status !== 'completed') return
  try {
    const res = await getFeedback(instanceId)
    if (res.success && res.data) feedback.value = res.data
  } catch {
    // optional
  }
}

async function send() {
  if (sending.value || loading.value || completing.value) return
  if (!pendingTurn.value && (!inputEnabled.value || !inputText.value.trim())) {
    ElMessage.warning('请输入英文内容')
    return
  }
  sending.value = true
  dictation.cancel()
  try {
    if (!pendingTurn.value) {
      const draft = { clientTurnKey: crypto.randomUUID(), inputText: inputText.value.trim() }
      // Store before sending so a page reload can recover an uncertain response.
      sessionStorage.setItem(pendingStorageKey, JSON.stringify(draft))
      pendingTurn.value = draft
    }
    const res = await submitTurn(instanceId, pendingTurn.value)
    if (!res.success) throw new Error(res.error?.message || '提交失败')
    sessionStorage.removeItem(pendingStorageKey)
    pendingTurn.value = null
    inputText.value = ''
    hint.value = null
    // Read committed history instead of appending a potentially replayed reply twice.
    await reload()
  } catch (e) {
    const err = e as Error & { code?: string }
    if (['PROPOSAL_REJECTED', 'VALIDATION_ERROR', 'GOAL_REACHED', 'INSTANCE_NOT_ACTIVE'].includes(err.code || '')) {
      sessionStorage.removeItem(pendingStorageKey)
      pendingTurn.value = null
      await reload()
    }
    ElMessage.error(e instanceof Error ? e.message : '提交失败')
  } finally {
    sending.value = false
  }
}
async function completeLearning() {
  completing.value = true
  try {
    const res = await completeInstance(instanceId)
    if (!res.success) throw new Error(res.error?.message || '完成失败')
    feedback.value = res.data
    ElMessage.success('情景已完成，下方可查看学习反馈')
    await reload()
    await nextTick()
    document.getElementById('learning-feedback')?.scrollIntoView({ behavior: 'smooth', block: 'start' })
  } catch (e) {
    ElMessage.error(e instanceof Error ? e.message : '完成失败')
    await reload()
  } finally {
    completing.value = false
  }
}
</script>

<style scoped>
.header-row {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: 12px;
}
.goal-box,
.progress-box {
  margin-bottom: 16px;
  padding: 12px 14px;
  background: #eef4ff;
  border-radius: 8px;
}
.goal-box p {
  margin: 6px 0 0;
}
.progress-box ul {
  list-style: none;
  margin: 8px 0 0;
  padding: 0;
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(160px, 1fr));
  gap: 8px 24px;
}
.progress-box li {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 13px;
}
.hint-box,
.comment {
  margin-bottom: 12px;
  padding: 10px 12px;
  background: #fffbeb;
  border: 1px solid #fde68a;
  border-radius: 8px;
  font-size: 14px;
}
.comment {
  margin: 6px 0 0;
}
.hint-box p,
.comment p {
  margin: 4px 0;
}
.epilogue-box {
  margin-bottom: 16px;
  padding: 12px 14px;
  background: #ecfdf5;
  border: 1px solid #a7f3d0;
  border-radius: 8px;
}
.epilogue-box.locked {
  background: #fff7ed;
  border-color: #fed7aa;
}
.epilogue-box p {
  margin: 6px 0 0;
}
.epilogue-box .el-button {
  margin-top: 10px;
}
.chat-box {
  min-height: 240px;
  margin-bottom: 16px;
  padding: 12px;
  border: 1px solid #e2e8f0;
  border-radius: 10px;
  background: #fafbfc;
}
.msg {
  margin-bottom: 12px;
}
.msg .role {
  font-size: 12px;
  color: #94a3b8;
  margin-bottom: 4px;
}
.msg.user .text {
  background: #dbeafe;
}
.msg.ai .text {
  background: #fff;
  border: 1px solid #e2e8f0;
}
.msg .text {
  display: inline-block;
  padding: 8px 12px;
  border-radius: 8px;
  white-space: pre-wrap;
}
.send-row {
  margin-top: 12px;
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}
.feedback-box {
  margin-top: 20px;
  padding: 16px;
  border: 1px solid #bbf7d0;
  border-radius: 10px;
  background: #f0fdf4;
}
.feedback-title {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 8px;
}
.feedback-summary {
  margin: 0 0 8px;
  line-height: 1.5;
}
.feedback-disclaimer {
  margin: 0 0 12px;
  font-size: 12px;
  color: #64748b;
}
.feedback-section h3 {
  margin: 0 0 6px;
  font-size: 14px;
}
.feedback-section ul {
  margin: 0 0 12px;
  padding-left: 18px;
}
.feedback-section li {
  margin-bottom: 4px;
  line-height: 1.45;
}
.muted {
  color: #64748b;
  text-decoration: line-through;
}
</style>
