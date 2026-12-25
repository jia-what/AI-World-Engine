import { http, type ApiEnvelope } from './http'

export type Rating = 'again' | 'hard' | 'good' | 'easy'

export type ReviewItem = {
  cardId: number
  type: 'correction' | 'word'
  reviewCount: number
  originalText: string | null
  meaning: string | null
  example: string | null
}

export type ReviewToday = { dueCount: number; reviewedCount: number; items: ReviewItem[] }

export type ReviewResult = {
  matched: boolean
  answer: string
  explanation: string | null
  intervals: Record<Rating, number>
}

export async function reviewToday() {
  return (await http.get<ApiEnvelope<ReviewToday>>('/reviews/today')).data.data
}

export async function checkAnswer(cardId: number, answer: string) {
  return (await http.post<ApiEnvelope<ReviewResult>>(`/reviews/${cardId}/check`, { answer })).data.data
}

export async function rateCard(cardId: number, payload: { answer: string; rating: Rating; reviewCount: number }) {
  return (await http.post<ApiEnvelope<{ nextDate: string; dueCount: number }>>(
    `/reviews/${cardId}/rating`, payload,
  )).data.data
}
