<template>
  <dialog ref="box" autofocus class="toon spread-book" aria-label="纠错本" @cancel.prevent="emit('close')" @mousedown.self="emit('close')">
    <div class="spread" :class="{ reading: narrowReading }">
      <section class="page left">
        <h2>纠错本<small v-if="total">{{ kind ? '' : '共 ' }}{{ total }} 句</small><RouterLink v-if="total" class="toon-key go" to="/review/sentences">去复习<b v-if="due">{{ due }} 句</b></RouterLink></h2>
        <label v-if="types.length" class="kinds">只看
          <select v-model="kind" @change="open(1)">
            <option value="">全部句子</option>
            <option v-for="item in types" :key="item.type" :value="item.type">{{ MISTAKES[item.type] ?? item.type }}（{{ item.total }} 句）</option>
          </select>
        </label>
        <p v-if="error" class="bad" role="alert">纠错本没有打开。<button type="button" class="toon-link" @click="open(page)">重新加载</button></p>
        <p v-else-if="loading && !lines.length" role="status">正在翻开本子…</p>
        <p v-else-if="!lines.length">还没有收进来的句子，写下第一句吧。</p>
        <ul>
          <li v-for="item in lines" :key="item.id">
            <button type="button" :aria-pressed="item.id === picked?.id" @click="pick(item); narrowReading = true">
              <span lang="en">{{ item.originalText }}</span>
              <small>{{ formatTime(item.createdAt) }}<b v-if="item.inReview">复习中</b></small>
            </button>
          </li>
        </ul>
        <PageNumbers aria-label="纠错本翻页" :page="page" :pages="Math.ceil(total / size)" :busy="loading || turning" @go="open" />
      </section>

      <section class="page right" aria-live="polite">
        <template v-if="picked">
          <button type="button" class="toon-key list" @click="narrowReading = false">回到目录</button>
          <p class="date">{{ formatTime(picked.createdAt) }}</p>
          <div class="sheet"><CorrectedSheet :key="picked.id" :item="picked" /></div>
          <p v-if="switchError" class="bad" role="alert">{{ switchError }}</p>
          <p v-else-if="sure" class="bad">移出后，这句话已有的复习进度会清除。</p>
          <div class="keys">
            <button type="button" class="toon-key" :disabled="switching" @click="toggleReview(picked)">
              {{ sure ? '确定移出' : picked.inReview ? '移出复习' : '加入复习' }}
            </button>
            <button v-if="sure" type="button" class="toon-key" :disabled="switching" @click="sure = false">先留着</button>
          </div>
        </template>
      </section>
      <i ref="leaf" class="leaf" aria-hidden="true" />
      <button type="button" class="toon-round shut" aria-label="合上本子" @click="emit('close')"><ToonIcon name="close" :size="22" :weight="3" /></button>
    </div>
  </dialog>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { listCorrections, setCorrectionReview, type SentenceCorrection } from '../../api/corrections'
import PageNumbers from '../../components/PageNumbers.vue'
import { MISTAKES } from '../../world/skills'
import ToonIcon from '../../world/ToonIcon.vue'
import CorrectedSheet from './CorrectedSheet.vue'

/** All corrected sentences: the list on the left page, the marked sentence on the right one. Use it with v-if. */
/** `due` is the number of sentences to review today, `type` the kind of mistake to begin with. */
const props = defineProps<{ due: number; type?: string }>()
const emit = defineEmits<{ close: []; review: [id: number, inReview: boolean] }>()

const calm = window.matchMedia('(prefers-reduced-motion: reduce)').matches
const box = ref<HTMLDialogElement>()
const leaf = ref<HTMLElement>()
// As many lines as a page of the book is high.
const size = Math.min(9, Math.max(5, Math.floor((Math.min(window.innerHeight - 40, 760) - 262) / 60)))
const lines = ref<SentenceCorrection[]>([])
const total = ref(0)
/** Kind of mistake to show, empty for all sentences */
const kind = ref(props.type ?? '')
const types = ref<{ type: string; total: number }[]>([])
const page = ref(1)
const loading = ref(false)
const turning = ref(false)
const error = ref(false)
const picked = ref<SentenceCorrection | null>(null)
/** A phone shows one page at a time. */
const narrowReading = ref(false)
const sure = ref(false)
const switching = ref(false)
const switchError = ref('')

onMounted(() => {
  box.value?.showModal()
  void open(1)
})

async function open(target: number) {
  loading.value = true
  error.value = false
  try {
    const data = await listCorrections(target, size, kind.value || undefined)
    types.value = data.types ?? []
    const forward = target > page.value
    const turn = () => { lines.value = data.items; total.value = data.total; page.value = target }
    const read = () => { pick(data.items[0] ? lines.value.find((item) => item.id === data.items[0].id) ?? data.items[0] : null) }
    if (calm || target === page.value || narrow()) {
      turn()
      read()
    } else {
      // The leaf hides the page it rises from at once and the page it falls on at the end.
      turning.value = true
      if (forward) pick(null)
      else turn()
      await leaf.value!.animate(
        [{ visibility: 'visible', transform: `rotateY(${forward ? 0 : -180}deg)` }, { visibility: 'visible', transform: `rotateY(${forward ? -180 : 0}deg)` }],
        { duration: 520, easing: 'cubic-bezier(0.45, 0.05, 0.4, 1)' },
      ).finished
      if (forward) turn()
      read()
      turning.value = false
    }
  } catch {
    error.value = true
    turning.value = false
  } finally {
    loading.value = false
  }
}
const narrow = () => window.innerWidth <= 860

function pick(item: SentenceCorrection | null) {
  picked.value = item
  sure.value = false
  switchError.value = ''
}

async function toggleReview(item: SentenceCorrection) {
  if (item.inReview && !sure.value) {
    sure.value = true
    return
  }
  switching.value = true
  switchError.value = ''
  try {
    await setCorrectionReview(item.id, !item.inReview)
    item.inReview = !item.inReview
    sure.value = false
    emit('review', item.id, item.inReview)
  } catch (e) {
    switchError.value = e instanceof Error ? e.message : '操作失败，请重试'
  } finally {
    switching.value = false
  }
}

function formatTime(value: string) {
  return new Date(value).toLocaleString('zh-CN', { month: 'numeric', day: 'numeric', hour: '2-digit', minute: '2-digit' })
}
</script>

<style scoped>
.spread-book { position: fixed; width: min(1180px, calc(100vw - 48px)); height: min(760px, calc(100dvh - 40px)); max-width: none; max-height: none; margin: auto; padding: 0; overflow: visible; color: var(--ink); background: none; border: 0; animation: come 0.4s cubic-bezier(0.2, 1.4, 0.4, 1) }
.spread-book:focus-visible { outline: none }
.spread-book::backdrop { background: #2b1f1899 }
@keyframes come { from { opacity: 0; transform: translate(26vw, 22vh) scale(0.3) rotate(9deg) } }
/* The red cover shows around the pages. */
.spread { position: relative; display: grid; grid-template-columns: 1fr 1fr; height: 100%; padding: 16px; background: #b5402f var(--paper); background-blend-mode: multiply; border: 4px solid var(--ink); border-radius: 18px 20px 17px 21px; box-shadow: 0 9px 0 var(--ink), 0 24px 40px #2b1f1866; perspective: 2600px }
.page { position: relative; display: flex; flex-direction: column; min-width: 0; min-height: 0; padding: 26px 34px 22px; background: #fffaf0 var(--paper); background-blend-mode: multiply; border: 3px solid var(--ink) }
.left { border-radius: 10px 0 0 10px; border-right: 0; background-image: linear-gradient(90deg, #0000 86%, #7a5a3a40), var(--paper) }
.right { border-radius: 0 10px 10px 0; border-left: 2px solid #b79a74; background-image: linear-gradient(270deg, #0000 86%, #7a5a3a40), var(--paper) }
.leaf { position: absolute; left: 50%; top: 16px; bottom: 16px; z-index: 5; width: calc(50% - 16px); visibility: hidden; pointer-events: none; transform-origin: 0 50%; background: linear-gradient(90deg, #d9c39c, #fbf1da 14%, #fffaf0 70%, #f3e4c4); border: 3px solid var(--ink); border-radius: 0 10px 10px 0 }
.shut { position: absolute; right: -10px; top: -12px; z-index: 6; width: 46px; height: 46px }

h2 { display: flex; align-items: baseline; gap: 12px; margin: 0 0 10px; font-size: 28px; font-weight: 900 }
h2 small { font-size: 16px; color: var(--soft) }
.go { display: flex; align-items: center; justify-content: center; gap: 7px; align-self: center; width: auto; height: 42px; margin: 0 26px 0 auto; padding: 0 16px; font-size: 17px; background-color: #a9cb7f }
.kinds { display: flex; align-items: center; gap: 10px; margin-bottom: 8px; font-size: 16px; font-weight: 700 }
.kinds select { height: 40px; padding: 0 12px; font: inherit; font-weight: 900; color: var(--ink); background: #fffdf6; border: 2.5px solid var(--ink); border-radius: 12px 10px 13px 9px; cursor: pointer }
.page > p { margin: 6px 0 }
ul { flex: 1; min-height: 0; margin: 0 -8px 10px; padding: 0 8px; overflow-y: auto; list-style: none }
li button { display: flex; align-items: center; gap: 12px; width: 100%; height: 60px; padding: 0 10px; text-align: left; border-bottom: 2px solid #2c669038; border-radius: 6px 6px 0 0 }
li button:hover { background: #f6e3ae66 }
li [aria-pressed='true'] { background: #f6e3ae }
li span { flex: 1; min-width: 0; overflow: hidden; font-family: 'Courier New', Consolas, monospace; font-size: 18px; text-overflow: ellipsis; white-space: nowrap }
li small { flex: none; display: grid; justify-items: end; font-size: 15px; line-height: 1.3; color: var(--soft) }
li b { font-weight: 900; color: #a03325 }
.page :focus-visible { outline-color: var(--blue); outline-offset: -2px }

.right .date { margin: 0; font-size: 16px; color: var(--soft) }
.sheet { flex: 1; min-height: 0; overflow-y: auto }
.keys { display: grid; grid-template-columns: repeat(auto-fit, minmax(130px, 1fr)); gap: 16px; margin: 12px 0 8px }
.bad { font-weight: 900; color: #a03325 }
.list { display: none }

@media (max-width: 860px) {
  .spread-book { width: calc(100vw - 20px) }
  .spread { grid-template-columns: 1fr; padding: 10px }
  .page { padding: 20px 18px 16px; border: 3px solid var(--ink); border-radius: 9px }
  .right, .reading .left { display: none }
  .reading .right { display: flex }
  .shut { right: -4px }
  h2 { gap: 8px; font-size: 24px; white-space: nowrap }
  .go { margin-right: 0; padding: 0 12px }
  .list { display: grid; width: 120px; height: 40px; margin-bottom: 14px; font-size: 16px }
  li button { padding: 0 6px }
  li span { font-size: 17px }
}
@media (prefers-reduced-motion: reduce) { .spread-book { animation: none } }
</style>
