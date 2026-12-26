<template>
  <section class="mapping" @keydown.esc="drop" @pointermove="onMove" @pointerup="onUp" @pointercancel="drop">
    <div class="sheet editor-top">
      <template v-if="chapter">
        <div class="chapters">
          <button type="button" class="list" :aria-expanded="listOpen" aria-label="章节目录" title="章节目录" @click="listOpen = !listOpen">{{ chapterNumber(shown) }}<ToonIcon name="down" :size="16" :weight="3.6" /></button>
          <ChapterList v-if="listOpen" class="menu" :chapters="entries" :current="shown" @go="turn" />
        </div>
        <label class="rename"><input v-model="chapter.title" maxlength="8" :size="8" :disabled="saving" aria-label="这一章的名字" /><ToonIcon name="pen" :size="18" /></label>
        <span class="count">已放 {{ count(chapter) }} / {{ ISLANDS * PLOTS }} 座</span>
        <el-button v-if="removable" type="danger" plain :disabled="saving" @click="giveUp">去掉这一章</el-button>
        <el-button :disabled="saving" @click="open"><ToonIcon name="plus" :size="18" />开辟下一章</el-button>
        <span class="state" :class="changed ? 'is-wait' : 'is-on'">{{ changed ? '有改动，还没保存' : '已保存' }}</span>
      </template>
      <h1 v-else>大地图</h1>
      <el-button v-if="changed" :disabled="saving" @click="reset">放弃改动</el-button>
      <el-button type="primary" :loading="saving" :disabled="!changed" @click="save">保存</el-button>
      <p v-if="error" class="problem" role="alert">{{ error }}<el-button v-if="!loaded || stale" @click="load">{{ stale ? '读取最新的地图' : '重新加载' }}</el-button></p>
    </div>

    <div v-if="chapter" class="desk">
      <section class="sheet map">
        <div ref="ground" class="ground" :class="{ carrying: held }">
          <ChapterMap :islands="houses" :tall="narrow" :hour="hourOf(shown)" :alt="`${chapterNumber(shown)} ${chapter.title}`" :spot-class="spotClass">
            <template #spot="{ island, plot, house }">
              <i v-if="!house" class="ring"><b v-if="held">{{ orderAt(island, plot) }}</b></i>
              <button type="button" class="grip" :class="{ free: !house }" :disabled="saving" :aria-pressed="isHeld(island, plot)" :aria-label="labelOf(island, plot, house)"
                @pointerdown="house && grab(house.id, { chapter: shown, island, plot }, $event)" @click="pickPlot(island, plot)" />
            </template>
            <template #tag="{ island, plot, house }">
              <span class="tag" :class="{ held: isHeld(island, plot), closed: !house.open }"><b>{{ orderAt(island, plot) }}</b><span>{{ house.title }}</span></span>
            </template>
            <template #sign="{ island }">
              <label class="rename sign"><input v-model="chapter.islands[island].title" maxlength="8" :size="8" :disabled="saving" :aria-label="`${SEASONS[island]}岛的名字`" /><ToonIcon name="pen" :size="15" /></label>
            </template>
          </ChapterMap>
          <button v-for="way in ways" :key="way.to" type="button" class="edge" :class="[way.side, { over: edge === way.to }]" :data-chapter="way.to" :aria-label="`翻到${chapterNumber(way.to)}`" @click="turn(way.to)">
            <ToonIcon :name="way.side" :size="26" :weight="3.6" /><span>{{ chapterNumber(way.to) }}</span>
          </button>
        </div>

        <div class="hint" :class="{ holding: held }" role="status">
          <template v-if="held">
            <p>拿着<b>{{ held.title }}</b>，点一块空地放下，点别的房子就{{ from ? '互换位置' : '换掉它' }}。{{ chapters.length > 1 ? '翻到别的章节也能放。' : '' }}</p>
            <el-button v-if="from" type="danger" plain @click="takeOff">从地图取下</el-button>
            <el-button @click="drop">放回去</el-button>
          </template>
          <p v-else-if="closed.length">「{{ closed.join('」「') }}」已经下架，学习者看不到，位置还留着。</p>
          <p v-else>拖动房子换位置，可以跨岛{{ chapters.length > 1 ? '，拖到边上的箭头会翻到别的章节' : '' }}。数字是岛上的先后。整章从春到冬按顺序解锁，前两关一开始就开着。点名字可以改名。</p>
        </div>
      </section>

      <section class="sheet tray" :class="{ over: overTray }">
        <h2>待摆放<b>{{ waiting.length }}</b></h2>
        <p v-if="!waiting.length" class="empty">所有上架的情景都在地图上了。新情景发布后会出现在这里。</p>
        <ul v-else>
          <li v-for="house in waiting" :key="house.id">
            <button type="button" :disabled="saving" :aria-pressed="heldId === house.id" @pointerdown="grab(house.id, null, $event)" @click="pickHouse(house.id)">
              <img :src="picture(`m-${placeKey(house.place)}`)" alt="" loading="lazy" draggable="false" />
              <span>{{ house.title }}<small v-if="!house.open">已下架，保存后移除</small></span>
            </button>
          </li>
        </ul>
      </section>
    </div>

    <Teleport to="body">
      <img v-if="drag?.moving && held" class="carried" :src="picture(`m-${placeKey(held.place)}`)" :style="{ left: `${drag.x}px`, top: `${drag.y}px` }" alt="" />
    </Teleport>

    <ToonDialog v-if="naming" :label="`开辟${chapterNumber(chapters.length)}`" @close="naming = null">
      <form class="naming" @submit.prevent="openNamed">
        <h2>开辟{{ chapterNumber(chapters.length) }}</h2>
        <label><span>这一章叫</span><input v-model="naming.title" class="toon-field" maxlength="8" required /></label>
        <label v-for="(_, i) in naming.islands" :key="i"><span>{{ SEASONS[i] }}岛</span><input v-model="naming.islands[i]" class="toon-field" maxlength="8" required /></label>
        <div class="acts">
          <button type="button" class="toon-key" @click="naming = inventNames(used)">换一组</button>
          <button type="submit" class="toon-key is-go">开辟</button>
        </div>
      </form>
    </ToonDialog>
  </section>
</template>

<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import { onBeforeRouteLeave } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { saveMap, wholeMap, type MapDraft, type WholeMap } from '../../api/study'
import ChapterList from '../../world/ChapterList.vue'
import ChapterMap from '../../world/ChapterMap.vue'
import { chapterNumber, CHART, hourOf, ISLANDS, PLOTS } from '../../world/lands'
import { inventNames, presetNames, type ChapterNames } from '../../world/names'
import { picture } from '../../world/pictures'
import { placeKey } from '../../world/places'
import ToonDialog from '../../world/ToonDialog.vue'
import ToonIcon from '../../world/ToonIcon.vue'
import { useNarrow } from '../../world/useNarrow'

type House = { id: number; title: string; place: string; open: boolean }
/** `plot` counts from 1 along the road. */
type Spot = { chapter: number; island: number; plot: number }
type Drawn = { id: number | null; title: string; islands: { title: string; spots: (number | null)[] }[] }

const SEASONS = ['春', '夏', '秋', '冬']

const narrow = useNarrow()
const chapters = ref<Drawn[]>([])
/** Everything that stands on the map or waits beside it */
const known = ref(new Map<number, House>())
const revision = ref(0)
const loaded = ref(false)
const saving = ref(false)
const stale = ref(false)
const error = ref('')
/** The map as the server has it, to tell whether something was changed */
const before = ref('')

const shown = ref(0)
const listOpen = ref(false)
const chapter = computed(() => chapters.value[shown.value])
const count = (item: Drawn) => item.islands.reduce((sum, island) => sum + island.spots.filter((id) => id !== null).length, 0)
const entries = computed(() => chapters.value.map((item) => ({ title: item.title, note: `${count(item)} / ${ISLANDS * PLOTS} 座` })))
const ways = computed(() => [{ to: shown.value - 1, side: 'left' as const }, { to: shown.value + 1, side: 'right' as const }]
  .filter((way) => chapters.value[way.to]))
const houses = computed(() => chapter.value.islands.map((island) => island.spots.map((id) => (id === null ? null : known.value.get(id)!))))
const closed = computed(() => houses.value.flat().filter((house) => house && !house.open).map((house) => house!.title))
const waiting = computed(() => {
  const placed = new Set(chapters.value.flatMap((item) => item.islands.flatMap((island) => island.spots)))
  return [...known.value.values()].filter((house) => !placed.has(house.id))
})

const draft = (): MapDraft => ({
  revision: revision.value,
  chapters: chapters.value.map((item) => ({
    id: item.id,
    title: item.title.trim(),
    islands: item.islands.map((island) => ({
      title: island.title.trim(),
      houses: island.spots.flatMap((id, i) => (id === null ? [] : [{ plot: i + 1, scenarioId: id }])),
    })),
  })),
})
const changed = computed(() => loaded.value && JSON.stringify(draft()) !== before.value)

// ---- loading and saving
let latest: WholeMap
function show(map: WholeMap) {
  latest = map
  revision.value = map.revision
  known.value = new Map([
    ...map.waiting.map((item) => ({ ...item, open: true })),
    ...map.chapters.flatMap((item) => item.islands.flatMap((island) => island.houses)),
  ].map(({ scenarioId, title, place, open }) => [scenarioId, { id: scenarioId, title, place, open }]))
  chapters.value = map.chapters.map((item) => ({
    id: item.id,
    title: item.title,
    islands: item.islands.map((island) => ({
      title: island.title,
      spots: Array.from({ length: PLOTS }, (_, i) => island.houses.find((house) => house.plot === i + 1)?.scenarioId ?? null),
    })),
  }))
  before.value = JSON.stringify(draft())
  shown.value = Math.max(0, Math.min(shown.value, chapters.value.length - 1))
  loaded.value = true
  stale.value = false
  error.value = ''
  drop()
}
async function load() {
  error.value = ''
  try {
    const map = await wholeMap()
    show(map)
    if (!map.chapters.length) open()
  } catch (failure) {
    error.value = failure instanceof Error ? failure.message : '地图加载失败'
  }
}
async function reset() {
  if (await confirm('地图会回到上次保存的样子。', '放弃这些改动？', '放弃改动')) show(latest)
}
async function save() {
  if (saving.value) return
  drop()
  error.value = problem()
  if (error.value) return
  saving.value = true
  try {
    show(await saveMap(draft()))
    ElMessage.success('已保存，学习者现在就能看到')
  } catch (failure) {
    error.value = failure instanceof Error ? failure.message : '保存失败'
    stale.value = (failure as { code?: string }).code === 'CONFLICT'
  } finally {
    saving.value = false
  }
}
/** Names tell chapters and islands apart, so none may be empty or used twice. */
function problem() {
  for (const names of [chapters.value.map((item) => item.title.trim()), chapters.value.flatMap((item) => item.islands.map((island) => island.title.trim()))]) {
    if (names.some((name) => !name)) return '每一章、每座岛都要有名字。'
    const twice = names.find((name, i) => names.indexOf(name) !== i)
    if (twice) return `“${twice}”用了两次，请给其中一个换个名字。`
  }
  return ''
}
const confirm = (text: string, title: string, button: string) =>
  ElMessageBox.confirm(text, title, { type: 'warning', confirmButtonText: button, cancelButtonText: '取消' }).then(() => true, () => false)

// ---- chapters
function turn(to: number) {
  shown.value = to
  listOpen.value = false
}
const used = computed(() => new Set(chapters.value.flatMap((item) => [item.title.trim(), ...item.islands.map((island) => island.title.trim())])))
const naming = ref<ChapterNames | null>(null)
function open() {
  drop()
  const names = presetNames(chapters.value.length, used.value)
  if (names) add(names)
  else naming.value = inventNames(used.value)
}
function openNamed() {
  add(naming.value!)
  naming.value = null
}
function add(names: ChapterNames) {
  chapters.value.push({
    id: null, title: names.title, islands: names.islands.map((title) => ({ title, spots: Array.from({ length: PLOTS }, () => null) })),
  })
  turn(chapters.value.length - 1)
}
/** Only the last chapter, and only while it is empty: nothing can get lost. */
const removable = computed(() => chapters.value.length > 1 && shown.value === chapters.value.length - 1 && !count(chapter.value))
function giveUp() {
  drop()
  chapters.value.pop()
  turn(chapters.value.length - 1)
}

// ---- picking up and putting down
const ground = ref<HTMLElement>()
/** The house in the hand, and where it stands; null when it comes from beside the map. */
const heldId = ref<number | null>(null)
const from = ref<Spot | null>(null)
const held = computed(() => (heldId.value === null ? null : known.value.get(heldId.value)))
/** What the mouse carries the house over: a plot, the tray or an arrow to another chapter */
const over = ref<{ island: number; plot: number } | null>(null)
const overTray = ref(false)
const edge = ref<number | null>(null)
const drag = ref<{ x: number; y: number; startX: number; startY: number; moving: boolean; id: number; from: Spot | null } | null>(null)
let droppedAt = -Infinity
let flip = 0

const spotsAt = (spot: Spot) => chapters.value[spot.chapter].islands[spot.island].spots
const isHeld = (island: number, plot: number) =>
  Boolean(from.value && from.value.chapter === shown.value && from.value.island === island && from.value.plot === plot)
/** Which level the house on this plot is, or would become. */
function orderAt(island: number, plot: number) {
  const spots = chapter.value.islands[island].spots.slice(0, plot - 1)
  return spots.filter((id) => id !== null && (id !== heldId.value || chapter.value.islands[island].spots[plot - 1] !== null)).length + 1
}
const spotClass = (island: number, plot: number) => ({
  held: isHeld(island, plot),
  over: over.value?.island === island && over.value.plot === plot,
  closed: houses.value[island][plot - 1]?.open === false,
})
function labelOf(island: number, plot: number, house: House | null) {
  const where = chapter.value.islands[island].title
  if (house) return `${where}第 ${orderAt(island, plot)} 关，${house.title}`
  return held.value ? `放在${where}的这块空地，成为第 ${orderAt(island, plot)} 关` : `${where}的空地 ${plot}`
}

function take(id: number, spot: Spot | null) {
  heldId.value = id
  from.value = spot
}
function drop() {
  heldId.value = from.value = over.value = drag.value = null
  overTray.value = false
  leaveEdge()
}
function takeOff() {
  if (from.value) spotsAt(from.value)[from.value.plot - 1] = null
  drop()
}
function put(island: number, plot: number) {
  const target = { chapter: shown.value, island, plot }
  // A house that stood here takes the place the new one came from, or goes back beside the map.
  if (from.value) spotsAt(from.value)[from.value.plot - 1] = spotsAt(target)[plot - 1]
  spotsAt(target)[plot - 1] = heldId.value
  drop()
}

// Letting go of a dragged house also sends a click.
const wasDrag = () => performance.now() - droppedAt < 160
function pickPlot(island: number, plot: number) {
  if (wasDrag()) return
  const here = chapter.value.islands[island].spots[plot - 1]
  if (heldId.value !== null) {
    if (here === heldId.value) drop()
    else put(island, plot)
  } else if (here !== null) take(here, { chapter: shown.value, island, plot })
}
function pickHouse(id: number) {
  if (wasDrag()) return
  if (heldId.value === id) {
    drop()
    return
  }
  take(id, null)
  // On a phone the map is above the list.
  if (narrow.value) ground.value?.scrollIntoView({ block: 'start', behavior: 'smooth' })
}

function grab(id: number, spot: Spot | null, event: PointerEvent) {
  if (saving.value || event.button) return
  drag.value = { x: event.clientX, y: event.clientY, startX: event.clientX, startY: event.clientY, moving: false, id, from: spot }
  // Turning to another chapter takes this house out of the page, so the pointer belongs to the map.
  ;(spot ? ground.value : event.currentTarget as Element | null)?.setPointerCapture?.(event.pointerId)
}
/** The plot whose house is nearest, so that nobody has to aim. */
function plotAt(x: number, y: number) {
  const box = ground.value!.getBoundingClientRect()
  if (x < box.left || x > box.right || y < box.top || y > box.bottom) return null
  let best = { island: 0, plot: 0, far: Infinity }
  ;(narrow.value ? CHART.tall : CHART.wide).plots.forEach((plots, island) => plots.forEach(([left, top, height], i) => {
    // A house stands above its point on the ground.
    const far = Math.hypot(x - box.left - (left / 100) * box.width, y - box.top - ((top - height * 0.25) / 100) * box.height)
    if (far < best.far) best = { island, plot: i + 1, far }
  }))
  return best.far < box.width * 0.12 ? { island: best.island, plot: best.plot } : null
}
function onMove(event: PointerEvent) {
  const now = drag.value
  if (!now) return
  if (!now.moving) {
    if (Math.hypot(event.clientX - now.startX, event.clientY - now.startY) < 7) return
    now.moving = true
    take(now.id, now.from)
  }
  now.x = event.clientX
  now.y = event.clientY
  const below = document.elementFromPoint(now.x, now.y)
  overEdge(below?.closest<HTMLElement>('.edge'))
  over.value = edge.value === null ? plotAt(now.x, now.y) : null
  overTray.value = Boolean(now.from && below?.closest('.tray'))
}
/** Holding a house over the arrow turns to that chapter, one after the other. */
function overEdge(arrow: HTMLElement | null | undefined) {
  const to = arrow ? Number(arrow.dataset.chapter) : null
  if (to === edge.value) return
  leaveEdge()
  if (to === null) return
  edge.value = to
  flip = window.setTimeout(() => {
    turn(to)
    edge.value = null
  }, 550)
}
function leaveEdge() {
  clearTimeout(flip)
  edge.value = null
}
function onUp() {
  if (!drag.value?.moving) {
    drag.value = null
    return
  }
  droppedAt = performance.now()
  const target = over.value
  if (overTray.value) takeOff()
  else if (target && !isHeld(target.island, target.plot)) put(target.island, target.plot)
  else drop()
}

// ---- leaving with unsaved changes
onBeforeRouteLeave(() => !changed.value || confirm('离开后，这次的摆放和改名都会丢掉。', '地图还没有保存', '不保存，离开'))
const warn = (event: BeforeUnloadEvent) => { if (changed.value) event.preventDefault() }
onMounted(() => {
  window.addEventListener('beforeunload', warn)
  void load()
})
onBeforeUnmount(() => {
  window.removeEventListener('beforeunload', warn)
  clearTimeout(flip)
})
</script>

<style scoped>
/* The map is as large as the window allows: 188px of its height belong to the bar, the hint and the gaps.
   The tray gets what is left beside it. */
.mapping { --map: calc((100dvh - 188px) * 1.6); max-width: calc(var(--map) + 436px); margin: -8px auto -28px }
.editor-top { margin-bottom: 14px; padding-block: 9px 10px }
.editor-top :deep(.el-button svg) { margin-right: 6px }
.count { margin: 0 auto 0 4px; font-size: 17px; color: var(--soft) }

.desk { display: grid; grid-template-columns: minmax(0, var(--map)) minmax(236px, 1fr); gap: 16px }
.map { min-width: 0; overflow: clip }
.chapters { position: relative }
.list { display: flex; align-items: center; gap: 7px; padding: 0 12px; font-size: 18px; font-weight: 900; line-height: 38px; white-space: nowrap; background: var(--yellow); border: 2.5px solid var(--ink); border-radius: 13px 11px 14px 10px }
.menu { position: absolute; left: 0; top: calc(100% + 8px); z-index: 400 }

/* A name that can be written over */
.rename { display: inline-flex; align-items: center; gap: 4px; padding: 0 9px 0 4px; color: var(--soft); background: #fffaf0; border: 2.5px dashed #b9a67d; border-radius: 13px 11px 14px 10px; cursor: text }
.rename:hover, .rename:focus-within { border-color: var(--ink); border-style: solid }
.rename input { min-width: 62px; padding: 3px 0 3px 8px; font: inherit; font-size: 21px; font-weight: 900; color: var(--ink); background: none; border: 0; outline: 0; field-sizing: content }
.rename.sign { padding-right: 7px; background: #fff7e2ee; border: 2.5px solid var(--ink); box-shadow: 0 3px 0 var(--ink) }
.rename.sign input { min-width: 40px; padding: 1px 0 1px 7px; font-size: clamp(17px, 1.5cqw, 27px) }
.rename:focus-within { outline: 3px solid var(--blue); outline-offset: 1px }

.ground { position: relative; isolation: isolate; overflow: hidden; border-bottom: 3px solid var(--ink); scroll-margin-top: 130px }
.ring { position: absolute; left: 20%; right: 20%; top: 64%; height: 27%; display: grid; place-items: center; background: #fff7e255; border: 2.5px dashed #fff7e2; border-radius: 50%; filter: drop-shadow(0 1px 1px #2b1f1899) }
.ring b { min-width: 1.6em; font-size: clamp(15px, 1.3cqw, 23px); font-style: normal; line-height: 1.45; text-align: center; background: #fff7e2; border-radius: 9px }
.carrying .ring { background: #fff7e299 }
/* Neighbouring pictures overlap, so only the middle of each can be hit. */
.grip { position: absolute; inset: 24% 15% 8%; pointer-events: auto; border-radius: 18px; cursor: grab; touch-action: none }
.grip.free { inset: 54% 14% 2%; cursor: default; touch-action: auto }
.carrying .grip.free { cursor: pointer }
.grip:focus-visible { outline: 4px solid #fff; box-shadow: 0 0 0 7px var(--blue) }
.ground :deep(.house) { transition: transform 0.2s, filter 0.2s }
.ground :deep(.spot:has(.grip:hover) .house) { filter: brightness(1.07) }
.ground :deep(.held .house) { filter: brightness(1.05) drop-shadow(0 0 3px #fff) drop-shadow(0 0 9px #ffe27a); transform: translateY(-6%) }
.ground :deep(.over .house) { transform: scale(0.92); filter: brightness(1.15) }
.ground :deep(.over) .ring, .carrying .grip.free:hover { background: #f6d06acc }
.ground :deep(.over) .ring { border-color: var(--ink); border-style: solid }
.ground :deep(.closed .house) { filter: grayscale(1) }

.tag { display: inline-flex; align-items: center; gap: 5px; max-width: 9.4em; padding: 0 0.55em 0 2px; font-size: clamp(14px, 1.25cqw, 22px); font-weight: 900; line-height: 1.55; white-space: nowrap; background: #fff7e2; border: 2px solid var(--ink); border-radius: 12px 10px 13px 9px }
.tag b { flex: none; min-width: 1.42em; line-height: 1.36; text-align: center; color: #fff7e2; background: var(--ink); border-radius: 8px }
.tag span { overflow: hidden; text-overflow: ellipsis }
.tag.closed { color: #8f2b1e; background: #f8dbd3 }
.tag.held { color: #fff8e6; background: var(--red) }

.edge { position: absolute; top: 47%; z-index: 260; display: grid; justify-items: center; padding: 9px 8px 7px; font-size: 14px; font-weight: 900; background: #fff7e2ee; border: 3px solid var(--ink); box-shadow: 0 4px 0 var(--ink) }
.edge.left { left: -3px; border-radius: 0 18px 16px 0 }
.edge.right { right: -3px; border-radius: 16px 0 0 18px }
.edge:hover, .edge.over { background: var(--yellow) }
.edge.over { transform: scale(1.15) }
.edge.left.over { transform-origin: 0 50% }
.edge.right.over { transform-origin: 100% 50% }

.hint { display: flex; flex-wrap: wrap; align-items: center; gap: 6px 10px; min-height: 50px; padding: 5px 18px; font-size: 16px }
.hint p { flex: 1; min-width: 200px; margin: 0 }
.hint b { margin: 0 5px; padding: 1px 9px; color: #fff8e6; background: var(--red); border-radius: 9px }

.tray { display: flex; flex-direction: column; min-width: 0; padding: 12px }
.tray.over { background: #f8dbd3 }
.tray h2 { margin: 0 4px; font-size: 20px; font-weight: 900 }
.tray h2 b { margin-left: 9px; color: var(--soft) }
.empty { margin: 10px 4px; color: var(--soft) }
/* As high as the map beside it, however many houses there are */
.tray ul { flex: 1 1 0; display: grid; grid-template-columns: repeat(auto-fill, minmax(178px, 1fr)); align-content: start; gap: 9px; min-height: 200px; margin: 10px -6px 0 0; padding: 0 6px 4px 0; overflow-y: auto; list-style: none }
li button { display: flex; align-items: center; gap: 6px; width: 100%; padding: 4px 8px 4px 2px; text-align: left; background: #fffaf0; border: 2.5px solid #c9b993; border-radius: 16px 14px 17px 13px; cursor: grab; touch-action: pan-y; user-select: none }
li button:hover { border-color: var(--ink) }
li [aria-pressed='true'] { background: #f8dbd3; border-color: var(--red) }
li img { flex: none; width: 74px; height: 66px; object-fit: cover; object-position: 50% 62% }
li span { min-width: 0; font-size: 16px; font-weight: 700; line-height: 1.3; overflow-wrap: anywhere }
li small { display: block; font-size: 14px; color: #8f2b1e }
.carried { position: fixed; z-index: 3000; width: 130px; height: 130px; transform: translate(-50%, -60%) rotate(-3deg); filter: drop-shadow(0 12px 9px #2b1f1866); pointer-events: none }

.naming { display: grid; gap: 12px }
.naming h2 { margin: 0 0 2px; font-size: 26px; font-weight: 900 }
.naming label { display: flex; align-items: center; gap: 12px }
.naming span { flex: 0 0 76px; font-size: 17px; font-weight: 900 }
.naming .acts { display: flex; align-items: flex-end; gap: 14px; margin-top: 8px }

@media (max-width: 1000px) {
  .desk { grid-template-columns: 1fr }
  /* The map is higher than the screen: what is in the hand stays in sight. */
  .hint.holding { position: sticky; bottom: 0; z-index: 4; background: #fffaf0; border-top: 3px solid var(--ink); border-radius: 0 0 18px 18px }
  .tray ul { flex: none; grid-template-columns: repeat(auto-fill, minmax(210px, 1fr)); min-height: 0; max-height: 300px }
}
@media (max-width: 760px) {
  .mapping { margin: 0 }
  .count { display: none }
  .hint { padding: 7px 14px }
  .count { margin-right: 0 }
  .tag { max-width: 92px; padding-right: 6px; line-height: 19px }
  .tag b { min-width: 17px; line-height: 17px }
  .rename.sign input { font-size: 16px }
  .edge { top: 1.5%; padding: 7px 5px 5px }
}
@media (prefers-reduced-motion: reduce) { .ground :deep(.house) { transition: none } }
</style>
