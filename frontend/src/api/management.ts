import { http, type ApiEnvelope } from './http'

export type Profile = {
  userId: number
  username: string
  /** With its middle covered */
  email: string | null
  role: string
  createdAt: string
  /** Name of the picture on the learner's stamp */
  stamp: string
  dailyTurns: number
  dailyReviews: number
}

export type AccountSummary = Pick<Profile, 'userId' | 'username' | 'role' | 'createdAt' | 'stamp'> & {
  status: string
  practices: number
  /** Last day with a conversation, a review or a correction */
  lastStudy: string | null
}
export type AccountFilter = 'learner' | 'admin' | 'disabled'

export type ScenarioTask = {
  /** Null for a task that has not been saved yet */
  key: string | null
  label: string
  description: string
  example: string
  optional: boolean
}

export type ScenarioDraft = {
  versionId: number | null
  title: string
  summary: string
  difficulty: string
  topic: string
  background: string
  learnerRole: string
  aiRole: string
  communicationGoal: string
  /** First line of the AI by band: basic, middle, high */
  openings: Record<string, string>
  boundary: string
  surprises: string[]
  tasks: ScenarioTask[]
  /** Building on the map. Without one the server assigns or keeps it. */
  place: string | null
  /** What it trains most: grammar, words or tone */
  focus?: string | null
}

export type ScenarioSummary = {
  scenarioId: number
  title: string
  difficulty: string
  topic: string
  publishStatus: string
  versionId: number | null
  versionNumber: number | null
  generated: boolean
  place: string
  prepItems: number
  practices: number
  /** It has a place on the big map. */
  onMap: boolean
}
export type ScenarioStatus = 'published' | 'draft' | 'archived'

export type ScenarioDetails = {
  scenarioId: number
  publishStatus: string
  versionNumber: number
  draft: ScenarioDraft
}

/** One page of a list, with the number of rows behind every filter. */
export type ListPage<T, F extends string> = { items: T[]; counts: Record<F | 'all', number>; size: number }
type ListQuery<F extends string> = { page: number; filter?: F; keyword?: string }

export async function getProfile() {
  return (await http.get<ApiEnvelope<Profile>>('/users/me')).data.data
}

export async function updateProfile(changes: Pick<Profile, 'stamp' | 'dailyTurns' | 'dailyReviews'>) {
  return (await http.put<ApiEnvelope<Profile>>('/users/me', changes)).data.data
}

/** Returns the token to go on with: all older ones stop working. */
export async function changePassword(currentPassword: string, newPassword: string) {
  return (await http.put<ApiEnvelope<{ accessToken: string }>>('/users/me/password', { currentPassword, newPassword })).data.data.accessToken
}

export async function listAccounts(params: ListQuery<AccountFilter>) {
  return (await http.get<ApiEnvelope<ListPage<AccountSummary, AccountFilter>>>('/admin/users', { params })).data.data
}

export async function changeAccountStatus(id: number, status: 'active' | 'disabled') {
  await http.put(`/admin/users/${id}/status`, { status })
}

export async function listAdminScenarios({ filter, ...params }: ListQuery<ScenarioStatus>) {
  return (await http.get<ApiEnvelope<ListPage<ScenarioSummary, ScenarioStatus>>>('/admin/scenarios',
    { params: { ...params, status: filter } })).data.data
}

export async function getAdminScenario(id: number) {
  return (await http.get<ApiEnvelope<ScenarioDetails>>(`/admin/scenarios/${id}`)).data.data
}

export async function saveScenario(id: number | null, draft: ScenarioDraft) {
  const response = id === null
    ? await http.post<ApiEnvelope<ScenarioDetails>>('/admin/scenarios', draft)
    : await http.put<ApiEnvelope<ScenarioDetails>>(`/admin/scenarios/${id}`, draft)
  return response.data.data
}

/** `sample` is true when the server runs without a model and returned its fixed example. */
export type GeneratedScenario = { scenario: ScenarioDetails; prepCount: number; sample: boolean }

export async function generateScenario(title: string, idea: string, place: string | null) {
  return (await http.post<ApiEnvelope<GeneratedScenario>>(
    '/admin/scenarios/generate', { title, idea, place }, { timeout: 200000 })).data.data
}

/** Whether a draft would be the fixed example. */
export async function generatesSample() {
  return (await http.get<ApiEnvelope<{ sample: boolean }>>('/admin/scenarios/generate')).data.data.sample
}

export async function changeScenarioStatus(id: number, status: 'published' | 'archived') {
  return (await http.put<ApiEnvelope<ScenarioDetails>>(`/admin/scenarios/${id}/status`, { status })).data.data
}
