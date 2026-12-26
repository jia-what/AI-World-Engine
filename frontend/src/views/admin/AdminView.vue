<template>
  <div class="toon office">
    <nav class="rail" aria-label="后台管理">
      <p class="who"><img :src="stampPicture(auth.stamp)" alt="" /><span>后台管理<small>{{ auth.username }}</small></span></p>
      <RouterLink v-for="[to, icon, name] in LINKS" :key="to" :to="to"><ToonIcon :name="icon" />{{ name }}</RouterLink>
      <RouterLink class="leave" to="/study"><ToonIcon name="back" />回到学习</RouterLink>
    </nav>
    <main ref="work" class="work"><div class="page"><RouterView /></div></main>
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

const LINKS = [
  ['/admin/scenarios', 'talk', '情景'],
  ['/admin/map', 'map', '地图'],
  ['/admin/users', 'people', '用户'],
  ['/admin/stats', 'chart', '数据'],
] as const

useToonStyle()
const auth = useAuthStore()
const route = useRoute()
const work = ref<HTMLElement | null>(null)
watch(() => route.path, () => work.value?.scrollTo(0, 0), { flush: 'post' })
</script>

<style scoped>
.office { display: flex; height: 100dvh; background: #cdd9bd var(--paper); background-blend-mode: multiply }
.rail { flex: none; display: flex; flex-direction: column; gap: 8px; width: 206px; padding: 20px 14px; color: #fff7e2; background: var(--blue) var(--paper); background-blend-mode: multiply; border-right: 4px solid var(--ink) }
.who { display: flex; align-items: center; gap: 10px; margin: 0 0 14px; font-size: 18px; font-weight: 900 }
.who img { width: 54px; height: 46px; object-fit: cover; border: 3px solid var(--ink); border-radius: 12px 10px 13px 9px }
.who span { min-width: 0 }
.who small { display: block; overflow: hidden; font-size: 14px; font-weight: 700; text-overflow: ellipsis; color: #dbe8ee }
.rail a { display: flex; align-items: center; gap: 12px; height: 54px; padding: 0 16px; font-size: 19px; font-weight: 900; border-radius: 17px 15px 18px 14px }
.rail a:hover { background: #ffffff24 }
.rail .router-link-active { color: var(--ink); background: var(--yellow); box-shadow: inset 0 0 0 3px var(--ink) }
.rail .router-link-active:hover { background: var(--yellow) }
.rail .leave { margin-top: auto; font-size: 17px }
.work { flex: 1; min-width: 0; overflow-y: auto; scrollbar-gutter: stable }
.page { max-width: 1480px; margin: 0 auto; padding: 22px 26px 44px }

@media (max-width: 760px) {
  .office { flex-direction: column-reverse }
  .rail { flex-direction: row; justify-content: space-between; gap: 2px; width: auto; padding: 6px 8px; border: 0; border-top: 4px solid var(--ink) }
  .who { display: none }
  .rail a, .rail .leave { flex: 1; flex-direction: column; justify-content: center; gap: 1px; height: 54px; margin: 0; padding: 0; font-size: 14px }
  .work { min-height: 0 }
  .page { padding: 12px 12px 26px }
}
</style>
