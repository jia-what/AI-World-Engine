<template>
  <section aria-labelledby="users-title">
    <h2 id="users-title">用户管理</h2>
    <div v-if="error" class="error" role="alert">
      {{ error }}
      <el-button text type="primary" @click="load(page)">重新加载</el-button>
    </div>
    <el-table v-loading="loading" :data="items" row-key="userId" empty-text="暂无用户">
      <el-table-column label="编号" prop="userId" width="75" />
      <el-table-column label="用户名" prop="username" min-width="140" />
      <el-table-column label="角色" width="100">
        <template #default="{ row }">{{ row.role === 'admin' ? '管理员' : '学习者' }}</template>
      </el-table-column>
      <el-table-column label="状态" width="90">
        <template #default="{ row }">{{ row.status === 'active' ? '正常' : '停用' }}</template>
      </el-table-column>
      <el-table-column label="注册时间" min-width="180">
        <template #default="{ row }">{{ new Date(row.createdAt).toLocaleString('zh-CN') }}</template>
      </el-table-column>
      <el-table-column label="操作" width="80" fixed="right">
        <template #default="{ row }">
          <span v-if="row.userId === auth.userId">本人</span>
          <el-button v-else link :type="row.status === 'active' ? 'danger' : 'primary'" :disabled="changing !== null"
            :loading="changing === row.userId" @click="toggle(row)">{{ row.status === 'active' ? '停用' : '启用' }}</el-button>
        </template>
      </el-table-column>
    </el-table>
    <nav v-if="page > 1 || hasMore" class="pagination" aria-label="用户列表分页">
      <el-button :disabled="page === 1 || loading" @click="load(page - 1)">上一页</el-button>
      <span>第 {{ page }} 页</span>
      <el-button :disabled="!hasMore || loading" @click="load(page + 1)">下一页</el-button>
    </nav>
  </section>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { changeAccountStatus, listAccounts, type AccountSummary } from '../../api/management'
import { useAuthStore } from '../../stores/auth'

const auth = useAuthStore()
const changing = ref<number | null>(null)

const items = ref<AccountSummary[]>([])
const page = ref(1)
const hasMore = ref(false)
const loading = ref(false)
const error = ref('')

onMounted(() => load(1))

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
    ElMessage.success(disabling ? '账号已停用' : '账号已启用')
    await load(page.value)
  } catch (failure) {
    ElMessage.error(failure instanceof Error ? failure.message : '操作失败，请重试')
  } finally {
    changing.value = null
  }
}

async function load(target: number) {
  if (loading.value) return
  loading.value = true
  error.value = ''
  try {
    const result = await listAccounts(target)
    items.value = result.items
    hasMore.value = result.hasMore
    page.value = target
  } catch (failure) {
    error.value = failure instanceof Error ? failure.message : '用户列表加载失败'
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
h2 { color: #17365d; font-size: 18px; margin: 0 0 12px; }
.error { color: #a82020; }
.pagination { display: flex; align-items: center; justify-content: center; gap: 12px; margin-top: 16px; }
</style>
