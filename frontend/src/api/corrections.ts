import { http, type ApiEnvelope } from './http'

export type SentenceCorrection = {
  id: number
  originalText: string
  correctedText: string
  explanation: string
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

export async function listCorrections(beforeId: number | null) {
  const { data } = await http.get<ApiEnvelope<{
    items: SentenceCorrection[]
    nextBeforeId: number | null
  }>>('/corrections', { params: beforeId === null ? undefined : { beforeId } })
  return data
}
