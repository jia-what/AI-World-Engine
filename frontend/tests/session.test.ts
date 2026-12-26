import { AxiosError, type InternalAxiosRequestConfig } from 'axios'
import { createPinia, setActivePinia } from 'pinia'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { http, onSessionExpired } from '../src/api/http'
import { useAuthStore } from '../src/stores/auth'
import { harderThan, usualDifficulty } from '../src/world/difficulty'

vi.mock('../src/api/learning', () => ({
  login: async ({ username }: { username: string }) => username === 'nobody'
    ? { success: false, error: { code: 'LOGIN_FAILED', message: '用户名或密码不对' } }
    : { success: true, data: { accessToken: `token-of-${username}`, user: { username, userId: 7, role: username === 'boss' ? 'admin' : 'learner', stamp: 'palm' } } },
  register: async () => ({ success: true }),
}))

const signIn = async (username: string) => {
  const auth = useAuthStore()
  await auth.login({ username, password: 'x' } as never)
  return auth
}

beforeEach(() => setActivePinia(createPinia()))

describe('登录状态', () => {
  it('刷新页面后还在，退出后什么都不留', async () => {
    await signIn('anna')
    setActivePinia(createPinia())
    const auth = useAuthStore()
    expect([auth.username, auth.userId, auth.stamp, auth.isAuthenticated, auth.isAdmin]).toEqual(['anna', 7, 'palm', true, false])
    auth.logout()
    expect(auth.isAuthenticated).toBe(false)
    expect(localStorage.getItem('awe_token')).toBeNull()
    expect(localStorage.getItem('awe_user')).toBeNull()
  })

  it('只有管理员算管理员，登录失败不留下令牌', async () => {
    expect((await signIn('boss')).isAdmin).toBe(true)
    useAuthStore().logout()
    await expect(signIn('nobody')).rejects.toThrow('用户名或密码不对')
    expect(useAuthStore().isAuthenticated).toBe(false)
  })

  it('保存的内容坏了也能打开页面', () => {
    localStorage.setItem('awe_user', '{broken')
    expect(useAuthStore().username).toBe('')
  })
})

describe('难度', () => {
  it('依次看上次选的、水平测试、引导里选的、情景建议的', () => {
    const auth = useAuthStore()
    expect(usualDifficulty('B1')).toBe('B1')
    expect(usualDifficulty('C2')).toBe('C1')
    auth.startLevel = 'A1'
    expect(usualDifficulty('B1')).toBe('A1')
    auth.level = 'B2'
    expect(usualDifficulty('B1')).toBe('B2')
    auth.practiceLevel = 'A2'
    expect(usualDifficulty('B1')).toBe('A2')
  })

  it('最高一级没有更难的', () => {
    expect(harderThan('A2')).toBe('B1')
    expect(harderThan('C1')).toBeUndefined()
  })
})

describe('请求', () => {
  let sent: InternalAxiosRequestConfig[]
  const answer = (status: number, error?: object) => {
    sent = []
    http.defaults.adapter = async (config) => {
      sent.push(config)
      const response = { status, statusText: '', headers: {}, config, data: { success: !error, error } }
      if (status >= 400) throw new AxiosError('failed', undefined, config, null, response)
      return response
    }
  }

  it('带上令牌，没登录就不带', async () => {
    answer(200)
    await http.get('/study-map')
    await signIn('anna')
    await http.get('/study-map')
    expect(sent.map((config) => config.headers.Authorization)).toEqual([undefined, 'Bearer token-of-anna'])
  })

  it('错误说成看得懂的话，并留下错误码', async () => {
    answer(503, { code: 'AI_UNAVAILABLE', message: 'upstream' })
    await expect(http.get('/x')).rejects.toMatchObject({ code: 'AI_UNAVAILABLE', message: expect.stringContaining('AI 暂时不可用') })
    answer(400, { code: 'VALIDATION_ERROR', message: '请填写单词' })
    await expect(http.get('/x')).rejects.toThrow('请填写单词')
    answer(409, { code: 'STEP_LOCKED', message: '这一关还没解锁' })
    await expect(http.get('/x')).rejects.toThrow('这一关还没解锁')
    http.defaults.adapter = async (config) => { throw new AxiosError('Network Error', 'ERR_NETWORK', config) }
    await expect(http.get('/x')).rejects.toThrow('连接不上服务器')
    http.defaults.adapter = async (config) => { throw new AxiosError('timeout', 'ECONNABORTED', config) }
    await expect(http.get('/x')).rejects.toThrow('响应超时')
  })

  it('登录失效只提醒现在这次登录', async () => {
    const expired = vi.fn()
    onSessionExpired(expired)
    answer(401, { code: 'UNAUTHORIZED', message: '' })
    await http.get('/x').catch(() => {})
    expect(expired).not.toHaveBeenCalled()
    await signIn('anna')
    await http.get('/x').catch(() => {})
    expect(expired).toHaveBeenCalledTimes(1)
    // An answer to a request of the login before must not sign out the new one.
    expired.mockClear()
    http.defaults.adapter = async (config) => {
      useAuthStore().renew('newer')
      throw new AxiosError('failed', undefined, config, null, { status: 401, statusText: '', headers: {}, config, data: {} })
    }
    await http.get('/x').catch(() => {})
    expect(expired).not.toHaveBeenCalled()
  })
})
