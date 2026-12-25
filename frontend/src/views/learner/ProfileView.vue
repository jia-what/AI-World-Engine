<template>
  <section class="page-card profile">
    <h1 class="page-title">个人资料</h1>
    <el-skeleton v-if="loading" :rows="4" animated />
    <div v-else-if="!profile" class="status" role="alert">
      {{ error }}
      <el-button text type="primary" @click="load">重新加载</el-button>
    </div>
    <template v-else>
      <el-descriptions :column="1" border class="account">
        <el-descriptions-item label="用户名">{{ profile.username }}</el-descriptions-item>
        <el-descriptions-item label="账号角色">{{ profile.role === 'admin' ? '管理员' : '学习者' }}</el-descriptions-item>
        <el-descriptions-item label="注册时间">{{ formatDate(profile.createdAt) }}</el-descriptions-item>
      </el-descriptions>
      <form class="email-form" @submit.prevent="save">
        <label for="profile-email">邮箱</label>
        <el-input id="profile-email" v-model="email" type="email" autocomplete="email"
          :maxlength="128" :disabled="saving" placeholder="可选" @input="clearStatus" />
        <p v-if="error" class="status" role="alert">{{ error }}</p>
        <p v-if="saved" class="saved" role="status">个人资料已保存。</p>
        <el-button type="primary" native-type="submit" :loading="saving" :disabled="!changed">保存修改</el-button>
      </form>
    </template>
  </section>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { getProfile, updateProfile, type Profile } from '../../api/management'

const profile = ref<Profile | null>(null)
const email = ref('')
const loading = ref(true)
const saving = ref(false)
const saved = ref(false)
const error = ref('')
const changed = computed(() => email.value.trim() !== (profile.value?.email ?? ''))

onMounted(load)

function clearStatus() {
  saved.value = false
  error.value = ''
}

async function load() {
  clearStatus()
  loading.value = true
  try {
    profile.value = await getProfile()
    email.value = profile.value.email ?? ''
  } catch (failure) {
    error.value = failure instanceof Error ? failure.message : '个人资料加载失败'
  } finally {
    loading.value = false
  }
}

async function save() {
  if (saving.value || !changed.value) return
  clearStatus()
  saving.value = true
  try {
    profile.value = await updateProfile(email.value.trim() || null)
    email.value = profile.value.email ?? ''
    saved.value = true
  } catch (failure) {
    error.value = failure instanceof Error ? failure.message : '个人资料保存失败'
  } finally {
    saving.value = false
  }
}

function formatDate(value: string) {
  return new Date(value).toLocaleString('zh-CN')
}
</script>

<style scoped>
.profile { max-width: 680px; margin: 0 auto; }
.account { margin-top: 20px; }
.email-form { display: grid; justify-items: start; gap: 10px; margin-top: 24px; }
.email-form label { font-weight: 600; color: #17365d; }
.status { color: #a82020; }
.saved { color: #1a583f; }
.status, .saved { margin: 0; }
</style>
