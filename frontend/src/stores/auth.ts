import { defineStore } from 'pinia'
import { computed, ref } from 'vue'
import { login as loginApi, register as registerApi } from '../api/learning'

const TOKEN_KEY = 'awe_token'
const USER_KEY = 'awe_user'

export const useAuthStore = defineStore('auth', () => {
  const token = ref(localStorage.getItem(TOKEN_KEY) || '')
  const username = ref('')
  const userId = ref<number | null>(null)
  const role = ref('')
  /** Result of the latest level test, once a page has asked for it. */
  const level = ref('')

  const saved = localStorage.getItem(USER_KEY)
  if (saved) {
    try {
      const parsed = JSON.parse(saved)
      username.value = parsed.username || ''
      userId.value = parsed.userId ?? null
      role.value = parsed.role || ''
    } catch {
      // ignore
    }
  }

  const isAuthenticated = computed(() => Boolean(token.value))
  const isAdmin = computed(() => isAuthenticated.value && role.value === 'admin')

  async function login(payload: { username: string; password: string }) {
    const res = await loginApi(payload)
    if (!res.success || !res.data) {
      throw new Error(res.error?.message || '登录失败')
    }
    token.value = res.data.accessToken
    username.value = res.data.user.username
    userId.value = res.data.user.userId
    role.value = res.data.user.role
    level.value = ''
    localStorage.setItem(TOKEN_KEY, token.value)
    localStorage.setItem(
      USER_KEY,
      JSON.stringify({ username: username.value, userId: userId.value, role: role.value }),
    )
  }

  async function register(payload: { username: string; password: string; email?: string }) {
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
    localStorage.removeItem(TOKEN_KEY)
    localStorage.removeItem(USER_KEY)
  }

  return { token, username, userId, level, isAuthenticated, isAdmin, login, register, logout }
})
