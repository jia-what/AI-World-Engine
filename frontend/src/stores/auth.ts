import { defineStore } from 'pinia'
import { computed, ref } from 'vue'
import { login as loginApi, register as registerApi } from '../api/learning'

const TOKEN_KEY = 'awe_token'
const USER_KEY = 'awe_user'

export const useAuthStore = defineStore('auth', () => {
  const token = ref(localStorage.getItem(TOKEN_KEY) || '')
  const username = ref('')
  const userId = ref<number | null>(null)

  const saved = localStorage.getItem(USER_KEY)
  if (saved) {
    try {
      const parsed = JSON.parse(saved)
      username.value = parsed.username || ''
      userId.value = parsed.userId ?? null
    } catch {
      // ignore
    }
  }

  const isAuthenticated = computed(() => Boolean(token.value))

  async function login(payload: { username: string; password: string }) {
    const res = await loginApi(payload)
    if (!res.success || !res.data) {
      throw new Error(res.error?.message || '登录失败')
    }
    token.value = res.data.accessToken
    username.value = res.data.user.username
    userId.value = res.data.user.userId
    localStorage.setItem(TOKEN_KEY, token.value)
    localStorage.setItem(
      USER_KEY,
      JSON.stringify({ username: username.value, userId: userId.value }),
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
    localStorage.removeItem(TOKEN_KEY)
    localStorage.removeItem(USER_KEY)
  }

  return { token, username, userId, isAuthenticated, login, register, logout }
})
