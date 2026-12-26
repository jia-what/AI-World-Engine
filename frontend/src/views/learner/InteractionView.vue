<template>
  <div class="toon stage" :class="{ open: opened && !leaving }">
    <div class="room" aria-hidden="true">
      <img v-if="room" :src="picture(room)" alt="" draggable="false" />
      <i v-if="room === 'room-restaurant'" class="fire" />
    </div>
    <div class="veil" aria-hidden="true" />

    <div v-if="opened" class="talk" :inert="covered || leaving">
      <header>
        <button type="button" class="toon-panel is-yellow" @click="backToMap"><ToonIcon name="back" :size="22" :weight="3" />回地图</button>
        <section class="toon-panel goals" aria-label="沟通目标">
          <h1>{{ title || '情景对话' }}<small v-if="level">{{ level }}<span class="sr"> 难度</span></small></h1>
          <p v-if="communicationGoal" lang="en">{{ communicationGoal }}</p>
          <ul v-if="tasks.length">
            <li v-for="task in tasks" :key="task.key" :class="{ ok: task.done }">
              <b><ToonIcon v-if="task.done" name="check" :size="15" :weight="4" /></b>{{ task.label }}
              <span class="sr">{{ task.done ? '已完成' : '待完成' }}</span>
            </li>
          </ul>
        </section>
        <div class="pair">
          <button type="button" class="toon-panel is-yellow" aria-label="对话记录" @click="logOpen = true"><ToonIcon name="log" :size="22" :weight="2.4" /><span class="wide">对话记录</span></button>
          <button v-if="lifecycleStatus === 'active'" type="button" class="toon-panel is-yellow" aria-label="暂停"
            :disabled="busy || switching || !!pendingTurn" @click="switchLifecycle('pause')"><ToonIcon name="pause" :size="22" :weight="4" /><span class="wide">暂停</span></button>
        </div>
      </header>

      <main class="low">
        <div ref="cards" class="cards">
          <template v-if="unfinished">
            <section class="toon-card box" aria-label="对话">
              <span class="who" lang="en">{{ aiRole }}</span>
              <div class="line">
                <p v-if="sending" class="dots" aria-label="对方正在回应"><i /><i /><i /></p>
                <!-- The part still to come keeps its place, so the card does not grow while the line is written. -->
                <p v-else lang="en" aria-hidden="true" :class="{ long: line.length > 170 }" @click="written = line.length">{{ line.slice(0, written) }}<span class="rest">{{ line.slice(written) }}</span></p>
                <button v-if="canSpeak && line" type="button" class="toon-round" aria-label="朗读这句" title="朗读这句" @click="speak(line, SPEED[level])"><ToonIcon name="sound" :size="26" :weight="2.4" /></button>
              </div>
              <p class="sr" role="status" lang="en">{{ sending ? '' : line }}</p>
              <div v-if="said" class="mine">
                <p><span>你说</span><span lang="en">{{ said.text }}</span></p>
                <LineNote v-if="said.sequenceNo !== null" :key="said.sequenceNo" :note="comments[said.sequenceNo]" :busy="commenting === said.sequenceNo"
                  :disabled="commenting !== null" @ask="comment(said.sequenceNo)" @keep="addToReview(comments[said.sequenceNo])" />
              </div>
            </section>

            <div v-if="hint && !canComplete" class="strip" role="status">
              <p><b>{{ hint.task }}</b>：{{ hint.hint }}
                <em v-if="hint.example" lang="en">{{ hint.example }}</em><em v-else-if="hint.starter" lang="en">{{ hint.starter }} …</em>
                <small v-if="hint.starter" :class="{ warn: unsureExample || over }">{{ helpNote }}</small></p>
              <template v-if="hint.example">
                <button v-if="canSpeak" type="button" class="toon-link" @click="speak(hint.example, SPEED[level])">朗读</button>
                <button type="button" class="toon-link" :disabled="!!pendingTurn || sending" @click="fill(hint.example)">填入输入框</button>
              </template>
              <template v-else-if="hint.starter">
                <button type="button" class="toon-link" :disabled="!!pendingTurn || sending" @click="unsureExample ? unsureExample = false : fill(`${hint.starter} `)">{{ unsureExample ? '不看，自己说' : '填入开头' }}</button>
                <button type="button" class="toon-link" :disabled="hinting || !!pendingTurn || sending" @click="askExample">{{ unsureExample ? '还是要看' : '看例句' }}</button>
              </template>
            </div>
            <div v-if="canComplete && lifecycleStatus === 'active'" class="strip good" role="status">
              <p>{{ !inputEnabled ? '补充对话已经结束，点“完成情景”看小结。'
                : extraTurnsRemaining === null ? '沟通目标已达成！' : `沟通目标已达成！还可以再聊 ${extraTurnsRemaining} 轮。` }}{{ over ? `不过例句看了 ${help.usedTasks.length} 个任务，这次不算过关。` : '' }}</p>
              <button type="button" class="toon-key is-go" :disabled="busy || historyLoading || !!pendingTurn" @click="completeLearning">{{ completing ? '正在写小结…' : '完成情景' }}</button>
            </div>
            <div v-if="pendingTurn && !sending" class="strip" role="alert">
              <p>这句话还没确认有没有送到。点“重试”会接着同一次提交，不会重复发送。</p>
              <button type="button" class="toon-link" :disabled="busy" @click="reload">刷新</button>
            </div>
          </template>

          <section v-else-if="lifecycleStatus === 'abandoned'" class="toon-card done">
            <h2>已放弃这次练习</h2>
            <p>对话记录仍然可以查看，想再练一次可以重新开始。</p>
            <div class="ends">
              <button type="button" class="toon-key" :disabled="restarting" @click="again(level)">重新练习</button>
              <button type="button" class="toon-key is-go" @click="backToMap">回地图</button>
            </div>
          </section>

          <section v-else class="toon-card done" aria-label="学习小结">
            <div class="top">
              <span class="seal" :class="{ part: !passed }"><ToonIcon :name="passed ? 'check' : 'flag'" :size="38" :weight="3.4" /></span>
              <div role="status">
                <h2>{{ title }}，{{ passed ? `${level} 难度通过` : '聊完了，还没过关' }}</h2>
                <p v-if="!passed">{{ help.usedTasks.length ? `这次有 ${help.usedTasks.length} 个任务看了例句，${level} 难度过关${help.limit ? `最多看 ${help.limit} 个` : '不能看例句'}。` : '' }}试着用自己的话再来一次，就能过关。</p>
                <p v-if="reported">{{ feedback?.goalCompletionSummary || '情景已完成，进度已保存。' }}</p>
                <p v-else>情景已完成，进度已保存。{{ feedback?.status === 'processing' ? '小结正在生成，可以稍后再看。' : '小结暂时没有生成成功，可以重试。' }}</p>
              </div>
            </div>
            <div v-if="reported && (strengths.length || improvements.length)" class="two">
              <div v-if="strengths.length"><h3>做得好的地方</h3><ul><li v-for="(item, index) in strengths" :key="index">{{ item }}</li></ul></div>
              <div v-if="improvements.length">
                <h3>可以改进</h3>
                <ul>
                  <li v-for="(item, index) in improvements" :key="index">
                    <template v-if="typeof item === 'string'">{{ item }}</template>
                    <template v-else><s v-if="item.original">{{ item.original }}</s> {{ item.suggestion }}</template>
                  </li>
                </ul>
              </div>
            </div>
            <p v-if="reported && feedback?.disclaimer" class="small">{{ feedback.disclaimer }}</p>
            <div class="ends">
              <button v-if="!reported" type="button" class="toon-key" :disabled="feedbackRetrying" @click="recoverFeedback">{{ feedbackRetrying ? '正在检查…' : '检查小结' }}</button>
              <button type="button" class="toon-key" :class="{ 'is-go': !passed }" :disabled="restarting" @click="again(level)">再练一次</button>
              <button v-if="passed && harder" type="button" class="toon-key" :disabled="restarting" @click="again(harder)">挑战 {{ harder }}</button>
              <button type="button" class="toon-key" :class="{ 'is-go': passed }" @click="backToMap">回地图</button>
            </div>
          </section>
        </div>

        <form v-if="unfinished" class="type" @submit.prevent="send">
          <button v-if="dictation.supported" type="button" class="toon-round" :class="{ on: dictation.listening.value }"
            :aria-label="dictation.listening.value ? '正在听，点击结束' : '语音输入'" :title="dictation.listening.value ? '正在听，点击结束' : '语音输入'"
            :disabled="!inputEnabled || !!pendingTurn || busy" @click="dictation.toggle"><ToonIcon name="mic" :size="28" :weight="2.4" /></button>
          <input ref="field" v-model="inputText" class="field" lang="en" aria-label="输入你的英文回答" autocomplete="off" maxlength="1000"
            :placeholder="placeholder" :disabled="!inputEnabled || !!pendingTurn || sending" />
          <button v-if="!canComplete" type="button" class="toon-key" :disabled="!inputEnabled || !!pendingTurn || busy || hinting" @click="askHint">
            {{ hinting ? '正在想…' : '给我提示' }}
          </button>
          <button type="submit" class="toon-key send" :disabled="busy || (!inputEnabled && !pendingTurn)">{{ pendingTurn && !sending ? '重试' : '发送' }}</button>
        </form>
      </main>
    </div>

    <div v-if="opened && lifecycleStatus === 'paused' && !logOpen" class="over" role="dialog" aria-modal="true" aria-label="练习已暂停">
      <section class="toon-card">
        <h2>练习已暂停</h2>
        <p>{{ unsure ? '放弃后不能继续这次练习，对话记录仍会保留。' : '进度已保存，可以从现在的位置接着聊。' }}</p>
        <button ref="resumeKey" type="button" class="toon-key is-go" :disabled="switching" @click="switchLifecycle('resume')">继续练习</button>
        <div class="ends">
          <button type="button" class="toon-key" @click="backToMap">回地图</button>
          <button type="button" class="toon-key" :disabled="switching" @click="abandon">{{ unsure ? '确定放弃' : '放弃练习' }}</button>
        </div>
      </section>
    </div>

    <div v-if="logOpen" class="over side" role="dialog" aria-modal="true" aria-label="对话记录" @click.self="logOpen = false" @keydown.esc="logOpen = false">
      <section class="toon-card">
        <h2>对话记录</h2>
        <p v-if="communicationGoal" class="small" lang="en">{{ communicationGoal }}</p>
        <div ref="logBox" class="log">
          <button v-if="hasEarlierEvents" type="button" class="toon-link" :disabled="historyLoading || busy" @click="loadEarlier">{{ historyLoading ? '正在加载…' : '加载更早的记录' }}</button>
          <p v-if="!messages.length">还没有对话。</p>
          <ul>
            <li v-for="message in messages" :key="`${message.sequenceNo}-${message.role}`" :class="{ me: message.role === 'user' }">
              <small>{{ message.role === 'user' ? '你' : aiRole }}</small>
              <span lang="en">{{ message.text }}</span>
              <button v-if="message.role === 'ai' && canSpeak" type="button" class="toon-link" @click="speak(message.text, SPEED[level])">朗读</button>
              <LineNote v-if="message.role === 'user'" :note="comments[message.sequenceNo]" :busy="commenting === message.sequenceNo"
                :disabled="commenting !== null" @ask="comment(message.sequenceNo)" @keep="addToReview(comments[message.sequenceNo])" />
            </li>
          </ul>
        </div>
        <div class="ends">
          <button type="button" class="toon-key" :disabled="busy || historyLoading" @click="reload">{{ loading ? '正在刷新…' : '刷新' }}</button>
          <button ref="closeKey" type="button" class="toon-key" @click="logOpen = false">关闭</button>
        </div>
      </section>
    </div>

    <!-- The page begins and ends in the light of the door. -->
    <div class="light">
      <section v-if="failure && !opened" class="toon-card">
        <h2>对话没有打开</h2>
        <p role="alert">{{ failure }}</p>
        <div class="ends">
          <button type="button" class="toon-key" @click="router.push('/study')">回地图</button>
          <button type="button" class="toon-key is-go" :disabled="loading" @click="enter">重新加载</button>
        </div>
      </section>
      <p v-else-if="slow && !opened" role="status">正在进门…</p>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, nextTick, onMounted, onUnmounted, ref, watch } from 'vue'
import { onBeforeRouteLeave, useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { commentLine, getCoaching, requestExample, requestHint, type Help, type Hint, type LineComment } from '../../api/coach'
import { setCorrectionReview } from '../../api/corrections'
import {
  changeLifecycle,
  completeInstance,
  createInstance,
  getEarlierEvents,
  getFeedback,
  getInstance,
  retryFeedback,
  submitTurn,
  type CommittedEvent,
  type LearningFeedback,
} from '../../api/learning'
import { useAuthStore } from '../../stores/auth'
import { canSpeak, speak, stopSpeaking, useDictation } from '../../utils/speech'
import { harderThan, SPEED } from '../../world/difficulty'
import { passage } from '../../world/passage'
import { loadPicture, picture } from '../../world/pictures'
import { roomOf } from '../../world/places'
import { useToonStyle } from '../../world/toon'
import ToonIcon from '../../world/ToonIcon.vue'
import LineNote from './LineNote.vue'

type Improvement = string | { original?: string; suggestion?: string }
type Message = { role: 'user' | 'ai'; text: string; sequenceNo: number }
type PendingTurn = { clientTurnKey: string; inputText: string }

useToonStyle()
const route = useRoute()
const router = useRouter()
const auth = useAuthStore()
const instanceId = String(route.params.instanceId)
const calm = window.matchMedia('(prefers-reduced-motion: reduce)').matches

const loading = ref(false)
const sending = ref(false)
const completing = ref(false)
const switching = ref(false)
const failure = ref('')
const busy = computed(() => loading.value || sending.value || completing.value)

// ---- what the server holds
const title = ref('')
const communicationGoal = ref('')
const aiRole = ref('Clerk')
const scenarioId = ref<number | null>(null)
const lifecycleStatus = ref('')
const level = ref('')
const harder = computed(() => harderThan(level.value))
const passed = ref(true)
const completionStatus = ref('')
const taskLabels = ref<{ key: string; label: string }[]>([])
const taskProgress = ref<Record<string, boolean>>({})
const extraTurnsRemaining = ref<number | null>(null)
const canContinue = ref(true)
const messages = ref<Message[]>([])
const hasEarlierEvents = ref(false)
const nextBeforeSequenceNo = ref<number | null>(null)
const feedback = ref<LearningFeedback | null>(null)

const tasks = computed(() => {
  const named = taskLabels.value.filter(({ key }) => key in taskProgress.value)
  const unnamed = Object.keys(taskProgress.value).filter((key) => !named.some((item) => item.key === key))
  return [...named, ...unnamed.map((key) => ({ key, label: key }))]
    .map((item) => ({ ...item, done: Boolean(taskProgress.value[item.key]) }))
})
const unfinished = computed(() => ['active', 'paused'].includes(lifecycleStatus.value))
const canComplete = computed(() => unfinished.value
  && (['ready_to_complete', 'completed'].includes(completionStatus.value)
    || (tasks.value.length > 0 && tasks.value.every((task) => task.done))))
const inputEnabled = computed(() => lifecycleStatus.value === 'active' && canContinue.value)

function toMessages(events: CommittedEvent[]) {
  return events.flatMap(({ sequenceNo, inputText: said, presentationText }) => {
    const rows: Message[] = []
    if (said) rows.push({ role: 'user', text: said, sequenceNo })
    if (presentationText) rows.push({ role: 'ai', text: presentationText, sequenceNo })
    return rows
  })
}

/** Returns whether the server answered. Before the room is open the light shows the error, later a message does. */
async function reload() {
  loading.value = true
  failure.value = ''
  try {
    const { data } = await getInstance(instanceId)
    title.value = data.title || ''
    room.value = roomOf(data.place || '')
    communicationGoal.value = data.communicationGoal || ''
    lifecycleStatus.value = data.lifecycleStatus || ''
    level.value = data.level
    passed.value = data.passed !== false
    completionStatus.value = data.completionStatus || ''
    aiRole.value = data.aiRole || 'Clerk'
    scenarioId.value = data.scenarioId
    taskLabels.value = data.taskLabels || []
    taskProgress.value = (data.taskProgress as Record<string, boolean>) || {}
    messages.value = toMessages(data.recentEvents || [])
    hasEarlierEvents.value = Boolean(data.hasEarlierEvents)
    nextBeforeSequenceNo.value = data.nextBeforeSequenceNo ?? null
    if (typeof data.extraTurnsRemaining === 'number') extraTurnsRemaining.value = data.extraTurnsRemaining
    if (typeof data.canContinue === 'boolean') canContinue.value = data.canContinue
    // The summary shows its own way to try again.
    if (data.lifecycleStatus === 'completed') feedback.value = await getFeedback(instanceId).then((res) => res.data, () => feedback.value)
    return true
  } catch (e) {
    failure.value = e instanceof Error ? e.message : '请稍后重试'
    if (opened.value) ElMessage.error(failure.value)
    return false
  } finally {
    loading.value = false
  }
}

// ---- in and out through the light
const room = ref('')
const opened = ref(false)
const leaving = ref(false)
const slow = ref(false)
const timers: number[] = []
const later = (run: () => void, ms: number) => { timers.push(window.setTimeout(run, ms)) }

async function enter() {
  if (!await reload()) return
  // Without its picture the conversation still works on a plain background.
  await loadPicture(room.value).catch(() => {})
  opened.value = true
  later(() => {
    write()
    focusField()
  }, calm ? 0 : 450)
}
const backToMap = () => router.push('/study')
onBeforeRouteLeave(async (to) => {
  if (to.name !== 'study' || !opened.value) return
  leaving.value = true
  await new Promise<void>((resolve) => later(resolve, calm ? 0 : 340))
  passage.lit = true
})

const restarting = ref(false)
async function again(at: string) {
  if (restarting.value || scenarioId.value === null) return
  restarting.value = true
  try {
    const { data } = await createInstance(scenarioId.value, at)
    await router.push(`/instances/${data.instanceId}`)
  } catch (e) {
    ElMessage.error(e instanceof Error ? e.message : '重新开始失败，请重试')
  } finally {
    restarting.value = false
  }
}

// ---- the other person's line is written letter by letter
const lastLine = computed(() => messages.value.filter((message) => message.role === 'ai').pop())
const line = computed(() => lastLine.value?.text ?? '')
const written = ref(0)
let pen: number | undefined
function write() {
  clearInterval(pen)
  written.value = calm ? line.value.length : 0
  pen = window.setInterval(() => {
    if (written.value >= line.value.length) clearInterval(pen)
    else written.value += 1
  }, 24)
}
watch(() => lastLine.value?.sequenceNo, () => {
  if (!opened.value) return
  cards.value?.scrollTo({ top: 0 })
  write()
})

/** What the learner said last. While it is on its way it has no number yet and cannot be commented on. */
const said = computed(() => {
  if (sending.value && pendingTurn.value) return { text: pendingTurn.value.inputText, sequenceNo: null }
  const own = messages.value.filter((message) => message.role === 'user').pop()
  return own && { text: own.text, sequenceNo: own.sequenceNo as number | null }
})

// ---- speaking and typing
const field = ref<HTMLInputElement>()
const inputText = ref('')
const pendingKey = `awe_pending_turn:${auth.userId}:${instanceId}`
const pendingTurn = ref<PendingTurn | null>(null)
try {
  const stored = JSON.parse(sessionStorage.getItem(pendingKey) || 'null')
  if (stored && typeof stored.clientTurnKey === 'string' && typeof stored.inputText === 'string') pendingTurn.value = stored
} catch { /* A damaged local draft is not authoritative state. */ }

const dictation = useDictation(
  (text) => { inputText.value = [inputText.value.trim(), text].filter(Boolean).join(' ') },
  (message) => ElMessage.warning(message),
)
const placeholder = computed(() => (dictation.listening.value ? '正在听…'
  : inputEnabled.value ? '用英语回答，按回车发送'
    : lifecycleStatus.value === 'active' ? '沟通目标已达成，请完成情景' : ''))

/** On a phone this would open the keyboard over the picture. */
function focusField() {
  if (window.matchMedia('(pointer: fine)').matches) void nextTick(() => field.value?.focus())
}
function fill(text: string) {
  inputText.value = text
  void nextTick(() => field.value?.focus())
}
function forgetPending() {
  sessionStorage.removeItem(pendingKey)
  pendingTurn.value = null
}

async function send() {
  if (busy.value) return
  if (!pendingTurn.value && (!inputEnabled.value || !inputText.value.trim())) {
    ElMessage.warning('请输入英文内容')
    return
  }
  dictation.cancel()
  stopSpeaking()
  if (!pendingTurn.value) {
    const draft = { clientTurnKey: crypto.randomUUID(), inputText: inputText.value.trim() }
    // Store before sending so a page reload can recover an uncertain response.
    sessionStorage.setItem(pendingKey, JSON.stringify(draft))
    pendingTurn.value = draft
  }
  sending.value = true
  try {
    await submitTurn(instanceId, pendingTurn.value)
    forgetPending()
    inputText.value = ''
    hint.value = null
    unsureExample.value = false
    // Read committed history instead of appending a potentially replayed reply twice.
    await reload()
  } catch (e) {
    const { code } = e as Error & { code?: string }
    if (['PROPOSAL_REJECTED', 'VALIDATION_ERROR', 'SENSITIVE_WORD', 'AI_DAILY_LIMIT', 'GOAL_REACHED', 'INSTANCE_NOT_ACTIVE'].includes(code || '')) {
      forgetPending()
      await reload()
    }
    ElMessage.error(e instanceof Error ? e.message : '提交失败')
  } finally {
    sending.value = false
    focusField()
  }
}

// ---- the coach
const hint = ref<Hint | null>(null)
const help = ref<Help>({ usedTasks: [], limit: 0, free: false })
const hinting = ref(false)
/** One more model answer would cost the pass, so the first click only asks. */
const unsureExample = ref(false)
const over = computed(() => !help.value.free && help.value.usedTasks.length > help.value.limit)
const helpNote = computed(() => {
  const { usedTasks, limit, free } = help.value
  if (free) return '这个难度已经通过了，例句可以随便看。'
  if (over.value) return '例句看得有点多，这次不算过关。可以先聊完，再重新练一次。'
  if (unsureExample.value) return '再看这个例句，这次就不算过关了，不过对话还能继续。'
  if (!limit) return `${level.value} 难度要全靠自己说，看了例句就不算过关。`
  return `例句最多看 ${limit} 个任务才算过关，已看 ${usedTasks.length} 个。`
})
const cards = ref<HTMLElement>()
const comments = ref<Record<number, LineComment>>({})
const commenting = ref<number | null>(null)

async function loadCoaching() {
  try {
    const data = await getCoaching(instanceId)
    help.value = data.help
    comments.value = Object.fromEntries(data.comments.map((item) => [item.sequenceNo, item]))
  } catch {
    // The conversation works without it, and asking again returns the stored result.
  }
}
const askHint = () => fetchHint(requestHint)
function askExample() {
  const { usedTasks, limit, free } = help.value
  if (!free && usedTasks.length === limit && !usedTasks.includes(hint.value!.task) && !unsureExample.value) unsureExample.value = true
  else void fetchHint(requestExample)
}
async function fetchHint(request: typeof requestHint) {
  if (hinting.value) return
  hinting.value = true
  try {
    hint.value = await request(instanceId)
    help.value = hint.value.help
    unsureExample.value = false
    // On a small screen the cards may already fill the space above the field.
    await nextTick()
    cards.value?.scrollTo({ top: cards.value.scrollHeight })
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

// ---- the record of the conversation
const logOpen = ref(false)
const logBox = ref<HTMLElement>()
const closeKey = ref<HTMLButtonElement>()
const historyLoading = ref(false)
watch(logOpen, async (isOpen) => {
  await nextTick()
  if (!isOpen) return
  closeKey.value?.focus()
  if (logBox.value) logBox.value.scrollTop = logBox.value.scrollHeight
})
async function loadEarlier() {
  if (historyLoading.value || loading.value || nextBeforeSequenceNo.value === null) return
  historyLoading.value = true
  try {
    const { data } = await getEarlierEvents(instanceId, nextBeforeSequenceNo.value)
    messages.value = [...toMessages(data.items), ...messages.value]
    hasEarlierEvents.value = data.hasMore
    nextBeforeSequenceNo.value = data.nextBeforeSequenceNo
  } catch (e) {
    ElMessage.error(e instanceof Error ? e.message : '历史加载失败，请重试')
  } finally {
    historyLoading.value = false
  }
}

// ---- pausing, giving up, finishing
const unsure = ref(false)
const resumeKey = ref<HTMLButtonElement>()
const covered = computed(() => logOpen.value || lifecycleStatus.value === 'paused')
watch(() => opened.value && lifecycleStatus.value, async (status) => {
  unsure.value = false
  await nextTick()
  if (status === 'paused') resumeKey.value?.focus()
})

async function switchLifecycle(action: 'pause' | 'resume' | 'abandon') {
  if (switching.value) return
  switching.value = true
  stopSpeaking()
  dictation.cancel()
  try {
    await changeLifecycle(instanceId, action)
  } catch (e) {
    ElMessage.error(e instanceof Error ? e.message : '操作失败，请稍后再试')
  } finally {
    // Another tab may have changed the state, so always show what the server holds.
    await reload()
    switching.value = false
    if (action === 'resume') focusField()
  }
}
/** Giving up cannot be undone, so the first click only asks. */
function abandon() {
  if (unsure.value) void switchLifecycle('abandon')
  else unsure.value = true
}

const feedbackRetrying = ref(false)
const reported = computed(() => feedback.value?.status === 'generated')
const strengths = computed(() => (Array.isArray(feedback.value?.strengths) ? feedback.value.strengths.map(String) : []))
const improvements = computed(() => (Array.isArray(feedback.value?.improvements) ? feedback.value.improvements as Improvement[] : []))

async function completeLearning() {
  completing.value = true
  stopSpeaking()
  try {
    feedback.value = (await completeInstance(instanceId)).data
  } catch (e) {
    ElMessage.error(e instanceof Error ? e.message : '完成失败')
  } finally {
    await reload()
    completing.value = false
  }
}
async function recoverFeedback() {
  if (feedbackRetrying.value) return
  feedbackRetrying.value = true
  try {
    feedback.value = (await retryFeedback(instanceId)).data
  } catch (e) {
    ElMessage.error(e instanceof Error ? e.message : '小结生成失败，请稍后再试')
  } finally {
    feedbackRetrying.value = false
  }
}

onMounted(() => {
  if (pendingTurn.value) inputText.value = pendingTurn.value.inputText
  later(() => { slow.value = true }, 900)
  void enter()
  void loadCoaching()
})
onUnmounted(() => {
  timers.forEach(clearTimeout)
  clearInterval(pen)
  stopSpeaking()
})
</script>

<style scoped>
/* clip instead of hidden: focusing the field while the cards slide in must not scroll this box */
.stage { height: 100vh; height: 100dvh; min-height: 520px; overflow: clip; background: #3a2519 }
h1, h2, h3, p { margin: 0 }
.sr { position: absolute; width: 1px; height: 1px; overflow: hidden; clip-path: inset(50%) }

/* The picture always fills the window. Walking on into the room ends the movement that began on the map. */
.room { position: absolute; left: 50%; top: 0; width: max(100vw, 177.78vh); width: max(100vw, 177.78dvh, 925px); aspect-ratio: 16 / 9; transform: translateX(-50%); transform-origin: 50% 42%; transition: transform 1.1s cubic-bezier(0.12, 0.7, 0.3, 1) }
.open .room { transform: translateX(-50%) scale(1.06) }
.room img { display: block; width: 100%; height: 100% }
.fire { position: absolute; left: 74%; top: 30%; width: 25%; height: 40%; background: radial-gradient(closest-side, #ffb04d8c, #ff9a3c33 55%, #ff9a3c00); mix-blend-mode: screen; animation: fire 2.7s ease-in-out infinite }
@keyframes fire { 0%, 100% { opacity: 0.35 } 22% { opacity: 0.75 } 41% { opacity: 0.45 } 63% { opacity: 0.9 } 80% { opacity: 0.5 } }
.veil { position: absolute; inset: 0; background: linear-gradient(#2b1f1800 42%, #2b1f1899) }
.light { position: absolute; inset: 0; z-index: 420; display: grid; place-items: center; padding: 20px; font-size: 22px; color: var(--soft); background: #ffefc2; transition: opacity 0.34s ease-in }
.light section { max-width: 460px; padding: 24px 28px 28px; font-size: 16px; color: var(--ink); text-align: center }
.open .light { opacity: 0; pointer-events: none; transition: opacity 0.7s ease-out }

.talk { position: absolute; inset: 0; display: flex; flex-direction: column; justify-content: space-between; gap: 8px; padding: 20px 26px 0; pointer-events: none }
.talk > header { flex: none; display: flex; justify-content: space-between; align-items: flex-start; gap: 12px; animation: down 0.42s 0.3s cubic-bezier(0.2, 1.4, 0.4, 1) both }
.talk .toon-panel, .cards > *, .type { pointer-events: auto }
.toon-panel { flex: none }
.toon-panel:disabled { opacity: 0.6 }
.pair { flex: none; display: flex; gap: 10px; white-space: nowrap }
@keyframes up { from { opacity: 0; transform: translateY(46px) } }
@keyframes down { from { opacity: 0; transform: translateY(-46px) } }

.goals { flex: 0 1 auto; flex-wrap: wrap; justify-content: center; gap: 2px 16px; min-width: 0; max-width: 680px; height: auto; min-height: 56px; padding: 7px 18px }
.goals h1 { font-size: 18px; font-weight: 900; letter-spacing: 0.04em }
.goals small { margin-left: 8px; padding: 1px 8px; font-size: 15px; letter-spacing: 0; background: var(--yellow); border: 2px solid var(--ink); border-radius: 9px 8px 10px 7px }
.goals p { flex: 0 1 auto; min-width: 0; font-size: 14px; font-weight: 600; line-height: 1.35; color: var(--soft) }
.goals ul { flex: 1 1 100%; display: flex; flex-wrap: wrap; justify-content: center; gap: 2px 16px; margin: 0; padding: 0; list-style: none }
.goals li { display: flex; align-items: center; gap: 7px; color: var(--soft) }
.goals li b { flex: none; display: grid; place-items: center; width: 22px; height: 22px; color: #fff; background: #fffaf0; border: 2.5px solid var(--ink); border-radius: 8px 7px 9px 6px }
.goals li.ok { color: var(--ink) }
.goals li.ok b { background: var(--on); animation: stamp 0.45s cubic-bezier(0.2, 2.4, 0.4, 1) }
@keyframes stamp { from { transform: scale(1.9) rotate(-14deg) } }

.low { display: flex; flex-direction: column; width: 100%; max-width: 1020px; min-height: 0; margin: 0 auto; padding-bottom: 24px; animation: up 0.42s 0.3s cubic-bezier(0.2, 1.4, 0.4, 1) both }
/* Only the cards scroll. The padding keeps the name tag and the shadows inside the scrolling box. */
.cards { display: flex; flex-direction: column; gap: 14px; min-height: 0; padding: 26px 10px 14px; overflow: hidden auto; scrollbar-width: thin }
.cards > * { flex: none }
.box { padding: 28px 30px 16px }
.who { position: absolute; left: 30px; top: -23px; max-width: calc(100% - 60px); padding: 2px 22px 3px; overflow: hidden; white-space: nowrap; text-overflow: ellipsis; font-size: 20px; font-weight: 900; color: #fff7e2; background: var(--blue) var(--paper); background-blend-mode: multiply; border: 3px solid var(--ink); border-radius: 15px 13px 16px 12px; transform: rotate(-1.5deg) }
.line { display: flex; align-items: flex-start; gap: 18px }
.line p { flex: 1; min-width: 0; min-height: 2.7em; font-size: 27px; line-height: 1.35; text-wrap: pretty; white-space: pre-line; overflow-wrap: anywhere }
.line p.long { max-height: 30vh; overflow: auto; font-size: 20px }
.rest { visibility: hidden }
.dots i { display: inline-block; width: 11px; height: 11px; margin-right: 8px; border-radius: 50%; background: var(--ink); animation: hop 0.9s infinite }
.dots i:nth-child(2) { animation-delay: 0.15s }
.dots i:nth-child(3) { animation-delay: 0.3s }
@keyframes hop { 0%, 60%, 100% { transform: none; opacity: 0.35 } 30% { transform: translateY(-7px); opacity: 1 } }
.mine { display: flex; flex-wrap: wrap; align-items: center; gap: 6px 14px; margin-top: 8px; padding-top: 10px; border-top: 2px dashed #cdb27a; font-size: 17px }
.mine p { flex: 1 1 260px; min-width: 0; font-weight: 600; overflow-wrap: anywhere }
.mine p span:first-child { margin-right: 8px; color: var(--soft) }

.strip { display: flex; flex-wrap: wrap; align-items: center; gap: 8px 16px; padding: 9px 18px; background: #f9e6a8 var(--paper); background-blend-mode: multiply; border: 3px solid var(--ink); border-radius: 20px 17px 21px 16px }
.strip p { flex: 1 1 300px }
.strip em { display: block; font-style: normal; font-size: 20px }
.strip small { display: block; font-size: 14.5px; font-weight: 600; color: var(--soft) }
.strip .warn { font-weight: 900; color: #a03325 }
.strip.good { background-color: #cfe3a4 }
.strip .toon-key { width: 160px; height: 46px; margin-bottom: 6px; font-size: 18px }

.type { flex: none; display: flex; align-items: center; gap: 12px; padding: 0 10px }
.type .toon-round { width: 58px; height: 58px }
.type .toon-round.on { color: #fff8e6; background-color: var(--red) }
.type .toon-round:disabled { filter: grayscale(1); opacity: 0.7 }
.field { flex: 1; min-width: 0; height: 58px; padding: 0 20px; font: inherit; font-size: 19px; color: var(--ink); background: #fffdf6; border: 3.5px solid var(--ink); border-radius: 20px 17px 21px 16px; box-shadow: inset 0 3px 0 #2b1f181a }
.field::placeholder { color: #7d6c58; font-weight: 600; opacity: 1 }
.field:disabled { background: #e9dfc8 }
.type .toon-key { flex: none; width: 128px; height: 56px; margin-bottom: 6px }
.type .send { font-size: 19px; color: #fff8e6; background-color: var(--red); text-shadow: 0 2px 0 #6d1f12 }

.done { padding: 24px 30px 26px }
.done h2, .over h2, .light h2 { font-size: 28px; line-height: 1.3; font-weight: 900; letter-spacing: 0.05em }
.done p { font-weight: 600 }
.top { display: flex; align-items: center; gap: 18px }
.seal { flex: none; display: grid; place-items: center; width: 68px; height: 68px; color: #fff; background: var(--on); border: 4px solid var(--ink); border-radius: 50%; transform: rotate(-8deg); animation: stamp 0.5s 0.2s cubic-bezier(0.2, 2.4, 0.4, 1) backwards }
.seal.part { background: #d99a2b }
.two { display: grid; grid-template-columns: repeat(auto-fit, minmax(280px, 1fr)); gap: 8px 30px; margin-top: 14px }
.two h3 { font-size: 17px; font-weight: 900 }
.two ul { margin: 0; padding-left: 20px; font-weight: 600; overflow-wrap: anywhere }
.two s { color: var(--soft) }
.toon .small { margin-top: 8px; font-size: 14px; font-weight: 600; color: var(--soft) }
.ends { display: flex; flex-wrap: wrap; justify-content: flex-end; gap: 14px 16px; margin-top: 18px }
.ends .toon-key { flex: 0 1 190px; height: 54px; font-size: 18px }

.over { position: absolute; inset: 0; z-index: 380; display: grid; place-items: center; padding: 20px; background: #2b1f1899 }
.over section { width: 100%; max-width: 480px; padding: 26px 28px 30px }
.over p { font-weight: 600 }
.over section > .toon-key { margin-top: 16px }
.over .ends .toon-key { flex: 1 1 0; font-size: 17px }
.over.side { place-items: stretch end }
.over.side section { display: flex; flex-direction: column; min-height: 0; max-height: 100%; box-sizing: border-box; animation: slide 0.3s cubic-bezier(0.2, 0.9, 0.3, 1) }
@keyframes slide { from { transform: translateX(110%) } }
.log { flex: 1; min-height: 0; margin-top: 12px; padding-right: 8px; overflow: auto; overscroll-behavior: contain; scrollbar-width: thin }
.log ul { margin: 0; padding: 4px 0 0; list-style: none }
.log li { display: flex; flex-wrap: wrap; align-items: center; gap: 4px 12px; margin-bottom: 12px; padding: 8px 14px 10px; font-weight: 600; background: #fffdf6; border: 2px solid #cdb27a; border-radius: 14px }
.log li.me { margin-left: 32px; background: #dcebf0; border-color: #8fb6c6 }
.log li > span { flex: 1 1 220px; min-width: 0; white-space: pre-line; overflow-wrap: anywhere }
.log small { flex: 1 1 100%; font-size: 14px; color: var(--soft) }

@media (max-width: 960px) {
  .goals p { display: none }
}
@media (max-width: 760px) {
  .talk { padding: 14px 12px 0 }
  .wide { display: none }
  .talk > header { flex-wrap: wrap }
  .pair .toon-panel { padding: 0 14px }
  .goals { order: 3; flex: 1 1 100%; min-height: 0; padding: 5px 12px; font-size: 15px }
  .low { padding-bottom: 14px }
  .cards { gap: 11px; padding: 24px 2px 12px }
  .box { padding: 24px 18px 13px }
  .who { left: 20px; font-size: 18px }
  .line { gap: 10px }
  .line p { font-size: 21px }
  .line p.long { font-size: 18px }
  .mine { font-size: 16px }
  .type { flex-wrap: wrap; gap: 10px; padding: 0 2px }
  .field { order: -1; flex: 1 1 100%; height: 54px; font-size: 17px }
  .type .toon-round { width: 52px; height: 50px }
  .type .toon-key { flex: 1; width: auto; height: 50px }
  .done { padding: 20px 20px 24px }
  .done h2, .over h2, .light h2 { font-size: 24px }
  .ends .toon-key { flex: 1 1 120px }
  .over.side { padding: 12px }
}
@media (max-height: 720px) {
  .talk { padding-top: 14px }
  .low { padding-bottom: 14px }
  .cards { gap: 11px }

  .line p { min-height: 1.35em; font-size: 24px }
  .line p.long { font-size: 18px }
}
@media (max-height: 720px) and (max-width: 760px) {
  .line p { font-size: 20px }
}
@media (prefers-reduced-motion: reduce) {
  .room, .light, .open .light { transition: none }
  .talk > header, .low, .fire, .seal, .goals li.ok b, .dots i, .over.side section { animation: none }
}
</style>
