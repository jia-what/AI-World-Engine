<template>
  <article ref="card" class="toon-card recall">
    <template v-if="!result">
      <p class="kind">{{ task }} <MistakeTag :type="item.errorType" /></p>
      <p class="prompt" :lang="item.type === 'correction' && english ? 'en' : undefined">{{ item.type === 'correction' ? item.originalText : item.meaning }}</p>
      <p v-if="item.type === 'word' && item.example" lang="en" class="example">{{ item.example }}</p>
      <form @submit.prevent="check(answer.trim())">
        <input ref="field" v-model="answer" class="toon-field" aria-label="你的答案" maxlength="1000" :readonly="busy"
          :placeholder="placeholder" autocomplete="off" spellcheck="false" />
        <div class="two">
          <button type="button" class="toon-key" :disabled="busy" @click="check('')">想不起来</button>
          <button type="submit" class="toon-key is-go" :disabled="busy || !answer.trim()">{{ reading ? '正在看你的答案…' : '看答案' }}</button>
        </div>
      </form>
    </template>

    <div v-else aria-live="polite">
      <p class="kind" :class="right ? 'right' : 'off'">{{ verdict }}</p>
      <template v-if="result.accepted && !result.matched">
        <p class="prompt" lang="en">{{ answer }}</p>
        <p class="yours">参考说法：<span lang="en">{{ result.answer }}</span><SpeakButton :text="result.answer" /></p>
      </template>
      <template v-else>
      <p class="prompt answer" lang="en">
        <template v-for="(part, i) in parts.expected" :key="i"><span v-if="part.same || !answer">{{ part.text }}</span><ins v-else>{{ part.text }}</ins>{{ ' ' }}</template>
        <SpeakButton :text="result.answer" />
      </p>
      <p v-if="answer && !result.matched" class="yours">你写的：<span lang="en"><template v-for="(part, i) in parts.answer" :key="i"><span v-if="part.same">{{ part.text }}</span><del v-else>{{ part.text }}</del>{{ ' ' }}</template></span></p>
      </template>
      <p v-if="result.note" class="example">{{ result.note }}</p>
      <p v-else-if="result.explanation" class="example">{{ result.explanation }}</p>
      <p v-if="answer && !right && !result.note && item.type === 'correction'" class="hint">意思对、表达不同也可以算记住，请自己判断。</p>
      <p class="ask">{{ ask }}</p>
      <div class="ratings" role="group" aria-label="记忆程度">
        <button v-for="option in ratings" :key="option.value" type="button" class="toon-key" :disabled="busy"
          :class="{ suggested: option.value === suggested }" @click="rate(option.value)">
          {{ option.label }}<small>{{ intervalText(result.intervals[option.value]) }}</small>
        </button>
      </div>
    </div>
  </article>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { checkAnswer, rateCard, type Rating, type ReviewItem, type ReviewResult } from '../../api/review'
import { play } from '../../sound'
import SpeakButton from '../../components/SpeakButton.vue'
import MistakeTag from '../../world/MistakeTag.vue'
import { compareWords, isEnglish } from '../../utils/compareWords'

/** One item to recall: the question, then the answer and how well it was remembered. Use the card id as its key. */
const props = defineProps<{ item: ReviewItem; placeholder: string; ask: string }>()
const emit = defineEmits<{
  /** `next` says in words when the item comes back, `dueCount` is what is left of the same kind. */
  rated: [outcome: { next: string; answer: string; dueCount: number; forgot: boolean; stage: number }]
  /** The item was reviewed or removed in another tab. */
  lost: []
}>()

const ratings: { value: Rating; label: string }[] = [
  { value: 'again', label: '忘记了' },
  { value: 'hard', label: '有点难' },
  { value: 'good', label: '记住了' },
  { value: 'easy', label: '很简单' },
]
const calm = window.matchMedia('(prefers-reduced-motion: reduce)').matches

const answer = ref('')
const result = ref<ReviewResult | null>(null)
const busy = ref(false)
const field = ref<HTMLInputElement>()
const card = ref<HTMLElement>()
/** The mistake was to say it in Chinese. */
const english = computed(() => isEnglish(props.item.originalText ?? ''))
const task = computed(() => (props.item.type === 'word' ? '写出对应的单词或短语' : english.value ? '改正这句话' : '用英语说这句话'))
/** An answer in other words is looked at by the model, which takes a moment. */
const reading = ref(false)
const right = computed(() => Boolean(result.value?.accepted || result.value?.matched))
const verdict = computed(() => {
  if (!result.value) return ''
  if (result.value.matched) return '答对了'
  if (result.value.accepted) return '这样说也可以'
  if (!answer.value) return '看看参考答案'
  return result.value.note ? '还差一点' : '和参考答案不同'
})
const parts = computed(() => compareWords(answer.value, result.value?.answer || ''))
// Only a hint: the learner decides how well it was remembered.
const suggested = computed<Rating>(() => (right.value ? 'good' : 'again'))
const intervalText = (days: number) => (days === 1 ? '明天' : `${days} 天后`)

onMounted(() => field.value?.focus({ preventScroll: true }))

async function check(text: string) {
  if (busy.value) return
  busy.value = true
  reading.value = Boolean(text)
  try {
    const found = await checkAnswer(props.item.cardId, text)
    play('card')
    if (!calm) {
      card.value?.animate({ transform: ['perspective(1400px)', 'perspective(1400px) rotateY(90deg)'] }, { duration: 160, easing: 'ease-in' })
      await new Promise((resolve) => setTimeout(resolve, 150))
    }
    result.value = found
    answer.value = text
    // Whether other words were wrong is only known when somebody has looked at them.
    if (right.value) play('right', 0.12)
    else if (text && (found.note || props.item.type === 'word')) play('wrong', 0.12)
    if (!calm) card.value?.animate({ transform: ['perspective(1400px) rotateY(-90deg)', 'perspective(1400px)'] }, { duration: 260, easing: 'cubic-bezier(0.2, 1.5, 0.4, 1)' })
  } catch (e) {
    recover(e)
  } finally {
    busy.value = reading.value = false
  }
}

async function rate(rating: Rating) {
  if (busy.value || !result.value) return
  busy.value = true
  try {
    const { cardId, reviewCount } = props.item
    const { dueCount, stage } = await rateCard(cardId, { answer: answer.value, rating, reviewCount })
    // The card stays busy: it is about to leave.
    emit('rated', { next: intervalText(result.value.intervals[rating]), answer: result.value.answer, dueCount, stage, forgot: rating === 'again' })
  } catch (e) {
    busy.value = false
    recover(e)
  }
}

function recover(e: unknown) {
  ElMessage.error(e instanceof Error ? e.message : '操作失败，请重试')
  if (['REVIEW_ALREADY_DONE', 'NOT_FOUND'].includes((e as { code?: string }).code || '')) emit('lost')
}
</script>

<style scoped>
.recall { width: min(680px, 100%); padding: 24px 36px 34px }
.two { display: grid; grid-template-columns: 1fr 1.5fr; gap: 16px; align-items: end; margin-top: 18px }
.kind { margin: 0; font-size: 17px; font-weight: 900; color: #1f5075 }
.kind.right { color: #3f6d27 }
.kind.off { color: #a03325 }
.prompt { margin: 4px 0 0; font-size: 30px; font-weight: 900; line-height: 1.35; overflow-wrap: anywhere }
.example, .yours { margin: 8px 0 0; font-size: 18px; overflow-wrap: anywhere }
.hint, .ask { margin: 8px 0 0; color: var(--soft) }
.ask { margin-top: 18px; font-weight: 900 }
form { margin-top: 18px }
.toon-field { height: 56px; font-size: 21px }
del { color: #a03325; text-decoration-thickness: 3px }
ins { color: #3f6d27; text-decoration-thickness: 3px; text-underline-offset: 5px }
.ratings { display: grid; grid-template-columns: repeat(4, minmax(0, 1fr)); gap: 12px; margin-top: 8px }
.ratings .toon-key { height: 66px; align-content: center; line-height: 1.25; font-size: 18px }
.ratings small { font-size: 15px; letter-spacing: 0; color: var(--soft) }
.ratings .suggested { background-color: #a9cb7f }
.ratings .suggested small { color: #33471f }
@media (max-width: 760px) {
  .recall { padding: 18px 20px 26px }
  .prompt { font-size: 24px }
  .ratings { grid-template-columns: 1fr 1fr }
  .ratings .toon-key { height: 58px }
}
</style>
