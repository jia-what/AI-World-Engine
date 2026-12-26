type Place = {
  name: string
  /** Where the roof starts in the picture, in percent. The sign with the level's name sits just above it. */
  top: number
  /** The same in the small picture on the big map, which is seen from higher up. */
  tip: number
  /** Middle of the door in the picture, in percent from the left and the top. */
  door: [number, number]
  /** Picture behind the conversation: `room-<room>.webp`. */
  room: string
  /** The conversation takes place in the street, so there is no door to go through. */
  outdoors?: boolean
  common?: boolean
}

/** Must list the same names as PLACES in ScenarioDraft.java. */
export const PLACES: Record<string, Place> = {
  coffee: { name: '咖啡店', top: 23, tip: 33, door: [53, 74], room: 'coffee' },
  directions: { name: '街角路口', top: 39.6, tip: 37, door: [58, 77], room: 'directions', outdoors: true },
  hotel: { name: '酒店', top: 5.9, tip: 15, door: [52, 76.5], room: 'hotel' },
  restaurant: { name: '餐厅', top: 30.4, tip: 32, door: [49.7, 77.6], room: 'restaurant' },
  airport: { name: '机场', top: 25, tip: 40, door: [56.5, 70], room: 'airport' },
  clothes: { name: '服装店', top: 20, tip: 27, door: [53, 74], room: 'clothes' },
  doctor: { name: '诊所', top: 25.5, tip: 35, door: [46.6, 77.6], room: 'doctor' },
  interview: { name: '办公楼', top: 13, tip: 18, door: [51.2, 74], room: 'interview' },
  // These share three rooms, so a new scenario never needs a picture of its own.
  library: { name: '图书馆', top: 24, tip: 33, door: [55, 72], room: 'hall' },
  station: { name: '火车站', top: 19.8, tip: 28, door: [52, 75.7], room: 'hall' },
  house: { name: '通用小屋', top: 35.9, tip: 35, door: [55.4, 74.8], room: 'parlour', common: true },
  thatch: { name: '茅草屋', top: 34.5, tip: 37, door: [55.4, 74], room: 'parlour', common: true },
  cabin: { name: '木屋', top: 28.3, tip: 32, door: [53, 75.7], room: 'parlour', common: true },
  mill: { name: '风车磨坊', top: 21, tip: 37, door: [50.6, 74], room: 'shop', common: true },
  row: { name: '联排小楼', top: 15.9, tip: 22, door: [50.2, 74], room: 'hall', common: true },
  market: { name: '帐篷集市', top: 31.9, tip: 36, door: [54, 73], room: 'shop', common: true },
}

/** The empty building site that shows where the next level will appear. */
export const SITE_TOP = 65.3

/** A place this version of the page has no picture for is shown as the plain house. */
export const placeKey = (place: string) => (place in PLACES ? place : 'house')

/** Name of the picture that a conversation at this place is shown in. */
export const roomOf = (place: string) => `room-${PLACES[placeKey(place)].room}`
