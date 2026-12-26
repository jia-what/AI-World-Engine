<template>
  <form @submit.prevent="save">
    <div class="sheet editor-top">
      <h1>{{ unit ? '编辑题目' : '新建题目' }}</h1>
      <el-button :disabled="saving" @click="emit('cancel')">取消</el-button>
      <el-button type="primary" native-type="submit" :loading="saving">保存题目</el-button>
      <p v-if="error" class="problem" role="alert">{{ error }}</p>
      <p v-else-if="unit?.tests" class="kept">有 {{ unit.tests }} 次测试用过这组题。保存后旧题会停用保留，改好的存为新题，以前的成绩不受影响。</p>
    </div>

    <section class="sheet basics">
      <fieldset :disabled="saving || !!unit">
        <legend>题型<small v-if="unit">不能改，需要别的题型请新建</small></legend>
        <label v-for="(info, key) in QUESTION_KINDS" :key="key"><input v-model="kind" type="radio" :value="key" /><span>{{ info.name }}</span></label>
      </fieldset>
      <LevelPicker v-model="level" class="levels" label="难度" :disabled="saving" />
      <p>{{ info.hint }}</p>
      <label v-if="info.body" class="text">
        <b>{{ info.body }}</b>
        <el-input v-model="body" type="textarea" :autosize="{ minRows: 4, maxRows: 14 }" maxlength="1000" show-word-limit :disabled="saving" :placeholder="EXAMPLES[kind]" lang="en" />
      </label>
    </section>

    <section v-for="(question, index) in shown" :key="index" class="sheet question">
      <label v-if="kind !== 'cloze'" class="ask"><b>题目</b><el-input v-model="question.prompt" size="large" maxlength="300" :disabled="saving" :placeholder="EXAMPLES[`${kind}-ask`]" lang="en" /></label>
      <h2 v-else>第 {{ index + 1 }} 空</h2>
      <fieldset class="options" :disabled="saving">
        <legend>选项<small>点前面的字母选正确答案{{ kind === 'cloze' || kind === 'use' ? '' : '，第四个可以不填' }}</small></legend>
        <div v-for="(letter, i) in 'ABCD'" :key="letter" class="option" :class="{ right: question.answer === i }">
          <label :title="`${letter} 是正确答案`"><input v-model="question.answer" type="radio" :value="i" :name="`answer-${index}`" :aria-label="`${letter} 是正确答案`" /><span>{{ letter }}</span></label>
          <el-input v-model="question.options[i]" size="large" maxlength="100" :aria-label="`选项 ${letter}`" lang="en" />
        </div>
      </fieldset>
      <label class="ask"><b>解析<small>学习者交卷后看到，用中文写为什么</small></b><el-input v-model="question.explanation" size="large" maxlength="300" :disabled="saving" /></label>
    </section>
  </form>
</template>

<script setup lang="ts">
import { computed, reactive, ref } from 'vue'
import { saveQuestion, type BankQuestion, type ManagedUnit, type QuestionKind } from '../../api/questions'
import { QUESTION_KINDS } from '../../world/questions'
import LevelPicker from './LevelPicker.vue'

/** Without a unit a new one is made. */
const props = defineProps<{ unit: ManagedUnit | null }>()
const emit = defineEmits<{ cancel: []; saved: [replaced: boolean] }>()

const EXAMPLES: Record<string, string> = {
  notice: 'The pool is closed on Monday for cleaning.',
  cloze: 'This [1] my friend Mia. She lives [2] a small town…',
  dialogue: 'W: Would you like tea or coffee?\nM: Just some water, please.',
  'use-ask': 'My sister ___ a nurse.',
  'notice-ask': 'When can you swim again?',
  'dialogue-ask': 'What does the man want?',
}

const kind = ref<QuestionKind>(props.unit?.kind ?? 'use')
const level = ref(props.unit?.level ?? 'A1')
const body = ref(props.unit?.body ?? '')
// Always five, so that nothing gets lost while trying out the kinds.
const questions = reactive<BankQuestion[]>(Array.from({ length: 5 }, (_, i) => {
  const from = props.unit?.questions[i]
  return {
    prompt: from?.prompt ?? '', options: Array.from({ length: 4 }, (_, n) => from?.options[n] ?? ''),
    answer: from?.answer ?? 0, explanation: from?.explanation ?? '',
  }
}))
const info = computed(() => QUESTION_KINDS[kind.value])
const shown = computed(() => questions.slice(0, info.value.questions))
const saving = ref(false)
const error = ref('')

async function save() {
  if (saving.value) return
  saving.value = true
  error.value = ''
  try {
    // The server checks everything and names what has to change.
    emit('saved', await saveQuestion(props.unit?.ref ?? null, {
      kind: kind.value, level: level.value, body: info.value.body ? body.value : null, questions: shown.value,
    }))
  } catch (failure) {
    error.value = failure instanceof Error ? failure.message : '题目保存失败'
  } finally {
    saving.value = false
  }
}
</script>

<style scoped>
form { max-width: 1040px; margin: 0 auto }
section { margin-bottom: 18px; padding: 16px 20px 20px }
h2 { margin: 0 0 10px; font-size: 21px; font-weight: 900 }
small { margin-left: 12px; font-size: 15px; font-weight: 700; color: var(--soft) }
.kept { width: 100%; margin: 0; padding: 8px 14px; font-size: 16px; color: #7a4d05; background: #fbe6ae; border-radius: 13px }
.basics { display: flex; flex-wrap: wrap; gap: 14px 40px }
.basics p { width: 100%; margin: 0; font-size: 16px; color: var(--soft) }
.text { display: grid; gap: 6px; width: 100% }
fieldset { display: flex; flex-wrap: wrap; gap: 7px; min-width: 0; margin: 0; padding: 0; border: 0 }
legend { margin-bottom: 6px; padding: 0; font-weight: 900 }
fieldset label { position: relative; cursor: pointer }
fieldset label input { position: absolute; inset: 0; width: 100%; height: 100%; margin: 0; opacity: 0; cursor: inherit }
fieldset label span { display: block; padding: 0 15px; font-size: 17px; font-weight: 900; line-height: 36px; background: #fffaf0; border: 2.5px solid #a8977d; border-radius: 13px 11px 14px 10px }
fieldset label:hover span { border-color: var(--ink) }
fieldset input:checked + span { background: var(--yellow); border-color: var(--ink); box-shadow: 0 3px 0 var(--ink) }
fieldset input:focus-visible + span { outline: 3px solid var(--blue); outline-offset: 2px }
.basics fieldset:disabled label { cursor: default }
.basics fieldset:disabled input:not(:checked) + span { opacity: 0.45 }
.question { display: grid; gap: 16px }
.question h2 { margin: 0 }
.ask { display: grid; gap: 6px }
.options { display: grid; grid-template-columns: 1fr 1fr; gap: 10px 18px }
.option { display: flex; align-items: center; gap: 9px }
.option label span { width: 42px; padding: 0; text-align: center }
.option.right label span { color: #fff7e2; background: #4d7a31; border-color: var(--ink) }

@media (max-width: 760px) {
  section { padding: 13px 14px 16px }
  legend small { display: block; margin: 0 }
  .options { grid-template-columns: 1fr }
}
</style>
