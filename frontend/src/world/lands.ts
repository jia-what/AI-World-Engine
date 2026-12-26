import type { Chapter, Season } from '../api/study'
import atlas from './chapter.json'
import data from './lands.json'

/** What blows across the screen: petals, spray, maple leaves or snow. */
export type Wind = 'petal' | 'wave' | 'red' | 'snow'

/** Every chapter has its own time of day, so the same four islands look different when they come round again. */
export type Hour = 'day' | 'dusk' | 'night'

/** All positions are percentages of the landscape picture. */
export type Land = {
  season: Season
  wind: Wind
  hour: Hour
  picture: string
  /** Where houses go: x, y, height. */
  plots: number[][]
  /** Where the traveller stops at each house: point of the road, then x and y beside it. */
  stand: number[][]
  /** The road from left to right: x, y, and size of one step there. */
  way: number[][]
  /** Trees that stand before the road: left, top, width, height, and in front of which height they stand. */
  front: number[][]
}

/** One for every season, in the order in which the islands of a chapter are visited. */
const LANDS = data as Omit<Land, 'hour'>[]

export const PLOTS = LANDS[0].plots.length
export const ISLANDS = LANDS.length

/** The maps of all chapters are counted through: island 0 of the second chapter is map 4. */
export const chapterOf = (map: number) => Math.floor(map / ISLANDS)
export const hourOf = (chapter: number) => (['day', 'dusk', 'night'] as const)[chapter % 3]
/** Everything out of doors is painted in each of the three lights. */
export const inLight = (name: string, hour: Hour) => (hour === 'day' ? name : `${name}-${hour}`)
export function landOf(map: number): Land {
  const land = LANDS[map % ISLANDS]
  const hour = hourOf(chapterOf(map))
  return { ...land, hour, picture: inLight(land.picture, hour) }
}
export const islandAt = (chapters: Chapter[], map: number) => chapters[chapterOf(map)].islands[map % ISLANDS]

const DIGITS = '零一二三四五六七八九'
function numeral(n: number): string {
  if (n < 10) return DIGITS[n]
  if (n < 100) return (n < 20 ? '' : DIGITS[Math.floor(n / 10)]) + '十' + (n % 10 ? DIGITS[n % 10] : '')
  return String(n)
}
/** 第一章 for index 0 */
export const chapterNumber = (index: number) => (index < 99 ? `第${numeral(index + 1)}章` : `第 ${index + 1} 章`)

/** The big map of a chapter comes in two shapes: wide, and tall for phones. Signs stand where no house can be. */
export const CHART = {
  wide: { picture: 'atlas', plots: atlas.atlas.map((isle) => isle.plots), signs: [[32, 39], [66.5, 27.5], [68, 77], [36.5, 90]] },
  tall: { picture: 'atlas-tall', plots: atlas.tall.map((isle) => isle.plots), signs: [[58, 17.8], [52, 36.6], [27, 63.3], [55, 93.6]] },
}
