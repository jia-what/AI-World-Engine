<template>
  <NoticeEditor v-if="editing" :notice="selected" @cancel="editing = false" @saved="afterSave" />
  <section v-else>
    <AdminHead title="公告" note="学习者打开地图时会看到，看过一次就不再弹出。" scene="room-hall" :focus="45">
      <el-button type="primary" @click="edit(null)"><ToonIcon name="plus" :size="20" />写公告</el-button>
    </AdminHead>
    <FilterBar v-model:filter="filter" v-model:keyword="keyword" :options="FILTERS" :counts="data?.counts ?? null" placeholder="搜索标题" />
    <div v-if="error" class="problem" role="alert">{{ error }}<el-button @click="load()">重新加载</el-button></div>

    <div v-if="data && !data.items.length" class="sheet nothing">
      <p>{{ keyword.trim() || filter !== 'all' ? '没有符合条件的公告' : '还没有公告。维护时间、新情景上线，都可以在这里告诉大家。' }}</p>
      <el-button v-if="keyword || filter !== 'all'" @click="keyword = ''; filter = 'all'">查看全部公告</el-button>
    </div>
    <ul v-else-if="data" class="board" :class="{ 'is-loading': loading }">
      <li v-for="row in data.items" :key="row.id" class="sheet" :class="{ past: row.state === 'ended' }">
        <div class="top">
          <span v-if="row.pinned" class="pin">置顶</span>
          <h2>{{ row.title }}</h2>
          <span class="state" :class="STATES[row.state].tone">{{ STATES[row.state].name }}</span>
        </div>
        <NoticeText class="text" :blocks="row.body" />
        <div class="foot">
          <p>{{ time(row.startsAt) }} 起，{{ row.endsAt ? `到 ${time(row.endsAt)}` : '一直显示' }}<br />{{ row.readers }} 人看过</p>
          <el-button :disabled="busy" @click="edit(row)">编辑</el-button>
          <el-button type="danger" plain :disabled="busy" @click="drop(row)">删除</el-button>
        </div>
      </li>
    </ul>
    <PageNumbers class="pages" :page="page" :pages="pages" :busy="loading" @go="load" />
  </section>
</template>

<script setup lang="ts">
import { ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { deleteNotice, listNotices, type ManagedNotice, type NoticeState } from '../../api/notices'
import PageNumbers from '../../components/PageNumbers.vue'
import NoticeText from '../../world/NoticeText.vue'
import ToonIcon from '../../world/ToonIcon.vue'
import AdminHead from './AdminHead.vue'
import FilterBar from './FilterBar.vue'
import NoticeEditor from './NoticeEditor.vue'
import { useEditorScroll } from './useEditorScroll'
import { useList } from './useList'

const FILTERS = [['all', '全部'], ['showing', '显示中'], ['waiting', '未开始'], ['ended', '已结束']] as const
const STATES = {
  showing: { name: '显示中', tone: 'is-on' }, waiting: { name: '未开始', tone: 'is-wait' }, ended: { name: '已结束', tone: '' },
}
const { data, page, pages, filter, keyword, loading, error, load } = useList<ManagedNotice, NoticeState>(listNotices)
const selected = ref<ManagedNotice | null>(null)
const editing = ref(false)
const busy = ref(false)
useEditorScroll(() => editing.value)

const time = (moment: string) => moment.slice(0, 16).replace('T', ' ')

function edit(row: ManagedNotice | null) {
  selected.value = row
  editing.value = true
}

function afterSave() {
  editing.value = false
  ElMessage.success('公告已保存')
  void load(selected.value ? page.value : 1)
}

async function drop(row: ManagedNotice) {
  const sure = await ElMessageBox.confirm('学习者会立即看不到它，删除后不能恢复。只想停止显示，可以改结束时间。', `删除公告「${row.title}」？`,
    { type: 'warning', confirmButtonText: '删除', cancelButtonText: '取消' }).then(() => true, () => false)
  if (!sure) return
  busy.value = true
  try {
    await deleteNotice(row.id)
    ElMessage.success('公告已删除')
    await load()
  } catch (failure) {
    ElMessage.error(failure instanceof Error ? failure.message : '删除失败，请重试')
  } finally {
    busy.value = false
  }
}
</script>

<style scoped>
.board { display: grid; grid-template-columns: repeat(auto-fill, minmax(min(100%, 420px), 1fr)); gap: 20px 18px; margin: 0; padding: 0; list-style: none }
.board > li { display: flex; flex-direction: column; overflow: hidden }
.top { display: flex; align-items: center; gap: 10px; padding: 13px 18px 0 }
h2 { flex: 1; min-width: 0; margin: 0; font-size: 21px; font-weight: 900; line-height: 1.35; overflow-wrap: anywhere }
.pin { flex: none; padding: 0 9px; font-size: 15px; font-weight: 900; line-height: 26px; color: #fff8e6; background: var(--red); border-radius: 9px 8px 10px 7px }
.text { flex: 1; max-height: 210px; margin: 8px 18px 14px; overflow-y: auto }
.foot { display: flex; align-items: center; gap: 9px; padding: 10px 14px 12px 18px; background: #f8efd8; border-top: 3px solid var(--ink) }
.foot p { flex: 1; margin: 0; font-size: 15px; line-height: 1.45; color: var(--soft) }
.foot .el-button { height: 38px; font-size: 16px }
.past .text, .past h2 { color: var(--soft) }
.pages { margin-top: 26px }
@media (max-width: 760px) { .foot { flex-wrap: wrap } .foot p { flex-basis: 100% } .foot .el-button { flex: 1 } }
</style>
