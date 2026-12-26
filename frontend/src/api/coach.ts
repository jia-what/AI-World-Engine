import { http, type ApiEnvelope } from './http'

/** usedTasks: tasks whose model answer was read; limit: how many a passed practice may have; free: passed before. */
export type Help = { usedTasks: string[]; limit: number; free: boolean }
/** starter: the first words of the model answer; example: all of it, once the learner has asked for it. */
export type Hint = { task: string; hint: string; starter: string | null; example: string | null; hintCount: number; help: Help }

export type LineComment = {
  sequenceNo: number
  correctionId: number
  correctedText: string
  explanation: string
  errorType: string | null
  source: 'llm' | 'mock'
  changed: boolean
  inReview: boolean
}

export async function getCoaching(instanceId: string) {
  const { data } = await http.get<ApiEnvelope<{ hintCount: number; help: Help; comments: LineComment[] }>>(
    `/instances/${instanceId}/coaching`)
  return data.data
}

export async function requestHint(instanceId: string) {
  const { data } = await http.post<ApiEnvelope<Hint>>(`/instances/${instanceId}/hints`)
  return data.data
}

export async function requestExample(instanceId: string) {
  const { data } = await http.post<ApiEnvelope<Hint>>(`/instances/${instanceId}/hints/example`)
  return data.data
}

export async function commentLine(instanceId: string, sequenceNo: number) {
  const { data } = await http.post<ApiEnvelope<LineComment>>(`/instances/${instanceId}/events/${sequenceNo}/comment`)
  return data.data
}
