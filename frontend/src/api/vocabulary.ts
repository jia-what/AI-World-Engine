import { http, type ApiEnvelope } from './http'

export type WordDraft = { word: string; meaning: string; example: string }

export type Word = {
  id: number
  word: string
  meaning: string
  example: string | null
  reviewCount: number
  dueDate: string | null
  /** 0 to 3: how far its plant has grown */
  stage: number
}

export type WordFilter = 'all' | 'due' | 'sprout' | 'leaf' | 'bud' | 'bloom'

export async function listWords(params: { keyword: string; filter: WordFilter; page: number; size: number }) {
  return (await http.get<ApiEnvelope<{ items: Word[]; counts: Record<WordFilter, number> }>>('/vocabulary', { params })).data.data
}

export async function saveWord(id: number | null, draft: WordDraft) {
  await http.request({
    method: id === null ? 'POST' : 'PUT', url: '/vocabulary' + (id === null ? '' : `/${id}`), data: draft,
  })
}

export async function deleteWord(id: number) {
  await http.delete(`/vocabulary/${id}`)
}
