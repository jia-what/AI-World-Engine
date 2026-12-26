<template>
  <button v-if="notices.length" type="button" class="toon-panel bell" :aria-label="unread ? `公告，${unread} 条没看过` : '公告'" @click="show">
    <ToonIcon name="bell" :size="26" :weight="2" :fill="unread ? '#eab53d' : 'none'" /><b v-if="unread">{{ unread }}</b>
  </button>
  <ToonDialog v-if="open" label="公告" @close="open = false">
    <h2>公告</h2>
    <details v-for="notice in notices" :key="notice.id" :open="fresh.has(notice.id) || notices.length === 1">
      <summary><span><b v-if="fresh.has(notice.id)">新</b>{{ notice.title }}</span><time :datetime="notice.startsAt">{{ day(notice.startsAt) }}</time></summary>
      <NoticeText :blocks="notice.body" />
    </details>
    <button type="button" class="toon-key" @click="open = false">知道了</button>
  </ToonDialog>
</template>

<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import { currentNotices, markNoticeRead, type Notice } from '../../api/notices'
import NoticeText from '../../world/NoticeText.vue'
import ToonDialog from '../../world/ToonDialog.vue'
import ToonIcon from '../../world/ToonIcon.vue'

/** `calm`: nothing else is going on, so a new notice may open by itself. */
const props = defineProps<{ calm: boolean }>()
const notices = ref<Notice[]>([])
const open = ref(false)
/** What was new when the board was opened stays marked until it is closed. */
const fresh = ref(new Set<number>())
const unread = computed(() => notices.value.filter((notice) => !notice.read).length)
let offered = false

const day = (moment: string) => `${Number(moment.slice(5, 7))} 月 ${Number(moment.slice(8, 10))} 日`

function show() {
  offered = true
  fresh.value = new Set(notices.value.filter((notice) => !notice.read).map((notice) => notice.id))
  open.value = true
  for (const notice of notices.value.filter((item) => !item.read)) {
    notice.read = true
    // If this fails, the notice simply comes up once more next time.
    markNoticeRead(notice.id).catch(() => {})
  }
}

watch(() => props.calm && unread.value > 0, (now) => { if (now && !offered) show() })
// The map works without notices.
onMounted(() => currentNotices().then((list) => { notices.value = list }, () => {}))
</script>

<style scoped>
.bell { position: relative; pointer-events: auto }
.bell b { position: absolute; right: -9px; top: -9px; min-width: 26px; padding: 0 6px; font-size: 15px; font-weight: 900; line-height: 22px; text-align: center; color: #fff8e6; background: var(--red); border: 2.5px solid var(--ink); border-radius: 14px }
h2 { margin: 0 50px 12px 0; font-size: 27px; font-weight: 900 }
details { margin-bottom: 12px; background: #fffaf0; border: 3px solid var(--ink); border-radius: 18px 15px 19px 14px }
summary { display: flex; align-items: baseline; justify-content: space-between; gap: 12px; padding: 11px 16px; font-size: 19px; font-weight: 900; line-height: 1.35; cursor: pointer }
summary::-webkit-details-marker { display: none }
summary span { min-width: 0; overflow-wrap: anywhere }
summary b { margin-right: 8px; padding: 1px 8px 2px; font-size: 15px; color: #fff8e6; background: var(--red); border-radius: 9px 8px 10px 7px }
time { flex: none; font-size: 15px; font-weight: 700; color: var(--soft) }
details .notice-text { padding: 0 16px 14px }
.toon-key { margin-top: 6px }
</style>
