<template>
  <ToonDialog :label="heading" @close="writing || emit('close')">
    <form @submit.prevent="write">
      <h2>{{ heading }}</h2>
      <p>用中文说一句：在哪里、和谁、要办成什么事。AI 会替你写好角色、任务和预习内容。</p>
      <textarea v-model="idea" class="toon-field" rows="3" maxlength="200" :disabled="writing" aria-label="想练什么" placeholder="例如：下周去国外租车，要问清楚保险和押金" />
      <ul v-if="!writing" aria-label="没有主意？点一个试试">
        <li v-for="one in IDEAS" :key="one"><button type="button" @click="idea = one">{{ one }}</button></li>
      </ul>
      <p v-if="error" class="wrong" role="alert">{{ error }}</p>
      <p v-if="writing" class="wait" role="status"><i /><i /><i />正在写，通常要半分钟左右</p>
      <button type="submit" class="toon-key is-go" :disabled="writing || !shelf.left">{{ writing ? '请等一等…' : shelf.left ? '写好这张明信片' : '今天写完了，明天再来' }}</button>
      <p class="small">
        <b v-if="shelf.sample">现在没有接入 AI，写什么都会得到同一份示例“办借书证”。</b>
        今天还能写 {{ shelf.left }} 个。只有你自己能看到它，管理员为了安全也能看到。
      </p>
    </form>
  </ToonDialog>
</template>

<script setup lang="ts">
import { computed, ref } from 'vue'
import { writeScenario, type OwnScenario, type OwnShelf } from '../../api/myScenarios'
import ToonDialog from '../../world/ToonDialog.vue'

/** `old` is the scenario to write once more in other words. */
const props = defineProps<{ shelf: OwnShelf; old?: OwnScenario }>()
const emit = defineEmits<{ close: []; written: [item: OwnScenario] }>()

const IDEAS = ['合租的室友总是很晚回来，想好好商量一下', '手机屏幕碎了，去维修店问价格和要等多久', '第一次参加英语角，和陌生人聊聊爱好']
const heading = computed(() => (props.old ? '换个说法重写' : '写一个自己的情景'))
const idea = ref(props.old?.idea ?? '')
const writing = ref(false)
const error = ref('')

async function write() {
  const text = idea.value.trim()
  // The server checks the same.
  if (text.length < 8 || (text.match(/\p{L}/gu)?.length ?? 0) < 4) {
    error.value = '再写具体一点，至少 8 个字：在哪里、和谁、要办成什么事。'
    return
  }
  writing.value = true
  error.value = ''
  try {
    emit('written', await writeScenario(text, props.old?.scenarioId ?? null))
  } catch (failure) {
    error.value = failure instanceof Error ? failure.message : '没有写成，请重试'
  } finally {
    writing.value = false
  }
}
</script>

<style scoped>
h2 { margin: 0 50px 8px 0; font-size: 27px; font-weight: 900; line-height: 1.3 }
p { margin: 0 0 14px; font-size: 17px; font-weight: 600; line-height: 1.55 }
textarea { width: 100%; min-height: 104px; font-size: 18px }
ul { display: grid; gap: 8px; margin: 12px 0 0; padding: 0; list-style: none }
li button { width: 100%; padding: 7px 14px 8px; font-size: 16px; font-weight: 700; line-height: 1.4; text-align: left; background: #fffaf0; border: 2.5px dashed #b99a5e; border-radius: 13px 11px 14px 10px }
li button:hover { background: #f6e3ae; border-color: var(--ink) }
.toon-key { margin-top: 20px }
.wrong { margin: 12px 0 0; color: #8f2b1e; font-weight: 900 }
.wait { display: flex; align-items: center; gap: 7px; margin: 16px 0 0; font-weight: 900 }
.wait i { width: 11px; height: 11px; background: var(--red); border: 2px solid var(--ink); border-radius: 50%; animation: hop 0.9s infinite alternate ease-in-out }
.wait i:nth-child(2) { animation-delay: 0.2s }
.wait i:nth-child(3) { margin-right: 6px; animation-delay: 0.4s }
@keyframes hop { to { transform: translateY(-9px) } }
.small { margin: 18px 0 0; font-size: 15px; color: var(--soft) }
.small b { display: block; color: #8a4a24 }
@media (max-width: 760px) { h2 { font-size: 23px } p { font-size: 16px } }
@media (prefers-reduced-motion: reduce) { .wait i { animation: none } }
</style>
