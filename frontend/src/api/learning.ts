import { http, type ApiEnvelope } from './http'

export async function register(payload: {
  username: string
  password: string
  email: string
  /** From the mail to that address */
  code: string
}) {
  const { data } = await http.post<ApiEnvelope<{ userId: number; username: string; role: string }>>(
    '/auth/register',
    payload,
  )
  return data
}

export type Credentials = { username: string; password: string; captchaId: string; captcha: string }

export async function login(payload: Credentials) {
  const { data } = await http.post<
    ApiEnvelope<{
      accessToken: string
      tokenType: string
      expiresIn: number
      user: { userId: number; username: string; role: string; stamp: string }
    }>
  >('/auth/login', payload)
  return data
}

export async function listScenarios() {
  const { data } = await http.get<ApiEnvelope<{ items: ScenarioItem[] }>>('/scenarios')
  return data
}

export async function getScenario(scenarioId: number | string) {
  const { data } = await http.get<ApiEnvelope<ScenarioDetail>>(`/scenarios/${scenarioId}`)
  return data
}

/** level: A1 to C1 */
export async function createInstance(scenarioId: number, level: string) {
  const { data } = await http.post<ApiEnvelope<{ instanceId: number } & Record<string, unknown>>>(
    '/instances',
    { scenarioId, level },
  )
  return data
}

export type LearningInstance = {
  instanceId: number
  scenarioTitle?: string
  lifecycleStatus: string
  lastInteractedAt?: string
  startedAt?: string
  completedAt?: string
  /** false: finished with too much help */
  passed?: boolean | null
  level: string
}

export type LearningStatistics = {
  totalInstances: number
  completedInstances: number
  correctionCount: number
}

export async function getLearningStatistics() {
  const { data } = await http.get<ApiEnvelope<LearningStatistics>>('/instances/stats')
  return data
}

export async function listInstances(params: { status?: string; page: number; size: number }) {
  return (await http.get<ApiEnvelope<{ items: LearningInstance[]; total: number }>>('/instances', { params })).data.data
}

export const LIFECYCLE_LABELS: Record<string, string> = {
  active: '进行中',
  paused: '已暂停',
  completed: '已完成',
  abandoned: '已放弃',
}

export async function changeLifecycle(instanceId: number | string, action: 'pause' | 'resume' | 'abandon') {
  const { data } = await http.post<ApiEnvelope<{ lifecycleStatus: string }>>(`/instances/${instanceId}/${action}`)
  return data.data
}

export async function getInstance(instanceId: number | string) {
  const { data } = await http.get<
    ApiEnvelope<{
      instanceId: number
      scenarioId: number
      title?: string
      place?: string
      room?: string | null
      level: string
      lifecycleStatus?: string
      passed?: boolean | null
      stateVersion?: number
      communicationGoal?: string
      learnerRole?: string
      aiRole?: string
      taskProgress?: Record<string, unknown>
      taskLabels?: { key: string; label: string }[]
      facts?: Record<string, unknown>
      completionStatus?: string
      maxExtraTurns?: number
      extraTurnsUsed?: number
      extraTurnsRemaining?: number
      canContinue?: boolean
      hasEarlierEvents?: boolean
      nextBeforeSequenceNo?: number | null
      recentEvents?: CommittedEvent[]
    }>
  >(`/instances/${instanceId}`)
  return data
}

export type CommittedEvent = {
  sequenceNo: number
  eventType?: string
  inputText?: string | null
  presentationText?: string | null
  stateVersionAfter?: number
  createdAt?: string
}

export async function getEarlierEvents(instanceId: number | string, beforeSequenceNo: number) {
  const { data } = await http.get<ApiEnvelope<{
    items: CommittedEvent[]
    hasMore: boolean
    nextBeforeSequenceNo: number | null
  }>>(`/instances/${instanceId}/events`, { params: { beforeSequenceNo } })
  return data
}

export async function submitTurn(
  instanceId: number | string,
  payload: { clientTurnKey: string; inputText: string },
) {
  const { data } = await http.post<ApiEnvelope<Record<string, unknown>>>(
    `/instances/${instanceId}/turns`,
    payload,
  )
  return data
}

export async function completeInstance(instanceId: number | string) {
  const { data } = await http.post<ApiEnvelope<LearningFeedback>>(`/instances/${instanceId}/complete`)
  return data
}

export async function getFeedback(instanceId: number | string) {
  const { data } = await http.get<ApiEnvelope<LearningFeedback>>(`/instances/${instanceId}/feedback`)
  return data
}

export async function retryFeedback(instanceId: number | string) {
  const { data } = await http.post<ApiEnvelope<LearningFeedback>>(`/instances/${instanceId}/feedback/retry`)
  return data
}

export type LearningFeedback = {
  status?: string
  goalCompletionSummary?: string
  strengths?: string[]
  /** Summaries from before there were scores have neither type nor explanation. */
  improvements?: { original?: string; suggestion?: string; type?: string | null; explanation?: string }[]
  scores?: { skill: string; stars: number; reason: string }[]
  /** "rules" when no model was used */
  source?: string | null
  helpfulMark?: string | null
  /** Only right after finishing: it was the learner's very first conversation. */
  first?: boolean
  disclaimer?: string
}

export type ScenarioItem = {
  scenarioId: number
  title: string
  summary: string
  difficulty: string
  topic: string
  place: string
  /** Its own picture behind the conversation, see world/places.ts */
  room?: string | null
  communicationGoal?: string
  /** Where it stands on the map, counted from 1. Missing without a place there. */
  chapter?: number
  chapterTitle?: string
}

export type ScenarioDetail = ScenarioItem & {
  learnerRole?: string
  aiRole?: string
  background?: string
  openingPreview?: string
}
