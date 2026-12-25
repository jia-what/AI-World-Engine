import { http, type ApiEnvelope } from './http'

export type CalendarView = {
  today: string
  checked: boolean
  total: number
  streak: number
  monthDays: string[]
}

export type Step = {
  number: number
  scenarioId: number
  title: string
  goal: string
  status: 'done' | 'locked' | 'ready' | 'started'
  instanceId: number | null
  hasPrep: boolean
  /** Building on the map */
  place: string
  tasks: { label: string; done: boolean }[]
}

export type StudyPath = {
  id: string
  title: string
  difficulty: string
  revision: number
  published: boolean
  steps: Step[]
}

export type PathDraft = Omit<StudyPath, 'id' | 'steps'> & { scenarioIds: number[] }

export async function attendance(submit = false) {
  return (await http.request<ApiEnvelope<CalendarView>>({
    method: submit ? 'POST' : 'GET', url: '/checkins',
  })).data.data
}

export async function studyPaths(admin = false) {
  return (await http.get<ApiEnvelope<StudyPath[]>>(admin ? '/admin/study-paths' : '/study-paths')).data.data
}

export async function enterStep(id: string, scenarioId: number) {
  return (await http.post<ApiEnvelope<number>>(`/study-paths/${id}/steps/${scenarioId}`)).data.data
}

export async function savePath(id: string, data: PathDraft) {
  return (await http.request<ApiEnvelope<string>>({
    method: id ? 'PUT' : 'POST', url: '/admin/study-paths' + (id ? '/' + id : ''), data,
  })).data.data
}
