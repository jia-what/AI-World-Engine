import { defineStore } from 'pinia'
import { computed, ref } from 'vue'
import { login as loginApi, register as registerApi, type Credentials } from '../api/learning'

const TOKEN_KEY = 'awe_token'
const USER_KEY = 'awe_user'

export const useAuthStore = defineStore('auth', () => {
  const token = ref(localStorage.getItem(TOKEN_KEY) || '')
  const username = ref('')
  const userId = ref<number | null>(null)
  const role = ref('')
  /** Result of the latest level test, once a page has asked for it. */
  const level = ref('')
  /** Difficulty chosen last for a conversation. Until then the level test decides. */
  const practiceLevel = ref('')
  /** Difficulty chosen in the introduction, for who never took the test. */
  const startLevel = ref('')
  /** Picture of the learner, see world/stamps.ts. */
  const stamp = ref('')

  const saved = localStorage.getItem(USER_KEY)
  if (saved) {
    try {
      const parsed = JSON.parse(saved)
      username.value = parsed.username || ''
      userId.value = parsed.userId ?? null
      role.value = parsed.role || ''
      stamp.value = parsed.stamp || ''
    } catch {
      // ignore
    }
  }

  const isAuthenticated = computed(() => Boolean(token.value))
  const isAdmin = computed(() => isAuthenticated.value && role.value === 'admin')

  async function login(payload: Credentials) {
    const res = await loginApi(payload)
    if (!res.success || !res.data) {
      throw new Error(res.error?.message || '登录失败')
    }
    token.value = res.data.accessToken
    username.value = res.data.user.username
    userId.value = res.data.user.userId
    role.value = res.data.user.role
    level.value = ''
    practiceLevel.value = ''
    startLevel.value = ''
    localStorage.setItem(TOKEN_KEY, token.value)
    wear(res.data.user.stamp)
  }

  function wear(name: string) {
    stamp.value = name
    localStorage.setItem(
      USER_KEY,
      JSON.stringify({ username: username.value, userId: userId.value, role: role.value, stamp: name }),
    )
  }

  /** Goes on with a new token after the password was changed. */
  function renew(next: string) {
    token.value = next
    localStorage.setItem(TOKEN_KEY, next)
  }

  // The same person may have the site open in another tab, whose old token would sign both out.
  window.addEventListener('storage', (event) => {
    if (event.key !== TOKEN_KEY || !event.newValue || !token.value) return
    try {
      if (JSON.parse(localStorage.getItem(USER_KEY) || '{}').userId === userId.value) token.value = event.newValue
    } catch {
      // ignore
    }
  })

  async function register(payload: { username: string; password: string; email: string; code: string }) {
    const res = await registerApi(payload)
    if (!res.success) {
      throw new Error(res.error?.message || '注册失败')
    }
  }

  function logout() {
    token.value = ''
    username.value = ''
    userId.value = null
    role.value = ''
    level.value = ''
    practiceLevel.value = ''
    startLevel.value = ''
    stamp.value = ''
    localStorage.removeItem(TOKEN_KEY)
    localStorage.removeItem(USER_KEY)
  }

  return { token, username, userId, level, practiceLevel, startLevel, stamp, isAuthenticated, isAdmin, login, wear, renew, register, logout }
})
