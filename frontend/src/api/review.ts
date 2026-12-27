import { http, type ApiEnvelope } from './http'

export type Rating = 'again' | 'hard' | 'good' | 'easy'

export type ReviewItem = {
  cardId: number
  type: 'correction' | 'word'
  itemId: number
  reviewCount: number
  /** 0 to 3: how far the plant of a word has grown */
  stage: number
  originalText: string | null
  /** Kind of mistake in a sentence */
  errorType: string | null
  meaning: string | null
  example: string | null
}

export type ReviewToday = { dueCount: number; reviewedCount: number; items: ReviewItem[] }

export type ReviewResult = {
  /** The same as the stored answer; short forms and punctuation do not matter */
  matched: boolean
  /** Right, in these words or in others */
  accepted: boolean
  /** What the model says about an answer in other words, empty when it could not be asked */
  note: string | null
  answer: string
  explanation: string | null
  intervals: Record<Rating, number>
}

/** How much of each kind is due, and the next day with something to review. */
export type ReviewSummary = { words: number; sentences: number; reviewedCount: number; nextDate: string | null }

export async function getReviewSummary() {
  return (await http.get<ApiEnvelope<ReviewSummary>>('/reviews/summary')).data.data
}

/** Everything that is due, or only one kind of it. */
export async function reviewToday(type?: ReviewItem['type']) {
  return (await http.get<ApiEnvelope<ReviewToday>>('/reviews/today', { params: { type } })).data.data
}

export async function checkAnswer(cardId: number, answer: string) {
  return (await http.post<ApiEnvelope<ReviewResult>>(`/reviews/${cardId}/check`, { answer })).data.data
}

export async function rateCard(cardId: number, payload: { answer: string; rating: Rating; reviewCount: number }) {
  return (await http.post<ApiEnvelope<{ nextDate: string; dueCount: number; stage: number }>>(
    `/reviews/${cardId}/rating`, payload,
  )).data.data
}
