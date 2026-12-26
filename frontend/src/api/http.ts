import axios from 'axios'
import { useAuthStore } from '../stores/auth'

export const http = axios.create({
  baseURL: '/api/v1',
  timeout: 60000,
})

http.interceptors.request.use((config) => {
  const auth = useAuthStore()
  if (auth.token) {
    config.headers.Authorization = `Bearer ${auth.token}`
  }
  return config
})

let sessionExpired = () => {}
/** The app decides where to go when the server no longer accepts the login. */
export function onSessionExpired(handler: () => void) {
  sessionExpired = handler
}

const FRIENDLY: Record<string, string> = {
  TURN_PROCESSING: '本次提交仍在处理中，请稍后点击确认/重试',
  TURN_RETRYABLE: '结果暂时无法确认，请使用原提交重试',
  IDEMPOTENCY_CONFLICT: '提交编号与原文不匹配，请刷新页面',
  FEEDBACK_PROCESSING: '反馈正在生成，请稍后检查',
  AI_UNAVAILABLE: 'AI 暂时不可用，请稍后重试（或切换到 mock 演示）',
  PROPOSAL_REJECTED: '本回合提案未通过校验，进度未更新，请换一种表达再试',
  INSTANCE_NOT_ACTIVE: '当前实例不可互动（可能已暂停或完成）',
  GOAL_REACHED: '沟通目标已达成，补充互动已用完，请完成情景',
  DUPLICATE_TURN: '重复提交，已返回之前的结果',
  UNAUTHORIZED: '登录已失效，请重新登录',
  FORBIDDEN: '无权访问该资源',
  NOT_FOUND: '资源不存在',
  CONFLICT: '操作冲突，请刷新后重试',
  VALIDATION_ERROR: '输入不合法',
}

http.interceptors.response.use(
  (response) => response,
  (error) => {
    const code = error.response?.data?.error?.code as string | undefined
    const serverMessage = error.response?.data?.error?.message as string | undefined
    const status = error.response?.status
    const accessError = status === 403 ? FRIENDLY.FORBIDDEN : status === 401 ? FRIENDLY.UNAUTHORIZED : undefined
    const validationMessage = code === 'VALIDATION_ERROR' ? serverMessage : undefined
    const unanswered = error.response ? undefined : error.code === 'ECONNABORTED' ? '服务器响应超时，请稍后重试' : '连接不上服务器，请检查网络后重试'
    const message = validationMessage || (code && FRIENDLY[code]) || serverMessage || accessError || unanswered || error.message || '请求失败'
    const err = new Error(message) as Error & { code?: string }
    err.code = code
    // Ignore late answers to requests that were sent before signing in again.
    const auth = useAuthStore()
    if (status === 401 && auth.token && error.config?.headers?.Authorization === `Bearer ${auth.token}`) sessionExpired()
    return Promise.reject(err)
  },
)

export type ApiEnvelope<T> = {
  success: boolean
  data: T
  error?: { code: string; message: string }
  requestId?: string
}

/** Saves an answer of the server as a file. The name comes from here, because the token has to go with the request. */
export async function download(url: string, name: string, params?: object) {
  let file: Blob
  try {
    file = (await http.get<Blob>(url, { params, responseType: 'blob' })).data
  } catch {
    // The reason is inside a blob here, and there is little a reader could do about it.
    throw new Error('文件没有下载成功，请重试')
  }
  const link = Object.assign(document.createElement('a'), { href: URL.createObjectURL(file), download: name })
  link.click()
  window.setTimeout(() => URL.revokeObjectURL(link.href), 10_000)
}
