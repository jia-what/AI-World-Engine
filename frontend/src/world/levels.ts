import type { Chapter, Step } from '../api/study'
import { ISLANDS } from './lands'

export type Level = {
  /** Position on the whole journey */
  index: number
  /** Every island is a map, counted through all chapters. */
  map: number
  /** Plot on the map, counted from 0 */
  slot: number
  key: string
  step: Step
  /** "next" marks the one level to continue with; "open" ones can be entered as well. */
  state: 'done' | 'next' | 'open' | 'locked'
}

/** Lines up the levels of all islands, in the order the server lists them. */
export function toLevels(chapters: Chapter[]): Level[] {
  const steps = chapters.flatMap((chapter, c) => chapter.islands.flatMap((island, i) =>
    island.steps.map((step) => ({ map: c * ISLANDS + i, step }))))
  const levels = steps.map(({ map, step }, index) => ({
    index,
    map,
    slot: step.plot - 1,
    key: String(step.scenarioId),
    step,
    state: step.status === 'done' ? 'done' : step.status === 'locked' ? 'locked' : 'open',
  } as Level))
  // An unfinished conversation comes first, then the first open one.
  const next = levels.find((level) => level.step.status === 'started')
      ?? levels.find((level) => level.state === 'open')
  if (next) next.state = 'next'
  return levels
}

/** Where the traveller stops when he comes to a map. */
export function firstStop(levels: Level[], map: number) {
  const here = levels.filter((level) => level.map === map)
  return here.find((level) => level.state === 'next') ?? here.find((level) => level.state === 'open')
    ?? here.filter((level) => level.state === 'done').pop() ?? here[0]
}
