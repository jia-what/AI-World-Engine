import { http, type ApiEnvelope } from './http'

export type Day<K extends string> = { date: string; counts: Record<K, number> }

export type ScenarioStats = {
  scenarioId: number
  title: string
  difficulty: string
  started: number
  completed: number
  abandoned: number
  turns: number
  hints: number
  place: string
  /** The highest difficulty it was passed at */
  passedLevel: string | null
}

export type LearnerReport = {
  totals: {
    completedPractices: number
    passedScenarios: number
    turns: number
    hints: number
    words: number
    reviewCards: number
    masteredCards: number
  }
  reviews: { reviews: number; remembered: number }
  days: Day<'turns' | 'reviews' | 'corrections'>[]
  scenarios: ScenarioStats[]
  /** Average stars of the last ten conversations */
  skills: { skill: string; average: number; total: number }[]
  /** Corrected sentences by kind of mistake, the most frequent first, with the latest one as an example */
  mistakes: { type: string; total: number; original: string; corrected: string }[]
  weakItems: { type: 'word' | 'correction'; text: string; detail: string; forgotten: number; reviews: number }[]
}

/** How far the learner is with the goals of the day. */
export type Today = { turns: number; turnGoal: number; reviews: number; reviewGoal: number; dueReviews: number; studyDays: number }

/** What is missing. With nothing left to review the goal counts as reached. */
export const missing = (today: Today) => ({
  turns: Math.max(0, today.turnGoal - today.turns),
  reviews: Math.max(0, Math.min(today.dueReviews, today.reviewGoal - today.reviews)),
})

export async function getToday() {
  return (await http.get<ApiEnvelope<Today>>('/analytics/today')).data.data
}

export type SiteReport = {
  totals: {
    users: number
    disabledUsers: number
    newUsers: number
    activeUsers: number
    publishedScenarios: number
    draftScenarios: number
    practices: number
    completedPractices: number
  }
  aiCalls: { total: number; failed: number; averageLatencyMs: number | null }
  /** What the calls were for, the most frequent first. `tokens` stays 0 in demo mode. */
  aiKinds: { kind: 'turn' | 'feedback' | 'hint' | 'correction' | 'draft' | 'own' | 'review'; total: number; failed: number; averageLatencyMs: number | null; tokens: number }[]
  days: Day<'activeUsers' | 'started' | 'aiCalls'>[]
  scenarios: ScenarioStats[]
}

export async function getLearnerReport(days: number) {
  return (await http.get<ApiEnvelope<LearnerReport>>('/analytics', { params: { days } })).data.data
}

export async function getSiteReport(days: number) {
  return (await http.get<ApiEnvelope<SiteReport>>('/admin/analytics', { params: { days } })).data.data
}

export function percent(part: number, whole: number) {
  return whole ? `${Math.round((part / whole) * 100)}%` : '—'
}
