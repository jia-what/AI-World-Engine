<template>
  <section v-loading="loading">
    <div class="toolbar">
      <strong>学习路线</strong>
      <el-button type="primary" @click="edit()">新建路线</el-button>
    </div>
    <p class="hint">只有所有关卡的情景均已上架，学习者才能看到已发布的路线。</p>
    <el-alert v-if="error" :title="error" type="error" :closable="false">
      <el-button link @click="load">重新加载</el-button>
    </el-alert>
    <el-empty v-else-if="!paths.length && !loading" description="还没有路线" />
    <article v-for="path in paths" :key="path.id">
      <div>
        <strong>{{ path.difficulty }} · {{ path.title }}</strong>
        <el-tag :type="!path.published ? 'info' : available(path) ? 'success' : 'warning'">
          {{ !path.published ? '未发布' : available(path) ? '已发布' : '情景下架，已隐藏' }}
        </el-tag>
        <p>{{ path.steps.map(step => step.title).join(' → ') }}</p>
      </div>
      <el-button @click="edit(path)">编辑</el-button>
    </article>
    <el-dialog v-model="open" :title="id ? '编辑路线' : '新建路线'" width="min(530px,94vw)">
      <el-form label-position="top" @submit.prevent="save">
        <el-form-item label="路线名称"><el-input v-model="draft.title" maxlength="60" /></el-form-item>
        <el-form-item label="建议等级">
          <el-radio-group v-model="draft.difficulty">
            <el-radio-button v-for="level in levels" :key="level" :value="level">{{ level }}</el-radio-button>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="添加情景（每条路线最多 30 关）">
          <el-select :model-value="null" placeholder="选择已上架的情景" filterable :disabled="draft.scenarioIds.length >= 30"
            @change="addScenario">
            <el-option v-for="s in options" :key="s.scenarioId" :value="s.scenarioId"
              :label="s.difficulty + ' · ' + s.title" :disabled="draft.scenarioIds.includes(s.scenarioId)" />
          </el-select>
        </el-form-item>
        <div v-for="(sid, i) in draft.scenarioIds" :key="sid" class="line">
          <span>{{ i+1 }}. {{ names.get(sid) }}{{ published.has(sid) ? '' : '（已下架）' }}</span>
          <el-button link :disabled="!i" @click="swap(i, i-1)">上移</el-button>
          <el-button link :disabled="i === draft.scenarioIds.length-1" @click="swap(i, i+1)">下移</el-button>
          <el-button link type="danger" @click="draft.scenarioIds.splice(i, 1)">移除</el-button>
        </div>
        <el-switch v-model="draft.published" active-text="发布给学习者" />
      </el-form>
      <template #footer>
        <el-button @click="open=false">取消</el-button>
        <el-button type="primary" :loading="saving" :disabled="!draft.title.trim() || !draft.scenarioIds.length" @click="save">保存</el-button>
      </template>
    </el-dialog>
  </section>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { listScenarios, type ScenarioItem } from '../../api/learning'
import { studyPaths, savePath, type PathDraft, type StudyPath } from '../../api/study'

const levels = ['A1','A2','B1','B2','C1','C2']
const empty = (): PathDraft => ({ title: '', difficulty: 'A2', scenarioIds: [], published: false, revision: 0 })
const draft = ref<PathDraft>(empty())
const id = ref('')
const open = ref(false)
const paths = ref<StudyPath[]>([])
const options = ref<ScenarioItem[]>([])
const published = computed(() => new Set(options.value.map(o => o.scenarioId)))
const available = (p: StudyPath) => p.steps.every(s => published.value.has(s.scenarioId))
const names = computed(() => new Map([
  ...paths.value.flatMap(p => p.steps), ...options.value,
].map(s => [s.scenarioId, s.title])))
const error = ref('')
const loading = ref(false)
const saving = ref(false)

async function load() {
  loading.value = true
  error.value = ''
  try {
    const [list, scenarios] = await Promise.all([studyPaths(true), listScenarios()])
    paths.value = list
    options.value = scenarios.data.items
  } catch (e) {
    error.value = e instanceof Error ? e.message : '加载失败'
  } finally {
    loading.value = false
  }
}

function edit(path?: StudyPath) {
  id.value = path?.id ?? ''
  draft.value = path ? {
    title: path.title, difficulty: path.difficulty, revision: path.revision, published: path.published,
    scenarioIds: path.steps.map(s => s.scenarioId),
  } : empty()
  open.value = true
}

function addScenario(value: number) {
  if (value && !draft.value.scenarioIds.includes(value)) draft.value.scenarioIds.push(value)
}

function swap(a: number, b: number) {
  const ids = draft.value.scenarioIds
  ;[ids[a], ids[b]] = [ids[b], ids[a]]
}

async function save() {
  if (saving.value || !draft.value.title.trim() || !draft.value.scenarioIds.length) return
  saving.value = true
  try {
    await savePath(id.value, draft.value)
    open.value = false
    ElMessage.success('路线已保存')
    await load()
  } catch (e) {
    ElMessage.error(e instanceof Error ? e.message : '保存失败')
  } finally {
    saving.value = false
  }
}
onMounted(load)
</script>

<style scoped>
.toolbar,article,.line { display:flex; align-items:center; justify-content:space-between; gap:10px }
article { padding:18px 0; border-top:1px solid #e1e7ef; overflow-wrap:anywhere }
p { font-size:14px; line-height:1.6; color:#536983; margin:8px 0 0 }
.hint { margin:12px 0 20px }
.el-tag { margin-left:10px }
.line { margin:12px 0 }
.line span { flex:1; overflow-wrap:anywhere }
.line .el-button { margin:0 }
</style>
