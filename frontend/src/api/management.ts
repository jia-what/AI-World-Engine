import { http, type ApiEnvelope } from './http'

export type Profile = {
  userId: number
  username: string
  email: string | null
  role: string
  createdAt: string
}

export type AccountSummary = Omit<Profile, 'email'> & { status: string }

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
  openingText: string
  rules: Record<string, unknown>
  initialState: Record<string, unknown>
  completionRules: Record<string, unknown>
  /** Building on the map. Without one the server assigns or keeps it. */
  place: string | null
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
}

export type ScenarioDetails = {
  scenarioId: number
  publishStatus: string
  versionNumber: number
  draft: ScenarioDraft
}

type Page<T> = { items: T[]; hasMore: boolean }

export async function getProfile() {
  return (await http.get<ApiEnvelope<Profile>>('/users/me')).data.data
}

export async function updateProfile(email: string | null) {
  return (await http.put<ApiEnvelope<Profile>>('/users/me', { email })).data.data
}

export async function listAccounts(page: number) {
  return (await http.get<ApiEnvelope<Page<AccountSummary>>>('/admin/users', { params: { page } })).data.data
}

export async function changeAccountStatus(id: number, status: 'active' | 'disabled') {
  await http.put(`/admin/users/${id}/status`, { status })
}

export async function listAdminScenarios(page: number) {
  return (await http.get<ApiEnvelope<Page<ScenarioSummary>>>('/admin/scenarios', { params: { page } })).data.data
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
export async function generateScenario(theme: string, difficulty: string) {
  const response = await http.post<ApiEnvelope<{ scenario: ScenarioDetails; prepCount: number; sample: boolean }>>(
    '/admin/scenarios/generate', { theme, difficulty }, { timeout: 200000 })
  return response.data.data
}

export async function changeScenarioStatus(id: number, status: 'published' | 'archived') {
  return (await http.put<ApiEnvelope<ScenarioDetails>>(`/admin/scenarios/${id}/status`, { status })).data.data
}
