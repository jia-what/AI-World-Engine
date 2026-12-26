<template>
  <section class="toon-card calendar" role="dialog" aria-modal="true" aria-label="每日签到">
    <header>
      <h2>每日签到</h2>
      <button ref="shut" type="button" aria-label="关闭签到日历" @click="emit('close')"><ToonIcon name="close" :weight="3.4" /></button>
    </header>
    <template v-if="data && month">
      <p class="totals">连续 <b>{{ data.streak }}</b> 天，累计 <b>{{ data.total }}</b> 天</p>
      <p v-if="data.checked" class="today-done"><ToonIcon name="check" :size="22" :weight="3.4" />今天已签到</p>
      <div class="month"><strong>{{ month.year }} 年 {{ month.number }} 月</strong><span>已签 {{ data.monthDays.length }} 天</span></div>
      <div class="grid">
        <span v-for="day in '一二三四五六日'" :key="day" class="week">{{ day }}</span>
        <span v-for="n in month.offset" :key="'blank' + n" />
        <span v-for="n in month.days" :key="n" :class="{ marked: month.marked.has(n), today: n === month.current }"
          :aria-current="n === month.current ? 'date' : undefined"
          :aria-label="n + '日' + (month.marked.has(n) ? '已签到' : '')">{{ n }}</span>
      </div>
      <small>每天登录后自动签到，按北京时间 0 点算新的一天。</small>
    </template>
    <p v-if="error" role="alert">{{ error }} <button type="button" class="toon-link" @click="emit('retry')">重试</button></p>
  </section>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import type { CalendarView } from '../../api/study'
import ToonIcon from '../../world/ToonIcon.vue'

const props = defineProps<{ data: CalendarView | null; error: string }>()
const emit = defineEmits<{ retry: []; close: [] }>()

const shut = ref<HTMLButtonElement>()
onMounted(() => shut.value?.focus())

const month = computed(() => {
  if (!props.data) return null
  const [year, number, current] = props.data.today.split('-').map(Number)
  return {
    year, number, current,
    offset: (new Date(Date.UTC(year, number - 1, 1)).getUTCDay() + 6) % 7,
    days: new Date(Date.UTC(year, number, 0)).getUTCDate(),
    marked: new Set(props.data.monthDays.map((day) => Number(day.slice(-2)))),
  }
})
</script>

<style scoped>
.calendar { width: 340px; max-width: 100%; padding: 18px 22px 20px }
header, .month { display: flex; align-items: center; justify-content: space-between }
h2 { margin: 0; font-size: 22px; font-weight: 900 }
p { margin: 0 }
.totals { margin-bottom: 10px }
.totals b { font-size: 24px; font-weight: 900 }
.today-done { display: flex; align-items: center; justify-content: center; gap: 8px; padding: 8px; font-size: 18px; font-weight: 900; background: #cfe3a4; border: 2.5px solid var(--ink); border-radius: 13px 11px 14px 10px }
.month { margin-top: 20px }
.month span { color: #4d7a31 }
.grid { display: grid; grid-template-columns: repeat(7, 1fr); row-gap: 4px; margin: 8px 0 }
.grid span { display: grid; place-items: center; width: 32px; height: 32px; margin: auto; font-size: 15px }
.week, small { color: var(--soft) }
.grid .today { border: 2.5px solid var(--ink); border-radius: 12px 10px 13px 9px }
.grid .marked { background: var(--on); color: #fff; border-radius: 12px 10px 13px 9px }
small { font-size: 13px }
[role='alert'] { margin-top: 10px; color: #a02c18 }
</style>
