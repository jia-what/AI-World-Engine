<template>
  <div ref="view" class="view" @wheel.passive="onWheel" @pointerdown="onDown" @pointermove="onMove"
    @pointerup="held = null" @pointercancel="held = null">
    <div ref="pano" class="pano">
      <div v-for="m in mounted" :key="m" class="set" :class="[landOf(m).hour, { hidden: m !== map }]" :inert="m !== map">
        <LivePicture class="land" :name="landOf(m).picture" :alt="`${nameOf(m)}，情景沿小路排开`" :paused="m !== map || covered" fine />

        <!-- Trees that he walks behind: the same picture once more, cut out along their outline. -->
        <i v-for="(part, i) in landOf(m).front" :key="i" class="front" :style="frontStyle(m, part, i)" />

        <template v-for="level in levelsOn(m)" :key="level.key">
          <!-- The house is only a larger target for the mouse; the sign is the real button. -->
          <div class="place" :class="[level.state, { on: level.index === selected }]" :style="houseStyle(level)">
            <img :src="picture(houseOf(level))" alt="" draggable="false" />
            <i @click="pick(level)" />
          </div>
          <button type="button" class="spot" :class="[level.state, { on: level.index === selected }]" :style="signStyle(level)"
            :aria-pressed="level.index === selected" :aria-label="`${level.step.title}，${STATES[level.state]}${level.step.scenarioId === recommended ? '，推荐' : ''}`"
            @click="pick(level)">
            <span class="sign" :class="{ bob: level.index === selected }">
              <ToonIcon :name="ICONS[level.state]" :size="17" :weight="3.6" />{{ level.step.title }}<b v-if="level.step.scenarioId === recommended">推荐</b>
            </span>
          </button>
        </template>

        <template v-if="siteOn(m) !== null">
          <div class="place site" :style="box(m, siteOn(m)!)"><img :src="picture(lit('p-plot', m))" alt="" draggable="false" /></div>
          <div class="spot site" :style="signAt(m, siteOn(m)!, SITE_TOP)"><span class="sign">新情景准备中</span></div>
        </template>

        <button v-if="m + 1 < maps" type="button" class="post" :aria-label="`沿路走去${signTo(m, m + 1)}`" @click="follow(m + 1)">
          <img :src="picture(lit('post', m))" alt="" draggable="false" /><span :style="{ '--letters': signTo(m, m + 1).length }">{{ signTo(m, m + 1) }}</span>
        </button>
        <button v-if="m > 0" type="button" class="post back" :aria-label="`沿路走回${signTo(m, m - 1)}`" @click="follow(m - 1)">
          <img :src="picture(lit('post', m))" alt="" draggable="false" /><span :style="{ '--letters': signTo(m, m - 1).length }">{{ signTo(m, m - 1) }}</span>
        </button>
      </div>
      <div ref="hero" class="hero" :class="landOf(map).hour" aria-hidden="true">
        <img class="still" :src="picture('wait')" alt="" draggable="false" />
        <img :src="picture('walk-r')" alt="" draggable="false" />
        <img :src="picture('walk-l')" alt="" draggable="false" />
      </div>
    </div>
  </div>
  <canvas ref="wind" class="wind" aria-hidden="true" />
  <i ref="light" class="light" aria-hidden="true" />
  <p ref="title" class="arrive" aria-hidden="true">{{ arrival }}</p>
  <button v-if="moving" type="button" class="skip" @click="scene?.skip()"><span>点一下跳过</span></button>
</template>

<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref, shallowRef, watch } from 'vue'
import type { Chapter } from '../api/study'
import { chapterNumber, chapterOf, hourOf, inLight, ISLANDS, islandAt, landOf, PLOTS } from './lands'
import { firstStop, type Level } from './levels'
import LivePicture from './LivePicture.vue'
import { MapScene, type Door } from './MapScene'
import { loadPictures, picture } from './pictures'
import { isOutdoors, placeKey, PLACES, SITE_TOP } from './places'
import ToonIcon from './ToonIcon.vue'
import { play } from '../sound'

const props = defineProps<{
  chapters: Chapter[]
  levels: Level[]
  start: number
  covered: boolean
  /** He comes out of the house he starts at. */
  emerging: boolean
  /** Scenario that fits the learner best at the moment */
  recommended?: number
}>()
const emit = defineEmits<{ ready: [] }>()

const ICONS = { done: 'check', next: 'play', open: 'play', locked: 'lock' } as const
const STATES = { done: '已通过', next: '接着练这一关', open: '可以练习', locked: '还没解锁' }

const view = ref<HTMLElement>()
const pano = ref<HTMLElement>()
const hero = ref<HTMLElement>()
const title = ref<HTMLElement>()
const light = ref<HTMLElement>()
const wind = ref<HTMLCanvasElement>()
const scene = shallowRef<MapScene>()

/** Index of the selected level, or -1 on a map without levels. */
const selected = ref(props.levels.length ? props.start : -1)
const map = ref(props.levels[selected.value]?.map ?? 0)
/** Visited maps stay in the page, so going back to one is instant. */
const mounted = ref([map.value])
const moving = ref(false)
const maps = computed(() => props.chapters.length * ISLANDS)

const nameOf = (m: number) => islandAt(props.chapters, m).title
const chapterName = (m: number) => `${chapterNumber(chapterOf(m))} ${props.chapters[chapterOf(m)].title}`
/** What the signpost says: the next island, or the next chapter. */
const signTo = (from: number, to: number) => (chapterOf(from) === chapterOf(to) ? nameOf(to) : chapterNumber(chapterOf(to)))
/** The large letters when he arrives */
const arrival = ref('')

const levelsOn = (m: number) => props.levels.filter((level) => level.map === m)

/** The free plot after the last house is shown as a building site, and an empty map gets one as well. */
function siteOn(m: number) {
  const taken = levelsOn(m).map((level) => level.slot)
  const after = Math.max(-1, ...taken) + 1
  if (after < PLOTS) return after
  const gap = taken.findIndex((slot, i) => slot !== i)
  return gap < 0 ? null : gap
}

function box(m: number, slot: number) {
  const [x, y, height] = landOf(m).plots[slot]
  return { left: `${x}%`, top: `${y}%`, height: `${height}%`, zIndex: Math.round(y) }
}
function signAt(m: number, slot: number, top: number) {
  const [x, y, height] = landOf(m).plots[slot]
  // The picture hangs 78 % above its point on the ground.
  return { left: `${x}%`, top: `${(y - height * (0.78 - top / 100) - 1.6).toFixed(2)}%` }
}
const frontName = (m: number, i: number) => `front-${landOf(m).season}-${i + 1}`
function frontStyle(m: number, [left, top, width, height, zIndex]: number[], i: number) {
  return {
    left: `${left}%`, top: `${top}%`, width: `${width}%`, height: `${height}%`, zIndex,
    backgroundImage: `url("${picture(landOf(m).picture)}")`,
    backgroundSize: `${10000 / width}% ${10000 / height}%`,
    backgroundPosition: `${(left / (100 - width)) * 100}% ${(top / (100 - height)) * 100}%`,
    maskImage: `url("${picture(frontName(m, i))}")`,
  }
}
const houseStyle = (level: Level) => box(level.map, level.slot)
const signStyle = (level: Level) => signAt(level.map, level.slot, PLACES[placeKey(level.step.place)].top)

const lit = (name: string, m: number) => inLight(name, hourOf(chapterOf(m)))
const houseOf = (level: Level) => lit(`p-${placeKey(level.step.place)}`, level.map)
function picturesOf(m: number) {
  const houses = levelsOn(m).map(houseOf)
  return [landOf(m).picture, ...(siteOn(m) === null ? houses : [...houses, lit('p-plot', m)]), lit('post', m), ...landOf(m).front.map((_, i) => frontName(m, i))]
}
const mount = (m: number) => { if (!mounted.value.includes(m)) mounted.value.push(m) }

// ---- dragging and scrolling along the road
const held = ref<{ x: number; dragging: boolean } | null>(null)
let draggedAt = -Infinity
function onDown(event: PointerEvent) {
  held.value = { x: event.clientX, dragging: false }
}
function onMove(event: PointerEvent) {
  if (!held.value) return
  if (!event.buttons) {
    held.value = null
    return
  }
  const distance = event.clientX - held.value.x
  if (!held.value.dragging && Math.abs(distance) < 7) return
  held.value = { x: event.clientX, dragging: true }
  draggedAt = performance.now()
  scene.value?.drag(-distance)
}
function onWheel(event: WheelEvent) {
  scene.value?.slide(Math.abs(event.deltaY) > Math.abs(event.deltaX) ? event.deltaY : event.deltaX)
}
// Letting go of the map over a house must not select the house.
const wasDrag = () => performance.now() - draggedAt < 160

// ---- moving
function pick(level: Level) {
  if (!wasDrag()) void goTo(level)
}
function follow(m: number) {
  if (!wasDrag()) void travel(m)
}

async function goTo(level: Level) {
  if (moving.value) return
  if (level.map !== map.value) {
    await travel(level.map, level)
    return
  }
  selected.value = level.index
  if (level.state === 'locked') play('locked')
  // He does not walk to a house that is still locked, he only looks at it.
  scene.value?.goTo(level.slot, level.state !== 'locked')
}

async function travel(to: number, level = firstStop(props.levels, to)) {
  if (moving.value || to < 0 || to >= maps.value || to === map.value) return
  moving.value = true
  await Promise.all([loadPictures(picturesOf(to)), scene.value?.loadWind()])
  mount(to)
  if (!scene.value) return
  await new Promise<void>((arrived) => scene.value!.travel(landOf(to), level?.slot ?? 0, to > map.value ? 1 : -1, () => {
    arrival.value = chapterOf(to) === chapterOf(map.value) ? nameOf(to) : chapterName(to)
    map.value = to
    selected.value = level?.index ?? -1
    play('arrive', 0.8)
  }, arrived))
  moving.value = false
}

// ---- through the door
function doorOf(level: Level): Door {
  const [x, y, height] = landOf(level.map).plots[level.slot]
  const { place, room, scenarioId } = level.step
  const { door } = PLACES[placeKey(place)]
  // The picture is square, and the landscape is twice as wide as high.
  return { x: x + ((door[0] / 100 - 0.5) * height) / 2, y: y + (door[1] / 100 - 0.78) * height, outdoors: isOutdoors(place, room, scenarioId) }
}
// A hidden browser tab shows no frames; the page must go on anyway.
const atMost = (seconds: number, movement: Promise<void>) =>
  Promise.race([movement, new Promise<void>((resolve) => setTimeout(resolve, seconds * 1000))])

/** Walks into the selected house. The screen stays filled with light until `comeOut()` or the next page. */
async function goIn() {
  const level = props.levels[selected.value]
  if (!level || !scene.value) return
  moving.value = true
  await atMost(5, scene.value.goIn(level.slot, doorOf(level)))
}
async function comeOut() {
  const level = props.levels[selected.value]
  if (!level || !scene.value) return
  moving.value = true
  await atMost(3, scene.value.comeOut(doorOf(level)))
  moving.value = false
}

watch(() => props.covered, (covered) => {
  if (!scene.value) return
  scene.value.covered = covered
})

onMounted(async () => {
  // The first picture decides when the page is worth showing.
  await loadPictures(picturesOf(map.value))
  if (!view.value) return
  scene.value = new MapScene({
    view: view.value, pano: pano.value!, hero: hero.value!, title: title.value!, light: light.value!, wind: wind.value!,
  }, landOf(map.value), props.levels[selected.value]?.slot ?? 0)
  scene.value.covered = props.covered
  if (props.emerging) void comeOut()
  emit('ready')
  // Afterwards fetch what the next journey needs, one thing after the other.
  await scene.value.loadWind()
  for (const m of [map.value + 1, map.value - 1]) if (m >= 0 && m < maps.value) await loadPictures(picturesOf(m))
})
onBeforeUnmount(() => scene.value?.destroy())

defineExpose({
  map, maps, selected, moving, goTo, travel, goIn, comeOut, closeIn: (close: boolean) => scene.value?.closeIn(close),
})
</script>

<style scoped>
.view {
  position: absolute;
  inset: 0;
  /* clip instead of hidden: focusing a house outside the screen must not scroll this box */
  overflow: clip;
  cursor: grab;
  touch-action: none;
  user-select: none;
}
.view:active { cursor: grabbing }
.pano { position: absolute; left: 0; top: 0; transform-origin: 0 0; will-change: transform }
.set { position: absolute; inset: 0 }
.set.hidden { visibility: hidden }
.land { display: block; width: 100%; height: 100% }

/* The mask is as large as the box. */
.front { position: absolute; background-repeat: no-repeat; mask-size: 100% 100%; mask-repeat: no-repeat; pointer-events: none }

.place { position: absolute; aspect-ratio: 1; transform: translate(-50%, -78%); pointer-events: none }
.place img { display: block; width: 100%; height: 100%; transform-origin: 50% 80% }
.place i { position: absolute; inset: 26% 14% 10%; pointer-events: auto; cursor: pointer }
.place:hover img { filter: brightness(1.06) }
.place:active img { transform: scale(1.05, 0.92) }
.place.locked img { filter: saturate(0.4) brightness(0.93) }
.place.on img { filter: brightness(1.06) drop-shadow(0 0 2px #fff) drop-shadow(0 0 8px #fff3bf) }

.spot { position: absolute; transform: translate(-50%, -100%); z-index: 200; transition: opacity 0.2s }
.spot.on { z-index: 210 }
.sign {
  position: relative;
  display: inline-flex;
  align-items: center;
  gap: 6px;
  max-width: 240px;
  padding: 3px 12px;
  font-size: 16px;
  font-weight: 900;
  white-space: nowrap;
  background: #fff7e2 var(--paper);
  background-blend-mode: multiply;
  border: 2.5px solid var(--ink);
  border-radius: 14px 12px 15px 11px / 12px 15px 11px 14px;
  box-shadow: 0 3px 0 var(--ink);
}
.sign svg { flex: none }
.sign b { margin: 0 -6px 0 2px; padding: 0 7px 1px; font-size: 14px; color: #fff8e6; background: var(--red); border: 2px solid var(--ink); border-radius: 9px 7px 10px 6px }
.on .sign b { color: var(--ink); background: #f6d06a }
.sign::after { content: ''; position: absolute; left: 50%; top: 100%; width: 3px; height: 11px; margin-left: -1px; background: var(--ink) }
.done .sign { background-color: #cfe3a4 }
.next .sign { background-color: #f6d06a }
.locked .sign { background-color: #d6cdb6; color: #584d40 }
.site .sign { background-color: #f6e3ae; font-size: 14px; font-weight: 700 }
/* Red always marks the level that was picked, whatever its state. */
.on .sign { background-color: var(--red); color: #fff8e6; font-size: 18px; outline: 3px solid #fff; outline-offset: 2px }
.bob { animation: bob 1.6s ease-in-out infinite }
@keyframes bob { 50% { transform: translateY(-6px) } }

.post {
  position: absolute;
  left: 35%;
  top: 55.5%;
  z-index: 56;
  height: 19%;
  aspect-ratio: 1;
  transform: translate(-50%, -78%);
  font-size: calc(var(--map-height) * 0.0205);
  font-weight: 900;
  line-height: 1;
  color: #3a2519;
  transition: opacity 0.2s;
}
.post img { display: block; width: 100%; height: 100%; transform-origin: 50% 78%; transition: transform 0.4s cubic-bezier(0.2, 2.2, 0.4, 1) }
.post span { position: absolute; left: 0; right: 6%; top: 35%; font-size: min(1em, calc(5em / var(--letters))); transform: translateY(-50%) rotate(1deg); text-align: center; white-space: nowrap }
.post.back { left: 6.4%; top: 86%; z-index: 86 }
.post.back img { transform: scaleX(-1) }
.post.back span { left: 6%; right: 0; transform: translateY(-50%) rotate(-1deg) }
.post:hover img { filter: brightness(1.07) }
.post:active img { transform: scale(1.05, 0.93) }
.post.back:active img { transform: scale(-1.05, 0.93) }

.hero { position: absolute; aspect-ratio: 1; overflow: hidden; transform-origin: 50% 78%; pointer-events: none }
.hero img { position: absolute; left: 0; top: 0; width: 1700%; max-width: none; height: 100%; visibility: hidden }
.hero .still { width: 100% }
/* He is painted by day. In the evening the light on him changes, and at night the lamps leave a glow around him. */
.hero.dusk img { filter: sepia(0.35) saturate(1.35) brightness(0.95) }
.hero.night { background: radial-gradient(closest-side at 50% 72%, #ffcf7a5c, #ffcf7a00) }
.hero.night img { filter: brightness(0.74) saturate(0.82) }

.wind { position: absolute; inset: 0; z-index: 250; width: 100%; height: 100%; pointer-events: none }
.arrive {
  position: absolute;
  left: 0;
  right: 0;
  top: 19%;
  z-index: 360;
  margin: 0;
  text-align: center;
  font-size: clamp(46px, 7vw, 84px);
  line-height: 1.1;
  font-weight: 900;
  letter-spacing: 0.14em;
  text-indent: 0.14em;
  color: #fff7e2;
  -webkit-text-stroke: 10px #2b1f18;
  paint-order: stroke fill;
  opacity: 0;
  pointer-events: none;
}
/* Its solid middle has the colour in which the conversation page begins. */
.light {
  position: absolute;
  left: -200px;
  top: -200px;
  z-index: 420;
  width: 400px;
  height: 400px;
  background: radial-gradient(closest-side, #ffefc2 46%, #ffdf96b3 60%, #ffcf6b00);
  opacity: 0;
  pointer-events: none;
  will-change: transform;
}
.skip { position: absolute; inset: 0; z-index: 400; display: flex; align-items: flex-end; justify-content: center; width: 100%; padding-bottom: 26px }
.skip span { padding: 4px 14px; font-size: 14px; color: #fff7e2; background: #2b1f18cc; border-radius: 12px }

@media (max-width: 760px) {
  .post { height: 15%; font-size: calc(var(--map-height) * 0.0162) }
  .spot.on { margin-top: 8px }
}
@media (prefers-reduced-motion: reduce) {
  .bob { animation: none }
  .post img { transition: none }
}
</style>
