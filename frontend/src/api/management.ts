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
  /** Has seen or skipped the introduction. Missing while the server is older than this page. */
  toured?: boolean
  /** Difficulty chosen in the introduction instead of taking the test */
  startLevel?: string | null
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
  /** Picture behind the conversation. Without one it is the room of the building. */
  room?: string | null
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
  /** Name of the learner who wrote it for themselves */
  owner?: string | null
}
/** `own`: what learners have written for themselves. They are in no other group. */
export type ScenarioStatus = 'published' | 'draft' | 'archived' | 'own'

export type ScenarioDetails = {
  scenarioId: number
  publishStatus: string
  versionNumber: number
  draft: ScenarioDraft
  owner?: string | null
  /** The sentence the learner wrote it from */
  idea?: string | null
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

/** The introduction is over. Without a level the one chosen before stays. */
export async function finishTour(level: string) {
  await http.put('/users/me/tour', { level: level || null })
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

/** Only for a draft that was never published or practised. */
export async function deleteScenario(id: number) {
  await http.delete(`/admin/scenarios/${id}`)
}

export type AdminLogGroup = 'scenario' | 'map' | 'question' | 'notice' | 'user' | 'settings'
export type AdminLog = { id: number; username: string; action: string; target: string; detail: string | null; createdAt: string }

export async function listAdminLogs(params: ListQuery<AdminLogGroup>) {
  return (await http.get<ApiEnvelope<ListPage<AdminLog, AdminLogGroup>>>('/admin/logs', { params })).data.data
}

export type SystemSettings = {
  /** Calls each account may make in a day, 0 for no limit */
  aiDailyLimit: number
  signUpOpen: boolean
  /** Goals a new account starts with */
  dailyTurns: number
  dailyReviews: number
  /** Whether learners may write scenarios for themselves, and how many in a day */
  ownScenarios: boolean
  ownDaily: number
}
export type SettingsPage = {
  settings: SystemSettings
  /** Null in demo mode */
  aiModel: string | null
  /** Without a mailbox, codes are only written to the log of the backend. */
  mailReady: boolean
}

export async function getSettings() {
  return (await http.get<ApiEnvelope<SettingsPage>>('/admin/settings')).data.data
}

export async function saveSettings(settings: SystemSettings) {
  return (await http.put<ApiEnvelope<SettingsPage>>('/admin/settings', settings)).data.data
}
