import data from './lands.json'

export type Season = 'green' | 'red' | 'snow'

/** All positions are percentages of the landscape picture. */
export type Land = {
  name: string
  /** What blows across the screen when the traveller arrives here. */
  wind: Season
  picture: string
  /** Where houses go: x, y, height. */
  plots: number[][]
  /** Where the traveller stops at each house: point of the road, then x and y beside it. */
  stand: number[][]
  /** The road from left to right: x, y, size of one step there, and how far trees hide it (0 to 1). */
  way: number[][]
}

const LANDS = data as Land[]

export const LEVELS_PER_MAP = LANDS[0].plots.length
export const LANDS_PER_REGION = LANDS.length

/** With more levels than the three landscapes hold, the journey goes round again. */
export const landOf = (map: number) => LANDS[map % LANDS.length]

export function mapName(map: number) {
  const round = Math.floor(map / LANDS.length)
  return landOf(map).name + (round ? ` ${round + 1}` : '')
}

/** The three landscapes can always be visited, even before they have levels. */
export const mapCount = (levels: number) => Math.max(LANDS.length, Math.ceil(levels / LEVELS_PER_MAP))
