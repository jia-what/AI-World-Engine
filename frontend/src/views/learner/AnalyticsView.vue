<template>
  <ScenePage room="room-cab" focus="50% 0" title="学习分析">
    <section class="desk">
      <div class="switch" role="group" aria-label="统计时间">
        <button v-for="n in [7, 30]" :key="n" type="button" :aria-pressed="days === n" @click="pick(n)">近 {{ n }} 天</button>
      </div>
      <div v-if="error" class="message" role="alert"><p>{{ error }}</p><button type="button" class="toon-key" @click="load">重新加载</button></div>
      <p v-else-if="!report" class="message" role="status">仪表正在预热…</p>
      <div v-else class="main" :class="{ dim: loading }">
        <div>
          <h2 :aria-label="`${report.days.length} 天里练了 ${active} 天`">{{ report.days.length }} 天里练了<span class="wheels" aria-hidden="true"><i v-for="(digit, i) in String(active)" :key="i"><b :style="{ '--n': digit }">0<br>1<br>2<br>3<br>4<br>5<br>6<br>7<br>8<br>9</b></i></span>天</h2>
          <div class="next">
            <p>{{ next.text }}</p>
            <RouterLink class="toon-key is-go" :to="next.to">{{ next.key }}</RouterLink>
          </div>
        </div>
        <DialGauge label="复习记住率" :value="share(report.reviews.remembered, report.reviews.reviews)"
          :note="report.reviews.reviews ? `复习 ${report.reviews.reviews} 次，记住 ${report.reviews.remembered} 次` : '这段时间没有复习'" />
      </div>
    </section>

    <template v-if="report && !error">
      <section class="strip" :class="{ dim: loading }">
        <PracticeChart :days="report.days" />
        <details>
          <summary>查看每日数据表</summary>
          <div class="scroll">
            <table>
              <thead><tr><th>日期</th><th>情景对话</th><th>复习</th><th>句子纠错</th></tr></thead>
              <tbody><tr v-for="day in [...report.days].reverse()" :key="day.date"><td>{{ day.date }}</td><td>{{ day.counts.turns }}</td><td>{{ day.counts.reviews }}</td><td>{{ day.counts.corrections }}</td></tr></tbody>
            </table>
          </div>
        </details>
      </section>

      <section class="toon-card judged">
        <div class="lists">
          <section>
            <h2>四项评分<small>最近 10 次对话的平均</small></h2>
            <p v-if="!skills.length">聊完一次情景，这里就会有评分。</p>
            <ul v-else>
              <li v-for="item in skills" :key="item.skill" :class="{ low: item.skill === weakest }">
                <b>{{ SKILLS[item.skill] }}<em v-if="item.skill === weakest">最弱</em></b><StarRow :value="item.average" :size="30" /><strong>{{ item.average.toFixed(1) }}</strong>
              </li>
            </ul>
          </section>
          <section>
            <h2>常犯的错<small>点开看这一类句子</small></h2>
            <p v-if="!mistakes.length">还没有归好类的错句。</p>
            <ol v-else>
              <li v-for="item in mistakes.slice(0, allMistakes ? undefined : MANY)" :key="item.type">
                <RouterLink :to="{ path: '/corrections', query: { type: item.type } }">
                  <MistakeTag :type="item.type" /><span lang="en"><s>{{ item.original }}</s>{{ item.corrected }}</span><em>{{ item.total }} 句</em>
                </RouterLink>
              </li>
            </ol>
            <button v-if="mistakes.length > MANY" type="button" class="toon-link" :aria-expanded="allMistakes" @click="allMistakes = !allMistakes">{{ allMistakes ? '收起' : `看全部 ${mistakes.length} 类` }}</button>
          </section>
        </div>
        <NextLevel v-if="advice" class="advice" :item="advice" />
      </section>

      <section class="toon-card ever">
        <h2>从开始到现在</h2>
        <dl>
          <div v-for="[label, value, unit] in totals" :key="label"><dt>{{ label }}</dt><dd>{{ value }}<small>{{ unit }}</small></dd></div>
        </dl>
        <div class="lists">
          <section>
            <h3>最容易忘的</h3>
            <p v-if="!report.weakItems.length">复习时还没有选过「忘记了」。</p>
            <ol v-else>
              <li v-for="item in weak" :key="item.type + item.text"><span><b lang="en">{{ item.text }}</b><small>{{ item.detail }}</small></span><em>忘了 {{ item.forgotten }} 次</em></li>
            </ol>
            <button v-if="report.weakItems.length > SHORT" type="button" class="toon-link" :aria-expanded="all" @click="all = !all">{{ all ? '收起' : `看全部 ${report.weakItems.length} 个` }}</button>
          </section>
          <section>
            <h3>练过的情景</h3>
            <p v-if="!report.scenarios.length">还没有练习记录。</p>
            <ol v-else>
              <li v-for="row in scenarios" :key="row.scenarioId"><span><b>{{ row.title }}</b><small>{{ row.passedLevel ? `最高通过 ${row.passedLevel}` : '还没过关' }}</small></span><em>练了 {{ row.started }} 次，{{ row.completed ? `完成 ${row.completed} 次` : '还没完成过' }}</em></li>
            </ol>
            <button v-if="report.scenarios.length > SHORT" type="button" class="toon-link" :aria-expanded="allScenarios" @click="allScenarios = !allScenarios">{{ allScenarios ? '收起' : `看全部 ${report.scenarios.length} 个` }}</button>
          </section>
        </div>
      </section>
    </template>
  </ScenePage>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { getLearnerReport, getToday, missing, type LearnerReport, type Today } from '../../api/analytics'
import { recommendedLevel, type Recommendation } from '../../api/study'
import MistakeTag from '../../world/MistakeTag.vue'
import NextLevel from '../../world/NextLevel.vue'
import ScenePage from '../../world/ScenePage.vue'
import { SKILLS } from '../../world/skills'
import StarRow from '../../world/StarRow.vue'
import DialGauge from './DialGauge.vue'
import PracticeChart from './PracticeChart.vue'

/** The page answers in this order: how much did I practise, what should I do next, and then the details. */
const SHORT = 5
const MANY = 4
const days = ref(7)
const report = ref<LearnerReport | null>(null)
const today = ref<Today | null>(null)
const loading = ref(false)
const error = ref('')
const all = ref(false)
const allScenarios = ref(false)
const allMistakes = ref(false)
const advice = ref<Recommendation | null>(null)
const share = (part: number, whole: number) => (whole ? Math.round((part / whole) * 100) : null)
const active = computed(() => report.value?.days.filter((day) => Object.values(day.counts).some(Boolean)).length ?? 0)
const next = computed(() => {
  const left = today.value ? missing(today.value) : { turns: 0, reviews: 0 }
  const talk = left.turns ? `${left.turns} 轮对话` : ''
  if (left.reviews) return { text: `今天的目标还差 ${left.reviews} 项复习${talk && `、${talk}`}`, key: '去复习', to: '/review' }
  return { text: talk ? `今天的目标还差 ${talk}` : today.value ? '今天的目标完成了，还想练就接着闯关' : '接着闯下一关', key: '去闯关', to: '/study' }
})
const totals = computed(() => {
  if (!report.value) return []
  const { passedScenarios, turns, words, masteredCards, reviewCards } = report.value.totals
  return [['通过情景', passedScenarios, '个'], ['对话', turns, '轮'], ['生词', words, '个'], ['已经记牢', masteredCards, `/ ${reviewCards} 项`]] as const
})
const weak = computed(() => report.value?.weakItems.slice(0, all.value ? undefined : SHORT))
const scenarios = computed(() => report.value?.scenarios.slice(0, allScenarios.value ? undefined : SHORT))
const mistakes = computed(() => report.value?.mistakes ?? [])
const skills = computed(() => Object.keys(SKILLS).flatMap((key) => report.value?.skills?.find((item) => item.skill === key) ?? []))
/** Only when one really stands out as the lowest. */
const weakest = computed(() => {
  const [first, second] = [...skills.value].sort((a, b) => a.average - b.average)
  return first && second && first.average < second.average && first.average < 4.5 ? first.skill : ''
})
let latest = 0

function pick(value: number) {
  days.value = value
  void load()
}

async function load() {
  const request = ++latest
  loading.value = true
  error.value = ''
  try {
    // The page still works without the goals of the day.
    const [result, goals] = await Promise.all([getLearnerReport(days.value), getToday().catch(() => null)])
    if (request !== latest) return
    report.value = result
    today.value = goals
  } catch (e) {
    if (request === latest) error.value = e instanceof Error ? e.message : '请稍后重试'
  } finally {
    if (request === latest) loading.value = false
  }
}

onMounted(() => {
  void load()
  void recommendedLevel().then((item) => { advice.value = item })
})
</script>

<style scoped>
.desk { position: relative; width: min(1000px, 100%); margin: clamp(44px, 9vh, 120px) auto 0; padding: 40px 50px 24px; color: #fff3d6; background: #35604f var(--paper); background-blend-mode: multiply; border: 4px solid var(--ink); border-radius: 60px 56px 16px 18px / 44px 40px 16px 18px; box-shadow: inset 0 0 0 7px #d9a441, inset 0 0 0 10px var(--ink), 0 8px 0 var(--ink), 0 20px 34px #2b1f1866 }
.desk :focus-visible { outline-color: #ffe08a }
.switch { position: absolute; left: 50%; top: -26px; display: flex; transform: translateX(-50%); background: #6b3a2a; border: 4px solid var(--ink); border-radius: 18px; box-shadow: 0 5px 0 var(--ink) }
.switch button { height: 44px; padding: 0 22px; font-size: 18px; font-weight: 900; white-space: nowrap; border-radius: 13px }
.switch [aria-pressed='true'] { color: var(--ink); background: #f6d06a; box-shadow: inset 0 -5px 0 #2b1f1826 }
.message { padding: 50px 0; font-size: 20px; text-align: center }
.message .toon-key { width: 160px; margin: auto; color: var(--ink) }
.main { display: grid; grid-template-columns: minmax(0, 1fr) 236px; align-items: center; gap: 44px }
.main, .strip { transition: opacity 0.2s }
.dim { opacity: 0.6 }
.desk h2 { display: flex; flex-wrap: wrap; align-items: center; gap: 6px 14px; margin: 0; font-size: 40px; font-weight: 900 }
.wheels { display: flex; background: #15110e; border: 4px solid var(--ink); border-radius: 12px; overflow: hidden }
/* One wheel of the counter: ten digits, moved up by the one it shows */
.wheels i { display: block; width: 56px; height: 72px; overflow: hidden; font-style: normal; text-align: center; background: linear-gradient(#bfb39b, #fffaf0 30% 70%, #bfb39b); border-right: 2px solid #15110e }
.wheels i:last-child { border: 0 }
.wheels b { display: block; font-size: 52px; line-height: 72px; color: var(--ink); transform: translateY(calc(var(--n) * -72px)); transition: transform 1s cubic-bezier(0.3, 1.2, 0.5, 1) }
.next { display: flex; align-items: center; justify-content: space-between; gap: 14px 24px; margin-top: 22px; padding: 16px 20px 22px; background: #234337; border: 3px solid var(--ink); border-radius: 16px }
.next p { margin: 0; font-size: 20px; font-weight: 700 }
.next .toon-key { flex: none; width: 150px; height: 54px }

/* The recorder paper with its transport holes */
.strip { width: min(940px, 100%); margin: 0 auto; padding: 32px 52px 22px; background: radial-gradient(circle at 16px 17px, #2b1f18 0 5px, #0000 5.5px) 0 0 / 32px 34px repeat-y, radial-gradient(circle at 16px 17px, #2b1f18 0 5px, #0000 5.5px) 100% 0 / 32px 34px repeat-y, #fffaf0; border: 4px solid var(--ink); border-top: 0; border-radius: 0 0 10px 12px; box-shadow: inset 0 12px 10px -6px #2b1f1866, 0 14px 24px #2b1f1840 }
details { margin-top: 10px }
summary { width: fit-content; font-weight: 900; color: #1f5075; cursor: pointer }
.scroll { max-height: 320px; margin-top: 8px; overflow: auto }
table { width: 100%; border-collapse: collapse; font-size: 17px }
th { font-size: 15px; font-weight: 700; color: var(--soft) }
th, td { padding: 8px 6px; text-align: right; white-space: nowrap }
td { font-variant-numeric: tabular-nums; border-top: 2px solid #2b1f1826 }
th:first-child, td:first-child { text-align: left }

.ever, .judged { width: min(1000px, 100%); margin: 28px auto 0; padding: 24px 34px 32px }
.judged .lists { margin-top: 0 }
.judged h2 { display: flex; flex-wrap: wrap; align-items: baseline; gap: 2px 12px; margin: 0 0 6px; font-size: 24px; font-weight: 900 }
.judged h2 small { font-size: 15px; color: var(--soft) }
.judged p { margin: 6px 0; font-size: 17px }
.judged ul { margin: 0; padding: 0; list-style: none }
.judged ul li { padding: 8px 12px; border-radius: 12px }
.judged ul li + li { border-top: 0 }
.judged ul b { flex: 1; font-size: 20px }
.judged ul em { margin-left: 10px; padding: 1px 9px 2px; font-size: 15px; font-weight: 900; color: #fff8e6; background: var(--red); border: 2px solid var(--ink); border-radius: 10px 8px 11px 7px }
.judged .low { background: #fbe3cf }
.judged strong { width: 34px; font-size: 20px; font-weight: 900; text-align: right; font-variant-numeric: tabular-nums }
.judged ol li { padding: 0 }
.judged li a { display: flex; align-items: center; gap: 12px; width: 100%; padding: 8px 6px; border-radius: 10px }
.judged li a:hover { background: #f6e3ae }
.judged li a span[lang] { flex: 1; min-width: 0; font-size: 16px; line-height: 1.35 }
.judged s { display: block; color: var(--soft) }
.advice { margin-top: 22px }
.ever h2 { margin: 0 0 12px; font-size: 24px; font-weight: 900 }
dl { display: grid; grid-template-columns: repeat(4, 1fr); gap: 12px; margin: 0 }
dl div { padding: 8px 16px 10px; background: #fffaf0; border: 2.5px solid var(--ink); border-radius: 14px 12px 15px 11px }
dt { font-size: 16px; color: var(--soft) }
dd { margin: 0; font-size: 30px; line-height: 1.25; font-weight: 900 }
dd small { margin-left: 6px; font-size: 16px; font-weight: 700 }
.lists { display: grid; grid-template-columns: 1fr 1fr; gap: 24px 44px; margin-top: 26px }
.lists section { min-width: 0 }
h3 { margin: 0 0 4px; font-size: 20px; font-weight: 900 }
ol { margin: 0; padding: 0; list-style: none }
li { display: flex; align-items: center; justify-content: space-between; gap: 14px; padding: 9px 0; font-size: 18px; border-top: 2px solid #2b1f1826 }
li:first-child { border: 0 }
li span { min-width: 0; overflow-wrap: anywhere }
li b { font-weight: 900 }
li small { display: block; font-size: 15px; color: var(--soft) }
em { flex: none; font-size: 16px; font-style: normal }
.lists .toon-link { margin-top: 8px; padding: 5px 14px; font-size: 16px }

@media (min-width: 761px) and (max-height: 800px) {
  .desk { margin-top: 36px; padding: 32px 50px 18px }
  .main { grid-template-columns: minmax(0, 1fr) 200px }
  .next { margin-top: 14px; padding: 12px 20px 18px }
  .strip { padding-top: 22px }
}
@media (max-width: 760px) {
  .desk { margin-top: 44px; padding: 42px 22px 24px; border-radius: 34px 32px 14px 16px }
  .switch button { padding: 0 14px }
  .main { grid-template-columns: minmax(0, 1fr); gap: 20px }
  .main figure { width: 210px; margin: auto }
  .desk h2 { justify-content: center; font-size: 27px; gap: 6px 10px }
  .wheels i { width: 42px; height: 54px }
  .wheels b { font-size: 38px; line-height: 54px; transform: translateY(calc(var(--n) * -54px)) }
  .next { display: grid; margin-top: 16px; padding: 14px 16px 20px }
  .next p { font-size: 18px }
  .next .toon-key { width: 100% }
  .strip { width: calc(100% - 16px); padding: 26px 36px 20px }
  .ever, .judged { padding: 18px 16px 24px }
  .judged ul b { white-space: nowrap }
  .judged ul :deep(.stars) { --size: 21px !important }
  dl { grid-template-columns: 1fr 1fr }
  .lists { grid-template-columns: minmax(0, 1fr) }
}
@media (prefers-reduced-motion: reduce) { .wheels b { transition: none } }
</style>
