<template>
  <form @submit.prevent="save">
    <div class="sheet editor-top">
      <h1>{{ details ? `编辑情景：${details.draft.title}` : '新建情景' }}</h1>
      <el-button :disabled="saving" @click="emit('cancel')">取消</el-button>
      <el-button type="primary" native-type="submit" :loading="saving">{{ details ? '保存为新版本' : '保存草稿' }}</el-button>
      <p v-if="error" class="problem" role="alert">{{ error }}</p>
    </div>

    <div class="columns">
      <!-- The house as it will stand on the map -->
      <aside class="sheet house" :data-level="content.difficulty">
        <div class="ground"><img :src="picture(content.place ? `p-${placeKey(content.place)}` : 'p-plot')" alt="" /><span class="level">{{ content.difficulty }}</span></div>
        <strong>{{ content.title.trim() || '还没有名称' }}</strong>
        <label>
          <span>地图上的建筑</span>
          <el-select v-model="content.place" size="large" :disabled="saving" :empty-values="[undefined]" aria-label="地图上的建筑">
            <el-option v-if="!details" label="自动分配一种通用小屋" :value="null" />
            <el-option-group v-for="group in placeGroups" :key="group.label" :label="group.label">
              <el-option v-for="[key, place] in group.places" :key="key" :label="place.name" :value="key">
                <span class="choice"><img :src="picture(`p-${key}`)" alt="" loading="lazy" />{{ place.name }}</span>
              </el-option>
            </el-option-group>
          </el-select>
        </label>
        <label>
          <span>对话画面</span>
          <LivePicture class="room" :name="roomOf(content.place ?? '', content.room, details?.scenarioId)" />
          <el-select v-model="content.room" size="large" :disabled="saving" :empty-values="[undefined]" aria-label="对话画面">
            <el-option label="跟着建筑走" :value="null" />
            <el-option-group v-for="group in ROOMS" :key="group.label" :label="group.label">
              <el-option v-for="[key, name] in group.rooms" :key="key" :label="name" :value="key" style="height: 60px">
                <span class="choice view"><img :src="picture(`card-${key}`)" alt="" loading="lazy" />{{ name }}</span>
              </el-option>
            </el-option-group>
          </el-select>
          <small>对话时的背景，也是情景明信片的正面。</small>
        </label>
        <div>
          <LevelPicker v-model="content.difficulty" label="建议难度" :disabled="saving" />
          <p>只是推荐，学习者开始前可以自己选。</p>
        </div>
        <label>
          <span>这个情景多练什么</span>
          <el-select v-model="content.focus" size="large" :disabled="saving" :empty-values="[undefined]" aria-label="这个情景多练什么">
            <el-option label="不指定" :value="null" />
            <el-option v-for="[key, hint] in FOCUSES" :key="key" :label="`${SKILLS[key]}：${hint}`" :value="key" />
          </el-select>
          <small>学习者这一项偏弱时，会优先推荐这个情景。</small>
        </label>
      </aside>

      <div>
        <section v-for="group in groups" :key="group.name" class="sheet">
          <h2>{{ group.name }}<small>{{ group.note }}</small></h2>
          <div class="fields">
            <label v-for="field in group.fields" :key="field.key" :class="{ wide: field.multiline }">
              <span>{{ field.label }}</span>
              <el-input v-model="content[field.key]" :type="field.multiline ? 'textarea' : 'text'" size="large"
                :autosize="{ minRows: 1, maxRows: 9 }" :maxlength="field.max" :disabled="saving" />
            </label>
          </div>
        </section>

        <section class="sheet">
          <h2>任务<small>学习者按顺序完成，难度不同时任务不变</small></h2>
          <div v-for="(task, index) in tasks" :key="task.id" class="task">
            <b class="number">{{ index + 1 }}</b>
            <div class="fields">
              <label><span>任务名（中文）</span><el-input v-model="task.label" size="large" :maxlength="40" :disabled="saving" placeholder="例如：询问手续费" /></label>
              <label><span>英文例句（求助时给出）</span><el-input v-model="task.example" size="large" :maxlength="300" :disabled="saving" placeholder="例如：Is there a monthly fee?" /></label>
              <label class="wide"><span>怎样算完成（AI 按这句判断）</span><el-input v-model="task.description" size="large" :maxlength="300" :disabled="saving" placeholder="例如：学习者问到了手续费" /></label>
            </div>
            <div class="task-actions">
              <button type="button" :disabled="saving || !index" :aria-label="`第 ${index + 1} 个任务上移`" @click="move(index, -1)"><ToonIcon name="up" :size="18" :weight="3.5" /></button>
              <button type="button" :disabled="saving || index === tasks.length - 1" :aria-label="`第 ${index + 1} 个任务下移`" @click="move(index, 1)"><ToonIcon name="down" :size="18" :weight="3.5" /></button>
              <button type="button" class="out" :disabled="saving || tasks.length === 1" :aria-label="`移除第 ${index + 1} 个任务`" @click="tasks.splice(index, 1)"><ToonIcon name="close" :size="17" :weight="3.5" /></button>
              <el-checkbox v-model="task.optional" :disabled="saving">选做</el-checkbox>
            </div>
          </div>
          <el-button size="large" :disabled="saving || tasks.length >= MAX_TASKS" @click="tasks.push(toTask())">
            <ToonIcon name="plus" :size="19" />{{ tasks.length >= MAX_TASKS ? `任务最多 ${MAX_TASKS} 个` : '添加任务' }}
          </el-button>
        </section>

        <section class="sheet">
          <h2>开场白<small>AI 说的第一句英文，按学习者选的难度取一句</small></h2>
          <label v-for="band in BANDS" :key="band.key" class="line">
            <span class="band" :data-level="band.levels[0]">{{ band.name }}<small>{{ band.range }}</small></span>
            <el-input v-model="openings[band.key]" type="textarea" :autosize="{ minRows: 1, maxRows: 5 }" :maxlength="600" :disabled="saving"
              :placeholder="band === suggested ? '必填' : `不填就用“${suggested.name}”那一句`" :aria-label="`${band.name}的开场白`" />
          </label>
        </section>

        <section class="sheet">
          <h2>AI 的分寸<small>选填，中文就行</small></h2>
          <label>
            <span>可以聊什么，不能做什么</span>
            <el-input v-model="content.boundary" type="textarea" :autosize="{ minRows: 1, maxRows: 5 }" :maxlength="500" :disabled="saving"
              placeholder="例如：只聊开户和手续费，不推荐理财产品" />
          </label>
          <h3>小插曲<small>每次练习从中挑一个发生，B1 及以上才有</small></h3>
          <div v-for="(item, index) in surprises" :key="item.id" class="surprise">
            <el-input v-model="item.text" size="large" :maxlength="200" :disabled="saving" :aria-label="`第 ${index + 1} 个小插曲`" placeholder="例如：打印机坏了，要等十分钟" />
            <button type="button" class="out" :disabled="saving" :aria-label="`移除第 ${index + 1} 个小插曲`" @click="surprises.splice(index, 1)"><ToonIcon name="close" :size="17" :weight="3.5" /></button>
          </div>
          <el-button v-if="surprises.length < MAX_SURPRISES" size="large" :disabled="saving" @click="surprises.push({ id: nextId++, text: '' })">
            <ToonIcon name="plus" :size="19" />添加小插曲
          </el-button>
        </section>
      </div>
    </div>
  </form>
</template>

<script setup lang="ts">
import { computed, reactive, ref } from 'vue'
import { saveScenario, type ScenarioDetails, type ScenarioDraft, type ScenarioTask } from '../../api/management'
import LivePicture from '../../world/LivePicture.vue'
import { picture } from '../../world/pictures'
import { placeKey, PLACES, roomOf, ROOMS } from '../../world/places'
import { SKILLS } from '../../world/skills'
import ToonIcon from '../../world/ToonIcon.vue'
import { BANDS } from './bands'
import LevelPicker from './LevelPicker.vue'

/** `start`: name and building of a new scenario that is filled in by hand. */
const props = defineProps<{ details: ScenarioDetails | null; start?: { title: string; place: string | null } }>()
const emit = defineEmits<{ cancel: []; saved: [created: boolean] }>()

const MAX_TASKS = 6
const MAX_SURPRISES = 3
const base: ScenarioDraft = {
  versionId: null, title: '', summary: '', difficulty: 'A2', topic: '', background: '', learnerRole: '', aiRole: '',
  communicationGoal: '', openings: {}, boundary: '', surprises: [], tasks: [], place: null, focus: null, room: null,
}

const FOCUSES = [['grammar', '讲经过、说清楚'], ['words', '专门的词汇'], ['tone', '客气、有分寸']]
const placeGroups = [
  { label: '专用建筑', places: Object.entries(PLACES).filter(([, place]) => !place.common) },
  { label: '通用小屋', places: Object.entries(PLACES).filter(([, place]) => place.common) },
]
type TextField = 'title' | 'topic' | 'learnerRole' | 'aiRole' | 'summary' | 'background' | 'communicationGoal'
type Field = { key: TextField; label: string; max: number; multiline?: boolean }

const groups: { name: string; note: string; fields: Field[] }[] = [
  { name: '基本信息', note: '学习者挑情景时看到', fields: [
    { key: 'title', label: '情景名称', max: 128 },
    { key: 'topic', label: '主题（英文，一两个词）', max: 64 },
    { key: 'summary', label: '简介（英文）', max: 512, multiline: true },
  ] },
  { name: '谁和谁，在哪里', note: '用英文写，AI 照着演', fields: [
    { key: 'learnerRole', label: '学习者演谁', max: 128 },
    { key: 'aiRole', label: 'AI 演谁', max: 128 },
    { key: 'background', label: '背景', max: 4000, multiline: true },
    { key: 'communicationGoal', label: '学习者要达成什么', max: 512, multiline: true },
  ] },
]

let nextId = 0
const toTask = (task?: ScenarioTask) => ({
  id: nextId++, key: task?.key ?? null, label: task?.label ?? '', description: task?.description ?? '',
  example: task?.example ?? '', optional: task?.optional ?? false,
})
const { tasks: savedTasks, openings: savedOpenings, surprises: savedSurprises, ...fields } = props.details?.draft ?? { ...base, ...props.start }
const content = reactive(fields)
const tasks = ref(savedTasks.length ? savedTasks.map(toTask) : [toTask(), toTask(), toTask()])
const openings = reactive<Record<string, string>>({ basic: '', middle: '', high: '', ...savedOpenings })
const surprises = ref(savedSurprises.map((text) => ({ id: nextId++, text })))
const suggested = computed(() => BANDS.find((band) => band.levels.includes(content.difficulty)) ?? BANDS[0])
const saving = ref(false)
const error = ref('')

function move(index: number, step: -1 | 1) {
  const [task] = tasks.value.splice(index, 1)
  tasks.value.splice(index + step, 0, task)
}

/** Names the first field that still needs something. */
function missing() {
  for (const field of groups.flatMap((group) => group.fields)) if (!content[field.key].trim()) return `请填写“${field.label}”。`
  for (const [index, task] of tasks.value.entries()) {
    if (!task.label.trim()) return `请填写第 ${index + 1} 个任务要做什么。`
    if (!task.example.trim()) return `请填写第 ${index + 1} 个任务的英文例句。`
    if (!task.description.trim()) return `请写明第 ${index + 1} 个任务怎样算完成。`
  }
  if (tasks.value.every((task) => task.optional)) return '至少要有一个必做任务。'
  return openings[suggested.value.key].trim() ? '' : `建议难度是 ${content.difficulty}，请填写“${suggested.value.name}”的开场白。`
}

async function save() {
  if (saving.value) return
  error.value = missing()
  if (error.value) return
  saving.value = true
  try {
    const draft: ScenarioDraft = {
      ...content,
      openings: Object.fromEntries(Object.entries(openings).filter(([, line]) => line.trim())),
      surprises: surprises.value.map((item) => item.text.trim()).filter(Boolean),
      tasks: tasks.value.map(({ id, ...task }) => task),
    }
    for (const field of groups.flatMap((group) => group.fields)) draft[field.key] = content[field.key].trim()
    await saveScenario(props.details?.scenarioId ?? null, draft)
    emit('saved', props.details === null)
  } catch (failure) {
    error.value = failure instanceof Error ? failure.message : '情景保存失败'
  } finally {
    saving.value = false
  }
}
</script>

<style scoped>
.columns { display: grid; grid-template-columns: 300px minmax(0, 1fr); align-items: start; gap: 18px }
.house { position: sticky; top: 92px; display: grid; gap: 14px; padding-bottom: 20px; overflow: hidden }
.house > :not(.ground) { margin-inline: 18px }
.house :deep(fieldset) { gap: 5px }
.house :deep(fieldset span) { min-width: 46px }
.house p { margin: 9px 0 0; font-size: 15px; color: var(--soft) }
.ground { position: relative; display: grid; place-items: center; background: var(--level); border-bottom: 3px solid var(--ink) }
.ground img { width: 208px; height: 200px; object-fit: contain }
.ground .level { position: absolute; left: 12px; top: 12px; background: #fffaf0 }
strong { font-size: 21px; font-weight: 900; line-height: 1.35; overflow-wrap: anywhere }
section { margin-bottom: 18px; padding: 16px 20px 20px }
h2, h3 { display: flex; flex-wrap: wrap; align-items: baseline; gap: 2px 14px; margin: 0 0 12px; font-size: 21px; font-weight: 900 }
h3 { margin: 20px 0 8px; font-size: 18px }
small { font-size: 16px; font-weight: 700; color: var(--soft) }
.fields { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 14px 18px }
label { display: grid; align-content: start; gap: 6px }
label > span { font-weight: 900 }
.wide { grid-column: 1 / -1 }
.choice { display: flex; align-items: center; gap: 10px }
.choice img { width: 32px; height: 32px; object-fit: cover }
.view { height: 58px }
.view img { width: 78px; height: 52px; border: 2px solid var(--ink); border-radius: 6px }
.house .room { width: 100%; aspect-ratio: 1.6; object-fit: cover; border: 3px solid var(--ink); border-radius: 14px 12px 15px 11px }
.el-button svg { margin-right: 7px }
/* The fields grow with their text, so they need neither a handle nor a scrollbar. */
section :deep(.el-textarea__inner) { resize: none; scrollbar-width: none }

.task { display: flex; gap: 14px; margin-bottom: 14px; padding: 14px 16px 16px; background: #f8efd8; border: 2.5px solid #cdbb90; border-radius: 18px 15px 19px 14px }
.task .fields { flex: 1; min-width: 0; grid-template-columns: 1fr 1.6fr; gap: 10px 16px }
.task .fields span { font-size: 15px; color: var(--soft) }
.number { flex: none; display: grid; place-items: center; width: 36px; height: 36px; font-size: 19px; background: var(--yellow); border: 2.5px solid var(--ink); border-radius: 12px 11px 13px 10px }
.task-actions { flex: none; display: grid; grid-template-columns: repeat(3, 38px); align-content: start; gap: 7px }
.task-actions .el-checkbox { grid-column: 1 / -1; display: flex; justify-self: end; margin: 0; font-weight: 900 }
.task-actions :deep(.el-checkbox__label) { font-size: 16px }
button.out, .task-actions button { display: grid; place-items: center; width: 38px; height: 36px; background: #fffaf0; border: 2.5px solid var(--ink); border-radius: 11px 10px 12px 9px }
.task-actions button:hover:not(:disabled) { background: var(--yellow) }
button.out { flex: none; color: #fff7e2; background: var(--red) }
.task-actions .out:hover:not(:disabled), button.out:hover:not(:disabled) { background: #a03325 }
button:disabled { opacity: 0.35 }

.line { grid-template-columns: 130px minmax(0, 1fr); align-items: center; gap: 14px }
.line + .line { margin-top: 12px }
.band { display: grid; padding: 5px 0 6px; line-height: 1.25; text-align: center; background: var(--level); border: 2.5px solid var(--ink); border-radius: 14px 12px 15px 11px }
.band small { font-size: 14px; color: var(--ink) }
.surprise { display: flex; align-items: center; gap: 10px; margin-bottom: 10px }

@media (max-width: 1000px) {
  .columns { grid-template-columns: 1fr }
  .house { position: static }
  .ground img { width: 150px; height: 144px }
}
@media (max-width: 760px) {
  .fields { grid-template-columns: 1fr }
  section { padding: 13px 14px 16px }
  .task { flex-wrap: wrap; padding: 12px }
  .task .fields { order: 3; flex-basis: 100%; grid-template-columns: 1fr }
  .task-actions { flex: 1; display: flex; align-items: center; justify-content: flex-end }
  .task-actions .el-checkbox { order: -1; margin-right: auto }
  .line { grid-template-columns: 1fr; gap: 7px }
  .band { display: flex; align-items: baseline; justify-content: center; gap: 9px; justify-self: start; padding: 2px 14px 3px }
}
</style>
