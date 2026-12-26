import { http, type ApiEnvelope } from './http'
import type { ScenarioItem } from './learning'

/** A scenario the learner has written from one sentence. Nobody else sees it, except administrators. */
export type OwnScenario = ScenarioItem & {
  /** The sentence it was written from */
  idea: string
  learnerRole: string
  aiRole: string
  communicationGoal: string
  /** False after an administrator has taken it down */
  open: boolean
  practices: number
}
export type OwnShelf = {
  items: OwnScenario[]
  limit: number
  /** False while administrators do not allow new ones */
  open: boolean
  daily: number
  /** How many can still be written today */
  left: number
  /** Without a model every sentence leads to the same example. */
  sample: boolean
}

export async function myScenarios() {
  return (await http.get<ApiEnvelope<OwnShelf>>('/my/scenarios')).data.data
}

/** The new one takes the place of `replaces`. */
export async function writeScenario(idea: string, replaces: number | null) {
  return (await http.post<ApiEnvelope<OwnScenario>>('/my/scenarios', { idea, replaces }, { timeout: 200000 })).data.data
}

export async function removeScenario(id: number) {
  await http.delete(`/my/scenarios/${id}`)
}
