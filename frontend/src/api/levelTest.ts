import { http, type ApiEnvelope } from './http'

export type LevelQuestion = { number: number; prompt: string; options: string[] }

export type LevelResult = {
  testId: number
  level: string
  correct: number
  total: number
  finishedAt: string
  scores: { level: string; correct: number; total: number; passed: boolean }[]
  questions: (LevelQuestion & { level: string; answer: number; chosen: number | null; explanation: string })[]
  paths: { id: string; title: string; difficulty: string }[]
  scenarios: { id: number; title: string; difficulty: string }[]
}

export async function getLevelOverview() {
  return (await http.get<ApiEnvelope<{ unfinished: boolean; latest: LevelResult | null }>>('/level-tests/latest')).data.data
}

/** Returns the unfinished test if there is one. */
export async function startLevelTest() {
  return (await http.post<ApiEnvelope<{ testId: number; questions: LevelQuestion[] }>>('/level-tests')).data.data
}

export async function submitLevelTest(testId: number, answers: (number | null)[]) {
  return (await http.post<ApiEnvelope<LevelResult>>(`/level-tests/${testId}/submission`, { answers })).data.data
}
