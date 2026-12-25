import { http, type ApiEnvelope } from './http'

export type WordDraft = { word: string; meaning: string; example: string }

export type Word = {
  id: number
  word: string
  meaning: string
  example: string | null
  reviewCount: number
  dueDate: string | null
}

export async function listWords(keyword: string, page: number) {
  return (await http.get<ApiEnvelope<{ items: Word[]; hasMore: boolean }>>('/vocabulary', {
    params: { keyword, page },
  })).data.data
}

export async function saveWord(id: number | null, draft: WordDraft) {
  await http.request({
    method: id === null ? 'POST' : 'PUT', url: '/vocabulary' + (id === null ? '' : `/${id}`), data: draft,
  })
}

export async function deleteWord(id: number) {
  await http.delete(`/vocabulary/${id}`)
}
