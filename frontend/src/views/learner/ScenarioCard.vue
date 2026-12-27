<template>
  <div class="over" role="dialog" aria-modal="true" :aria-label="title || '情景'" @keydown.esc="emit('close')" @click.self="emit('close')">
    <i ref="shade" class="shade" aria-hidden="true" />
    <div ref="card" class="post" :class="{ turning }">
      <div class="side front" aria-hidden="true"><LivePicture class="photo" :name="photo" :paused="!sharp" fine /></div>
      <article class="side back">
        <div class="paper sheet">
          <section class="letter">
            <h2 ref="heading" tabindex="-1">{{ title || '明信片' }}</h2>
            <template v-if="detail">
              <p lang="en">{{ detail.summary }}</p>
              <h3>沟通目标</h3>
              <p lang="en">{{ detail.communicationGoal }}</p>
              <template v-if="detail.background">
                <h3>背景</h3>
                <p lang="en">{{ detail.background }}</p>
              </template>
              <template v-if="own">
                <h3>你当时写的</h3>
                <p>{{ own.idea }}</p>
              </template>
            </template>
            <template v-else-if="error">
              <p role="alert">{{ error }}</p>
              <button type="button" class="toon-link" @click="load">重新加载</button>
            </template>
            <p v-else role="status">正在读信…</p>
          </section>
          <section class="address">
            <div class="corner" aria-hidden="true">
              <svg class="mark" viewBox="0 0 150 90">
                <circle cx="44" cy="45" r="36" /><circle cx="44" cy="45" r="25" />
                <path d="M84 27q9-7 18 0t18 0 18 0M86 39q9-7 18 0t18 0 18 0M86 51q9-7 18 0t18 0 18 0M84 63q9-7 18 0t18 0 18 0" />
              </svg>
              <b class="grade">{{ auth.isAuthenticated ? difficulty : suggested }}</b>
              <span class="stamp"><img v-if="place" :src="picture(`p-${placeKey(place)}`)" alt="" draggable="false" /></span>
            </div>
            <dl v-if="detail">
              <div><dt>你的角色</dt><dd lang="en">{{ detail.learnerRole }}</dd></div>
              <div><dt>AI 角色</dt><dd lang="en">{{ detail.aiRole }}</dd></div>
              <div><dt>建议难度和主题</dt><dd>{{ detail.difficulty }}，<span lang="en">{{ detail.topic }}</span></dd></div>
            </dl>
            <div v-if="detail" class="keys">
              <DifficultyPick v-if="auth.isAuthenticated && !before && !closed" v-model="difficulty" :disabled="creating" />
              <button v-if="hasPrep" type="button" class="toon-key is-go" :disabled="creating" @click="router.push(`/scenarios/${scenarioId}/prep?level=${difficulty}`)">先预习</button>
              <p v-if="closed" class="locked"><ToonIcon name="lock" :size="20" :weight="3" />管理员下架了这个情景，暂时不能练</p>
              <template v-else-if="before">
                <p class="locked"><ToonIcon name="lock" :size="20" :weight="3" />先通过「{{ before }}」，这一关才会打开</p>
                <button type="button" class="toon-key" :class="{ 'is-go': !hasPrep }" @click="router.push('/study')">去地图上看看</button>
              </template>
              <button v-else type="button" class="toon-key" :class="{ 'is-go': !hasPrep }" :disabled="creating" @click="start">
                {{ creating ? '正在进门…' : !auth.isAuthenticated ? '登录后开始练习' : hasPrep ? '直接开始练习' : '开始练习' }}
              </button>
              <div v-if="own" class="edit">
                <button v-if="canRewrite" type="button" class="toon-link" :disabled="creating || removing" @click="emit('rewrite')">换个说法重写</button>
                <button type="button" class="toon-link" :disabled="creating || removing" @click="remove">{{ sure ? '真的删掉' : '删掉这张' }}</button>
                <span v-if="sure" role="status">{{ own.practices ? '练习记录会留着' : '删掉就找不回来了' }}</span>
              </div>
            </div>
          </section>
        </div>
        <button type="button" class="toon-round close" aria-label="挂回绳子上" title="挂回绳子上" @click="emit('close')"><ToonIcon name="close" :size="24" :weight="3.4" /></button>
      </article>
    </div>
    <i ref="light" class="light" aria-hidden="true" />
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { createInstance, getScenario, type ScenarioDetail, type ScenarioItem } from '../../api/learning'
import { getLevelOverview } from '../../api/levelTest'
import { removeScenario, type OwnScenario } from '../../api/myScenarios'
import { getPrep } from '../../api/prep'
import { play } from '../../sound'
import { useAuthStore } from '../../stores/auth'
import { usualDifficulty } from '../../world/difficulty'
import LivePicture from '../../world/LivePicture.vue'
import { loadPicture, picture } from '../../world/pictures'
import { placeKey, roomOf } from '../../world/places'
import ToonIcon from '../../world/ToonIcon.vue'
import DifficultyPick from './DifficultyPick.vue'

/** `item` is what the card on the line already shows; `origin` tells where that card hangs; `before` is the level to pass first.
 * `own` is there when the learner wrote the scenario. */
const props = defineProps<{ scenarioId: number; item?: ScenarioItem; own?: OwnScenario; canRewrite?: boolean; before?: string; origin: () => DOMRect | undefined }>()
const emit = defineEmits<{ close: []; rewrite: []; removed: [] }>()

const auth = useAuthStore()
const route = useRoute()
const router = useRouter()
const calm = window.matchMedia('(prefers-reduced-motion: reduce)').matches

const detail = ref<ScenarioDetail | null>(null)
const hasPrep = ref(false)
const error = ref('')
const creating = ref(false)
const title = computed(() => detail.value?.title ?? props.item?.title ?? '')
const suggested = computed(() => detail.value?.difficulty ?? props.item?.difficulty ?? '')
const difficulty = computed({ get: () => usualDifficulty(suggested.value), set: (value) => { auth.practiceLevel = value } })
const place = computed(() => detail.value?.place ?? props.item?.place ?? '')
const sharp = ref(false)
const room = computed(() => roomOf(place.value, (detail.value ?? props.item)?.room, (detail.value ?? props.item)?.scenarioId))
const photo = computed(() => (sharp.value ? room.value : room.value.replace('room-', 'card-')))

/** Taken down by an administrator. The server tells no more about it than the list has. */
const closed = computed(() => props.own?.open === false)
const sure = ref(false)
const removing = ref(false)
async function remove() {
  if (!sure.value) {
    sure.value = true
    return
  }
  removing.value = true
  try {
    await removeScenario(props.scenarioId)
    emit('removed')
  } catch (e) {
    ElMessage.error(e instanceof Error ? e.message : '没有删掉，请重试')
  } finally {
    removing.value = false
  }
}

async function load() {
  error.value = ''
  if (closed.value) {
    detail.value = props.own!
    return
  }
  try {
    // Preparation is optional: practice stays available when it cannot be loaded.
    const [res, prep, test] = await Promise.all([
      getScenario(String(props.scenarioId)), auth.isAuthenticated ? getPrep(String(props.scenarioId)).catch(() => null) : null,
      auth.isAuthenticated && !auth.level ? getLevelOverview().catch(() => null) : null,
    ])
    hasPrep.value = Boolean(prep?.items.length)
    if (test?.latest) auth.level = test.latest.level
    detail.value = res.data
    // The large picture is the room behind the conversation, so practice can begin inside the photograph.
    loadPicture(room.value).then(() => { sharp.value = true }, () => {})
  } catch (e) {
    error.value = e instanceof Error ? e.message : '加载失败'
  }
}

// ---- off the line, over, and back again
const card = ref<HTMLElement>()
const shade = ref<HTMLElement>()
const light = ref<HTMLElement>()
const heading = ref<HTMLElement>()
/** Only while it moves is the card a thing with two sides. At rest its back is an ordinary, sharp page. */
const turning = ref(false)

const pose = (x: number, y: number, scale: number, turn: number) => `perspective(1800px) translate(${x}px, ${y}px) scale(${scale}) rotateY(${turn}deg)`

/** Where the card hangs on the line, seen from the middle of the window. */
function hanging() {
  const box = card.value!.getBoundingClientRect()
  const from = props.origin()
  if (!from) return pose(0, window.innerHeight, 0.7, 0)
  return pose(from.left + from.width / 2 - box.left - box.width / 2, from.top + from.height / 2 - box.top - box.height / 2, from.width / box.width, 0)
}

async function move(frames: string[], duration: number, easing: string) {
  turning.value = true
  const run = card.value!.animate({ transform: frames }, { duration, easing, fill: 'forwards' })
  // A hidden browser tab may never finish an animation.
  await Promise.race([run.finished.catch(() => {}), new Promise((resolve) => setTimeout(resolve, duration + 400))])
  return run
}

async function leave() {
  if (calm || !card.value) return
  shade.value!.animate({ opacity: [1, 0] }, { duration: 460, fill: 'forwards' })
  play('card')
  await move([pose(0, 0, 1, 180), hanging()], 520, 'cubic-bezier(0.4, 0, 0.3, 1)')
}
defineExpose({ leave })

/** The card turns its picture to the front and grows until it is the room itself. */
async function walkIn() {
  play('light', 0.5)
  const box = card.value!.getBoundingClientRect()
  const [x, y] = [window.innerWidth / 2 - box.left - box.width / 2, window.innerHeight / 2 - box.top - box.height / 2]
  const size = Math.max(window.innerWidth / box.width, window.innerHeight / box.height) * 1.12
  light.value!.animate({ opacity: [0, 1] }, { duration: 340, delay: 860, fill: 'both', easing: 'ease-in' })
  await move([pose(0, 0, 1, 180), pose(x * 0.4, y * 0.4, 1.04, 0), pose(x, y, size, 0)], 1200, 'cubic-bezier(0.5, 0, 0.6, 1)')
}

async function start() {
  if (creating.value) return
  if (!auth.isAuthenticated) return void router.push({ name: 'login', query: { redirect: route.fullPath } })
  creating.value = true
  try {
    const { data } = await createInstance(props.scenarioId, difficulty.value)
    import('./InteractionView.vue').catch(() => {})
    if (!calm) await walkIn()
    await router.push(`/instances/${data.instanceId}`)
  } catch (e) {
    creating.value = false
    ElMessage.error(e instanceof Error ? e.message : '创建失败')
  }
}

onMounted(async () => {
  void load()
  play('card', calm ? 0 : 0.25)
  if (!calm) {
    shade.value!.animate({ opacity: [0, 1] }, { duration: 420 })
    const run = await move([hanging(), pose(0, 0, 1, 180)], 780, 'cubic-bezier(0.35, 0, 0.15, 1)')
    turning.value = false
    run.cancel()
  }
  heading.value?.focus({ preventScroll: true })
})
</script>

<style scoped>
.over { position: fixed; inset: 0; z-index: 400; display: flex; padding: 28px 20px; overflow: hidden auto; overscroll-behavior: contain }
.shade { position: fixed; inset: 0; background: #2b1f18a6; pointer-events: none }
.light { position: fixed; inset: 0; z-index: 2; background: #ffefc2; opacity: 0; pointer-events: none }

.post { position: relative; width: min(960px, 100%); min-height: min(540px, 74vh); margin: auto; display: grid }
.side { border: 4px solid var(--ink); border-radius: 16px 18px 15px 17px; box-shadow: 0 8px 0 var(--ink), 0 30px 50px #2b1f1880 }
.front { position: absolute; inset: 0; display: none; padding: 12px; background: #fffaf0 }
.front .photo { width: 100%; height: 100%; object-fit: cover }
/* The striped edge of an airmail letter */
.back { display: grid; padding: 13px; background: repeating-linear-gradient(-45deg, #c9452d 0 20px, #fffaf0 20px 34px, #2c6690 34px 54px, #fffaf0 54px 68px) }
.turning { transform-style: preserve-3d }
.turning .side { backface-visibility: hidden }
.turning .front { display: block }
.turning .back { transform: rotateY(180deg) }

.sheet { display: grid; grid-template-columns: 1.08fr 1fr; padding: 28px 0; border-radius: 5px }
.sheet > * { min-width: 0; padding: 0 34px }
.address { display: flex; flex-direction: column; border-left: 3px solid #2b1f1833 }
h2 { margin: 0 0 12px; font-size: 40px; line-height: 1.25; font-weight: 900; letter-spacing: 0.05em; outline: none }
h3 { margin: 26px 0 4px; font-size: 16px; font-weight: 900; color: #8a4a24 }
.letter p { margin: 0; font-size: 20px; overflow-wrap: anywhere }

.corner { position: relative; display: flex; justify-content: flex-end; height: 132px }
/* The dots of the border bite into the coloured paper like the perforation of a stamp. */
.stamp { width: 118px; height: 132px; overflow: hidden; background: #a9d0cd; border: 7px dotted var(--cream); border-width: 7px }
.stamp img { width: 118px; margin: 2px 0 0 -7px }
.mark { position: absolute; right: 74px; top: 24px; z-index: 1; width: 172px; fill: none; stroke: #3b4a6b; stroke-width: 2.6; stroke-linecap: round; opacity: 0.85; mix-blend-mode: multiply; transform: rotate(-9deg) }
.grade { position: absolute; right: 172px; top: 63px; z-index: 1; width: 46px; font-size: 24px; line-height: 1; font-weight: 900; text-align: center; color: #3b4a6b; transform: rotate(-9deg) }
dl { display: grid; gap: 8px; margin: 14px 0 22px }
dl div { padding-bottom: 4px; border-bottom: 2.5px solid #2b1f1833 }
dt { font-size: 14px; color: var(--soft) }
dd { margin: 0; font-size: 19px; font-weight: 900; line-height: 1.35; overflow-wrap: anywhere }
.keys { display: grid; gap: 16px; margin-top: auto; padding-bottom: 6px }
.locked { display: flex; align-items: center; gap: 8px; margin: 0; font-size: 17px; font-weight: 900; line-height: 1.4 }
.locked svg { flex: none }
.edit { display: flex; flex-wrap: wrap; align-items: center; gap: 4px 22px; min-height: 34px }
.edit span { font-size: 16px; font-weight: 700; color: #8f2b1e }
.close { position: absolute; right: -14px; top: -14px }

@media (max-width: 760px) {
  .over { padding: 24px 16px 30px }
  .post { min-height: 0 }
  .back { padding: 10px }
  .sheet { grid-template-columns: 1fr; padding: 18px 0 20px }
  .sheet > * { padding: 0 20px }
  .address { margin-top: 16px; padding-top: 14px; border-left: 0; border-top: 3px solid #2b1f1833 }
  .corner { position: absolute; right: 24px; top: 22px; height: 84px }
  .stamp { width: 76px; height: 84px; border-width: 5px }
  .stamp img { width: 74px; margin-left: -4px }
  .mark { display: none }
  .grade { right: 82px; top: 52px; font-size: 20px }
  h2 { padding-right: 116px; min-height: 76px; font-size: 29px }
  h3 { margin-top: 12px }
  .letter p { font-size: 16px }
  dl { margin: 0 0 18px; grid-template-columns: 1fr 1fr; gap: 6px 16px }
  dd { font-size: 16px }
  .close { right: -8px; top: -14px }
}
</style>
