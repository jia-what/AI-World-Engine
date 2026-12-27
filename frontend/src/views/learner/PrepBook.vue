<template>
  <div class="toon book" :class="{ quizzing: tab === 'quiz' }" :style="{ '--table': `url(${picture('desk')})` }" role="dialog" aria-modal="true" :aria-label="`预习：${prep?.title ?? ''}`"
    @keydown.esc="emit('close')">
    <div class="desk">
      <LivePicture class="table" :name="narrow ? 'pad' : 'desk'" />
      <button ref="out" type="button" class="toon-panel is-yellow out" @click="emit('close')"><ToonIcon name="back" :size="22" :weight="3" />{{ backText }}</button>

      <div v-if="prep && tabs.length" class="tabs" role="tablist" aria-label="预习内容">
        <button v-for="item in tabs" :key="item.key" type="button" role="tab" class="tab" :class="item.key"
          :aria-selected="item.key === tab" @click="open(item.key)">{{ item.name }}</button>
      </div>

      <section ref="left" class="page left">
        <template v-if="prep">
          <h1>{{ prep.title }}</h1>
          <p class="sub">{{ summary }}</p>
          <ul v-if="tab !== 'quiz' && list.length" class="items" :class="{ long: tab !== 'word' }">
            <li v-for="(item, index) in list" :key="item.content">
              <button type="button" class="item" :aria-pressed="index === picked" @click="picked = index">
                <b :lang="tab === 'culture' ? 'zh' : 'en'">{{ item.content }}</b>
                <span v-if="tab === 'word'">{{ item.meaning }}<ToonIcon v-if="item.saved" name="check" :size="16" :weight="4" /></span>
              </button>
            </li>
          </ul>
          <div v-if="tab === 'culture' || !tabs.length" class="todo">
            <h2>对话里要做到</h2>
            <ul v-if="tasks?.length"><li v-for="task in tasks" :key="task">{{ task }}</li></ul>
            <p v-else lang="en">{{ prep.goal }}</p>
          </div>
          <template v-if="tab === 'quiz'">
            <div v-if="!finished" class="pips" role="img" :aria-label="summary"><i v-for="(mark, index) in marks" :key="index" :class="mark" /></div>
            <div class="asked">
              <template v-if="finished">
                <p class="sub">一次答对</p><p class="score">{{ right }} / {{ questions.length }}</p><p>{{ cheer }}</p>
              </template>
              <template v-else-if="question"><p class="sub">{{ question.ask }}</p><h2 :class="{ small: question.text.length > 9 }">{{ question.text }}</h2></template>
            </div>
          </template>
        </template>
      </section>

      <section ref="rightPage" class="page right">
        <p v-if="loading" role="status">正在翻开笔记本…</p>
        <div v-else-if="error" role="alert"><p>{{ error }}</p><button type="button" class="toon-link" @click="load">重新加载</button></div>
        <p v-else-if="!tabs.length">这个情景还没有预习内容，可以直接去对话。</p>

        <template v-else-if="tab !== 'quiz' && current">
          <p class="sub">{{ TAB_NAMES[tab] }} {{ picked + 1 }} / {{ list.length }}</p>
          <div class="body">
            <div class="big">
              <h2 :class="size(current)" :lang="tab === 'culture' ? 'zh' : 'en'">{{ current.content }}</h2>
              <button v-if="canSpeak && tab !== 'culture'" type="button" class="toon-round" :aria-label="`朗读：${current.content}`" title="朗读"
                @click="speak(current.content)"><ToonIcon name="sound" :size="26" :weight="2.4" /></button>
            </div>
            <p v-if="current.meaning" class="mean">{{ current.meaning }}</p>
            <template v-if="current.note">
              <div v-if="tab === 'word'" class="example">
                <p lang="en">{{ example.before }}<mark>{{ example.word }}</mark>{{ example.after }}</p>
                <button v-if="canSpeak" type="button" class="toon-link" aria-label="朗读例句" @click="speak(current.note)">朗读</button>
              </div>
              <p v-else class="use">{{ current.note }}</p>
            </template>
          </div>
          <div class="step">
            <button type="button" class="toon-key" :disabled="!picked" @click="picked--">上一个</button>
            <button type="button" class="toon-key" :disabled="picked === list.length - 1" @click="picked++">下一个</button>
            <button v-if="tab === 'word'" type="button" class="toon-key add" :disabled="current.saved || saving === current.content"
              @click="keep(current)">{{ current.saved ? '已在生词本' : '加入生词本' }}</button>
          </div>
        </template>

        <template v-else-if="finished">
          <p class="sub">{{ missed.length ? '再看看这几个' : '没有答错的题' }}</p>
          <ul class="missed">
            <li v-for="item in missed" :key="item.content">
              <span lang="en">{{ item.content }}</span>
              <button v-if="item.kind === 'word'" type="button" class="toon-link" :disabled="item.saved || saving === item.content" @click="keep(item)">
                {{ item.saved ? '已在生词本' : '加入生词本' }}
              </button>
            </li>
          </ul>
          <div class="step"><button type="button" class="toon-key" @click="open('quiz')">再来一组</button></div>
        </template>

        <template v-else-if="question">
          <div class="options">
            <button v-for="option in question.options" :key="option" type="button" class="toon-key option" :lang="question.lang"
              :class="{ yes: tried.includes(option) && option === question.answer, no: tried.includes(option) && option !== question.answer }"
              @click="answer(option)">{{ option }}</button>
          </div>
          <p class="told" role="status">
            {{ solved ? '答对了' : tried.length ? '不是这个，再选一次' : '' }}
            <em v-if="solved && question.item.kind === 'word' && question.item.note" lang="en">{{ question.item.note }}</em>
          </p>
          <div class="step"><button type="button" class="toon-key" :disabled="!solved" @click="nextQuestion">{{ asked === questions.length - 1 ? '看结果' : '下一题' }}</button></div>
        </template>
      </section>

      <div ref="leaf" class="leaf" aria-hidden="true" />
      <button v-if="!loading" type="button" class="toon-key is-go start" :disabled="startDisabled" @click="emit('start')">{{ startText }}</button>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { getPrep, type PrepItem, type PrepKind, type ScenarioPrep } from '../../api/prep'
import { play } from '../../sound'
import { saveWord } from '../../api/vocabulary'
import { canSpeak, speak, stopSpeaking } from '../../utils/speech'
import LivePicture from '../../world/LivePicture.vue'
import { picture } from '../../world/pictures'
import ToonIcon from '../../world/ToonIcon.vue'
import { useNarrow } from '../../world/useNarrow'
import { warmUp, type Question } from './warmUp'

const props = defineProps<{
  scenarioId: number
  /** Chosen difficulty: the book only holds what suits it. */
  level: string
  tasks?: string[]
  startText: string
  startDisabled?: boolean
  backText: string
}>()
const emit = defineEmits<{ close: []; start: [] }>()
const narrow = useNarrow()

type Item = ScenarioPrep['items'][number]
type Tab = PrepKind | 'quiz'
const TAB_NAMES: Record<Tab, string> = { word: '单词', sentence: '句型', culture: '小知识', quiz: '热身题' }

const prep = ref<ScenarioPrep | null>(null)
const loading = ref(true)
const error = ref('')
const saving = ref('')
const tab = ref<Tab>('word')
const picked = ref(0)

const itemsOf = (kind: PrepKind) => prep.value?.items.filter((item) => item.kind === kind) ?? []
const canQuiz = computed(() => warmUp(prep.value?.items ?? []).length > 1)
const tabs = computed(() => (Object.keys(TAB_NAMES) as Tab[])
  .filter((key) => (key === 'quiz' ? canQuiz.value : itemsOf(key).length))
  .map((key) => ({ key, name: TAB_NAMES[key] })))
const list = computed<Item[]>(() => (tab.value === 'quiz' ? [] : itemsOf(tab.value)))
const current = computed<Item | undefined>(() => list.value[picked.value])
const summary = computed(() => {
  if (!tabs.value.length) return ''
  if (tab.value === 'word') return `${list.value.length} 个单词，先认个脸熟`
  if (tab.value === 'sentence') return `${list.value.length} 句常用的话，开口就能用`
  if (tab.value === 'culture') return '去之前，先了解一点当地习惯'
  return finished.value ? '热身结束' : `热身题，第 ${asked.value + 1} / ${questions.value.length} 题`
})

/** The example sentence, split so that the word itself can be highlighted. */
const example = computed(() => {
  const { content = '', note = '' } = current.value ?? {}
  const text = note ?? ''
  const at = text.toLowerCase().indexOf(content.toLowerCase())
  return at < 0 ? { before: text, word: '', after: '' }
    : { before: text.slice(0, at), word: text.slice(at, at + content.length), after: text.slice(at + content.length) }
})
const size = ({ content, kind }: PrepItem) => (kind === 'sentence' || content.length > 22 ? (content.length > 90 ? 'tiny' : 'small')
  : kind === 'culture' || content.length > 11 ? 'middle' : '')

// ---- warm-up questions
const questions = ref<Question[]>([])
const asked = ref(0)
const tried = ref<string[]>([])
const missed = ref<Item[]>([])
const finished = ref(false)
const question = computed<Question | undefined>(() => questions.value[asked.value])
const solved = computed(() => Boolean(question.value && tried.value.includes(question.value.answer)))
const right = computed(() => questions.value.length - missed.value.length)
const cheer = computed(() => (!missed.value.length ? '全对，直接去对话吧'
  : right.value > questions.value.length / 2 ? '基本掌握了，可以去对话了' : '再看一遍单词会更稳'))
const marks = computed(() => questions.value.map(({ item }, index) => {
  if (index > asked.value || (index === asked.value && !solved.value)) return index === asked.value ? 'at' : ''
  return missed.value.includes(item as Item) ? 'no' : 'yes'
}))

function answer(option: string) {
  if (!question.value || solved.value || tried.value.includes(option)) return
  tried.value.push(option)
  const item = question.value.item as Item
  if (option !== question.value.answer) {
    play('wrong')
    if (!missed.value.includes(item)) missed.value.push(item)
    return
  }
  play('right')
  if (question.value.lang === 'en') speak(option)
}
function nextQuestion() {
  if (asked.value < questions.value.length - 1) {
    asked.value++
    tried.value = []
    return
  }
  turnPage(true)
  finished.value = true
  play('goal', 0.4)
}

// ---- turning pages
const left = ref<HTMLElement>()
const rightPage = ref<HTMLElement>()
const leaf = ref<HTMLElement>()
const out = ref<HTMLElement>()

function open(next: Tab) {
  const order = Object.keys(TAB_NAMES)
  if (next === tab.value && next !== 'quiz') return
  turnPage(order.indexOf(next) >= order.indexOf(tab.value))
  stopSpeaking()
  tab.value = next
  picked.value = 0
  if (next !== 'quiz') return
  questions.value = warmUp(prep.value?.items ?? [])
  asked.value = 0
  tried.value = []
  missed.value = []
  finished.value = false
}

function turnPage(forward: boolean) {
  play('page')
  if (window.matchMedia('(prefers-reduced-motion: reduce)').matches) return
  if (window.matchMedia('(max-width: 760px)').matches) {
    for (const page of [left.value, rightPage.value]) {
      page?.animate([{ opacity: 0, transform: `translateX(${forward ? 26 : -26}px)` }, { opacity: 1, transform: 'none' }],
        { duration: 260, easing: 'ease-out' })
    }
    return
  }
  const flat = { visibility: 'visible', opacity: 1, transform: 'rotateY(0deg)', offset: 0 }
  const almost = { visibility: 'visible', opacity: 1, transform: 'rotateY(-168deg)', offset: 0.9 }
  const over = { visibility: 'visible', opacity: 0, transform: 'rotateY(-180deg)', offset: 1 }
  leaf.value?.animate(forward ? [flat, almost, over] : [{ ...over, offset: 0 }, { ...almost, offset: 0.1 }, { ...flat, offset: 1 }],
    { duration: 560, easing: 'cubic-bezier(.4,.1,.4,1)' })
}

async function load() {
  loading.value = true
  error.value = ''
  try {
    prep.value = await getPrep(props.scenarioId, props.level)
    const first = tabs.value[0]?.key
    if (first === 'quiz') open(first)
    else tab.value = first ?? 'word'
  } catch (e) {
    error.value = e instanceof Error ? e.message : '预习内容加载失败，请重试'
  } finally {
    loading.value = false
  }
}

async function keep(item: Item) {
  if (saving.value) return
  saving.value = item.content
  try {
    await saveWord(null, { word: item.content, meaning: item.meaning ?? '', example: item.note ?? '' })
    item.saved = true
    play('keep')
    ElMessage.success('已加入生词本，今天就可以复习')
  } catch (e) {
    // It was added in another tab, which is what the learner wanted.
    if ((e as { code?: string }).code === 'WORD_ALREADY_SAVED') item.saved = true
    else ElMessage.error(e instanceof Error ? e.message : '添加失败，请重试')
  } finally {
    saving.value = ''
  }
}

onMounted(() => {
  out.value?.focus({ preventScroll: true })
  void load()
})
onBeforeUnmount(stopSpeaking)
</script>

<style scoped>
/* Everything on the desk is measured in cqw, a hundredth of the desk's width, so it stays on the painted book. */
.book { position: absolute; inset: 0; z-index: 340; overflow: hidden; background: #a9713f }
.desk { position: absolute; left: 50%; top: 50%; width: min(max(100vw, 160vh), 187vh); aspect-ratio: 1.6; transform: translate(-50%, -50%); container-type: inline-size; perspective: 2400px }
.table { position: absolute; inset: 0; width: 100%; height: 100% }
/* On a flat window the picture is narrower than the screen and fades into a blurred copy of itself. */
.book::before { content: ''; position: absolute; inset: -40px; background: var(--table) center / cover; filter: blur(18px) }
@media (min-aspect-ratio: 187 / 100) {
  .table { mask-image: linear-gradient(90deg, transparent, #000 5%, #000 95%, transparent) }
}
.out { position: absolute; left: max(26px, calc(50% - 50vw + 26px)); top: max(20px, calc(50% - 50vh + 20px)); z-index: 6 }

.tabs { position: absolute; left: 54%; top: 5.1%; z-index: 1; display: flex; gap: 1.2%; width: 35.5%; height: 7.4% }
.tab {
  flex: 0 1 25%;
  padding-bottom: 0.4cqw;
  font-size: max(15px, 1.4cqw);
  font-weight: 900;
  color: #fff8e6;
  background: var(--color) var(--paper);
  background-blend-mode: multiply;
  border: max(2.5px, 0.22cqw) solid var(--ink);
  border-bottom: 0;
  border-radius: 1cqw 0.9cqw 0 0;
  transform: translateY(16%);
  transition: transform 0.25s cubic-bezier(0.2, 1.8, 0.4, 1);
}
.tab.word { --color: #c9452d }
.tab.sentence { --color: #2c6690 }
.tab.culture { --color: #5f7f35 }
.tab.quiz { --color: #a8641c }
.tab:hover { transform: translateY(8%) }
.tab[aria-selected='true'] { transform: none }

.page { position: absolute; top: 18.4%; z-index: 3; display: flex; flex-direction: column; width: 33%; height: 64%; font-size: max(14px, 1.32cqw) }
.page.left { left: 12.6% }
.page.right { left: 54.6% }
.page p, .page h1, .page h2 { margin: 0 }
.page h1 { font-size: 2.5cqw; line-height: 1.2; font-weight: 900; letter-spacing: 0.06em; overflow-wrap: anywhere }
.page .sub { margin-bottom: 0.9cqw; font-size: max(14px, 1.2cqw); color: var(--soft) }

.items { display: flex; flex-direction: column; gap: 0.35cqw; min-height: 0; margin: 0; padding: 0; overflow: auto; list-style: none }
.item { display: flex; align-items: baseline; justify-content: space-between; gap: 1cqw; width: 100%; padding: 0.42cqw 1cqw; text-align: left; border: max(2px, 0.18cqw) solid transparent; border-radius: 1cqw 0.8cqw 1.1cqw 0.7cqw }
.item b { font-size: 1.5cqw; font-weight: 900; overflow-wrap: anywhere }
.item span { color: var(--soft); text-align: right }
.item svg { margin-left: 0.5cqw; color: #4d7a31; vertical-align: -0.15em }
.item:hover { background: #f6d98766 }
.item[aria-pressed='true'] { background: var(--yellow); border-color: var(--ink) }
.item[aria-pressed='true'] span { color: var(--ink) }
.long .item b { font-size: 1.36cqw; line-height: 1.35; font-weight: 700 }
.todo { margin-top: auto; padding: 1cqw 1.2cqw; border: max(2px, 0.16cqw) dashed #c9a468; border-radius: 1.2cqw }
.todo h2 { font-size: 1.3cqw; font-weight: 900 }
.todo ul { margin: 0.3cqw 0 0; padding-left: 1.5cqw; font-weight: 600 }

.body { flex: 1; min-height: 0; overflow: auto }
.big { display: flex; align-items: center; justify-content: space-between; gap: 1cqw; margin-top: 1.4cqw; padding: 2px 2px 7px 0 }
.big h2 { font-size: 4.5cqw; line-height: 1.08; font-weight: 900; text-wrap: balance; overflow-wrap: anywhere }
.big h2.middle { font-size: 3.4cqw }
.big h2.small { font-size: 2.35cqw; line-height: 1.28; font-weight: 700 }
.big h2.tiny { font-size: 1.7cqw; line-height: 1.35; font-weight: 700 }
.page .mean { margin-top: 0.6cqw; font-size: 2cqw; line-height: 1.4; font-weight: 900 }
.example { display: flex; align-items: center; gap: 1cqw; margin-top: 1.6cqw; padding: 1cqw 1.2cqw; background: #ffffff8c; border-left: 0.45cqw solid #58a9c4; border-radius: 0.4cqw 1cqw 1cqw 0.4cqw }
.example p { flex: 1; font-size: 1.65cqw; line-height: 1.4 }
.example mark { color: inherit; background: linear-gradient(transparent 55%, #f4c95a 55%) }
.page .use { margin-top: 1.4cqw; font-size: 1.5cqw; font-weight: 600; line-height: 1.7 }

.step { display: flex; gap: 1cqw; padding-top: 0.8cqw; margin-top: auto }
.step .toon-key { flex: 1 1 0; width: auto; min-width: 0; height: 3.9cqw; min-height: 40px; margin-bottom: 7px; font-size: max(15px, 1.35cqw) }
.step .add { flex-grow: 1.5; background-color: #cfe3a4 }
.step .add:disabled { filter: none; opacity: 1; color: #4d7a31; background: none; border-color: transparent; box-shadow: none }

.pips { display: flex; gap: 0.5cqw; margin-top: 0.4cqw }
.pips i { flex: 1; height: 1.05cqw; background: var(--off); border: max(2px, 0.18cqw) solid var(--ink); border-radius: 0.6cqw }
.pips .yes { background: var(--on) }
.pips .no { background: #d9664a }
.pips .at { background: var(--yellow) }
.asked { margin: auto 0; padding-bottom: 3cqw; text-align: center }
.asked h2 { font-size: 4cqw; line-height: 1.2; font-weight: 900; text-wrap: balance }
.asked h2.small { font-size: 2.6cqw; line-height: 1.4 }
.asked .score { font-size: 6cqw; line-height: 1; font-weight: 900 }
.options { display: flex; flex-direction: column; gap: 1.35cqw; padding: 2px 0 8px }
.option { justify-items: start; height: auto; min-height: 4.5cqw; padding: 0.5cqw 1.6cqw; font-size: 1.6cqw; line-height: 1.35; font-weight: 700; letter-spacing: 0; text-align: left; background-color: #fffaf0 }
.option.yes { background-color: #c4dc93 }
.option.no { background-color: #f3b19c }
.page .told { min-height: 4.6cqw; margin-top: 0.8cqw; line-height: 1.55 }
.told em { display: block; font-style: normal; font-weight: 600 }
.missed { min-height: 0; margin: 1cqw 0 0; padding: 0; overflow: auto; list-style: none }
.missed li { display: flex; align-items: center; justify-content: space-between; gap: 1cqw; padding: 0.45cqw 0; font-size: 1.4cqw; border-bottom: 2px dashed #d9bd86 }

.leaf { position: absolute; left: 50%; top: 12.7%; z-index: 5; width: 41.3%; height: 76.6%; visibility: hidden; pointer-events: none; transform-origin: 0 50%; background: linear-gradient(90deg, #d9bd8c, #f7e8c8 12%, #fbf1da 70%, #f1ddb4); border-radius: 0 0.6cqw 0.6cqw 0; box-shadow: 0 0 2cqw #2b1f1855 }
/* On a flat window the desk is taller than the screen. The button keeps to the visible edge. */
.start { position: absolute; right: 7.6%; bottom: calc(max(0px, (62.5cqw - 100vh) / 2) + 1.7cqw); z-index: 6; width: 17.5%; height: max(46px, 4.4cqw); font-size: max(18px, 1.75cqw) }

@media (max-width: 760px) {
  .book { background: #f8ebc9; container-type: inline-size }
  .desk { position: static; display: flex; flex-direction: column; width: 100%; height: 100%; padding: 29cqw 7.5cqw 92px; aspect-ratio: auto; transform: none; container-type: normal }
  .table { height: auto; aspect-ratio: 0.45; inset: 0 0 auto }
  .book::before { display: none }
  .table { mask-image: none }
  .out { left: 12px; top: 12px; height: 48px }
  .tabs { position: relative; inset: auto; flex: none; gap: 6px; width: 100%; height: 42px }
  .tab, .tab:hover { flex-basis: 50%; padding: 0; font-size: 15px; border: 2.5px solid var(--ink); border-radius: 12px; opacity: 0.72; transform: none }
  .tab[aria-selected='true'] { opacity: 1; box-shadow: 0 0 0 3px var(--yellow) }
  .page { position: relative; inset: auto !important; width: auto; height: auto; font-size: 15px }
  .page.right { order: 1; flex: none; max-height: 62%; padding-top: 14px }
  .page.left { order: 2; flex: 1; min-height: 0; margin-top: 12px; padding-top: 10px; border-top: 2px dashed #cdb27a }
  .page.left h1, .page.left > .sub { display: none }
  .quizzing .page.left { order: 1; flex: none; margin: 0; border: 0 }
  .quizzing .page.right { order: 2; flex: 1; max-height: none; overflow: auto }
  .page .sub { margin-bottom: 0; font-size: 15px }
  .items { gap: 2px }
  .item { padding: 5px 10px; border-radius: 12px }
  .item b { font-size: 17px }
  .long .item b { font-size: 16px }
  .todo { margin-top: 14px; padding: 10px 14px }
  .todo h2 { font-size: 16px }
  .todo ul { padding-left: 20px }
  .big { margin-top: 2px }
  .big h2 { font-size: 38px }
  .big h2.middle { font-size: 32px }
  .big h2.small { min-height: 2.56em; font-size: 23px }
  .big h2.tiny { font-size: 18px }
  .page .mean { margin-top: 2px; font-size: 20px }
  .example { gap: 10px; margin-top: 10px; padding: 8px 12px }
  .example p { min-height: 2.8em; font-size: 17px }
  .page .use { margin-top: 8px; font-size: 16px; line-height: 1.55 }
  .step { gap: 10px; padding-top: 12px }
  .step .toon-key { height: 44px; font-size: 15px }
  .pips { gap: 5px; margin-top: 12px }
  .pips i { height: 11px }
  .asked { padding: 18px 0 }
  .asked h2 { font-size: 32px }
  .asked h2.small { font-size: 22px }
  .asked .score { font-size: 56px }
  .options { gap: 13px }
  .option { min-height: 50px; padding: 6px 14px; font-size: 17px }
  .page .told { min-height: 4.6em; margin-top: 10px }
  .missed li { padding: 6px 0; font-size: 16px }
  .leaf { display: none }
  .start { left: 7.5cqw; right: 7.5cqw; bottom: 22px; width: auto; height: 54px; font-size: 20px }
}
@media (prefers-reduced-motion: reduce) {
  .tab { transition: none }
}
</style>
