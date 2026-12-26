<template>
  <div class="toon office">
    <nav class="rail" aria-label="后台管理" @keydown.esc="open = false">
      <p class="who"><img :src="stampPicture(auth.stamp)" alt="" /><span>后台管理<small>{{ auth.username }}</small></span></p>
      <RouterLink v-for="[to, icon, name] in MAIN" :key="to" :to="to"><ToonIcon :name="icon" />{{ name }}</RouterLink>
      <!-- A phone has no room for all of them: the rest opens above the bar. -->
      <button type="button" class="more" :class="{ here: MORE.some(([to]) => route.path === to) }" :aria-expanded="open" aria-controls="admin-more" @click="open = !open">
        <ToonIcon :name="open ? 'down' : 'more'" />{{ MORE.find(([to]) => route.path === to)?.[2] ?? '更多' }}
      </button>
      <div id="admin-more" class="rest" :class="{ open }">
        <RouterLink v-for="[to, icon, name] in MORE" :key="to" :to="to"><ToonIcon :name="icon" />{{ name }}</RouterLink>
        <RouterLink class="leave" to="/study"><ToonIcon name="back" />回到学习</RouterLink>
      </div>
    </nav>
    <main ref="work" class="work" @click="open = false"><div class="page"><RouterView /></div></main>
  </div>
</template>

<script setup lang="ts">
import { ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import { useAuthStore } from '../../stores/auth'
import { stampPicture } from '../../world/stamps'
import ToonIcon from '../../world/ToonIcon.vue'
import { useToonStyle } from '../../world/toon'
import './admin.css'

const MAIN = [
  ['/admin/scenarios', 'talk', '情景'],
  ['/admin/map', 'map', '地图'],
  ['/admin/questions', 'pen', '题库'],
  ['/admin/users', 'people', '用户'],
] as const
const MORE = [
  ['/admin/stats', 'chart', '数据'],
  ['/admin/notices', 'bell', '公告'],
  ['/admin/settings', 'dials', '设置'],
  ['/admin/logs', 'log', '日志'],
] as const

useToonStyle()
const auth = useAuthStore()
const route = useRoute()
const work = ref<HTMLElement | null>(null)
const open = ref(false)
watch(() => route.path, () => {
  open.value = false
  work.value?.scrollTo(0, 0)
}, { flush: 'post' })
</script>

<style scoped>
.office { display: flex; height: 100dvh; background: #cdd9bd var(--paper); background-blend-mode: multiply }
.rail { position: relative; flex: none; display: flex; flex-direction: column; gap: 6px; width: 206px; padding: 18px 14px; overflow-y: auto; color: #fff7e2; background: var(--blue) var(--paper); background-blend-mode: multiply; border-right: 4px solid var(--ink) }
.rest { display: contents }
.more { display: none }
.who { display: flex; align-items: center; gap: 10px; margin: 0 0 12px; font-size: 18px; font-weight: 900 }
.who img { width: 54px; height: 46px; object-fit: cover; border: 3px solid var(--ink); border-radius: 12px 10px 13px 9px }
.who span { min-width: 0 }
.who small { display: block; overflow: hidden; font-size: 14px; font-weight: 700; text-overflow: ellipsis; color: #dbe8ee }
.rail a { flex: none; display: flex; align-items: center; gap: 12px; height: 52px; padding: 0 16px; font-size: 19px; font-weight: 900; border-radius: 17px 15px 18px 14px }
.rail a:hover { background: #ffffff24 }
.rail .router-link-active { color: var(--ink); background: var(--yellow); box-shadow: inset 0 0 0 3px var(--ink) }
.rail .router-link-active:hover { background: var(--yellow) }
.rail .leave { margin-top: auto; font-size: 17px }
.work { flex: 1; min-width: 0; overflow-y: auto; scrollbar-gutter: stable }
.page { max-width: 1480px; margin: 0 auto; padding: 22px 26px 44px }

@media (max-width: 760px) {
  .office { flex-direction: column-reverse }
  .rail { z-index: 20; flex-direction: row; justify-content: space-between; gap: 2px; width: auto; padding: 6px 8px; overflow: visible; border: 0; border-top: 4px solid var(--ink) }
  .who { display: none }
  .rail a, .more { flex: 1; display: flex; flex-direction: column; align-items: center; justify-content: center; gap: 1px; height: 54px; margin: 0; padding: 0; font-size: 14px; font-weight: 900; border-radius: 17px 15px 18px 14px }
  .more.here { color: var(--ink); background: var(--yellow); box-shadow: inset 0 0 0 3px var(--ink) }
  .rest { position: absolute; right: 8px; bottom: calc(100% + 12px); display: none; gap: 2px; width: 190px; padding: 10px; background: var(--blue); border: 4px solid var(--ink); border-radius: 22px 19px 24px 18px; box-shadow: 0 5px 0 var(--ink) }
  .rest.open { display: grid }
  .rest a, .rest .leave { flex-direction: row; justify-content: flex-start; gap: 12px; height: 50px; padding: 0 14px; font-size: 18px }
  .work { min-height: 0 }
  .page { padding: 12px 12px 26px }
}
</style>
