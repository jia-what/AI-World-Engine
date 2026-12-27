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
      <button type="button" @click="sounds = true">声音和音乐</button>
      <RouterLink to="/study?tour=1">再看一遍引导</RouterLink>
      <RouterLink v-if="auth.isAdmin" to="/admin">后台管理</RouterLink>
      <button type="button" @click="logout">退出登录</button>
    </nav>
    <ToonDialog v-if="sounds" label="声音和音乐" @close="sounds = false">
      <h2>声音和音乐</h2>
      <SoundLevels />
      <p class="small">对话和水平测试里不放音乐，免得听不清。对方的声音在对话页右上角的“声音”里换。</p>
    </ToonDialog>
  </div>
</template>

<script setup lang="ts">
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { useAuthStore } from '../stores/auth'
import SoundLevels from './SoundLevels.vue'
import { stampPicture } from './stamps'
import ToonDialog from './ToonDialog.vue'

const auth = useAuthStore()
const router = useRouter()
const open = ref(false)
const sounds = ref(false)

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
h2 { margin: 0 0 14px; font-size: 26px; font-weight: 900; letter-spacing: 0.05em }
.small { margin: 12px 0 0; font-size: 15px; font-weight: 600; color: var(--soft) }
.menu a:hover, .menu button:hover { background: #f6d98799 }
</style>
