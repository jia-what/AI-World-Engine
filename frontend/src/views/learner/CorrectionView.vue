<template>
  <ScenePage room="room-study" title="句子纠错" lead="把想说的英文打在纸上，红笔会帮你改">
    <div class="work">
      <section class="typing" :class="{ submitting }" aria-label="写句子">
        <img class="machine" :src="picture('typewriter')" alt="" draggable="false" />
        <div class="feed" :class="{ flying }" aria-live="polite">
          <Transition name="feed" mode="out-in">
            <article v-if="result" :key="result.id" ref="sheet" class="sheet">
              <CorrectedSheet :item="result" />
              <p v-if="result.inReview" class="small">已加入<RouterLink to="/review/sentences">句子复习</RouterLink>，不想复习可以在纠错本里移出。</p>
              <div class="row"><button type="button" class="toon-key is-go" @click="collect">收进纠错本</button></div>
            </article>
            <form v-else key="blank" class="sheet" @submit.prevent="submit">
              <textarea ref="field" v-model="text" rows="4" maxlength="500" :readonly="submitting" aria-label="英文原句" lang="en"
                placeholder="在这里输入英文句子…" spellcheck="false" @input="submitError = ''; play('type')" @keydown.enter.exact.prevent="submit" />
              <p v-if="submitError" class="bad" role="alert">{{ submitError }}</p>
              <p class="small"><span>{{ text.length }} / 500</span><button type="button" class="toon-link" :disabled="submitting" @click="fillExample">填入示例句</button></p>
              <div class="row"><button type="submit" class="toon-key is-go" :disabled="submitting || !text.trim()">{{ submitting ? '正在改…' : '开始纠错' }}</button></div>
            </form>
          </Transition>
        </div>
        <!-- The front of the machine once more, so that the sheet runs behind the paper rail. -->
        <img class="machine front" :src="picture('typewriter')" alt="" draggable="false" />
      </section>

      <div class="desk">
        <button ref="book" type="button" class="book" :class="{ ajar: storing }" :aria-label="`打开纠错本${total === null ? '' : `，共 ${total} 句`}`" @click="reading = true">
          <img :src="picture(storing ? 'notebook-open' : 'notebook')" alt="" draggable="false" />
          <span>纠错本<b v-if="total !== null">{{ total }} 句</b></span>
        </button>
        <RouterLink v-if="due" class="toon-key again" to="/review/sentences">{{ due }} 句待复习</RouterLink>
      </div>
    </div>

    <CorrectionBook v-if="reading" :due="due" :type="kind" @close="reading = false" @review="reviewChanged" @removed="removed" />
  </ScenePage>
</template>

<script setup lang="ts">
import { nextTick, onMounted, ref } from 'vue'
import { useRoute } from 'vue-router'
import { listCorrections, submitCorrection, type SentenceCorrection } from '../../api/corrections'
import { getReviewSummary } from '../../api/review'
import { play } from '../../sound'
import { loadPictures, picture } from '../../world/pictures'
import ScenePage from '../../world/ScenePage.vue'
import CorrectedSheet from './CorrectedSheet.vue'
import CorrectionBook from './CorrectionBook.vue'

const calm = window.matchMedia('(prefers-reduced-motion: reduce)').matches

const text = ref('')
const submitError = ref('')
const submitting = ref(false)
const field = ref<HTMLTextAreaElement>()
const result = ref<SentenceCorrection | null>(null)
let pending: { clientRequestId: string; text: string } | null = null

// ---- the notebook
const sheet = ref<HTMLElement>()
const book = ref<HTMLElement>()
/** Null as long as the number is unknown; the notebook opens all the same. */
const total = ref<number | null>(null)
/** Sentences to review today */
const due = ref(0)
/** The learning analysis links to one kind of mistake. */
const kind = String(useRoute().query.type ?? '')
const reading = ref(Boolean(kind))
const storing = ref(false)
const flying = ref(false)

onMounted(() => {
  void count()
  void loadPictures(['notebook-open'])
})
const count = () => {
  void countDue()
  return listCorrections(1, 1).then((data) => { total.value = data.total }, () => {})
}
const countDue = () => getReviewSummary().then((data) => { due.value = data.sentences }, () => {})

/** The sheet comes out of the machine and flies into the notebook. The server has kept the sentence already. */
async function collect() {
  if (storing.value || !sheet.value || !book.value) return
  storing.value = true
  if (!calm) {
    const from = sheet.value.getBoundingClientRect()
    const to = book.value.getBoundingClientRect()
    const x = to.left + to.width * 0.5 - from.left - from.width / 2
    const y = to.top + to.height * 0.42 - from.top - from.height / 2
    const lifted = 'translateY(-70px) rotate(-1deg)'
    await sheet.value.animate({ transform: ['none', lifted] }, { duration: 260, easing: 'ease-out', fill: 'forwards' }).finished
    // Out of the roller, so nothing hides it any more.
    flying.value = true
    await sheet.value.animate([
      { transform: lifted, opacity: 1, easing: 'cubic-bezier(0.4, 0, 0.7, 0.8)' },
      { transform: `translate(${x * 0.55}px, ${y * 0.4 - 90}px) scale(0.55) rotate(9deg)`, opacity: 1, offset: 0.55, easing: 'cubic-bezier(0.3, 0.3, 0.6, 1)' },
      { transform: `translate(${x}px, ${y}px) scale(0.17) rotate(15deg)`, opacity: 1, offset: 0.93 },
      { transform: `translate(${x}px, ${y + 12}px) scale(0.15) rotate(15deg)`, opacity: 0 },
    ], { duration: 780, fill: 'forwards' }).finished
  }
  storing.value = false
  play('set')
  if (!calm) book.value?.animate({ transform: ['none', 'scale(1.09, 0.86)', 'scale(0.97, 1.05)', 'none'] }, { duration: 380, easing: 'ease-out' })
  void count()
  text.value = ''
  result.value = null
  await nextTick()
  // The old sheet leaves first.
  setTimeout(() => {
    flying.value = false
    field.value?.focus({ preventScroll: true })
  }, calm ? 0 : 700)
}

function reviewChanged(id: number, inReview: boolean) {
  if (result.value?.id === id) result.value.inReview = inReview
  void countDue()
}

/** The sheet in the machine may be the one that is gone from the book. */
function removed(id: number) {
  if (result.value?.id === id) result.value = null
  void count()
}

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
  try {
    if (pending?.text !== original) {
      pending = { clientRequestId: crypto.randomUUID(), text: original }
    }
    result.value = (await submitCorrection(pending)).data
    pending = null
  } catch (error) {
    const failure = error as Error & { code?: string }
    submitError.value = failure.code === 'AI_UNAVAILABLE'
      ? '暂时无法完成纠错。原句已保留，可以再试一次。'
      : failure.message || '纠错请求失败，请重试。'
  } finally {
    submitting.value = false
  }
}
</script>

<style scoped>
.work { flex: 1; display: grid; --desk: clamp(300px, 25vw, 460px); grid-template-columns: minmax(0, 1fr) var(--desk); gap: 20px; width: min(1700px, 100%); margin: 0 auto }

/* --m is the width of the machine, --show how much of its height is seen. Its picture is 1780 by 900: the roller lies
   between 16% and 84% of the width, the paper rail 0.115 widths below the top edge. */
.typing { --m: min(1180px, 100vw - var(--desk) - 70px); --show: min(46vh, var(--m) * 0.5); position: relative; display: flex; flex-direction: column; align-items: center; justify-content: flex-end; min-width: 0; margin-bottom: -112px; padding-bottom: calc(var(--show) - var(--m) * 0.122) }
.machine { position: absolute; top: calc(100% - var(--show)); left: 50%; width: var(--m); max-width: none; transform: translateX(-50%); pointer-events: none }
.front { z-index: 2; clip-path: inset(22.4% 0 0 0) }
.submitting .machine { animation: hammer 0.13s infinite }
@keyframes hammer { 50% { transform: translateX(-50%) translateY(2px) rotate(0.12deg) } }

.flying { z-index: 5 }
.feed:not(.flying) { z-index: 1 }
.feed { position: relative; display: flex; justify-content: center; width: 100%; padding-top: 14px }
.sheet { width: calc(var(--m) * 0.66); padding: 24px 36px 50px; background: #fffdf4 var(--paper); background-blend-mode: multiply; border: 3px solid var(--ink); border-bottom: 0; border-radius: 6px 8px 0 0; box-shadow: 0 8px 20px #2b1f1833 }
.feed-enter-active { transition: transform 0.7s steps(7, end) }
.feed-enter-from { transform: translateY(92%) }
.feed-leave-active { transition: transform 0.45s cubic-bezier(0.6, 0, 0.9, 0.6), opacity 0.45s }
.feed-leave-to { opacity: 0; transform: translateY(-60%) rotate(5deg) }
textarea { display: block; width: 100%; padding: 0; font: 700 23px/1.75 'Courier New', Consolas, monospace; color: var(--ink); background: repeating-linear-gradient(#0000 0 38.25px, #2c669038 38.25px 40.25px) local; border: 0; outline: 0; resize: none }
.sheet:focus-within { border-color: #1f5075 }
textarea::placeholder { color: #7d6b58; opacity: 1 }
.small { display: flex; flex-wrap: wrap; align-items: center; justify-content: space-between; gap: 6px; margin: 8px 0 0; color: var(--soft) }
article .small { display: block }
.small a { font-weight: 900; color: #1f5075; text-decoration: underline; text-underline-offset: 4px }
.row { margin-top: 10px }
.sheet .toon-key { height: 50px; font-size: 19px }
.bad { margin: 8px 0 0; font-weight: 900; color: #a03325 }

/* It lies on the desk, right of the machine. */
.desk { align-self: end; display: grid; justify-items: center; gap: 14px; margin-bottom: 4px }
.again { width: auto; height: 56px; padding: 0 26px; font-size: 21px; background-color: #a9cb7f }
.book { display: grid; justify-items: center; width: 100%; transform-origin: 50% 80% }
.book img { width: 100%; filter: drop-shadow(0 12px 9px #2b1f1866); transition: transform 0.35s cubic-bezier(0.2, 2, 0.4, 1) }
.book:hover img { transform: translateY(-6px) rotate(-1.5deg) }
.book:active img { transform: scale(1.04, 0.94) }
.book span { display: flex; align-items: center; gap: 10px; margin-top: -18px; padding: 7px 24px 9px; font-size: 25px; font-weight: 900; background: #fffaf0 var(--paper); background-blend-mode: multiply; border: 3px solid var(--ink); border-radius: 14px 12px 15px 11px; box-shadow: 0 4px 0 var(--ink) }
.book b { font-weight: 900; color: #a03325 }

@media (max-width: 1000px) {
  .typing { --m: min(900px, 100vw - 40px); --show: min(380px, var(--m) * 0.5); min-height: 520px; margin: 0 0 -104px }
  .desk { display: flex; flex-wrap: wrap; align-items: center; align-self: auto; justify-content: center; gap: 4px 14px; margin: 8px 0 0 }
  .book { display: flex; align-items: center; justify-content: center; gap: 4px; width: max-content }
  .book img { width: 150px }
  .book span { margin: 0; padding: 5px 18px 6px; font-size: 21px }
  .work { display: flex; flex-direction: column-reverse; justify-content: flex-end }
}
@media (max-width: 760px) {
  .desk { flex-wrap: nowrap; gap: 10px }
  .book img { width: 96px }
  .book span { padding: 5px 12px 6px; font-size: 18px }
  .again { height: 40px; padding: 0 12px; font-size: 16px }
  .typing { --m: 500px; --show: 230px; min-height: 0 }
  .sheet { width: 334px; max-width: 100%; padding: 14px 18px 36px }
  textarea { font-size: 19px; background: none }
}
@media (prefers-reduced-motion: reduce) {
  .submitting .machine { animation: none }
  .feed-enter-active, .feed-leave-active, .book img { transition: none }
}
</style>
