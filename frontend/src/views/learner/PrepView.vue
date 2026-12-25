<template>
  <section class="page-card">
    <el-button text type="primary" @click="router.push(pathId ? '/study' : `/scenarios/${scenarioId}`)">
      ← {{ pathId ? '返回学习路线' : '返回情景' }}
    </el-button>
    <el-skeleton v-if="loading" :rows="6" animated />
    <el-result v-else-if="error || !prep" icon="warning" title="预习内容加载失败" :sub-title="error">
      <template #extra><el-button @click="load">重新加载</el-button></template>
    </el-result>
    <template v-else>
      <h1 class="page-title">预习：{{ prep.title }}</h1>
      <p class="page-desc">沟通目标：{{ prep.goal }}</p>
      <el-empty v-if="!prep.items.length" description="这个情景还没有预习内容，可以直接开始练习" />

      <section v-if="words.length">
        <h2>关键词汇</h2>
        <ul>
          <li v-for="item in words" :key="item.content" class="word">
            <div>
              <strong lang="en">{{ item.content }}</strong>
              <SpeakButton :text="item.content" />
              <span>{{ item.meaning }}</span>
              <p v-if="item.note" lang="en">{{ item.note }}</p>
            </div>
            <el-button size="small" :disabled="item.saved" :loading="savingWord === item.content"
              :aria-label="item.saved ? `${item.content} 已在生词本` : `把 ${item.content} 加入生词本`" @click="addWord(item)">
              {{ item.saved ? '已在生词本' : '加入生词本' }}
            </el-button>
          </li>
        </ul>
      </section>

      <section v-if="sentences.length">
        <h2>常用句型</h2>
        <ul>
          <li v-for="(item, index) in sentences" :key="index">
            <strong lang="en">{{ item.content }}</strong>
            <SpeakButton :text="item.content" />
            <p>{{ item.meaning }}</p>
            <small v-if="item.note">{{ item.note }}</small>
          </li>
        </ul>
      </section>

      <section v-if="cultures.length">
        <h2>文化提示</h2>
        <ul>
          <li v-for="(item, index) in cultures" :key="index">
            <strong>{{ item.content }}</strong>
            <p>{{ item.note }}</p>
          </li>
        </ul>
      </section>

      <div class="start">
        <el-button type="primary" size="large" :loading="starting" @click="start">
          {{ prep.items.length ? '预习好了，开始练习' : '开始练习' }}
        </el-button>
      </div>
    </template>
  </section>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { createInstance } from '../../api/learning'
import { getPrep, type PrepKind, type ScenarioPrep } from '../../api/prep'
import { enterStep } from '../../api/study'
import { saveWord } from '../../api/vocabulary'
import SpeakButton from '../../components/SpeakButton.vue'

const route = useRoute()
const router = useRouter()
const scenarioId = Number(route.params.scenarioId)
// Coming from a study path, practice starts through that path so its unlock rules apply.
const pathId = typeof route.query.path === 'string' ? route.query.path : ''
const prep = ref<ScenarioPrep | null>(null)
const loading = ref(true)
const error = ref('')
const starting = ref(false)
const savingWord = ref('')

const itemsOf = (kind: PrepKind) => computed(() => prep.value?.items.filter((item) => item.kind === kind) ?? [])
const words = itemsOf('word')
const sentences = itemsOf('sentence')
const cultures = itemsOf('culture')

async function load() {
  loading.value = true
  error.value = ''
  try {
    prep.value = await getPrep(scenarioId)
  } catch (e) {
    error.value = e instanceof Error ? e.message : '请稍后重试'
  } finally {
    loading.value = false
  }
}

async function addWord(item: ScenarioPrep['items'][number]) {
  if (savingWord.value) return
  savingWord.value = item.content
  try {
    await saveWord(null, { word: item.content, meaning: item.meaning ?? '', example: item.note ?? '' })
    item.saved = true
    ElMessage.success('已加入生词本，今天就可以复习')
  } catch (e) {
    // It was added in another tab, which is what the learner wanted.
    if ((e as { code?: string }).code === 'WORD_ALREADY_SAVED') item.saved = true
    else ElMessage.error(e instanceof Error ? e.message : '添加失败，请重试')
  } finally {
    savingWord.value = ''
  }
}

async function start() {
  if (starting.value) return
  starting.value = true
  try {
    const id = pathId ? await enterStep(pathId, scenarioId) : (await createInstance(scenarioId)).data.instanceId
    await router.push(`/instances/${id}`)
  } catch (e) {
    ElMessage.error(e instanceof Error ? e.message : '开始练习失败，请重试')
  } finally {
    starting.value = false
  }
}

onMounted(load)
</script>

<style scoped>
h2 { margin: 26px 0 4px; color: #17365d; font-size: 18px }
ul { list-style: none; margin: 0; padding: 0 }
li { padding: 12px 0; border-bottom: 1px solid #e2e8f0; overflow-wrap: anywhere }
.word { display: flex; justify-content: space-between; align-items: flex-start; gap: 16px }
.word > div { min-width: 0 }
.word strong { margin-right: 12px }
strong { color: #17365d; font-size: 16px }
p { margin: 6px 0 0; color: #475569; line-height: 1.6 }
.page-desc { margin: 0 }
small { display: block; margin-top: 4px; color: #52667e }
.start { margin-top: 26px }
</style>
