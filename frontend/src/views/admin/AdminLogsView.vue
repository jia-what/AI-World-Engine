<template>
  <section>
    <AdminHead title="操作日志" note="管理员改过什么，都记在这里，只能看不能改。" scene="room-platform" :focus="48" />
    <FilterBar v-model:filter="filter" v-model:keyword="keyword" :options="FILTERS" :counts="data?.counts ?? null" placeholder="搜索管理员或对象" />
    <div v-if="error" class="problem" role="alert">{{ error }}<el-button @click="load()">重新加载</el-button></div>

    <div v-if="data && !data.items.length" class="sheet nothing">
      <p>{{ keyword.trim() || filter !== 'all' ? '没有符合条件的记录' : '还没有记录。从现在起，后台的每次改动都会记下来。' }}</p>
      <el-button v-if="keyword || filter !== 'all'" @click="keyword = ''; filter = 'all'">查看全部记录</el-button>
    </div>
    <div v-else-if="data" :class="{ 'is-loading': loading }">
      <section v-for="day in days" :key="day.date" class="day">
        <h2>{{ day.name }}</h2>
        <ol class="sheet">
          <li v-for="entry in day.entries" :key="entry.id">
            <time :datetime="entry.createdAt">{{ entry.createdAt.slice(11, 16) }}</time>
            <span class="what" :class="tone(entry.action)">{{ ACTIONS[entry.action] ?? entry.action }}</span>
            <span class="target"><b>{{ entry.target }}</b><small v-if="entry.detail">{{ entry.detail }}</small></span>
            <span class="who">{{ entry.username }}</span>
          </li>
        </ol>
      </section>
    </div>
    <PageNumbers class="pages" :page="page" :pages="pages" :busy="loading" @go="load" />
  </section>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { listAdminLogs, type AdminLog, type AdminLogGroup } from '../../api/management'
import PageNumbers from '../../components/PageNumbers.vue'
import AdminHead from './AdminHead.vue'
import FilterBar from './FilterBar.vue'
import { useList } from './useList'

const FILTERS = [['all', '全部'], ['scenario', '情景'], ['map', '地图'], ['question', '题库'], ['notice', '公告'], ['user', '用户'], ['settings', '设置']] as const
const ACTIONS: Record<string, string> = {
  'scenario.create': '新建情景', 'scenario.edit': '编辑情景', 'scenario.publish': '发布情景', 'scenario.archive': '下架情景',
  'scenario.delete': '删除草稿', 'scenario.prep': '改预习素材', 'map.save': '调整地图',
  'question.create': '新建题目', 'question.edit': '编辑题目', 'question.stop': '停用题目', 'question.use': '启用题目',
  'question.delete': '删除题目', 'question.import': '导入题目', 'question.export': '导出题库',
  'notice.create': '写公告', 'notice.edit': '编辑公告', 'notice.delete': '删除公告',
  'user.disable': '停用账号', 'user.enable': '启用账号', 'user.export': '导出名单', 'settings.edit': '修改设置',
}
const { data, page, pages, filter, keyword, loading, error, load } = useList<AdminLog, AdminLogGroup>(listAdminLogs)

/** Red for what takes something away, green for what brings something in */
const tone = (action: string) => (/delete|disable|stop|archive/.test(action) ? 'out' : /create|publish|enable|use|import/.test(action) ? 'in' : '')

const days = computed(() => {
  const today = new Date().toLocaleDateString('sv')
  const yesterday = new Date(Date.now() - 86_400_000).toLocaleDateString('sv')
  const result: { date: string; name: string; entries: AdminLog[] }[] = []
  for (const entry of data.value?.items ?? []) {
    const date = entry.createdAt.slice(0, 10)
    if (result[result.length - 1]?.date !== date) {
      result.push({ date, name: date === today ? '今天' : date === yesterday ? '昨天' : date, entries: [] })
    }
    result[result.length - 1].entries.push(entry)
  }
  return result
})
</script>

<style scoped>
.day { margin-bottom: 20px }
h2 { display: inline-block; margin: 0 0 -3px 20px; padding: 3px 18px 4px; font-size: 18px; font-weight: 900; background: var(--yellow); border: 3px solid var(--ink); border-bottom: 0; border-radius: 14px 12px 0 0 }
ol { margin: 0; padding: 5px 0; overflow: hidden; list-style: none }
li { display: grid; grid-template-columns: 58px 124px minmax(0, 1fr) auto; align-items: center; gap: 4px 16px; padding: 11px 20px; font-size: 17px }
li + li { border-top: 2px solid #e2d5b4 }
time { font-weight: 900; color: var(--soft) }
.what { padding: 0 11px; font-size: 16px; font-weight: 900; line-height: 29px; text-align: center; color: #1f5075; background: #dcebf2; border-radius: 13px }
.what.in { color: #345c20; background: #dcebc9 }
.what.out { color: #8f2b1e; background: #f8dbd3 }
.target { min-width: 0; overflow-wrap: anywhere }
.target b { font-weight: 900 }
.target small { display: block; font-size: 15px; color: var(--soft) }
.who { font-size: 16px; color: var(--soft) }
.pages { margin-top: 24px }
@media (max-width: 760px) {
  li { grid-template-columns: 50px auto 1fr; padding: 11px 14px }
  .target { grid-row: 2; grid-column: 1 / -1 }
  .who { text-align: right; overflow: hidden; text-overflow: ellipsis }
}
</style>
