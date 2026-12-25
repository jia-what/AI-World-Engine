/** `top` is where the roof starts in the picture, in percent. The sign with the level's name sits just above it. */
type Place = { name: string; top: number; common?: boolean }

/** Must list the same names as PLACES in ScenarioDraft.java. */
export const PLACES: Record<string, Place> = {
  coffee: { name: '咖啡店', top: 23 },
  directions: { name: '街角路口', top: 39.6 },
  hotel: { name: '酒店', top: 5.9 },
  restaurant: { name: '餐厅', top: 30.4 },
  airport: { name: '机场', top: 25 },
  clothes: { name: '服装店', top: 20 },
  doctor: { name: '诊所', top: 25.5 },
  interview: { name: '办公楼', top: 13 },
  library: { name: '图书馆', top: 24 },
  station: { name: '火车站', top: 19.8 },
  house: { name: '通用小屋', top: 35.9, common: true },
  thatch: { name: '茅草屋', top: 34.5, common: true },
  cabin: { name: '木屋', top: 28.3, common: true },
  mill: { name: '风车磨坊', top: 21, common: true },
  row: { name: '联排小楼', top: 15.9, common: true },
  market: { name: '帐篷集市', top: 31.9, common: true },
}

/** The empty building site that shows where the next level will appear. */
export const SITE_TOP = 65.3

/** A place this version of the page has no picture for is shown as the plain house. */
export const placeKey = (place: string) => (place in PLACES ? place : 'house')
