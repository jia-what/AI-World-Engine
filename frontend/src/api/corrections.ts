import { http, type ApiEnvelope } from './http'

export type SentenceCorrection = {
  id: number
  originalText: string
  correctedText: string
  explanation: string
  /** See MISTAKES; empty when nothing was changed */
  errorType: string | null
  source: 'llm' | 'mock'
  createdAt: string
  inReview: boolean
}

export async function submitCorrection(payload: { clientRequestId: string; text: string }) {
  const { data } = await http.post<ApiEnvelope<SentenceCorrection>>('/corrections', payload)
  return data
}

export async function setCorrectionReview(id: number, inReview: boolean) {
  await http.request({ method: inReview ? 'POST' : 'DELETE', url: `/corrections/${id}/review` })
}

/** Out of the book for good, and out of the review with it. */
export async function deleteCorrection(id: number) {
  await http.delete(`/corrections/${id}`)
}

/** `types` counts all sentences of each kind, `type` chooses which of them are listed. */
export async function listCorrections(page: number, size: number, type?: string) {
  return (await http.get<ApiEnvelope<{ items: SentenceCorrection[]; total: number; types: { type: string; total: number }[] }>>('/corrections', {
    params: { page, size, type },
  })).data.data
}
