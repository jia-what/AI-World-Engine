<template>
  <div class="toon flight" :class="{ tall: paper && !intro && !checking && item.part.body }"
    :style="{ '--cam': `${altitude * STEP}vh`, '--far': `${altitude * STEP * 0.55}vh`, '--near': `${altitude * STEP * 1.35}vh`, '--time': `${time}ms` }">
    <!-- The higher the balloon, the later in the year and in the day. -->
    <div class="air" aria-hidden="true">
      <i class="dusk" :style="{ opacity: altitude > 2 ? 1 : 0 }" />
      <i class="frost" :style="{ opacity: altitude > 7 ? 1 : 0 }" />
      <i class="night" :style="{ opacity: altitude > 12 ? 1 : 0 }" />
      <svg class="aurora" :class="{ on: altitude > 17 }" viewBox="0 0 100 60" preserveAspectRatio="none">
        <defs>
          <linearGradient id="aurora-light" x1="0" y1="1" x2="0" y2="0">
            <stop offset="0" stop-color="#7dffc4" stop-opacity="0" /><stop offset="0.12" stop-color="#7dffc4" stop-opacity="0.95" />
            <stop offset="0.45" stop-color="#4fd0dc" stop-opacity="0.55" /><stop offset="0.75" stop-color="#a77bff" stop-opacity="0.35" /><stop offset="1" stop-color="#a77bff" stop-opacity="0" />
          </linearGradient>
        </defs>
        <g v-for="(rays, i) in AURORA" :key="i"><rect v-for="(ray, n) in rays" :key="n" v-bind="ray" fill="url(#aurora-light)" /></g>
      </svg>
    </div>
    <div class="layer far" aria-hidden="true">
      <img v-for="(cloud, i) in FAR" :key="i" class="cloud" :src="picture(cloud.name)" alt="" draggable="false" :style="cloud.style" />
    </div>
    <div class="layer" aria-hidden="true">
      <LivePicture class="meadow" name="landA0" />
      <img v-for="isle in ISLES" :key="isle.name" class="isle" :src="picture(isle.name)" alt="" draggable="false" :style="{ '--at': `${isle.at * STEP}vh` }" />
    </div>
    <div class="balloon" :class="{ aside: !paper }" aria-hidden="true">
      <i :key="burst" class="glow" :class="{ on: burst }" />
      <img :src="picture('balloon')" alt="" draggable="false" />
    </div>
    <div class="layer near" aria-hidden="true">
      <img v-for="(cloud, i) in NEAR" :key="i" class="cloud" :src="picture(cloud.name)" alt="" draggable="false" :style="cloud.style" />
    </div>

    <div v-if="paper" class="meter" aria-hidden="true">
      <div>
        <i v-for="n in TOP + 1" :key="n" :class="{ long: n % 5 === 1 }" :style="{ bottom: `${(n - 1) / TOP * 100}%` }"><b v-if="n % 5 === 1">{{ LEVELS[(n - 1) / 5] }}</b></i>
        <span :style="{ bottom: `${altitude / TOP * 100}%` }" />
      </div>
    </div>

    <template v-if="paper">
      <button type="button" class="toon-panel is-yellow leave" :disabled="submitting" @click="land"><ToonIcon name="back" :size="22" :weight="3" />先停一下</button>
      <main class="desk">
        <Transition name="pass" mode="out-in">
          <section v-if="intro" :key="`intro${paper.stage}`" class="toon-card sheet" :aria-label="STAGES[paper.stage - 1]">
            <p class="count">{{ STAGES[paper.stage - 1] }}<small>共三段</small></p>
            <h1 ref="heading" tabindex="-1">{{ wind }}</h1>
            <p>{{ paper.stage === 3 ? '最后一段，题型和刚才一样。' : '' }}先读一则通知，再填一篇短文{{ dialogues ? '，最后听两段小对话' : '' }}，大约 {{ dialogues && listening ? 6 : 4 }} 分钟。</p>
            <template v-if="dialogues && sound">
              <p>对话由浏览器朗读，每段最多听两遍。先试一下声音：</p>
              <div class="tries">
                <button type="button" class="toon-link" @click="trySound"><ToonIcon name="sound" :size="20" />{{ playing ? '正在播放…' : '试听一句' }}</button>
                <button type="button" class="toon-link" :aria-pressed="!listening" @click="listening = !listening">{{ listening ? '现在不方便听，跳过听力' : '已跳过听力，点这里恢复' }}</button>
              </div>
            </template>
            <p v-else-if="dialogues">这个浏览器读不出英语，听力题会跳过，不影响评级。想测听力可以换用 Edge 浏览器。</p>
            <button type="button" class="toon-key is-go" @click="takeOff">继续飞</button>
          </section>

          <section v-else-if="!checking" :key="item.part.kind === 'cloze' ? `text${paper.stage}` : `${paper.stage}-${at}`" class="toon-card sheet" :aria-label="`第 ${at + 1} 题`">
            <p class="count">{{ STAGES[paper.stage - 1] }} · {{ KINDS[item.part.kind] }}<small>第 {{ at + 1 }} / {{ items.length }} 题</small></p>
            <LevelText v-if="item.part.body && item.part.kind !== 'dialogue'" :kind="item.part.kind" :body="item.part.body" :now="item.place"
              :words="wordsOf(item)" @pick="go(at - item.place + $event)" />
            <div v-else-if="item.part.kind === 'dialogue'" class="player">
              <button type="button" class="toon-round" :class="{ playing }" :disabled="playing || heard >= 2" aria-label="播放对话" @click="play"><ToonIcon :name="playing ? 'sound' : 'play'" :size="26" :weight="3" /></button>
              <p role="status">{{ playing ? '正在播放…' : ['点按钮听对话，可以先看题目', '还可以再听一遍', '两遍都听完了'][heard] }}</p>
              <button type="button" class="toon-link" @click="skipListening">听不到，跳过听力</button>
            </div>
            <h1 ref="heading" :key="at" tabindex="-1" :class="{ minor: item.part.body }" :lang="item.part.kind === 'cloze' ? undefined : 'en'">{{ item.part.kind === 'cloze' ? `第 ${item.place + 1} 空填什么？` : item.question.prompt }}</h1>
            <div class="options" :class="{ pairs: item.part.kind === 'cloze' }">
              <button v-for="(option, index) in item.question.options" :key="index" type="button" class="toon-key option" lang="en"
                :class="{ chosen: answer === index }" :aria-pressed="answer === index" @click="choose(index)">
                <b aria-hidden="true">{{ 'ABCD'[index] }}</b><span>{{ option }}</span>
              </button>
            </div>
            <div class="foot">
              <button type="button" class="toon-link" :disabled="!at" @click="go(at - 1)">上一题</button>
              <button type="button" class="toon-link" @click="skip">{{ answer === null ? '不确定，先跳过' : '清除选择，跳过' }}</button>
              <button v-if="answer !== null" type="button" class="toon-link" @click="go(at + 1)">下一题</button>
              <button v-else-if="reviewed" type="button" class="toon-link" @click="go(items.length)">回到检查</button>
            </div>
          </section>

          <section v-else :key="`check${paper.stage}`" class="toon-card sheet" aria-label="提交前检查">
            <h1 ref="heading" tabindex="-1">{{ blank ? `还有 ${blank} 题没有作答` : '这一段都答完了' }}</h1>
            <p>{{ blank ? '不会的可以留空，不用猜，这样结果更准确。' : '' }}点题号可以回去看，交上去以后就不能再改了。</p>
            <div class="numbers" :class="{ tens: items.length > 8 }">
              <button v-for="(entry, i) in items" :key="i" type="button" :class="{ empty: answers[entry.index] === null }"
                :aria-label="`第 ${i + 1} 题，${answers[entry.index] === null ? '未作答' : '已作答'}`" :disabled="submitting" @click="go(i)">{{ i + 1 }}</button>
            </div>
            <p v-if="dialogues && !listening">听力题已跳过，这次结果不含听力。<button v-if="sound" type="button" class="toon-link" :disabled="submitting" @click="resumeListening">恢复听力题</button></p>
            <button type="button" class="toon-key is-go" :disabled="submitting" @click="submit">{{ submitting ? '正在看风向…' : paper.stage < 3 ? '交这一段，继续飞' : '交卷，准备降落' }}</button>
          </section>
        </Transition>
      </main>
    </template>

    <template v-else>
      <TravelBars />
      <main class="desk with-bars" :class="{ arriving }">
        <p v-if="loading" class="toon-panel" role="status">正在准备热气球…</p>
        <section v-else-if="error" class="toon-card sheet">
          <h1>加载失败</h1>
          <p role="alert">{{ error }}</p>
          <button type="button" class="toon-key is-go" @click="load">重新加载</button>
        </section>

        <section v-else-if="!result" class="toon-card sheet">
          <h1>坐热气球，测测你的水平</h1>
          <p>26 道选择题，分三段飞，大约 16 分钟，能测出 A1 到 C1 及以上。第一段先估计你的水平，后两段跟着你的表现升高或降低难度。</p>
          <p>有选词、短文填空、读通知和听对话，请准备好耳机或打开声音。暂时不能听也可以测，听力题会跳过。</p>
          <p>不会的可以留空，不用猜。结果只用来推荐对话的难度，不会锁定任何情景。</p>
          <TestKeys :unfinished="unfinished" :busy="starting" @start="start" @quit="quit" />
        </section>

        <section v-else class="toon-card sheet result">
          <h1 ref="heading" tabindex="-1">你的水平：{{ result.level }}{{ result.level === 'C1' ? ' 及以上' : '' }}</h1>
          <p>停在了{{ NAMES[LEVELS.indexOf(result.level)] }}。答对 {{ result.correct }} / {{ result.total }} 题，{{ new Date(result.finishedAt).toLocaleString('zh-CN') }}</p>
          <ul class="scores">
            <li v-for="skill in result.skills" :key="skill.name">
              <b>{{ SKILLS[skill.name] }}</b>
              <span class="toon-bar" aria-hidden="true"><i v-for="n in skill.total" :key="n" :class="{ done: n <= skill.correct }" /></span>
              <span>{{ skill.correct }} / {{ skill.total }}</span>
            </li>
            <li v-if="staged && !result.listening"><b>听力</b><span class="wide">这次没有测</span></li>
          </ul>
          <ol v-if="staged" class="route" aria-label="三段的难度">
            <li v-for="stage in result.stages" :key="stage.stage"><b>{{ stage.level ?? (stage.total > 8 ? 'A1–C1' : 'A1–B2') }}</b>{{ ['起飞', '爬升', '定高'][stage.stage - 1] }} {{ stage.correct }}/{{ stage.total }}</li>
          </ol>

          <h2>对话会先选好 {{ result.level }} 难度</h2>
          <p>每次开始前都能自己换。觉得吃力就降一级，太轻松就升一级。</p>
          <div class="picks">
            <RouterLink to="/study"><ToonIcon name="map" :size="22" />去地图闯关</RouterLink>
            <RouterLink to="/scenarios"><ToonIcon name="talk" :size="22" />自己挑情景</RouterLink>
          </div>
          <TestKeys :unfinished="unfinished" :busy="starting" :level="result.level" @start="start" @quit="quit" />

          <details>
            <summary>查看答案和解析</summary>
            <p v-if="skipped" class="small">有 {{ skipped }} 题没有作答，这些题不公布答案，以后测试还可能遇到。</p>
            <section v-for="(part, i) in result.parts" :key="i" class="part">
              <h3>{{ KINDS[part.kind] }}<template v-if="part.level"> · {{ part.level }}</template>
                <button v-if="part.kind === 'dialogue' && sound" type="button" class="toon-link" @click="replay(part)">听一遍</button></h3>
              <LevelText v-if="part.body" :kind="part.kind" :body="part.body" :words="part.questions.map((item) => item.options[item.answer ?? -1])" />
              <div v-for="(item, n) in part.questions" :key="item.number" class="answer">
                <p v-if="part.kind === 'cloze'">第 {{ n + 1 }} 空</p>
                <p v-else lang="en">{{ item.prompt }}</p>
                <p v-if="item.answer === null || item.chosen === null" class="blank">没有作答</p>
                <p v-else>
                  <template v-if="item.chosen !== item.answer">你的答案：<span lang="en">{{ item.options[item.chosen] }}</span>；</template>
                  正确答案：<strong lang="en">{{ item.options[item.answer] }}</strong>
                  <b v-if="item.chosen === item.answer" class="right"><ToonIcon name="check" :size="16" :weight="4" />答对</b>
                </p>
                <p v-if="item.explanation" class="small">{{ item.explanation }}</p>
              </div>
            </section>
          </details>
          <p class="small">{{ staged ? '水平取后两段里答对约三分之二的最高一级。' : '' }}这是练习用的参考结果，不等于正式考试成绩。</p>
        </section>
      </main>
    </template>
  </div>
</template>

<script setup lang="ts">
import { computed, nextTick, onMounted, onUnmounted, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { abandonLevelTest, getLevelOverview, startLevelTest, submitLevelStage, type LevelPaper, type LevelPart, type LevelQuestion, type LevelResult } from '../../api/levelTest'
import { play as ring } from '../../sound'
import { useAuthStore } from '../../stores/auth'
import { canSpeakEnglish, speakDialogue, stopSpeaking } from '../../utils/speech'
import { SPEED } from '../../world/difficulty'
import LivePicture from '../../world/LivePicture.vue'
import { loadPictures, picture } from '../../world/pictures'
import ToonIcon from '../../world/ToonIcon.vue'
import TravelBars from '../../world/TravelBars.vue'
import LevelText from './LevelText.vue'
import TestKeys from './TestKeys.vue'

/** One unit of height in percent of the window. A level is five units. */
const STEP = 34
/** C1 stands for everything from there on. */
const LEVELS = ['A1', 'A2', 'B1', 'B2', 'C1']
const TOP = LEVELS.length * 5 - 1
const NAMES = ['湖畔绿野', '红叶岛', '雪屋岛', '观星岛', '极光岛']
const STAGES = ['第一段：起飞', '第二段：爬升', '第三段：定高']
const KINDS = { use: '选词', cloze: '填短文', notice: '读通知', dialogue: '听对话' }
const SKILLS = { use: '语言运用', reading: '阅读', listening: '听力' }
const ISLES = [{ name: 'isle-red', at: 5 }, { name: 'isle-snow', at: 10 }, { name: 'isle-star', at: 15 }, { name: 'isle-aurora', at: 20 }]
/** Clouds from a given place across the window on; those of the night are fainter. */
const sky = (count: number, height: number, seed: number, size: number, from: number) => Array.from({ length: count }, (_, i) => {
  const r = (k: number) => Math.abs(Math.sin((i + 1) * k + seed) * 9301) % 1
  return {
    name: i % 2 ? 'cloud-a' : 'cloud-b',
    style: { opacity: i / count > 0.5 ? 0.6 : 1, left: `${(from + r(12.9) * (94 - from)).toFixed(1)}vw`, bottom: `${(70 + (i + r(4.1) * 0.7) / count * height).toFixed(1)}vh`, width: `${(size * (0.7 + r(7.7) * 0.7)).toFixed(1)}vmax` },
  }
})
const FAR = sky(18, 560, 1, 13, -10)
const NEAR = sky(8, 1130, 5, 28, 42)
/** Two curtains of light, each made of narrow rays that stand on a wavy line. */
const AURORA = [[34, 5, 0], [47, 4, 2]].map(([base, swing, shift]) => Array.from({ length: 64 }, (_, i) => {
  const x = i / 63 * 108 - 4
  const y = base + swing * Math.sin(x * 0.075 + shift) + swing * 0.5 * Math.sin(x * 0.19 + shift * 2)
  const height = 20 + 9 * Math.sin(i * 0.9 + shift) + 5 * Math.sin(i * 2.3)
  return { x: x.toFixed(2), y: (y - height).toFixed(2), width: 2.1, height: height.toFixed(2), opacity: (0.42 + 0.3 * Math.sin(i * 1.7 + shift) + 0.15 * Math.sin(i * 0.31)).toFixed(2) }
}))

const auth = useAuthStore()
const calm = window.matchMedia('(prefers-reduced-motion: reduce)').matches

const loading = ref(true)
const error = ref('')
const starting = ref(false)
const submitting = ref(false)
const unfinished = ref(false)
const result = ref<LevelResult | null>(null)
const staged = computed(() => Boolean(result.value?.stages.some((stage) => stage.stage)))
const skipped = computed(() => result.value?.parts.flatMap((part) => part.questions).filter((item) => item.chosen === null).length ?? 0)

// ---- the stage on the desk
const paper = ref<LevelPaper | null>(null)
/** One answer for every question of the stage, also for dialogues that are being skipped. */
const answers = ref<(number | null)[]>([])
/** The learner wants to hear the dialogues, and the browser is able to read them. */
const listening = ref(true)
const sound = ref(true)
const dialogues = computed(() => Boolean(paper.value?.parts.some((part) => part.kind === 'dialogue')))
/** index: place in the stage; place: place among the questions about the same text. */
type Item = { index: number; place: number; part: LevelPart<LevelQuestion>; question: LevelQuestion }
const items = computed(() => {
  let index = 0
  return (paper.value?.parts ?? []).flatMap((part) => part.questions.map((question, place): Item => ({ index: index++, place, part, question })))
    .filter((entry) => listening.value || entry.part.kind !== 'dialogue')
})
const at = ref(0)
const intro = ref(false)
const checking = ref(false)
/** All questions have been seen once, so a single one can be looked at again. */
const reviewed = ref(false)
const item = computed(() => items.value[Math.min(at.value, items.value.length - 1)])
const answer = computed(() => answers.value[item.value.index])
const blank = computed(() => items.value.filter((entry) => answers.value[entry.index] === null).length)
const wordsOf = (entry: Item) => entry.part.questions.map((question, i) => question.options[answers.value[entry.index - entry.place + i] ?? -1])

// ---- where the balloon is
const levelOf = (of: LevelPaper) => LEVELS.indexOf(of.parts[0].level ?? '')
const altitude = computed(() => {
  if (!paper.value) return result.value ? LEVELS.indexOf(result.value.level) * 5 : 0
  // The first stage climbs through all levels. The others stay close to the island of their level.
  if (paper.value.stage === 1) return checking.value ? TOP : at.value * 2.5
  return levelOf(paper.value) * 5 + (intro.value ? 0 : (checking.value ? 8 : at.value) * 0.25)
})
const time = ref(0)
watch(altitude, (now, before) => { time.value = calm || loading.value ? 0 : Math.min(3000, 850 + Math.abs(now - before) * 190) }, { flush: 'sync' })
const wind = ref('')
const burst = ref(0)
const arriving = ref(false)
const heading = ref<HTMLElement>()
const focusHeading = () => heading.value?.focus({ preventScroll: true })

let timer: number | undefined
let moved = 0
function go(to: number) {
  clearTimeout(timer)
  hush()
  moved = performance.now()
  if (to >= items.value.length || (reviewed.value && to === at.value + 1 && !samePart(to))) {
    reviewed.value = checking.value = true
    return
  }
  checking.value = false
  at.value = to
}
/** While looking again at one gap, the learner may want to go through the whole text. */
const samePart = (to: number) => items.value[to]?.part === item.value.part && item.value.part.kind === 'cloze'
function choose(index: number) {
  // A quick second click on the sheet that is leaving must not answer the next question.
  if (performance.now() - moved < 260) return
  answers.value[item.value.index] = index
  burst.value++
  ring('burner')
  clearTimeout(timer)
  // The choice stays in sight for a moment.
  timer = window.setTimeout(() => go(at.value + 1), 420)
}
function skip() {
  answers.value[item.value.index] = null
  go(at.value + 1)
}
watch([at, checking, intro, paper], () => window.setTimeout(focusHeading, calm ? 0 : 340))

// ---- dialogues
const playing = ref(false)
/** How often each dialogue of this stage was played, by the number of its question. */
const plays = ref<Record<number, number>>({})
const heard = computed(() => Math.min(2, plays.value[item.value.question.number] ?? 0))
let turn = 0
function hush() {
  turn++
  playing.value = false
  stopSpeaking()
}
async function sayAloud(script: string, level: string | null) {
  hush()
  const mine = turn
  playing.value = true
  try {
    await speakDialogue(script, SPEED[level ?? 'A1'])
    return true
  } catch (e) {
    if (mine === turn) ElMessage.warning(e instanceof Error ? e.message : '播放失败')
    return false
  } finally {
    if (mine === turn) playing.value = false
  }
}
async function play() {
  const { part, question } = item.value
  if (playing.value || heard.value >= 2) return
  const before = plays.value[question.number] ?? 0
  plays.value[question.number] = before + 1
  // What could not be heard does not count.
  if (!(await sayAloud(part.body!, part.level))) plays.value[question.number] = before
}
const trySound = () => sayAloud('W: Hello! Can you hear me?\nM: Yes, I can hear you very well.', 'A1')
const replay = (part: LevelPart<LevelQuestion>) => sayAloud(part.body!, part.level)
function skipListening() {
  // The dialogues come last, so everything else has been seen.
  clearTimeout(timer)
  hush()
  listening.value = false
  at.value = items.value.length - 1
  reviewed.value = checking.value = true
}
function resumeListening() {
  const next = items.value.length
  listening.value = true
  reviewed.value = false
  go(next)
}
function takeOff() {
  ring('burner')
  hush()
  intro.value = false
}

// ---- the test
async function load() {
  loading.value = true
  error.value = ''
  try {
    const overview = await getLevelOverview()
    unfinished.value = overview.unfinished
    result.value = overview.latest
    auth.level = overview.latest?.level ?? ''
  } catch (e) {
    error.value = e instanceof Error ? e.message : '请稍后重试'
  } finally {
    await nextTick()
    loading.value = false
  }
}

/** Answers given before a stop, as long as this page stays open. */
let kept: { testId: number; stage: number; answers: (number | null)[]; at: number; reviewed: boolean; listening: boolean; plays: Record<number, number> } | null = null
function open(next: LevelPaper, title: string) {
  const same = kept?.testId === next.testId && kept.stage === next.stage ? kept : null
  answers.value = same?.answers ?? next.parts.flatMap((part) => part.questions.map(() => null))
  at.value = same?.at ?? 0
  reviewed.value = same?.reviewed ?? false
  listening.value = sound.value && (same?.listening ?? true)
  plays.value = same?.plays ?? {}
  checking.value = false
  wind.value = title
  intro.value = next.stage > 1 && !same
  paper.value = next
}
async function start() {
  starting.value = true
  try {
    const next = await startLevelTest()
    open(next, `从 ${LEVELS[levelOf(next)]} 接着飞`)
  } catch (e) {
    ElMessage.error(e instanceof Error ? e.message : '无法开始测试，请重试')
  } finally {
    starting.value = false
  }
}
async function quit() {
  starting.value = true
  try {
    await abandonLevelTest()
    unfinished.value = false
    kept = null
    ElMessage.success('这次测试已放弃')
  } catch (e) {
    ElMessage.error(e instanceof Error ? e.message : '没有放弃成功，请重试')
  } finally {
    starting.value = false
  }
}
function land() {
  clearTimeout(timer)
  hush()
  kept = intro.value ? null : { testId: paper.value!.testId, stage: paper.value!.stage, answers: answers.value, at: at.value, reviewed: reviewed.value, listening: listening.value, plays: plays.value }
  unfinished.value = true
  paper.value = null
}

async function submit() {
  if (submitting.value || !paper.value) return
  submitting.value = true
  try {
    const before = paper.value
    const step = await submitLevelStage(before, answers.value, listening.value || !dialogues.value)
    if (step.paper) {
      const now = levelOf(step.paper)
      const change = before.stage === 1 ? 0 : now - levelOf(before)
      open(step.paper, before.stage === 1 ? `从 ${LEVELS[now]} 开始细看` : change > 0 ? `答得不错，升到 ${LEVELS[now]}` : change < 0 ? `降一点，看看 ${LEVELS[now]}` : `在 ${LEVELS[now]} 再确认一次`)
      return
    }
    result.value = step.result!
    auth.level = result.value.level
    auth.practiceLevel = ''
    // The sheet waits until the balloon has reached the island.
    arriving.value = !calm
    paper.value = null
    unfinished.value = false
    ring('win', arriving.value ? time.value / 1000 : 0)
    timer = window.setTimeout(() => {
      arriving.value = false
      void nextTick(focusHeading)
    }, time.value)
  } catch (e) {
    ElMessage.error(e instanceof Error ? e.message : '提交失败，答案还在，请重试')
  } finally {
    submitting.value = false
  }
}

onMounted(() => {
  void load()
  void loadPictures(ISLES.map((isle) => isle.name))
  void canSpeakEnglish().then((able) => {
    sound.value = able
    if (!able) listening.value = false
  })
})
onUnmounted(() => {
  clearTimeout(timer)
  hush()
})
</script>

<style scoped>
.flight { --bx: 26vw; --by: 20vh; --bh: 62vh; --isle: 84vh; height: 100vh; height: 100dvh; overflow: hidden; overflow: clip; background: linear-gradient(#5ea6cf, #a9d9dc 60%, #dcebc4) }
.air, .air i { position: absolute; inset: 0 }
.air i { transition: opacity 1.6s }
.dusk { background: linear-gradient(#6d9cc4, #f0c58a 62%, #f6dfa6) }
.frost { background: linear-gradient(#5f87b8, #b9d3e6 60%, #e9f1f4) }
.night { background: radial-gradient(1.6px 1.6px at 22px 34px, #fff, #fff0) 0 0 / 170px 190px, radial-gradient(2.4px 2.4px at 120px 90px, #ffeebb, #fff0) 0 0 / 260px 230px, radial-gradient(1.4px 1.4px at 70px 140px, #fff, #fff0) 0 0 / 130px 210px, linear-gradient(#141c3f, #2c3f74 60%, #5d6ba0) }
.aurora { position: absolute; left: -6%; top: 0; width: 112%; height: 88%; opacity: 0; filter: blur(7px); transition: opacity 2s }
.aurora.on { opacity: 0.85 }
.aurora.on g { animation: curtain 11s ease-in-out infinite alternate }
.aurora.on g + g { animation-duration: 16s; animation-direction: alternate-reverse }
@keyframes curtain { from { transform: translateX(-2.5px) skewX(-5deg) } to { transform: translateX(2.5px) skewX(6deg); opacity: 0.7 } }

.layer { position: absolute; inset: 0; transform: translateY(var(--cam)); transition: transform var(--time) cubic-bezier(0.45, 0, 0.2, 1); will-change: transform; pointer-events: none }
.layer.far { transform: translateY(var(--far)) }
.layer.near { transform: translateY(var(--near)) }
.cloud { position: absolute }
.meadow { position: absolute; left: 0; bottom: 0; width: 100%; height: calc(var(--by) + 74vh); object-fit: cover; object-position: 30% 100%; -webkit-mask-image: linear-gradient(#0000, #000 34%); mask-image: linear-gradient(#0000, #000 34%) }
/* The basket comes down on the lawn beside the house. */
.isle { position: absolute; left: calc(var(--land, 15vw) - var(--isle) * 0.17); bottom: calc(var(--at) + var(--by) - var(--isle) * 0.375); width: var(--isle) }

.balloon { position: absolute; left: var(--bx); bottom: var(--by); height: var(--bh); transform: translateX(-50%); transition: left var(--time) cubic-bezier(0.45, 0, 0.2, 1), height var(--time) cubic-bezier(0.45, 0, 0.2, 1); pointer-events: none }
.balloon.aside { left: var(--land, 15vw); height: calc(var(--bh) * 0.76) }
.balloon img { height: 100%; animation: bob 5.5s ease-in-out infinite alternate; transform-origin: 50% 90% }
.balloon.aside img { animation-duration: 9s }
@keyframes bob { from { transform: rotate(-1.3deg) } to { transform: translateY(-9px) rotate(1.3deg) } }
.glow { position: absolute; left: 50%; top: 44%; width: 40%; aspect-ratio: 1; margin-left: -20%; background: radial-gradient(closest-side, #fff0b0, #ffb84a99 45%, #ff9a3c00); opacity: 0 }
.glow.on { z-index: 1; mix-blend-mode: screen; animation: burn 0.8s ease-out }
@keyframes burn { 20% { opacity: 1; transform: scale(1.35) } }

.meter { position: absolute; left: 26px; top: 112px; bottom: 44px; width: 62px; background: var(--yellow) var(--paper); background-blend-mode: multiply; border: 3px solid var(--ink); border-radius: 15px 13px 16px 12px; box-shadow: 0 5px 0 var(--ink) }
.meter div { position: absolute; inset: 18px 0 }
.meter i { position: absolute; left: 0; width: 13px; height: 3px; margin-bottom: -1px; background: var(--ink) }
.meter .long { width: 22px }
.meter b { position: absolute; left: 27px; top: 50%; font-size: 15px; font-style: normal; line-height: 1; transform: translateY(-50%) }
.meter span { position: absolute; left: calc(100% - 6px); width: 26px; height: 24px; margin-bottom: -11px; background: var(--red); clip-path: polygon(0 50%, 100% 0, 100% 100%); transition: bottom var(--time) cubic-bezier(0.45, 0, 0.2, 1) }

.leave { position: absolute; left: 26px; top: 20px; z-index: 3 }
.desk { position: absolute; right: 5vw; top: 0; bottom: 0; z-index: 2; display: flex; flex-direction: column; justify-content: center; width: min(620px, 47vw); padding: 24px 0 }
.desk.with-bars { bottom: 104px; z-index: 301; pointer-events: none }
.desk > * { pointer-events: auto }
.arriving { opacity: 0; visibility: hidden }
.desk.with-bars { transition: opacity 0.4s }
.sheet { max-height: 100%; padding: 28px 34px 32px; overflow: hidden auto; overscroll-behavior: contain; scrollbar-width: thin; scrollbar-color: #b08a4a #0000 }
.sheet p { margin: 0 0 12px; font-size: 17px }
h1 { margin: 0 0 12px; font-size: 32px; line-height: 1.35; font-weight: 900; outline: none }
.count { display: flex; justify-content: space-between; align-items: baseline; font-weight: 900; color: #8a4a24 }
.count small { font-size: 15px; color: var(--soft) }
.options { display: grid; gap: 15px; margin: 20px 0 26px }
.option { grid-template-columns: auto 1fr; justify-items: start; gap: 14px; height: auto; min-height: 56px; padding: 8px 18px 12px 12px; font-size: 20px; line-height: 1.3; letter-spacing: 0; text-align: left; background-color: #fffaf0 }
.option b { display: grid; place-items: center; width: 34px; height: 34px; font-size: 17px; background: var(--yellow); border: 2.5px solid var(--ink); border-radius: 50% }
.option span { overflow-wrap: anywhere }
h1.minor { margin: 18px 0 0; font-size: 22px }
.minor + .options { margin-top: 12px }
.player { display: flex; flex-wrap: wrap; align-items: center; gap: 12px 16px; padding: 14px 16px 18px; background: #fffaf0; border: 2.5px solid var(--ink); border-radius: 18px 15px 19px 14px }
.sheet .player p { flex: 1 1 150px; margin: 0 }
.player .toon-round { width: 62px; height: 62px; color: #fff8e6; background-color: var(--red) }
.player .toon-round:disabled { background-color: #8c7a63 }
.player .playing:disabled { background-color: var(--on); animation: pulse 0.9s ease-in-out infinite alternate }
@keyframes pulse { to { transform: scale(1.07) } }
.tries { display: flex; flex-wrap: wrap; gap: 10px; margin-bottom: 22px }
.tries .toon-link { display: inline-flex; align-items: center; gap: 6px; padding: 6px 14px; font-size: 16px }
.pairs { grid-template-columns: 1fr 1fr }
.option.chosen { background-color: #a9cd7f }
.foot { display: flex; flex-wrap: wrap; gap: 10px }
.foot .toon-link { padding: 6px 14px; font-size: 16px }
.foot .toon-link:first-child { margin-right: auto }
.foot .toon-link:disabled { visibility: hidden }
.numbers { display: grid; grid-template-columns: repeat(8, 1fr); gap: 8px; margin: 18px 0 24px }
.numbers.tens { grid-template-columns: repeat(5, 1fr) }
.numbers button { height: 44px; font-size: 17px; font-weight: 900; color: #fff8e6; background: var(--on); border: 3px solid var(--ink); border-radius: 13px 11px 14px 10px }
.numbers .empty { color: var(--ink); background: #fffaf0; border-style: dashed }
.numbers button:hover:not(:disabled) { filter: brightness(1.08) }
.flight .sheet :focus-visible { outline: 3px solid #1f5075; outline-offset: 2px }
.flight h1:focus-visible { outline: none }

.result::before { display: none }
.scores { display: grid; gap: 10px; margin: 0; padding: 0; list-style: none }
.scores li { display: grid; grid-template-columns: 76px 1fr 58px; align-items: center; gap: 0 10px }
.scores b { font-size: 17px }
.scores li > :last-child { color: var(--soft) }
.scores .wide { grid-column: 2 / 4 }
.route { display: grid; grid-template-columns: repeat(3, 1fr); gap: 10px; margin: 18px 0 0; padding: 0; list-style: none }
.route li { margin: 0; padding: 6px 12px 8px; font-size: 14px; color: var(--soft); background: #fffaf0; border: 2.5px solid var(--ink); border-radius: 14px 12px 15px 11px }
.route b { display: block; font-size: 19px; line-height: 1.3; color: var(--ink) }
h2 { margin: 20px 0 8px; font-size: 20px; font-weight: 900 }
.picks { display: grid; gap: 8px; margin-bottom: 20px }
.picks a { display: flex; align-items: center; gap: 10px; min-height: 44px; padding: 6px 14px; font-weight: 900; background: #fffaf0; border: 2.5px solid var(--ink); border-radius: 14px 12px 15px 11px }
.picks a:hover { background: var(--yellow) }
summary { margin: 26px 0 10px; font-weight: 900; color: #1f5075; cursor: pointer }
.part + .part { margin-top: 24px; padding-top: 18px; border-top: 2px dashed #c4ac7e }
h3 { display: flex; align-items: center; gap: 12px; margin: 0 0 10px; font-size: 17px; font-weight: 900; color: #8a4a24 }
.answer { margin-top: 14px }
.sheet .answer p { margin: 0 0 4px; font-size: 16px }
.sheet .answer .blank { color: var(--soft) }
.right { display: inline-flex; align-items: center; gap: 2px; margin-left: 8px; color: #46692c }
.sheet p.small { font-size: 15px; color: var(--soft) }

.pass-enter-active { transition: transform 0.3s cubic-bezier(0.2, 0.9, 0.3, 1.2), opacity 0.2s }
.pass-leave-active { transition: transform 0.17s ease-in, opacity 0.17s }
.pass-enter-from { transform: translateY(-70px); opacity: 0 }
.pass-leave-to { transform: translateY(90px); opacity: 0 }

/* Upright windows: the balloon flies above the sheet. */
@media (max-width: 900px) {
  .flight { --bx: 50vw; --by: 63vh; --bh: 28vh; --isle: 44vh; --land: 30vw }
  .meter { display: none }
  .leave { left: 12px; top: 14px }
  .desk { left: 14px; right: 14px; top: 34vh; width: auto; max-width: 620px; margin: 0 auto; justify-content: flex-end; padding: 0 0 18px }
  .desk.with-bars { top: 38vh; bottom: 92px; padding: 0 0 12px }
  .sheet { padding: 18px 20px 22px }
  .sheet p { font-size: 16px; margin-bottom: 8px }
  h1 { margin-bottom: 8px; font-size: 24px }
  .options { gap: 12px; margin: 12px 0 18px }
  .option { min-height: 48px; padding: 4px 12px 8px 9px; font-size: 18px }
  .option b { width: 30px; height: 30px }
  .numbers { gap: 7px; margin: 12px 0 18px }
  .numbers button { height: 40px }
  .pairs .option { gap: 8px; font-size: 17px }
  h1.minor { margin-top: 12px; font-size: 19px }
  .route { gap: 7px }
  .route li { padding: 4px 8px 6px }
  /* A text needs the room; the balloon makes itself small. */
  .flight.tall { --by: 83vh; --bh: 15vh }
  .tall .desk { top: 17vh }
}
@media (max-width: 900px) and (max-height: 720px) {
  .flight { --by: 74vh; --bh: 23vh }
  .desk { top: 26vh; padding-bottom: 14px }
  .desk.with-bars { top: 27vh }
  .flight.tall { --by: 88vh; --bh: 11vh }
  .tall .desk { top: 72px }
  .sheet { padding: 14px 18px 18px }
  .options { gap: 11px; margin: 8px 0 16px }
}
/* Beside the balloon the sheet and its text grow with the window. --u is one pixel in a window of 1300 x 720. */
@media (min-width: 901px) {
  .flight { --u: clamp(0.9px, min(100vw / 1300, 100vh / 720), 1.7px) }
  .desk { right: 4vw; width: min(calc(740 * var(--u)), 54vw); padding: calc(20 * var(--u)) 0 }
  .sheet { padding: calc(28 * var(--u)) calc(38 * var(--u)) calc(32 * var(--u)) }
  .sheet p { margin-bottom: calc(12 * var(--u)); font-size: calc(19 * var(--u)) }
  .count small { font-size: calc(18 * var(--u)) }
  h1 { font-size: calc(35 * var(--u)) }
  h1.minor { margin-top: calc(16 * var(--u)); font-size: calc(24 * var(--u)) }
  h2, h3 { font-size: calc(21 * var(--u)) }
  .options { gap: calc(15 * var(--u)); margin: calc(18 * var(--u)) 0 calc(24 * var(--u)) }
  .minor + .options { margin-top: calc(12 * var(--u)) }
  .option { min-height: calc(58 * var(--u)); padding: calc(7 * var(--u)) calc(18 * var(--u)) calc(11 * var(--u)) calc(12 * var(--u)); font-size: calc(22 * var(--u)) }
  .option b { width: calc(36 * var(--u)); height: calc(36 * var(--u)); font-size: calc(18 * var(--u)) }
  .foot .toon-link, .tries .toon-link, .player .toon-link { padding: calc(6 * var(--u)) calc(15 * var(--u)); font-size: calc(18 * var(--u)) }
  .numbers button { height: calc(50 * var(--u)); font-size: calc(20 * var(--u)) }
  .scores li { grid-template-columns: calc(92 * var(--u)) 1fr calc(66 * var(--u)); font-size: calc(18 * var(--u)) }
  .scores b { font-size: calc(19 * var(--u)) }
  .route li { font-size: calc(17 * var(--u)) }
  .route b { font-size: calc(21 * var(--u)) }
  .sheet :deep(.toon-key:not(.option)) { height: calc(50 * var(--u)); font-size: calc(19 * var(--u)) }
  .sheet :deep(.toon-key.is-go) { height: calc(60 * var(--u)); font-size: calc(22 * var(--u)) }
  .picks a, summary { font-size: calc(18 * var(--u)) }
  .sheet .answer p { font-size: calc(18 * var(--u)) }
  .sheet p.small { font-size: calc(16.5 * var(--u)) }
}
@media (prefers-reduced-motion: reduce) {
  .balloon img, .glow.on, .aurora.on g, .player .playing:disabled { animation: none }
  .air i, .aurora, .desk.with-bars, .pass-enter-active, .pass-leave-active { transition: none }
}
</style>
