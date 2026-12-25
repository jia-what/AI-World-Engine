<template>
  <div class="app-shell">
    <header class="app-header" v-if="showHeader">
      <div class="brand" @click="$router.push('/scenarios')">AI 英语互动学习</div>
      <nav v-if="auth.isAuthenticated" class="nav">
        <RouterLink to="/study">学习路线</RouterLink>
        <RouterLink to="/scenarios">情景</RouterLink>
        <RouterLink to="/review">今日复习</RouterLink>
        <RouterLink to="/vocabulary">生词本</RouterLink>
        <RouterLink to="/corrections">句子纠错</RouterLink>
        <RouterLink to="/my-learning">我的学习</RouterLink>
        <RouterLink to="/analytics">学习分析</RouterLink>
        <RouterLink to="/profile">个人资料</RouterLink>
        <RouterLink v-if="auth.isAdmin" to="/admin">后台管理</RouterLink>
      </nav>
      <div class="header-actions" v-if="auth.isAuthenticated">
        <span class="username">{{ auth.username }}</span>
        <el-button text type="primary" @click="logout">退出</el-button>
      </div>
      <nav v-else class="nav">
        <RouterLink to="/scenarios">情景</RouterLink>
        <RouterLink :to="{ name: 'login', query: { redirect: route.fullPath } }">登录</RouterLink>
        <RouterLink to="/register">注册</RouterLink>
      </nav>
    </header>
    <main :class="fullScreen ? 'app-full' : 'app-main'">
      <RouterView />
    </main>
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useAuthStore } from './stores/auth'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()

// The map and the preparation book fill the window and bring their own navigation.
const fullScreen = computed(() => Boolean(route.meta.fullScreen))
const showHeader = computed(() => !fullScreen.value && route.name !== 'login' && route.name !== 'register')

function logout() {
  auth.logout()
  router.push({ name: 'login' })
}
</script>
