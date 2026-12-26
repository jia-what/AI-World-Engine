<template>
  <ScenePage room="room-greenhouse" title="生词本" :lead="watering ? '' : '每个生词是一盆花，记得越牢，长得越好'">
    <WateringBench v-if="watering" @leave="router.push({ query: {} })" />
    <template v-else>
      <form class="tools" role="search" @submit.prevent="load(1)">
        <input v-model="keyword" class="toon-field" type="search" placeholder="搜索单词或释义" aria-label="搜索单词或释义" @search="load(1)" />
        <button type="submit" class="toon-key">搜索</button>
        <button type="button" class="toon-key is-new" @click="edit()">种一个生词</button>
        <button type="button" class="toon-key is-water" @click="router.push({ query: { water: '1' } })"><img :src="picture('can')" alt="" />去浇水</button>
      </form>
      <div class="filters" role="group" aria-label="按长势筛选">
        <button v-for="[value, label] in FILTERS" :key="value" type="button" :aria-pressed="filter === value" @click="choose(value)">{{ label }}<b v-if="counts">{{ counts[value] }}</b></button>
      </div>

      <div ref="wall" class="wall">
        <section v-if="error" class="toon-card note">
          <p role="alert">{{ error }}</p>
          <button type="button" class="toon-key" @click="load(page)">重新加载</button>
        </section>
        <p v-else-if="loading && !words.length" class="toon-panel wait" role="status">正在搬花盆…</p>
        <section v-else-if="!words.length" class="toon-card note">
          <img :src="plantOf(0, 0)" alt="" />
          <p>{{ searched ? '没有找到匹配的生词' : filter === 'due' ? '今天没有缺水的花' : filter === 'all' ? '花架还空着，种下第一个生词吧' : `还没有“${FILTERS.find(([value]) => value === filter)![1]}”的花` }}</p>
          <button v-if="!searched && filter === 'all'" type="button" class="toon-key is-go" @click="edit()">种一个生词</button>
        </section>

        <div v-else class="shelves" :class="{ dim: loading }" :style="{ '--cols': across, '--pot': `${potWidth}px` }">
          <ul v-for="(row, r) in rows" :key="`${filter}-${page}-${r}`">
            <li v-for="(item, i) in row" :key="item.id" :style="{ '--late': `${(r * cols + i) * 0.03}s` }">
              <button type="button" class="pot" :class="{ dry: isDue(item) }" :style="{ '--grown': item.stage }" :aria-label="`${item.word}，${item.meaning}，${STAGES[item.stage]}${isDue(item) ? '，今天待复习' : ''}`" @click="shown = item">
                <span v-if="isDue(item)" class="drop"><svg viewBox="0 0 24 24" aria-hidden="true"><path d="M12 2.5c4 5.2 6.5 8.3 6.5 12a6.5 6.5 0 0 1-13 0c0-3.7 2.5-6.8 6.5-12z" /></svg></span>
                <img :src="plantOf(item.id, item.stage)" alt="" draggable="false" />
                <span class="sign"><strong lang="en" :class="{ long: item.word.length > 11 }">{{ item.word }}</strong><small>{{ item.meaning }}</small></span>
              </button>
            </li>
            <img class="plank" :src="picture('plank')" alt="" draggable="false" />
          </ul>
        </div>
      </div>

      <PageNumbers v-if="!error && counts && size" class="pager" aria-label="生词分页" :page="page" :pages="Math.ceil(counts[filter] / size)" :busy="loading" @go="turnTo" />
    </template>

    <ToonDialog v-if="shown" :key="shown.id" :label="shown.word" @close="close">
      <div class="detail">
        <img :src="plantOf(shown.id, shown.stage)" alt="" />
        <div>
          <h2 lang="en">{{ shown.word }}<SpeakButton :text="shown.word" /></h2>
          <p class="meaning">{{ shown.meaning }}</p>
          <p class="kind">{{ flowerOf(shown.id) }}</p>
        </div>
      </div>
      <p v-if="shown.example" class="example" lang="en">{{ shown.example }}<SpeakButton :text="shown.example" /></p>
      <p class="plan"><b>{{ STAGES[shown.stage] }}</b>{{ schedule(shown) }}</p>
      <p class="care">{{ CARE[shown.stage] }}</p>
      <p v-if="failure" class="bad" role="alert">{{ failure }}</p>
      <p v-if="sure" class="bad">删除后，它的复习计划也会一起删除。</p>
      <div class="two">
        <button type="button" class="toon-key" :disabled="saving" @click="sure ? remove(shown) : sure = true">{{ sure ? '确定删除' : '删除' }}</button>
        <button v-if="sure" type="button" class="toon-key" :disabled="saving" @click="sure = false">先留着</button>
        <button v-else type="button" class="toon-key" @click="edit(shown)">编辑</button>
      </div>
    </ToonDialog>

    <ToonDialog v-if="draft" :label="editingId === null ? '添加生词' : '编辑生词'" @close="draft = null">
      <h2>{{ editingId === null ? '种一个生词' : '编辑生词' }}</h2>
      <form class="draft" novalidate @submit.prevent="save">
        <label>单词或短语<input v-model="draft.word" class="toon-field" maxlength="64" placeholder="reservation" autocomplete="off" lang="en" /></label>
        <label>释义<input v-model="draft.meaning" class="toon-field" maxlength="200" placeholder="预订" autocomplete="off" /></label>
        <label>例句（选填）<textarea v-model="draft.example" class="toon-field" rows="2" maxlength="500" placeholder="I have a reservation." lang="en" /></label>
        <p class="bad" role="alert">{{ failure }}</p>
        <button type="submit" class="toon-key is-go" :disabled="saving">{{ saving ? '正在保存…' : editingId === null ? '种下去' : '保存' }}</button>
      </form>
    </ToonDialog>
  </ScenePage>
</template>

<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { deleteWord, listWords, saveWord, type Word, type WordDraft, type WordFilter } from '../../api/vocabulary'
import PageNumbers from '../../components/PageNumbers.vue'
import SpeakButton from '../../components/SpeakButton.vue'
import { CARE, flowerOf, plantOf, STAGES } from '../../world/growth'
import { picture } from '../../world/pictures'
import { samePlace, useRoom } from '../../world/room'
import ScenePage from '../../world/ScenePage.vue'
import ToonDialog from '../../world/ToonDialog.vue'
import WateringBench from './WateringBench.vue'

const FILTERS: [WordFilter, string][] = [['all', '全部'], ['due', '待浇水'], ['sprout', STAGES[0]], ['leaf', STAGES[1]], ['bud', STAGES[2]], ['bloom', STAGES[3]]]

const route = useRoute()
const router = useRouter()
/** Words are reviewed on this page, so that a learner sees the plants grow. */
const watering = computed(() => 'water' in route.query)

const words = ref<Word[]>([])
const counts = ref<Record<WordFilter, number> | null>(null)
const keyword = ref('')
const filter = ref<WordFilter>('all')
const searched = ref(false)
const page = ref(1)
const loading = ref(true)
const error = ref('')
let latest = 0

// ---- as many pots as the screen has room for, at most the twenty the server sends
const MOST = 20
const wall = ref<HTMLElement>()
const room = useRoom(wall, () => (window.innerWidth > 1000 ? 114 : 186))
const cols = computed(() => (room.narrow ? 2 : Math.min(10, Math.max(3, Math.floor((room.width - 38) / 176)))))
const shelfCount = computed(() => (room.narrow ? 4 : Math.min(Math.floor(MOST / cols.value), Math.max(1, Math.floor(room.height / 205)))))
/** Zero until the wall is measured. */
const size = computed(() => (room.width ? cols.value * shelfCount.value : 0))
// A shelf is as high as its picture (660 to 560) and 62 pixels for the sign.
const potWidth = computed(() => (room.narrow ? 130 : Math.round(Math.min(200, Math.max(118, (room.height / Math.min(shelfCount.value, rows.value.length || 1) - 62) * 0.85)))))
const rows = computed(() => Array.from({ length: Math.ceil(words.value.length / cols.value) },
  (_, r) => words.value.slice(r * cols.value, (r + 1) * cols.value)))
// A few words stand in the middle of a short shelf.
const across = computed(() => (rows.value.length > 1 || room.narrow ? cols.value : Math.min(cols.value, Math.max(4, words.value.length))))

watch(size, (now, before) => { if (now) void load(before ? samePlace(page.value, before, now) : 1) })
watch(watering, (gone) => { if (gone) close(); else void load(page.value) })

async function load(target: number) {
  if (!size.value) return
  const request = ++latest
  loading.value = true
  error.value = ''
  try {
    const text = keyword.value.trim()
    const data = await listWords({ keyword: text, filter: filter.value, page: target, size: size.value })
    if (request !== latest) return
    const last = Math.max(1, Math.ceil(data.counts[filter.value] / size.value))
    if (target > last) return await load(last)
    words.value = data.items
    counts.value = data.counts
    page.value = target
    searched.value = Boolean(text)
  } catch (e) {
    if (request === latest) error.value = e instanceof Error ? e.message : '请稍后重试'
  } finally {
    if (request === latest) loading.value = false
  }
}

/** On a phone the numbers stand below the shelves. */
async function turnTo(target: number) {
  await load(target)
  if (room.narrow) wall.value?.scrollIntoView({ behavior: 'smooth' })
}

function choose(value: WordFilter) {
  filter.value = value
  void load(1)
}

const today = () => new Date().toLocaleDateString('sv-SE', { timeZone: 'Asia/Shanghai' })
const isDue = (item: Word) => Boolean(item.dueDate && item.dueDate <= today())
function schedule(item: Word) {
  if (!item.dueDate) return `已复习 ${item.reviewCount} 次`
  const next = isDue(item) ? '今天该浇水了' : `下次复习 ${item.dueDate}`
  return item.reviewCount ? `已复习 ${item.reviewCount} 次 · ${next}` : next
}

// ---- one word: look at it, change it, remove it
const shown = ref<Word | null>(null)
const draft = ref<WordDraft | null>(null)
const editingId = ref<number | null>(null)
const sure = ref(false)
const saving = ref(false)
const failure = ref('')

function close() {
  shown.value = null
  sure.value = false
  failure.value = ''
}

function edit(item?: Word) {
  close()
  editingId.value = item?.id ?? null
  draft.value = { word: item?.word ?? '', meaning: item?.meaning ?? '', example: item?.example ?? '' }
}

async function save() {
  if (saving.value || !draft.value) return
  const { word, meaning } = draft.value
  failure.value = !word.trim() ? '请填写单词'
    : !/^\s*[A-Za-z][A-Za-z'’\- ]*$/.test(word) ? '单词只能包含英文字母、空格、连字符和撇号'
      : !meaning.trim() ? '请填写释义' : ''
  if (failure.value) return
  saving.value = true
  try {
    await saveWord(editingId.value, { ...draft.value })
    draft.value = null
    ElMessage.success(editingId.value === null ? '种好了，今天就可以复习' : '已保存')
    if (editingId.value !== null) return await load(page.value)
    // The new word is the first one of all.
    keyword.value = ''
    choose('all')
  } catch (e) {
    failure.value = e instanceof Error ? e.message : '保存失败，请重试'
  } finally {
    saving.value = false
  }
}

async function remove(item: Word) {
  saving.value = true
  try {
    await deleteWord(item.id)
  } catch (e) {
    failure.value = e instanceof Error ? e.message : '删除失败，请重试'
    return
  } finally {
    saving.value = false
  }
  close()
  await load(page.value)
}
</script>

<style scoped>
.tools { flex: none; display: flex; flex-wrap: wrap; justify-content: center; gap: 12px; width: min(1100px, 100%); margin: 14px auto 0 }
.tools .toon-field { flex: 1 1 220px; max-width: 340px }
.tools .toon-key { width: auto; padding: 0 20px }
.is-new { background-color: #a9cb7f }
.is-water { display: flex; align-items: center; gap: 6px; background-color: #a6d0dc }
.is-water img { width: 48px; margin: -12px 0 -6px -8px }
.filters { flex: none; display: flex; flex-wrap: wrap; justify-content: center; gap: 8px; margin: 16px auto 0 }
.filters button { height: 38px; padding: 0 13px; font-weight: 900; background: #fff7e2; border: 3px solid var(--ink); border-radius: 13px 11px 14px 10px; box-shadow: 0 3px 0 var(--ink) }
.filters button:hover { background: #f6e3ae }
.filters button:active { transform: translateY(3px); box-shadow: none }
.filters b { margin-left: 6px; font-weight: 900; color: var(--soft) }
.filters [aria-pressed='true'] { background: #a9cb7f }
.filters [aria-pressed='true'] b { color: #33471f }
.wall { scroll-margin-top: 84px; flex: 1; display: flex; flex-direction: column; width: min(1560px, 100%); margin: 0 auto }
.note { width: min(460px, 100%); margin: 40px auto; padding: 26px 32px 34px; text-align: center }
.note img { width: 170px }
.note p { margin: 0 0 18px; font-size: 19px }
.wait { width: max-content; margin: 60px auto; padding: 0 22px }

.shelves { width: min(100%, var(--cols) * 230px + 52px); margin: auto; transition: opacity 0.2s }
.dim { opacity: 0.55 }
ul { position: relative; display: grid; grid-template-columns: repeat(var(--cols), minmax(0, 1fr)); gap: 0 14px; margin: 0; padding: 0 26px; list-style: none }
.plank { position: absolute; left: 0; bottom: 5px; z-index: -1; width: 100%; height: 78px; filter: drop-shadow(0 12px 7px #2b1f184d) }
li { min-width: 0; animation: plant 0.5s var(--late) backwards cubic-bezier(0.2, 1.7, 0.4, 1) }
@keyframes plant { from { opacity: 0; transform: translateY(26px) scale(0.8) } }
.pot { position: relative; display: grid; justify-items: center; width: 100% }
.pot > img { width: var(--pot); max-width: 100%; margin: 4px 0 -9px; transform-origin: 50% 92%; transition: transform 0.4s cubic-bezier(0.2, 2.4, 0.4, 1); filter: drop-shadow(0 4px 3px #2b1f1840) }
.pot:hover > img { transform: rotate(-3deg) scale(1.05) }
.pot:active > img { transform: scale(1.06, 0.93) }
.dry > img { filter: saturate(0.75) drop-shadow(0 4px 3px #2b1f1840) }
.sign { display: grid; width: min(200px, 100%); height: 60px; margin-bottom: 7px; padding: 0 10px 2px; text-align: center; align-content: center; background: #fffaf0 var(--paper); background-blend-mode: multiply; border: 3px solid var(--ink); border-radius: 12px 14px 11px 13px; box-shadow: 0 4px 0 var(--ink) }
.sign strong, .sign small { overflow: hidden; text-overflow: ellipsis; white-space: nowrap }
.sign strong { font-size: 21px; font-weight: 900; line-height: 1.25 }
.sign .long { font-size: 18px }
.sign small { font-size: 16px; color: var(--soft) }
.drop { position: absolute; left: calc(50% + var(--pot) * 0.16); top: calc(var(--pot) * (0.42 - 0.11 * var(--grown))); z-index: 1; width: calc(var(--pot) * 0.21); animation: bob 1.8s ease-in-out infinite alternate }
.drop path { fill: #63b4d1; stroke: var(--ink); stroke-width: 2 }
@keyframes bob { to { transform: translateY(-7px) } }

/* In the strip at the bottom that belongs to the navigation */
.pager { flex: none; margin: 22px 0 -86px }
@media (max-width: 1200px) { .pager { justify-content: flex-start; padding-left: 26px } }
@media (max-width: 1000px) { .pager { justify-content: center; margin-bottom: 0; padding: 0 } }

h2 { margin: 0; font-size: 28px; font-weight: 900; overflow-wrap: anywhere }
.detail { display: flex; align-items: center; gap: 18px; padding-right: 40px }
.detail img { width: 132px }
.detail div { min-width: 0 }
.meaning { margin: 4px 0 0; font-size: 21px; overflow-wrap: anywhere }
.example { margin: 14px 0 0; padding: 12px 16px; font-size: 19px; background: #f6e3ae80; border-radius: 14px; overflow-wrap: anywhere }
.plan { margin: 14px 0 0; font-size: 17px }
.kind { margin: 6px 0 0; font-size: 17px; color: var(--soft) }
.care { margin: 8px 0 0; font-size: 17px; color: var(--soft) }
.plan b { margin-right: 10px; padding: 2px 12px; font-weight: 900; background: #a9cb7f; border: 2.5px solid var(--ink); border-radius: 12px }
.two { display: grid; grid-template-columns: 1fr 1fr; gap: 16px; margin-top: 20px }
.draft label { display: block; margin-top: 12px; font-weight: 900 }
.bad { min-height: 24px; margin: 10px 0; font-weight: 900; color: #a03325 }

@media (max-width: 760px) {
  .tools .toon-field { flex: 1 1 60%; max-width: none }
  .tools .toon-key { flex: 1 1 auto; padding: 0 12px }
  .filters { gap: 6px }
  .filters button { padding: 0 10px }
  ul { gap: 0 10px; padding: 6px 8px 0 }
  .sign strong { font-size: 19px }
}
@media (prefers-reduced-motion: reduce) {
  li, .drop { animation: none }
  .pot > img { transition: none }
}
</style>
