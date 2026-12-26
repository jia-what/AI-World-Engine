import { http, type ApiEnvelope } from './http'
import type { ListPage } from './management'

export type NoticeSpan = { text: string; bold: boolean; link: string | null }
/** Paragraph, heading, or one point of a list */
export type NoticeBlock = { kind: 'p' | 'h' | 'ul' | 'ol'; spans: NoticeSpan[] }
export type Notice = { id: number; title: string; body: NoticeBlock[]; pinned: boolean; startsAt: string; read: boolean }

/** Without an end the notice stays. */
export type NoticeDraft = { title: string; body: NoticeBlock[]; pinned: boolean; startsAt: string; endsAt: string | null }
export type NoticeState = 'showing' | 'waiting' | 'ended'
export type ManagedNotice = NoticeDraft & { id: number; createdAt: string; readers: number; state: NoticeState }

export async function currentNotices() {
  return (await http.get<ApiEnvelope<Notice[]>>('/notices')).data.data
}

export async function markNoticeRead(id: number) {
  await http.post(`/notices/${id}/read`)
}

export async function listNotices(params: { page: number; filter?: NoticeState; keyword?: string }) {
  return (await http.get<ApiEnvelope<ListPage<ManagedNotice, NoticeState>>>('/admin/notices', { params })).data.data
}

export async function saveNotice(id: number | null, draft: NoticeDraft) {
  if (id === null) await http.post('/admin/notices', draft)
  else await http.put(`/admin/notices/${id}`, draft)
}

export async function deleteNotice(id: number) {
  await http.delete(`/admin/notices/${id}`)
}
