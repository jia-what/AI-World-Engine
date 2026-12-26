<template>
  <section>
    <div class="sheet editor-top">
      <h1>{{ details.draft.title }}</h1>
      <el-button @click="emit('close')">返回</el-button>
      <el-button v-if="details.publishStatus === 'published'" type="danger" plain :disabled="busy" @click="emit('down')">下架</el-button>
      <el-button v-else type="success" :disabled="busy" @click="emit('up')">恢复</el-button>
      <p v-if="error" class="problem" role="alert">{{ error }}</p>
    </div>
    <div class="columns">
      <aside class="sheet about">
        <LivePicture class="room" :name="roomOf(details.draft.place ?? '', details.draft.room, details.scenarioId)" />
        <div>
          <h2>{{ details.owner }} 写的是</h2>
          <blockquote>{{ details.idea }}</blockquote>
          <p>只有 {{ details.owner }} 自己能练。下架后 TA 还看得到名称，但不能再练，恢复后照常。内容不能替 TA 改。</p>
        </div>
      </aside>
      <div class="sheet text">
        <h2>AI 写出来的对话</h2>
        <dl>
          <div v-for="[name, value] in lines" :key="name"><dt>{{ name }}</dt><dd>{{ value }}</dd></div>
        </dl>
        <h2>任务</h2>
        <ol><li v-for="task in details.draft.tasks" :key="task.key ?? task.label"><b>{{ task.label }}</b><span>{{ task.example }}</span></li></ol>
      </div>
    </div>
  </section>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import type { ScenarioDetails } from '../../api/management'
import LivePicture from '../../world/LivePicture.vue'
import { roomOf } from '../../world/places'

/** What a learner has written for themselves: to be read, and taken down if need be. */
const props = defineProps<{ details: ScenarioDetails; busy: boolean; error: string }>()
const emit = defineEmits<{ close: []; down: []; up: [] }>()
const lines = computed(() => {
  const { draft } = props.details
  return [['简介', draft.summary], ['背景', draft.background], ['学习者演谁', draft.learnerRole], ['AI 演谁', draft.aiRole],
    ['要达成什么', draft.communicationGoal], ['开场白', Object.values(draft.openings).join(' / ')], ['对话边界', draft.boundary],
    ['小意外', draft.surprises.join(' / ')]].filter(([, value]) => value)
})
</script>

<style scoped>
.columns { display: grid; grid-template-columns: minmax(280px, 1fr) 2fr; align-items: start; gap: 18px }
.about { overflow: hidden }
.about .room { display: block; width: 100%; aspect-ratio: 1.6; object-fit: cover; border-bottom: 3px solid var(--ink) }
.about div { padding: 16px 20px 20px }
h2 { margin: 0 0 10px; font-size: 20px; font-weight: 900 }
blockquote { margin: 0; padding: 10px 16px; font-size: 18px; font-weight: 700; line-height: 1.5; background: #f8efd8; border-left: 5px solid var(--yellow); border-radius: 4px 12px 12px 4px; overflow-wrap: anywhere }
p { margin: 14px 0 0; font-size: 16px; line-height: 1.6; color: var(--soft) }
.text { padding: 18px 24px 22px }
dl { display: grid; margin: 0 0 22px }
dl div { display: grid; grid-template-columns: 104px 1fr; gap: 14px; padding: 9px 0; border-bottom: 2px dashed #d9c79c }
dt { font-size: 16px; font-weight: 900; color: var(--soft) }
dd { margin: 0; font-size: 17px; line-height: 1.5; overflow-wrap: anywhere }
ol { display: grid; gap: 9px; margin: 0; padding-left: 26px; font-size: 17px }
li b { margin-right: 12px; font-weight: 900 }
li span { color: var(--soft) }
@media (max-width: 900px) { .columns { grid-template-columns: 1fr } }
@media (max-width: 760px) { .text { padding: 14px 16px 18px } dl div { grid-template-columns: 1fr; gap: 0 } }
</style>
