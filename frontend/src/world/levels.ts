import type { Step, StudyPath } from '../api/study'
import { LEVELS_PER_MAP } from './lands'

export type Level = {
  /** Position on the journey: six levels to a map. */
  index: number
  map: number
  slot: number
  key: string
  path: StudyPath
  step: Step
  /** "next" marks the one level to continue with; "open" ones can be entered as well. */
  state: 'done' | 'next' | 'open' | 'locked'
}

/** Puts the steps of all paths on one road, in the order the server lists them. */
export function toLevels(paths: StudyPath[], recommended: string[]): Level[] {
  const levels = paths.flatMap((path) => path.steps.map((step) => ({ path, step }))).map(({ path, step }, index) => ({
    index,
    map: Math.floor(index / LEVELS_PER_MAP),
    slot: index % LEVELS_PER_MAP,
    key: `${path.id}:${step.scenarioId}`,
    path,
    step,
    state: step.status === 'done' ? 'done' : step.status === 'locked' ? 'locked' : 'open',
  } as Level))
  // An unfinished conversation comes first, then the path that suits the level test, then the first open one.
  const next = levels.find((level) => level.step.status === 'started')
    ?? levels.find((level) => level.state === 'open' && recommended.includes(level.path.id))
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
