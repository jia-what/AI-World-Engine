import { ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { attendance, type CalendarView } from '../api/study'
import { play } from '../sound/effects'
import { useAuthStore } from '../stores/auth'

/** The check-in calendar of whoever is signed in. */
export const calendar = ref<CalendarView | null>(null)
export const checkinError = ref('')
export const checking = ref(false)

/** The server counts the days in Beijing. */
const beijing = () => new Date(Date.now() + 8 * 3600000).toISOString().slice(0, 10)

export async function checkIn() {
  const auth = useAuthStore()
  if (checking.value || !auth.isAuthenticated) return
  const who = auth.userId
  checking.value = true
  checkinError.value = ''
  try {
    const before = await attendance()
    const now = before.checked ? before : await attendance(true)
    if (who !== auth.userId) return
    calendar.value = now
    if (!before.checked) play('checkin', 0.5)
    if (!before.checked) ElMessage({ type: 'success', message: `今天已自动签到，连续 ${now.streak} 天`, grouping: true })
  } catch (e) {
    if (who === auth.userId) checkinError.value = e instanceof Error ? e.message : '签到没有成功'
  } finally {
    checking.value = false
  }
  // Somebody else has signed in meanwhile.
  if (who !== auth.userId) void checkIn()
}

/** Checks in as soon as somebody is signed in, and again when a new day begins while the site stays open. */
export function startCheckIn() {
  const auth = useAuthStore()
  watch(() => auth.isAuthenticated && auth.userId, (who) => {
    calendar.value = null
    if (who) void checkIn()
  }, { immediate: true })
  const look = () => { if (!document.hidden && calendar.value && calendar.value.today !== beijing()) void checkIn() }
  setInterval(look, 30000)
  document.addEventListener('visibilitychange', look)
}
