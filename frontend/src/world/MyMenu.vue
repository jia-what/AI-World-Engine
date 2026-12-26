<template>
  <div class="menu-box" @keydown.esc="open = false" @focusout="onBlur">
    <button type="button" class="toon-panel" :aria-expanded="open" aria-label="我的菜单" @click="open = !open">
      <img :src="stampPicture(auth.stamp)" alt="" /><strong>{{ auth.level || '我' }}</strong>
    </button>
    <nav v-if="open" class="toon-card menu" aria-label="我的菜单" @click="open = false">
      <p>{{ auth.username }}</p>
      <RouterLink to="/review">今日复习</RouterLink>
      <RouterLink to="/level-test">{{ auth.level ? `水平测试：${auth.level}` : '水平测试：测一测从哪开始' }}</RouterLink>
      <RouterLink to="/analytics">学习分析</RouterLink>
      <RouterLink to="/profile">个人资料</RouterLink>
      <RouterLink to="/study?tour=1">再看一遍引导</RouterLink>
      <RouterLink v-if="auth.isAdmin" to="/admin">后台管理</RouterLink>
      <button type="button" @click="logout">退出登录</button>
    </nav>
  </div>
</template>

<script setup lang="ts">
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { useAuthStore } from '../stores/auth'
import { stampPicture } from './stamps'

const auth = useAuthStore()
const router = useRouter()
const open = ref(false)

function onBlur(event: FocusEvent) {
  if (!(event.currentTarget as HTMLElement).contains(event.relatedTarget as Node | null)) open.value = false
}
function logout() {
  auth.logout()
  void router.push({ name: 'login' })
}
</script>

<style scoped>
.menu-box { position: relative; pointer-events: auto }
.toon-panel { padding-left: 8px }
.toon-panel img { width: 44px; height: 36px; object-fit: cover; border: 2.5px solid var(--ink); border-radius: 9px 8px 10px 7px }
.menu { position: absolute; left: 0; top: 68px; z-index: 5; display: grid; min-width: 250px; padding: 14px }
.menu p { margin: 0; padding: 2px 12px 8px; color: var(--soft); overflow-wrap: anywhere }
.menu a, .menu button { padding: 8px 12px; font-size: 17px; font-weight: 900; text-align: left; border-radius: 12px }
.menu a:hover, .menu button:hover { background: #f6d98799 }
</style>
