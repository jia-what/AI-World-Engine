<template>
  <aside class="page-card" aria-label="每日打卡">
    <h2>每日打卡</h2>
    <el-skeleton v-if="!data && busy" :rows="5" animated />
    <template v-if="data">
      <div class="stats" aria-live="polite">
        <span>连续 <b>{{ data.streak }}</b> 天</span>
        <span>累计 <b>{{ data.total }}</b> 天</span>
      </div>
      <el-button class="check" :class="{ signed: data.checked }" :loading="busy" :disabled="data.checked || busy"
        @click="refresh(true)">{{ data.checked ? '✓ 今日已打卡' : '今日签到' }}</el-button>
      <div class="month">
        <strong>{{ month.year }} 年 {{ month.number }} 月</strong>
        <span>已签 {{ data.monthDays.length }} 天</span>
      </div>
      <div class="grid">
        <span v-for="day in '一二三四五六日'" :key="day" class="week">{{ day }}</span>
        <span v-for="n in month.offset" :key="'blank'+n"></span>
        <span v-for="n in month.days" :key="n" :class="{ selected: month.marked.has(n), today: n === month.current }"
          :aria-current="n === month.current ? 'date' : undefined"
          :aria-label="n + '日' + (month.marked.has(n) ? '已签到' : '')">{{ n }}</span>
      </div>
      <small>按北京时间每日 0 点更新，每天可签一次。</small>
    </template>
    <div v-if="error" role="alert">{{ error }} <el-button link type="primary" @click="refresh()">重试</el-button></div>
  </aside>
</template>

<script setup lang="ts">
import { computed, onMounted, onUnmounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { attendance, type CalendarView } from '../../api/study'

const data = ref<CalendarView>()
const busy = ref(false)
const error = ref('')
let timer: number | undefined
const month = computed(() => {
  const [year, number, current] = data.value!.today.split('-').map(Number)
  return {
    year, number, current,
    offset: (new Date(Date.UTC(year, number - 1, 1)).getUTCDay() + 6) % 7,
    days: new Date(Date.UTC(year, number, 0)).getUTCDate(),
    marked: new Set(data.value!.monthDays.map(d => Number(d.slice(-2)))),
  }
})

async function refresh(submit = false) {
  if (busy.value) return
  busy.value = true
  error.value = ''
  try {
    data.value = await attendance(submit)
    if (submit) ElMessage.success('今天已打卡')
  } catch (e) {
    error.value = e instanceof Error ? e.message : '打卡信息加载失败'
  } finally {
    busy.value = false
  }
}
function sync() {
  if (!document.hidden) refresh()
}
onMounted(() => {
  refresh()
  document.addEventListener('visibilitychange', sync)
  timer = window.setInterval(() => {
    const beijing = new Date(Date.now() + 8 * 3600000).toISOString().slice(0, 10)
    if (beijing !== data.value?.today) sync()
  }, 30000)
})
onUnmounted(() => {
  document.removeEventListener('visibilitychange', sync)
  window.clearInterval(timer)
})
</script>

<style scoped>
aside { padding:20px; border:1px solid #dee6ef; border-radius:16px; color:#17365d }
h2 { font-size:18px; margin:0 0 16px }
.stats,.month { display:flex; align-items:center; justify-content:space-between; font-size:14px }
.stats { color:#50637b; justify-content:space-around; background:#f2f7fb; border-radius:10px; padding:12px 0 }
b { font-size:25px; color:#17365d }
.check { margin:14px 0 22px; width:100%; background:#137661; color:#fff; border:none; border-radius:9px; height:42px; font-weight:600; font-size:15px }
.check:hover { background:#10624f; color:white }
.check.signed { background:#dff5ed; color:#0d664f }
.month span { font-size:13px; color:#147862 }
.grid { display:grid; grid-template-columns:repeat(7,1fr); margin:12px 0; row-gap:4px }
.grid span { margin:auto; width:30px; height:30px; display:grid; place-items:center; border-radius:50%; font-size:13px }
.week,small { color:#657991 }
.today { box-shadow:inset 0 0 0 1.5px #137661; font-weight:bold }
.selected { background:#137661; color:white }
small { font-size:12px; display:block; line-height:1.6 }
[role=alert] { font-size:14px; color:#a23b35 }
</style>
