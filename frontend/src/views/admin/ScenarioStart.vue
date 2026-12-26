<template>
  <form @submit.prevent="draft">
    <div class="sheet editor-top">
      <h1>新建情景</h1>
      <el-button :disabled="generating" @click="emit('cancel')">取消</el-button>
    </div>

    <div class="sheet start">
      <!-- The house as it will stand on the map -->
      <div class="house">
        <LivePicture class="land" name="landA0" />
        <span v-if="title.trim()" class="name">{{ title.trim() }}</span>
        <img :src="picture(place ? `p-${place}` : 'p-plot')" alt="" />
      </div>

      <div class="steps">
        <label>
          <span><b>1</b>情景叫什么</span>
          <el-input v-model="title" size="large" :maxlength="60" :disabled="generating" placeholder="例如：银行开户" :aria-invalid="Boolean(titleHint)" />
          <em v-if="titleHint" role="alert">{{ titleHint }}</em>
        </label>

        <fieldset :disabled="generating">
          <legend><b>2</b>用哪座房子<small>{{ place ? PLACES[place].name : '不选就自动挑一座' }}</small></legend>
          <div class="places">
            <label v-for="(item, key) in PLACES" :key="key" :title="item.name">
              <input type="checkbox" :checked="place === key" :aria-label="item.name" @change="place = place === key ? null : String(key)" />
              <img :src="picture(`p-${key}`)" alt="" loading="lazy" />
            </label>
          </div>
        </fieldset>

        <label>
          <span><b>3</b>用一句话说说会发生什么</span>
          <el-input v-model="idea" type="textarea" :rows="2" :maxlength="200" :disabled="generating"
            placeholder="例如：第一次去银行开账户，说明需求，再问清楚手续费" :aria-invalid="Boolean(ideaHint)" />
          <em v-if="ideaHint" role="alert">{{ ideaHint }}</em>
        </label>

        <p v-if="error" class="problem" role="alert">{{ error }}</p>
        <p v-if="generating" class="wait" role="status">正在起草，通常需要半分钟左右，请不要关闭页面。</p>
        <div class="go">
          <el-button type="primary" size="large" native-type="submit" :loading="generating">
            <ToonIcon v-if="!generating" name="spark" :size="20" />让 AI 起草
          </el-button>
          <el-button size="large" :disabled="generating" @click="fillIn">自己填写</el-button>
          <p v-if="sample">现在没有接入 AI，起草只会给出一份固定示例“办借书证”，和你写的内容无关。</p>
          <p v-else>AI 会写好角色、任务、开场白和预习内容，存为草稿，你检查修改后再发布。</p>
        </div>
      </div>
    </div>
  </form>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { generateScenario, generatesSample, type GeneratedScenario } from '../../api/management'
import LivePicture from '../../world/LivePicture.vue'
import { picture } from '../../world/pictures'
import { PLACES } from '../../world/places'
import ToonIcon from '../../world/ToonIcon.vue'

/** Three answers are enough for a scenario. The rest is drafted and then checked in the editor. */
const emit = defineEmits<{ cancel: []; drafted: [result: GeneratedScenario]; blank: [title: string, place: string | null] }>()

const title = ref('')
const idea = ref('')
const place = ref<string | null>(null)
const sample = ref(false)
const generating = ref(false)
const error = ref('')

// The server checks the same. Shown once a button was pressed, and gone as soon as the text is good enough.
const asked = ref<'' | 'title' | 'all'>('')
const badTitle = computed(() => title.value.trim().length < 2 || !/\p{L}/u.test(title.value))
const badIdea = computed(() => idea.value.trim().length < 8 || (idea.value.match(/\p{L}/gu)?.length ?? 0) < 4)
const titleHint = computed(() => (asked.value && badTitle.value ? '名称至少 2 个字，不能全是数字或符号。' : ''))
const ideaHint = computed(() => (asked.value === 'all' && badIdea.value ? '再写具体一点，至少 8 个字：在哪里、和谁、要办成什么事。' : ''))

function fillIn() {
  asked.value = 'title'
  if (!badTitle.value) emit('blank', title.value.trim(), place.value)
}

// Only for the note below the buttons.
onMounted(() => generatesSample().then((value) => { sample.value = value }, () => {}))

async function draft() {
  asked.value = 'all'
  if (generating.value || badTitle.value || badIdea.value) return
  generating.value = true
  error.value = ''
  try {
    emit('drafted', await generateScenario(title.value.trim(), idea.value.trim(), place.value))
  } catch (failure) {
    error.value = failure instanceof Error ? failure.message : '起草失败，请重试'
  } finally {
    generating.value = false
  }
}
</script>

<style scoped>
.start { display: grid; grid-template-columns: minmax(260px, 0.8fr) 1.4fr; overflow: hidden }
.house { position: relative; isolation: isolate; display: flex; flex-direction: column; align-items: center; justify-content: center; gap: 6px; min-width: 0; padding: 24px; background: #bfd79a; border-right: 3px solid var(--ink) }
.house img { width: min(100%, 330px); aspect-ratio: 1; object-fit: contain }
.house .land { position: absolute; inset: 0; z-index: -1; width: 100%; height: 100%; object-fit: cover; object-position: 62% 50% }
.name { max-width: 100%; padding: 5px 20px 7px; overflow: hidden; font-size: 21px; font-weight: 900; text-overflow: ellipsis; white-space: nowrap; background: #fffaf0; border: 3px solid var(--ink); border-radius: 15px 13px 16px 12px; box-shadow: 0 4px 0 var(--ink) }
.steps { display: grid; gap: 22px; min-width: 0; padding: 24px 26px 26px }
.steps > label { display: grid; gap: 9px }
.steps > label > span, legend { display: flex; flex-wrap: wrap; align-items: center; gap: 4px 11px; padding: 0; font-size: 20px; font-weight: 900 }
.steps b { display: grid; place-items: center; width: 32px; height: 32px; font-size: 18px; background: var(--yellow); border: 2.5px solid var(--ink); border-radius: 11px 10px 12px 9px }
small { font-size: 16px; font-weight: 700; color: var(--soft) }
fieldset { min-width: 0; margin: 0; padding: 0; border: 0 }
.places { display: grid; grid-template-columns: repeat(8, minmax(0, 1fr)); gap: 9px; margin-top: 10px }
.places label { position: relative; display: block; aspect-ratio: 1; background: #f3ead1; border: 2.5px solid #c9b993; border-radius: 15px 13px 16px 12px; cursor: pointer; transition: transform 0.15s }
.places label:hover { border-color: var(--ink); transform: translateY(-2px) }
.places input { position: absolute; inset: 0; width: 100%; height: 100%; margin: 0; opacity: 0; cursor: inherit }
.places img { width: 100%; height: 100%; object-fit: contain }
.places label:has(:checked) { background: var(--yellow); border-color: var(--ink); box-shadow: 0 4px 0 var(--ink) }
.places label:has(:focus-visible) { outline: 3px solid var(--blue); outline-offset: 2px }
.steps .problem { margin: 0 }
.steps em { font-style: normal; font-weight: 700; color: #8f2b1e }
.steps label:has(em) :deep(:is(.el-input__wrapper, .el-textarea__inner)) { box-shadow: 0 0 0 2px #8f2b1e inset }
.wait { margin: 0; font-size: 17px; font-weight: 900 }
.go { display: flex; flex-wrap: wrap; align-items: center; gap: 12px }
.go svg { margin-right: 7px }
.go p { flex-basis: 100%; margin: 0; font-size: 16px; color: var(--soft) }

@media (prefers-reduced-motion: reduce) { .places label { transition: none } }
@media (max-width: 1000px) {
  .start { grid-template-columns: 1fr }
  .house { padding: 14px; border-right: 0; border-bottom: 3px solid var(--ink) }
  .house img { width: 170px }
}
@media (max-width: 560px) {
  .steps { gap: 18px; padding: 16px 14px 18px }
  .places { grid-template-columns: repeat(4, minmax(0, 1fr)) }
  .steps > label > span, legend { font-size: 18px }
  .go .el-button { flex: 1 }
}
</style>
