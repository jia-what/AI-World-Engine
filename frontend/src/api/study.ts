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
  /** Where the house stands on the map, 1 to 6 along the road */
  plot: number
  scenarioId: number
  title: string
  goal: string
  status: 'done' | 'locked' | 'ready' | 'started'
  instanceId: number | null
  hasPrep: boolean
  /** Building on the map */
  place: string
  /** Its own picture behind the conversation, see world/places.ts */
  room?: string | null
  tasks: { label: string; done: boolean }[]
  /** Difficulty of the conversation in progress */
  level: string | null
  /** Difficulties this scenario was passed at */
  passedLevels: string[]
  /** What it trains most, if somebody has decided: grammar, words or tone */
  focus?: string | null
}

export type Season = 'spring' | 'summer' | 'autumn' | 'winter'
export type Island = { season: Season; title: string; steps: Step[] }
/** One big map with an island for every season */
export type Chapter = { id: number; title: string; islands: Island[] }

/** The level to pass before this one, or nothing when it is open or not on the map. */
export function levelBefore(chapters: Chapter[], scenarioId: number) {
  for (const chapter of chapters) {
    const steps = chapter.islands.flatMap((island) => island.steps)
    const at = steps.findIndex((item) => item.scenarioId === scenarioId)
    if (at >= 0) return steps[at].status === 'locked' ? steps[at - 1]?.title : undefined
  }
}

/** The map as the administrator arranges it. `open` is false while a scenario is taken down. */
export type PlacedHouse = { plot: number; scenarioId: number; title: string; place: string; open: boolean }
export type WholeMap = {
  /** Number of the last save. An arrangement made from an older map is refused. */
  revision: number
  chapters: { id: number; title: string; islands: { season: Season; title: string; houses: PlacedHouse[] }[] }[]
  /** Published scenarios that have no plot yet */
  waiting: { scenarioId: number; title: string; place: string }[]
}
export type MapDraft = {
  revision: number
  /** `id` is null for a chapter that is opened now. A chapter that is missing is given up. */
  chapters: { id: number | null; title: string; islands: { title: string; houses: { plot: number; scenarioId: number }[] }[] }[]
}

export async function attendance(submit = false) {
  return (await http.request<ApiEnvelope<CalendarView>>({
    method: submit ? 'POST' : 'GET', url: '/checkins',
  })).data.data
}

export async function studyMap() {
  return (await http.get<ApiEnvelope<Chapter[]>>('/study-map')).data.data
}

/** `skill` is the weakness it is meant for, null when it is simply the next one on the way. */
export type Recommendation = { scenarioId: number; title: string; place: string; island: string; skill: string | null; reason: string }

/** An extra on every page that shows it, so a failure only means that there is none. `except`: the level just finished. */
export async function recommendedLevel(except?: number) {
  return http.get<ApiEnvelope<Recommendation | null>>('/study-map/next', { params: { except } }).then((res) => res.data.data, () => null)
}

/** Another level than that of the conversation in progress starts again. Without one a passed step opens its last conversation. */
export async function enterStep(scenarioId: number, level?: string) {
  return (await http.post<ApiEnvelope<number>>(`/study-map/${scenarioId}`, level && { level })).data.data
}

export async function wholeMap() {
  return (await http.get<ApiEnvelope<WholeMap>>('/admin/study-map')).data.data
}

export async function saveMap(draft: MapDraft) {
  return (await http.put<ApiEnvelope<WholeMap>>('/admin/study-map', draft)).data.data
}
