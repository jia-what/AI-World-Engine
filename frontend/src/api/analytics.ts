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
}

export type LearnerReport = {
  totals: {
    completedPractices: number
    completedScenarios: number
    turns: number
    hints: number
    words: number
    reviewCards: number
    masteredCards: number
  }
  reviews: { reviews: number; remembered: number }
  days: Day<'turns' | 'reviews' | 'corrections'>[]
  scenarios: ScenarioStats[]
  weakItems: { type: 'word' | 'correction'; text: string; detail: string; forgotten: number; reviews: number }[]
}

export type SiteReport = {
  totals: {
    users: number
    disabledUsers: number
    newUsers: number
    activeUsers: number
    publishedScenarios: number
    practices: number
    completedPractices: number
  }
  aiCalls: { total: number; failed: number; averageLatencyMs: number | null }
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
