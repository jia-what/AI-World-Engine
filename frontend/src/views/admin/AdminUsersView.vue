<template>
  <section>
    <AdminHead title="用户管理" note="看谁在学、多久没来了。停用的账号不能登录，学习记录会保留。" scene="room-parlour" :focus="58">
      <el-button :loading="exporting" @click="exportList"><ToonIcon v-if="!exporting" name="file" :size="20" />导出名单</el-button>
    </AdminHead>
    <FilterBar v-model:filter="filter" v-model:keyword="keyword" :options="FILTERS" :counts="data?.counts ?? null" placeholder="搜索用户名" />
    <div v-if="error" class="problem" role="alert">{{ error }}<el-button @click="load()">重新加载</el-button></div>

    <div v-if="data && !data.items.length" class="sheet nothing">
      <p>{{ keyword.trim() ? `没有找到用户名里有“${keyword.trim()}”的账号` : '这里还没有账号' }}</p>
      <el-button v-if="keyword || filter !== 'all'" @click="keyword = ''; filter = 'all'">查看全部账号</el-button>
    </div>
    <div v-else-if="data" class="sheet table" :class="{ 'is-loading': loading }" role="table" aria-label="账号">
      <div class="row top" role="row">
        <span role="columnheader">用户</span><span role="columnheader">状态</span><span role="columnheader">最近学习</span>
        <span role="columnheader">练习</span><span role="columnheader">注册日期</span><span role="columnheader">操作</span>
      </div>
      <div v-for="row in data.items" :key="row.userId" class="row" :class="{ off: row.status !== 'active' }" role="row">
        <span class="who" role="cell">
          <img :src="stampPicture(row.stamp)" alt="" loading="lazy" />
          <span><strong>{{ row.username }}</strong><small>编号 {{ row.userId }}<i v-if="row.role === 'admin'">管理员</i></small></span>
        </span>
        <span role="cell"><span class="state" :class="row.status === 'active' ? 'is-on' : 'is-bad'">{{ row.status === 'active' ? '正常' : '已停用' }}</span></span>
        <span role="cell" data-name="最近学习" :class="{ faint: !row.lastStudy }">{{ since(row.lastStudy) }}</span>
        <span role="cell" data-name="练习">{{ row.practices }} 次</span>
        <span role="cell" data-name="注册">{{ row.createdAt.slice(0, 10) }}</span>
        <span class="action" role="cell">
          <span v-if="row.userId === auth.userId" class="faint">当前账号</span>
          <el-button v-else :type="row.status === 'active' ? 'danger' : 'success'" :plain="row.status === 'active'" :disabled="changing !== null"
            :loading="changing === row.userId" :aria-label="`${row.status === 'active' ? '停用' : '启用'}「${row.username}」`" @click="toggle(row)">{{ row.status === 'active' ? '停用' : '启用' }}</el-button>
        </span>
      </div>
    </div>
    <PageNumbers class="pages" :page="page" :pages="pages" :busy="loading" @go="load" />
  </section>
</template>

<script setup lang="ts">
import { ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { changeAccountStatus, listAccounts, type AccountFilter, type AccountSummary } from '../../api/management'
import { download } from '../../api/http'
import PageNumbers from '../../components/PageNumbers.vue'
import { useAuthStore } from '../../stores/auth'
import { stampPicture } from '../../world/stamps'
import ToonIcon from '../../world/ToonIcon.vue'
import AdminHead from './AdminHead.vue'
import FilterBar from './FilterBar.vue'
import { useList } from './useList'

const FILTERS = [['all', '全部'], ['learner', '学习者'], ['admin', '管理员'], ['disabled', '已停用']] as const
const auth = useAuthStore()
const { data, page, pages, filter, keyword, loading, error, load } = useList<AccountSummary, AccountFilter>(listAccounts)
const changing = ref<number | null>(null)
const exporting = ref(false)

/** Everyone the filter and the search field let through, not only this page */
async function exportList() {
  exporting.value = true
  try {
    await download('/admin/users/export', `用户名单-${new Date().toLocaleDateString('sv')}.xlsx`, {
      filter: filter.value === 'all' ? undefined : filter.value, keyword: keyword.value.trim() || undefined,
    })
  } catch (failure) {
    ElMessage.error((failure as Error).message)
  } finally {
    exporting.value = false
  }
}

/** `day` is a date without a time, so both ends are counted from midnight. */
function since(day: string | null) {
  if (!day) return '还没开始'
  const days = Math.round((new Date().setHours(0, 0, 0, 0) - new Date(`${day}T00:00:00`).getTime()) / 86_400_000)
  if (days <= 0) return '今天'
  return days === 1 ? '昨天' : days <= 30 ? `${days} 天前` : day
}

async function toggle(account: AccountSummary) {
  const disabling = account.status === 'active'
  if (disabling) {
    const confirmed = await ElMessageBox.confirm(
      `「${account.username}」会立即退出登录，之后不能再登录。学习记录会保留，可以随时重新启用。`, '停用账号？',
      { type: 'warning', confirmButtonText: '停用', cancelButtonText: '取消' },
    ).then(() => true, () => false)
    if (!confirmed) return
  }
  changing.value = account.userId
  try {
    await changeAccountStatus(account.userId, disabling ? 'disabled' : 'active')
    ElMessage.success(`「${account.username}」${disabling ? '已停用' : '已启用'}`)
    await load()
  } catch (failure) {
    ElMessage.error(failure instanceof Error ? failure.message : '操作失败，请重试')
  } finally {
    changing.value = null
  }
}
</script>

<style scoped>
.table { overflow: hidden }
.row { display: grid; grid-template-columns: minmax(220px, 2.4fr) 1fr 1.1fr 0.8fr 1.1fr 118px; align-items: center; gap: 0 14px; padding: 10px 20px; font-size: 17px }
.row + .row { border-top: 2px solid #e2d5b4 }
.row:not(.top):hover { background: #f8efd8 }
.top { padding-block: 9px; font-size: 16px; font-weight: 900; background: #f6e3ae }
.top + .row { border-top: 3px solid var(--ink) }
.who { display: flex; align-items: center; gap: 14px; min-width: 0 }
.who > span { min-width: 0 }
.who img { flex: none; width: 66px; height: 54px; object-fit: cover; border: 3px solid var(--ink); border-radius: 13px 11px 14px 10px }
.who strong { display: block; overflow: hidden; font-size: 19px; font-weight: 900; line-height: 1.35; text-overflow: ellipsis; white-space: nowrap }
.who small { display: flex; align-items: center; gap: 8px; font-size: 15px; color: var(--soft) }
.who i { padding: 0 8px; font-size: 14px; font-style: normal; line-height: 22px; color: #1f5075; background: #dcebf2; border-radius: 11px }
.off .who img { filter: grayscale(1) }
.off strong { color: var(--soft) }
.faint { color: #7d6b58 }
.action .el-button { min-width: 84px; height: 38px; font-size: 16px }
.pages { margin-top: 24px }

@media (max-width: 900px) {
  .top { display: none }
  .row { grid-template-columns: 1fr auto; gap: 8px 12px; padding: 13px 14px }
  .top + .row { border-top: 0 }
  .who { grid-row: 1 }
  .row > [data-name] { font-size: 16px }
  .row > [data-name]::before { content: attr(data-name) ' '; color: var(--soft) }
  .action { grid-row: 3; grid-column: 2 }
}
</style>
