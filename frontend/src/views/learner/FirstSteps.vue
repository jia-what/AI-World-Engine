<template>
  <!-- The browser's own dialog keeps the focus inside and closes with Esc. -->
  <dialog ref="box" class="toon tour" aria-label="新人引导" @cancel.prevent="emit('done', '', false)">
    <div class="hole" :class="{ none: !hole, house: step === 1 }" :style="hole && { left: `${hole.x}px`, top: `${hole.y}px`, width: `${hole.w}px`, height: `${hole.h}px` }">
      <b v-if="step === 1" class="flag">从这里开始</b>
    </div>
    <section ref="card" class="toon-card says" :class="{ wide: !step }" :style="spot" aria-live="polite">
      <template v-if="!step">
        <h2>先挑一个合适的难度</h2>
        <p>难度决定 AI 说多长、说多快。以后每次对话前都能换，选错了也没关系。</p>
        <DifficultyPick v-model="level" />
        <div class="keys">
          <button type="button" class="toon-key is-go" @click="choose">就从 {{ level }} 开始</button>
          <RouterLink to="/level-test" class="toon-key">测一测，约 16 分钟</RouterLink>
        </div>
      </template>
      <template v-else>
        <h2 ref="heading" tabindex="-1">{{ says.title }}</h2>
        <p>{{ says.text }}</p>
        <div class="keys">
          <button v-if="step < LAST" type="button" class="toon-key is-go" @click="step++">下一步</button>
          <button v-else-if="replay" type="button" class="toon-key is-go" @click="emit('done', chosen, false)">回到我的进度</button>
          <template v-else>
            <button type="button" class="toon-key is-go" @click="emit('done', chosen, true)">{{ startText }}</button>
            <button type="button" class="toon-key" @click="emit('done', chosen, false)">先四处看看</button>
          </template>
        </div>
      </template>
      <footer>
        <span class="dots" role="img" :aria-label="`第 ${step + 1} 步，共 ${LAST + 1} 步`"><i v-for="n in LAST + 1" :key="n" :class="{ on: n - 1 <= step }" /></span>
        <button v-if="step < LAST" type="button" class="toon-link" @click="emit('done', chosen, false)">跳过引导</button>
      </footer>
    </section>
  </dialog>
</template>

<script setup lang="ts">
import { computed, nextTick, onMounted, onUnmounted, ref, watch } from 'vue'
import { useAuthStore } from '../../stores/auth'
import DifficultyPick from './DifficultyPick.vue'

/** Shown for as long as it exists. `house` is the title of the selected level, `tested` the result of a test just taken, `replay` that he has seen it before. */
const props = defineProps<{ house: string; tested: string; startText: string; replay: boolean }>()
/** The difficulty chosen here, if any, and whether to walk into the house at once. */
const emit = defineEmits<{ done: [level: string, go: boolean] }>()

const LAST = 4
const TARGETS: string[][] = [[], ['.place.on i', '.spot.on .sign'], ['.level'], ['.stats'], ['.dock']]

const auth = useAuthStore()
const step = ref(props.tested ? 1 : 0)
const level = ref(auth.practiceLevel || auth.level || 'A2')
const chosen = ref('')
const says = computed(() => [
  { title: '', text: '' },
  { title: `第一站：${props.house}`, text: `${props.tested ? `测出来是 ${props.tested}，对话会先用这个难度。` : ''}每座房子是一个情景，走进去就和里面的人用英语聊天。一章里前两关一开始就开着，后面的过一关开一关。` },
  { title: '这张卡片是任务单', text: '上面写着要聊成哪几件事。准备好了直接闯关，想先看看单词和句子就点“先预习”。' },
  { title: '今天练了多少，看这里', text: '签到天数、对话轮数、复习数量和通过的关都在这里。签到不用动手，登录就自动签好，点它能看日历。' },
  { title: '别的都在这一排', text: '“情景”里可以挑喜欢的话题聊，“生词本”和“纠错”收着你存下的单词和改过的句子，“记录”能翻看以前的对话。' },
][step.value])

function choose() {
  chosen.value = auth.practiceLevel = level.value
  step.value = 1
}

// ---- the light on what is being talked about, and the card beside it
const box = ref<HTMLDialogElement>()
const card = ref<HTMLElement>()
const heading = ref<HTMLElement>()
const hole = ref<{ x: number; y: number; w: number; h: number } | null>(null)
const spot = ref<Record<string, string>>({})

function look() {
  const boxes = TARGETS[step.value].flatMap((name) => {
    const found = document.querySelector(`.study ${name}`)?.getBoundingClientRect()
    return found?.width ? [found] : []
  })
  const [vw, vh, pad] = [window.innerWidth, window.innerHeight, 10]
  const size = card.value!.getBoundingClientRect()
  let [x, y] = [(vw - size.width) / 2, (vh - size.height) / 2]
  if (!boxes.length) {
    hole.value = null
  } else {
    const left = Math.max(4, Math.min(...boxes.map((one) => one.left)) - pad)
    const top = Math.max(4, Math.min(...boxes.map((one) => one.top)) - pad)
    const right = Math.min(vw - 4, Math.max(...boxes.map((one) => one.right)) + pad)
    let bottom = Math.min(vh - 4, Math.max(...boxes.map((one) => one.bottom)) + pad)
    // Beside it, where there is room: over it, under it, to its right or its left.
    const gap = 26
    const near = step.value === 1 ? gap : 6
    x = (left + right - size.width) / 2
    if (top - near - size.height >= 6) y = Math.max(6, top - gap - size.height)
    else if (bottom + near + size.height <= vh - 6) y = Math.min(vh - 6 - size.height, bottom + gap)
    else {
      y = (top + bottom - size.height) / 2
      if (right + gap + size.width < vw - 8) x = right + gap
      else if (left - gap - size.width > 8) x = left - gap - size.width
      else {
        // A very small screen: the card goes to the bottom, and the light ends above it.
        y = vh - 6 - size.height
        bottom = Math.min(bottom, y - near)
      }
    }
    const next = { x: left, y: top, w: right - left, h: bottom - top }
    if (JSON.stringify(next) !== JSON.stringify(hole.value)) hole.value = next
  }
  const inside = (value: number, room: number, edge: number) => `${Math.round(Math.max(edge, Math.min(value, room - edge)))}px`
  spot.value = { left: inside(x, vw - size.width, 12), top: inside(y, vh - size.height, 6) }
}

watch(step, async () => {
  await nextTick()
  look()
  heading.value?.focus({ preventScroll: true })
})
let clock = 0
onMounted(() => {
  box.value!.showModal()
  look()
  // The map may still be moving a little, and the window may be turned.
  clock = window.setInterval(look, 200)
})
onUnmounted(() => clearInterval(clock))
</script>

<style scoped>
.tour { position: fixed; inset: 0; width: 100vw; height: 100dvh; max-width: none; max-height: none; margin: 0; padding: 0; overflow: hidden; color: var(--ink); background: none; border: 0 }
.tour::backdrop { background: none }
.hole { position: fixed; border: 4px solid #ffe27a; border-radius: 26px 22px 28px 21px; box-shadow: 0 0 0 200vmax #2b1f18a8, 0 0 26px 6px #ffe27a80; pointer-events: none; transition: left 0.45s, top 0.45s, width 0.45s, height 0.45s; transition-timing-function: cubic-bezier(0.3, 1.2, 0.4, 1) }
.hole.none { left: 50%; top: 50%; width: 0; height: 0; border: 0; box-shadow: 0 0 0 200vmax #2b1f18a8 }
.flag { position: absolute; left: 50%; bottom: -19px; padding: 3px 16px 5px; font-size: 18px; font-weight: 900; white-space: nowrap; color: #fff8e6; background: var(--red); border: 3px solid var(--ink); border-radius: 13px 11px 14px 10px; transform: translateX(-50%) rotate(-2deg) }
.says { position: fixed; width: min(430px, calc(100vw - 24px)); max-height: calc(100dvh - 24px); padding: 22px 26px 18px; overflow: auto; animation: come 0.4s cubic-bezier(0.2, 1.6, 0.4, 1) }
.says.wide { width: min(520px, calc(100vw - 24px)) }
@keyframes come { from { opacity: 0; transform: translateY(24px) scale(0.94) } }
h2 { margin: 0; font-size: 25px; line-height: 1.35; font-weight: 900; outline: none }
.says > p { margin: 6px 0 16px; font-size: 17px; font-weight: 600; line-height: 1.6 }
.pick { margin: 22px 0 18px }
.pick :deep(p) { font-size: 16px }
.keys { display: flex; flex-wrap: wrap; gap: 14px }
.keys .toon-key { flex: 1 1 170px; display: grid; place-items: center; width: auto; height: 54px; font-size: 18px }
footer { display: flex; align-items: center; justify-content: space-between; min-height: 30px; margin-top: 18px }
.dots { display: flex; gap: 7px }
.dots i { width: 13px; height: 13px; background: #fffaf0; border: 2.5px solid var(--ink); border-radius: 50% }
.dots .on { background: var(--yellow) }
@media (max-width: 760px) {
  .says { padding: 18px 18px 14px }
  h2 { font-size: 22px }
  .says > p { font-size: 16px; line-height: 1.5 }
}
@media (max-width: 760px) and (max-height: 740px) {
  .says { padding: 12px 16px 10px }
  .says > p { margin: 4px 0 10px }
  .keys .toon-key { height: 46px }
  footer { margin-top: 12px }
}
@media (prefers-reduced-motion: reduce) { .hole { transition: none } .says { animation: none } }
</style>

<style>
/* The card stands in front of the house. It steps aside while the house is shown and comes back when it is its turn. */
.study .level { transition: opacity 0.3s }
.study:has(.tour .hole.house) .level { opacity: 0 }
</style>
