import { http, type ApiEnvelope } from './http'

export type PrepKind = 'word' | 'sentence' | 'culture'

/**
 * word: content = word, note = example. sentence: content = English, note = usage.
 * culture: content = title, note = text, no meaning.
 * band: basic, middle or high; null when it suits every difficulty.
 */
export type PrepItem = { kind: PrepKind; content: string; meaning: string | null; note: string | null; band: string | null }

export type ScenarioPrep = {
  scenarioId: number
  title: string
  goal: string
  items: (PrepItem & { saved: boolean })[]
}

export type PrepMaterial = { scenarioId: number; title: string; revision: number; items: PrepItem[] }

/** Without a level everything is returned. */
export async function getPrep(scenarioId: number | string, level?: string) {
  return (await http.get<ApiEnvelope<ScenarioPrep>>(`/scenarios/${scenarioId}/prep`, { params: { level } })).data.data
}

export async function getPrepMaterial(scenarioId: number) {
  return (await http.get<ApiEnvelope<PrepMaterial>>(`/admin/scenarios/${scenarioId}/prep`)).data.data
}

export async function savePrepMaterial(scenarioId: number, revision: number, items: PrepItem[]) {
  return (await http.put<ApiEnvelope<PrepMaterial>>(
    `/admin/scenarios/${scenarioId}/prep`, { revision, items },
  )).data.data
}
