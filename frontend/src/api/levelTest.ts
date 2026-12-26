import { http, type ApiEnvelope } from './http'

/** use: a sentence of its own; cloze: a text with gaps; notice: something short to read; dialogue: read aloud. */
export type LevelKind = 'use' | 'cloze' | 'notice' | 'dialogue'
export type LevelQuestion = { number: number; prompt: string; options: string[] }
export type LevelPart<T> = { kind: LevelKind; level: string | null; body: string | null; questions: T[] }
export type LevelPaper = { testId: number; stage: number; parts: LevelPart<LevelQuestion>[] }

export type LevelResult = {
  testId: number
  level: string
  correct: number
  total: number
  finishedAt: string
  /** false when the learner could not hear the dialogues, which then did not count. */
  listening: boolean
  skills: { name: 'use' | 'reading' | 'listening'; correct: number; total: number }[]
  /** Tests from before there were stages have a single stage 0. */
  stages: { stage: number; level: string | null; correct: number; total: number }[]
  /** answer and explanation are null for questions that were left blank. */
  parts: LevelPart<LevelQuestion & { answer: number | null; chosen: number | null; explanation: string | null }>[]
}

export async function getLevelOverview() {
  return (await http.get<ApiEnvelope<{ unfinished: boolean; latest: LevelResult | null }>>('/level-tests/latest')).data.data
}

/** Returns the current stage of the unfinished test if there is one. */
export async function startLevelTest() {
  return (await http.post<ApiEnvelope<LevelPaper>>('/level-tests')).data.data
}

/** Clears the unfinished test. Earlier results stay. */
export async function abandonLevelTest() {
  await http.delete('/level-tests/unfinished')
}

/** Hands in one stage. The answer holds either the next stage or the result. */
export async function submitLevelStage(paper: LevelPaper, answers: (number | null)[], listening: boolean) {
  return (await http.post<ApiEnvelope<{ paper: LevelPaper | null; result: LevelResult | null }>>(
    `/level-tests/${paper.testId}/stages/${paper.stage}`, { answers, listening })).data.data
}
