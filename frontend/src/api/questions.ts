import { http, type ApiEnvelope } from './http'
import type { ListPage } from './management'

export type QuestionKind = 'use' | 'notice' | 'cloze' | 'dialogue'
/** Three or four options; `answer` counts from 0. */
export type BankQuestion = { prompt: string; options: string[]; answer: number; explanation: string }
/** A question of its own (kind "use", without a body), or a text with its questions */
export type QuestionUnit = { kind: QuestionKind; level: string; body: string | null; questions: BankQuestion[] }
export type ManagedUnit = QuestionUnit & {
  ref: string
  active: boolean
  /** Tests it was part of, and how its questions were answered in them */
  tests: number
  answers: number
  correct: number
}
export type QuestionFilter = 'active' | 'stopped'
export type QuestionQuery = { filter?: QuestionFilter; keyword?: string; level?: string; kind?: QuestionKind }
export type ImportCheck = { units: number; questions: number; problems: { row: number; text: string }[] }

export async function listQuestions(params: QuestionQuery & { page: number }) {
  return (await http.get<ApiEnvelope<ListPage<ManagedUnit, QuestionFilter>>>('/admin/questions', { params })).data.data
}

/** Resolves to true when the old unit was kept for past results and a new one took its place. */
export async function saveQuestion(ref: string | null, unit: QuestionUnit) {
  if (ref === null) {
    await http.post('/admin/questions', unit)
    return false
  }
  return (await http.put<ApiEnvelope<boolean>>(`/admin/questions/${ref}`, unit)).data.data
}

export async function useQuestionInTests(ref: string, active: boolean) {
  await http.put(`/admin/questions/${ref}/active`, { active })
}

export async function deleteQuestion(ref: string) {
  await http.delete(`/admin/questions/${ref}`)
}

/** Without `save` the file is only checked. With a problem in it nothing is stored either way. */
export async function importQuestions(file: File, save: boolean) {
  const form = new FormData()
  form.append('file', file)
  form.append('save', String(save))
  return (await http.post<ApiEnvelope<ImportCheck>>('/admin/questions/import', form)).data.data
}
