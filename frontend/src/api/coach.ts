import { http, type ApiEnvelope } from './http'

export type Hint = { task: string; hint: string; example: string | null; hintCount: number }

export type LineComment = {
  sequenceNo: number
  correctionId: number
  correctedText: string
  explanation: string
  source: 'llm' | 'mock'
  changed: boolean
  inReview: boolean
}

export async function getCoaching(instanceId: string) {
  const { data } = await http.get<ApiEnvelope<{ hintCount: number; comments: LineComment[] }>>(
    `/instances/${instanceId}/coaching`)
  return data.data
}

export async function requestHint(instanceId: string) {
  const { data } = await http.post<ApiEnvelope<Hint>>(`/instances/${instanceId}/hints`)
  return data.data
}

export async function commentLine(instanceId: string, sequenceNo: number) {
  const { data } = await http.post<ApiEnvelope<LineComment>>(`/instances/${instanceId}/events/${sequenceNo}/comment`)
  return data.data
}
