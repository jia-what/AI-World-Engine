<template>
  <section class="toon-card done" aria-label="学习小结">
    <div class="top">
      <span class="seal" :class="{ part: !passed }"><ToonIcon :name="passed ? 'check' : 'flag'" :size="38" :weight="3.4" /></span>
      <div role="status">
        <h2>{{ title }}，{{ passed ? `${level} 难度通过` : '聊完了，还没过关' }}</h2>
        <p v-if="!passed">{{ help.usedTasks.length ? `这次有 ${help.usedTasks.length} 个任务看了例句，${level} 难度过关${help.limit ? `最多看 ${help.limit} 个` : '不能看例句'}。` : '' }}试着用自己的话再来一次，就能过关。</p>
        <p v-if="reported">{{ feedback?.goalCompletionSummary || '情景已完成，进度已保存。' }}</p>
        <p v-else>情景已完成，进度已保存。{{ feedback?.status === 'processing' ? '小结正在生成，可以稍后再看。' : '小结暂时没有生成成功，可以重试。' }}</p>
      </div>
    </div>

    <template v-if="reported">
      <ul v-if="scores.length" class="scores" aria-label="四项评分">
        <li v-for="item in scores" :key="item.skill">
          <b>{{ SKILLS[item.skill] ?? item.skill }}</b><StarRow :value="item.stars" />
          <span>{{ item.reason }}</span>
        </li>
      </ul>

      <section v-if="improvements.length" class="fixes">
        <h3>这样说更好<small v-if="scores.length">已放进<RouterLink to="/review/sentences">句子复习</RouterLink></small></h3>
        <ul>
          <li v-for="(item, index) in all ? improvements : improvements.slice(0, SHORT)" :key="index">
            <MistakeTag :type="item.type" />
            <div>
              <p v-if="item.original" class="was" lang="en">{{ item.original }}</p>
              <p class="now" lang="en">{{ item.suggestion }}</p>
              <p v-if="item.explanation" class="why">{{ item.explanation }}</p>
            </div>
          </li>
        </ul>
        <button v-if="improvements.length > SHORT" type="button" class="toon-link" :aria-expanded="all" @click="all = !all">{{ all ? '收起' : `看全部 ${improvements.length} 句` }}</button>
      </section>

      <p v-if="strengths.length" class="good"><b>做得好</b>{{ strengths.join(' ') }}</p>
      <p v-if="feedback?.disclaimer" class="small">{{ scores.length && feedback.source === 'rules' ? '这次没有用上 AI，只按几条固定规则粗略打分。' : '' }}{{ feedback.disclaimer }}</p>
    </template>

    <p v-if="first" class="tip"><ToonIcon name="cards" :size="26" :weight="1.8" fill="#58a9c4" /><span>{{ improvements.length ? '第一次对话完成！上面改过的句子' : '第一次对话完成！以后改过的句子' }}会放进<RouterLink to="/review">今日复习</RouterLink>，过几天到时间了，再来说一遍就记牢了。</span></p>

    <!-- Stays in view while the rest scrolls. -->
    <div class="foot">
      <NextLevel v-if="next" :item="next" go />
      <div class="ends">
        <button v-if="!reported" type="button" class="toon-key" :disabled="retrying" @click="emit('retry')">{{ retrying ? '正在检查…' : '检查小结' }}</button>
        <button type="button" class="toon-key" :class="{ 'is-go': !passed }" :disabled="restarting" @click="emit('again', level)">再练一次</button>
        <button v-if="passed && harder" type="button" class="toon-key" :disabled="restarting" @click="emit('again', harder)">挑战 {{ harder }}</button>
        <button type="button" class="toon-key" :class="{ 'is-go': passed && !next }" @click="emit('leave')">回地图</button>
      </div>
    </div>
  </section>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import type { Help } from '../../api/coach'
import type { LearningFeedback } from '../../api/learning'
import { recommendedLevel, type Recommendation } from '../../api/study'
import { harderThan } from '../../world/difficulty'
import MistakeTag from '../../world/MistakeTag.vue'
import NextLevel from '../../world/NextLevel.vue'
import { SKILLS } from '../../world/skills'
import StarRow from '../../world/StarRow.vue'
import ToonIcon from '../../world/ToonIcon.vue'

/** What a finished conversation was worth: passed or not, four scores, the mistakes, and where to go next. */
const props = defineProps<{
  title: string
  level: string
  passed: boolean
  help: Help
  feedback: LearningFeedback | null
  scenarioId: number | null
  retrying: boolean
  restarting: boolean
  first: boolean
}>()
const emit = defineEmits<{ retry: []; again: [level: string]; leave: [] }>()

const SHORT = 2
const all = ref(false)
const reported = computed(() => props.feedback?.status === 'generated')
const scores = computed(() => props.feedback?.scores ?? [])
const strengths = computed(() => props.feedback?.strengths ?? [])
const improvements = computed(() => props.feedback?.improvements ?? [])
const harder = computed(() => harderThan(props.level))
const next = ref<Recommendation | null>(null)

onMounted(async () => {
  // Who has not passed yet should try again first.
  if (props.passed) next.value = await recommendedLevel(props.scenarioId ?? undefined)
})
</script>

<style scoped>
h2, h3, p { margin: 0 }
ul { margin: 0; padding: 0; list-style: none }
.done { padding: 24px 30px 26px }
h2 { font-size: 28px; line-height: 1.3; font-weight: 900; letter-spacing: 0.05em }
.done p { font-weight: 600 }
.top { display: flex; align-items: center; gap: 18px }
.seal { flex: none; display: grid; place-items: center; width: 68px; height: 68px; color: #fff; background: var(--on); border: 4px solid var(--ink); border-radius: 50%; transform: rotate(-8deg); animation: stamp 0.5s 0.2s cubic-bezier(0.2, 2.4, 0.4, 1) backwards }
.seal.part { background: #d99a2b }
@keyframes stamp { from { transform: scale(1.9) rotate(-14deg) } }

.scores { display: grid; grid-template-columns: 1fr 1fr; gap: 10px 14px; margin-top: 18px }
.scores li { display: grid; grid-template-columns: 1fr auto; align-items: center; gap: 2px 12px; padding: 9px 16px 11px; background: #fffaf0; border: 2.5px solid var(--ink); border-radius: 15px 13px 16px 12px }
.scores b { font-size: 20px; font-weight: 900 }
.scores li > span:last-child { grid-column: 1 / -1; font-size: 16px; font-weight: 600; line-height: 1.45 }

.fixes { margin-top: 18px }
h3 { display: flex; align-items: baseline; gap: 12px; font-size: 20px; font-weight: 900 }
h3 small { font-size: 15px; font-weight: 700; color: var(--soft) }
h3 a { color: #41682a; text-decoration: underline; text-underline-offset: 3px }
.fixes li { display: flex; align-items: flex-start; gap: 14px; padding: 9px 0 }
.fixes li + li { border-top: 2px dashed #cdb27a }
.fixes li > div { min-width: 0; overflow-wrap: anywhere }
.fixes li :deep(.tag) { min-width: 88px; margin-top: 2px; text-align: center }
.was { font-size: 16px; color: var(--soft); text-decoration: line-through }
.done .now { font-size: 20px; font-weight: 700; color: #2f5a1c }
.why { font-size: 16px }
.good { margin-top: 12px; padding: 8px 16px; font-size: 16px; background: #e9f0cf; border-radius: 14px }
.good b { margin-right: 10px; font-weight: 900 }
.done .small { margin-top: 10px; font-size: 14.5px; color: var(--soft) }
.done .tip { display: flex; align-items: center; gap: 12px; margin-top: 14px; padding: 10px 16px; font-size: 16px; background: #d9ebee; border: 2.5px solid var(--ink); border-radius: 15px 13px 16px 12px }
.tip svg { flex: none }
.tip a { color: #1f5075; text-decoration: underline; text-underline-offset: 3px }
.foot { position: sticky; bottom: -14px; z-index: 1; margin: 14px -22px -18px; padding: 14px 22px 20px; background: var(--cream) var(--paper); background-blend-mode: multiply; border-top: 2px dashed #cdb27a }
.ends { display: flex; flex-wrap: wrap; justify-content: flex-end; gap: 14px 16px }
.foot > * + .ends { margin-top: 16px }
.ends .toon-key { flex: 0 1 190px; height: 54px; font-size: 18px }

@media (max-width: 760px) {
  .done { padding: 20px 18px 24px }
  h2 { font-size: 24px }
  .scores { grid-template-columns: 1fr }
  .fixes li { flex-wrap: wrap; gap: 4px 12px }
  .ends .toon-key { flex: 1 1 120px }
}
@media (max-width: 760px), (max-height: 720px) { .foot { position: static; margin: 14px 0 0; padding: 14px 0 0 } }
@media (prefers-reduced-motion: reduce) { .seal { animation: none } }
</style>
