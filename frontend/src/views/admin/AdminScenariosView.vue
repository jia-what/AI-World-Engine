<template>
  <ScenarioEditor v-if="editing" :details="selected" @cancel="editing = false" @saved="afterSave" />
  <PrepEditor v-else-if="material" :material="material" @cancel="material = null" @saved="afterPrepSave" />
  <section v-else aria-labelledby="scenarios-title">
    <div class="toolbar">
      <h2 id="scenarios-title">情景管理</h2>
      <el-button type="primary" :disabled="busy" @click="create">新建情景</el-button>
    </div>
    <div v-if="error" class="error" role="alert">
      {{ error }}
      <el-button text type="primary" @click="load(page)">重新加载</el-button>
    </div>
    <el-table v-loading="loading" :data="items" row-key="scenarioId" empty-text="暂无情景">
      <el-table-column label="情景名称" prop="title" min-width="150" />
      <el-table-column label="主题" prop="topic" min-width="85" />
      <el-table-column label="难度" prop="difficulty" width="65" />
      <el-table-column label="版本" prop="versionNumber" width="70" />
      <el-table-column label="状态" width="90">
        <template #default="{ row }">
          <el-tag :type="row.publishStatus === 'published' ? 'success' : 'info'">
            {{ statusLabels[row.publishStatus] || row.publishStatus }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="172" fixed="right">
        <template #default="{ row }">
          <el-button link type="primary" :disabled="busy" @click="edit(row.scenarioId)">编辑</el-button>
          <el-button link type="primary" :disabled="busy || !row.versionId" @click="editPrep(row.scenarioId)">预习</el-button>
          <el-button v-if="row.publishStatus === 'published'" link type="warning" :disabled="busy"
            @click="setStatus(row.scenarioId, 'archived')">下架</el-button>
          <el-button v-else link type="primary" :disabled="busy"
            @click="setStatus(row.scenarioId, 'published')">{{ row.publishStatus === 'archived' ? '重新发布' : '发布' }}</el-button>
        </template>
      </el-table-column>
    </el-table>
    <nav v-if="page > 1 || hasMore" class="pagination" aria-label="情景分页">
      <el-button :disabled="page === 1 || busy" @click="load(page - 1)">上一页</el-button>
      <span>第 {{ page }} 页</span>
      <el-button :disabled="!hasMore || busy" @click="load(page + 1)">下一页</el-button>
    </nav>
  </section>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import {
  changeScenarioStatus, getAdminScenario, listAdminScenarios, type ScenarioDetails, type ScenarioSummary,
} from '../../api/management'
import { getPrepMaterial, type PrepMaterial } from '../../api/prep'
import PrepEditor from './PrepEditor.vue'
import ScenarioEditor from './ScenarioEditor.vue'

const statusLabels: Record<string, string> = { draft: '草稿', published: '已发布', archived: '已下架' }
const items = ref<ScenarioSummary[]>([])
const selected = ref<ScenarioDetails | null>(null)
const editing = ref(false)
const material = ref<PrepMaterial | null>(null)
const page = ref(1)
const hasMore = ref(false)
const loading = ref(false)
const updating = ref(false)
const error = ref('')
const busy = computed(() => loading.value || updating.value)

onMounted(() => load(1))

async function load(target: number) {
  if (loading.value) return
  loading.value = true
  error.value = ''
  try {
    const result = await listAdminScenarios(target)
    items.value = result.items
    hasMore.value = result.hasMore
    page.value = target
  } catch (failure) {
    error.value = message(failure, '情景列表加载失败')
  } finally {
    loading.value = false
  }
}

function create() {
  selected.value = null
  editing.value = true
}

async function edit(id: number) {
  updating.value = true
  error.value = ''
  try {
    selected.value = await getAdminScenario(id)
    editing.value = true
  } catch (failure) {
    error.value = message(failure, '情景加载失败')
  } finally {
    updating.value = false
  }
}

async function editPrep(id: number) {
  updating.value = true
  error.value = ''
  try {
    material.value = await getPrepMaterial(id)
  } catch (failure) {
    error.value = message(failure, '预习素材加载失败')
  } finally {
    updating.value = false
  }
}

function afterPrepSave() {
  material.value = null
  ElMessage.success('预习素材已保存')
}

async function setStatus(id: number, status: 'published' | 'archived') {
  updating.value = true
  error.value = ''
  try {
    await changeScenarioStatus(id, status)
    ElMessage.success(status === 'published' ? '情景已发布' : '情景已下架')
    await load(page.value)
  } catch (failure) {
    error.value = message(failure, '状态更新失败')
  } finally {
    updating.value = false
  }
}

async function afterSave(created: boolean) {
  editing.value = false
  ElMessage.success(created ? '草稿已保存' : '新版本已保存')
  await load(created ? 1 : page.value)
}

function message(failure: unknown, fallback: string) {
  return failure instanceof Error ? failure.message : fallback
}
</script>

<style scoped>
h2 { color: #17365d; font-size: 18px; margin: 0; }
.toolbar, .pagination { display: flex; align-items: center; gap: 12px; }
.toolbar { justify-content: space-between; margin-bottom: 12px; }
.pagination { justify-content: center; margin-top: 16px; }
.error { color: #a82020; }
</style>
