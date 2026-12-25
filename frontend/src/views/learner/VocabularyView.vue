<template>
  <section class="page-card">
    <header>
      <div>
        <h1 class="page-title">生词本</h1>
        <p class="page-desc">添加的单词和短语会自动进入今日复习。</p>
      </div>
      <el-button type="primary" @click="open()">添加生词</el-button>
    </header>

    <form class="search" role="search" @submit.prevent="load(1)">
      <el-input v-model="keyword" placeholder="搜索单词或释义" aria-label="搜索单词或释义" clearable @clear="load(1)" />
      <el-button native-type="submit">搜索</el-button>
    </form>

    <el-result v-if="error" icon="warning" title="生词本加载失败" :sub-title="error">
      <template #extra><el-button @click="load(page)">重新加载</el-button></template>
    </el-result>
    <template v-else>
      <el-empty v-if="!loading && !words.length" :description="searched ? '没有找到匹配的生词' : '还没有生词'" />
      <ul v-loading="loading">
        <li v-for="item in words" :key="item.id">
          <div class="word">
            <strong lang="en">{{ item.word }}</strong>
            <SpeakButton :text="item.word" />
            <span>{{ item.meaning }}</span>
            <p v-if="item.example" lang="en">{{ item.example }}</p>
            <small>{{ schedule(item) }}</small>
          </div>
          <div class="row-actions">
            <el-button text type="primary" @click="open(item)">编辑</el-button>
            <el-button text type="danger" @click="remove(item)">删除</el-button>
          </div>
        </li>
      </ul>
      <div v-if="page > 1 || hasMore" class="pager">
        <el-button :disabled="page === 1 || loading" @click="load(page - 1)">上一页</el-button>
        <span>第 {{ page }} 页</span>
        <el-button :disabled="!hasMore || loading" @click="load(page + 1)">下一页</el-button>
      </div>
    </template>

    <el-dialog v-model="dialog" :title="editingId === null ? '添加生词' : '编辑生词'" width="min(460px, 92vw)">
      <el-form ref="form" :model="draft" :rules="rules" label-position="top" @submit.prevent="save">
        <el-form-item label="单词或短语" prop="word">
          <el-input v-model="draft.word" :maxlength="64" placeholder="reservation" />
        </el-form-item>
        <el-form-item label="释义" prop="meaning">
          <el-input v-model="draft.meaning" :maxlength="200" placeholder="预订" />
        </el-form-item>
        <el-form-item label="例句（选填）" prop="example">
          <el-input v-model="draft.example" type="textarea" :rows="2" :maxlength="500"
            placeholder="I have a reservation." />
        </el-form-item>
        <div class="dialog-actions">
          <el-button :disabled="saving" @click="dialog = false">取消</el-button>
          <el-button type="primary" native-type="submit" :loading="saving">保存</el-button>
        </div>
      </el-form>
    </el-dialog>
  </section>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox, type FormInstance, type FormRules } from 'element-plus'
import { deleteWord, listWords, saveWord, type Word, type WordDraft } from '../../api/vocabulary'
import SpeakButton from '../../components/SpeakButton.vue'

const words = ref<Word[]>([])
const keyword = ref('')
const searched = ref(false)
const page = ref(1)
const hasMore = ref(false)
const loading = ref(true)
const error = ref('')
const dialog = ref(false)
const saving = ref(false)
const editingId = ref<number | null>(null)
const form = ref<FormInstance>()
const draft = reactive<WordDraft>({ word: '', meaning: '', example: '' })
const rules: FormRules = {
  word: [
    { required: true, whitespace: true, message: '请填写单词', trigger: 'blur' },
    { pattern: /^\s*[A-Za-z][A-Za-z'’\- ]*$/, message: '只能包含英文字母、空格、连字符和撇号', trigger: 'blur' },
  ],
  meaning: [{ required: true, whitespace: true, message: '请填写释义', trigger: 'blur' }],
}
let latest = 0

async function load(target: number) {
  const request = ++latest
  loading.value = true
  error.value = ''
  try {
    const text = keyword.value.trim()
    const data = await listWords(text, target)
    if (request !== latest) return
    words.value = data.items
    hasMore.value = data.hasMore
    page.value = target
    searched.value = Boolean(text)
  } catch (e) {
    if (request === latest) error.value = e instanceof Error ? e.message : '请稍后重试'
  } finally {
    if (request === latest) loading.value = false
  }
}

function schedule(item: Word) {
  if (!item.dueDate) return ''
  const today = new Date().toLocaleDateString('sv-SE', { timeZone: 'Asia/Shanghai' })
  const next = item.dueDate <= today ? '今天待复习' : `下次复习 ${item.dueDate}`
  return item.reviewCount ? `已复习 ${item.reviewCount} 次 · ${next}` : next
}

function open(item?: Word) {
  editingId.value = item?.id ?? null
  Object.assign(draft, { word: item?.word ?? '', meaning: item?.meaning ?? '', example: item?.example ?? '' })
  form.value?.clearValidate()
  dialog.value = true
}

async function save() {
  if (saving.value || !(await form.value?.validate().catch(() => false))) return
  saving.value = true
  try {
    await saveWord(editingId.value, { ...draft })
    dialog.value = false
    ElMessage.success(editingId.value === null ? '已添加，今天就可以复习' : '已保存')
    await load(editingId.value === null ? 1 : page.value)
  } catch (e) {
    ElMessage.error(e instanceof Error ? e.message : '保存失败，请重试')
  } finally {
    saving.value = false
  }
}

async function remove(item: Word) {
  const confirmed = await ElMessageBox.confirm(
    `删除「${item.word}」后，它的复习计划也会一起删除。`, '删除生词？',
    { type: 'warning', confirmButtonText: '删除', cancelButtonText: '取消' },
  ).then(() => true, () => false)
  if (!confirmed) return
  try {
    await deleteWord(item.id)
  } catch (e) {
    ElMessage.error(e instanceof Error ? e.message : '删除失败，请重试')
  }
  await load(words.value.length === 1 && page.value > 1 ? page.value - 1 : page.value)
}

onMounted(() => load(1))
</script>

<style scoped>
header { display: flex; justify-content: space-between; align-items: flex-start; gap: 12px }
.search { display: flex; gap: 8px; max-width: 380px; margin-bottom: 12px }
ul { list-style: none; margin: 0; padding: 0; min-height: 60px }
li { display: flex; justify-content: space-between; align-items: flex-start; gap: 16px; padding: 14px 0;
  border-bottom: 1px solid #e2e8f0 }
.word { min-width: 0; overflow-wrap: anywhere }
.word strong { margin-right: 12px; font-size: 17px; color: #17365d }
.word p { margin: 6px 0 0; color: #475569 }
.word small { display: block; margin-top: 6px; color: #52667e }
.row-actions { flex-shrink: 0 }
.row-actions .el-button { margin-left: 0 }
.pager { display: flex; justify-content: center; align-items: center; gap: 14px; margin-top: 18px; font-size: 14px }
.dialog-actions { display: flex; justify-content: flex-end }
</style>
