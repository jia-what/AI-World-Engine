<template>
  <!-- The same two things in the same corners as on the map. -->
  <div class="toon bars">
    <template v-if="auth.isAuthenticated">
      <MyMenu />
      <MainDock />
    </template>
    <nav v-else class="guest" aria-label="登录或注册">
      <RouterLink class="toon-panel is-yellow" :to="{ name: 'login', query: { redirect: route.fullPath } }">登录</RouterLink>
      <RouterLink class="toon-panel" to="/register">注册</RouterLink>
    </nav>
  </div>
</template>

<script setup lang="ts">
import { useRoute } from 'vue-router'
import { useAuthStore } from '../stores/auth'
import MainDock from './MainDock.vue'
import MyMenu from './MyMenu.vue'
import { useToonStyle } from './toon'

useToonStyle()
const route = useRoute()
const auth = useAuthStore()
</script>

<style scoped>
.bars { position: fixed; inset: 0; z-index: 300; display: flex; flex-direction: column; align-items: flex-start; justify-content: space-between; padding: 20px 26px 24px; pointer-events: none }
.bars > .dock { align-self: flex-end }
.guest { display: flex; gap: 10px }
.guest a { padding: 0 20px; pointer-events: auto }

@media (max-width: 760px) {
  .bars { padding: 14px 12px }
  .bars > .dock { align-self: center }
  .guest a { height: 48px; padding: 0 16px }
}
</style>
