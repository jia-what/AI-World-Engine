import type { Hour, Land } from './lands'
import { ease, JOURNEY, SeasonWind } from './SeasonWind'
import { play } from '../sound/effects'

type Parts = {
  view: HTMLElement
  /** The landscape with everything on it. The camera moves this element. */
  pano: HTMLElement
  /** Three pictures: standing, walking right, walking left. */
  hero: HTMLElement
  title: HTMLElement
  /** The light that comes out of a door. */
  light: HTMLElement
  wind: HTMLCanvasElement
}

type Point = { x: number; y: number }
/** A door on the map, in percent of the landscape. */
export type Door = Point & { outdoors: boolean }
type Passage = { door: Door; into: boolean; start: number; seconds: number; done: () => void }
type Walk = { from: number; to: number; start: number; seconds: number }
type Journey = {
  land: Land
  /** The light in which he sets out */
  from: Hour
  slot: number
  direction: 1 | -1
  start: number
  swapped: boolean
  arrived: boolean
  onSwap: () => void
  onArrive: () => void
}

const WALK_FRAMES = 16
const NARROW = 760
/** Radius of the solid middle of the light, in pixels of its own box. */
const LIGHT_CORE = 92
const clamp = (n: number, low: number, high: number) => Math.min(Math.max(n, low), Math.max(low, high))

/**
 * Moves the camera, the traveller and the wind over the map. Vue decides what stands on the map;
 * this class writes the positions directly, because they change with every frame.
 */
export class MapScene {
  /** Set while a page covers the map, so nothing unseen is drawn. */
  covered = false

  private readonly wind: SeasonWind
  private readonly calm = window.matchMedia('(prefers-reduced-motion: reduce)').matches
  private land: Land
  private slot: number
  /** Where the traveller is on the road. */
  private spot: number
  private facing: 1 | -1 = 1
  private walk: Walk | null = null
  private journey: Journey | null = null
  private passage: Passage | null = null
  /** The camera glides from `eye` to `target`. */
  private eye: Point | null = null
  private target: Point
  /** 1 when the camera is close to the selected house. */
  private closeness = 0
  private closeTo = 0
  private panoWidth = 0
  private lastFrame = 0
  private frame = 0
  /** Counts his steps, for their sound. */
  private foot = 0

  constructor(private readonly parts: Parts, land: Land, slot: number) {
    this.land = land
    this.slot = slot
    this.spot = land.stand[slot][0]
    this.target = this.viewOf(slot)
    this.wind = new SeasonWind(parts.wind)
    const tick = (now: number) => {
      this.frame = requestAnimationFrame(tick)
      this.advance(now)
      this.draw(now)
    }
    this.draw(performance.now())
    this.frame = requestAnimationFrame(tick)
  }

  destroy() {
    cancelAnimationFrame(this.frame)
  }

  get travelling() {
    return Boolean(this.journey && !this.journey.arrived)
  }

  loadWind() {
    return this.calm ? Promise.resolve() : this.wind.load()
  }

  /** Walks along the road to a house on this map, or only looks at it. */
  goTo(slot: number, walk: boolean) {
    this.slot = slot
    this.target = this.viewOf(slot)
    if (!walk) return
    const to = this.land.stand[slot][0]
    const distance = Math.abs(to - this.spot)
    if (distance < 0.01) return
    if (this.calm) {
      this.spot = to
      return
    }
    this.foot = 0
    this.walk = { from: this.spot, to, start: performance.now(), seconds: clamp(distance / 26, 0.55, 2.3) }
  }

  /** The camera closes in, the season of the next map blows across, and he walks on behind it. */
  travel(land: Land, slot: number, direction: 1 | -1, onSwap: () => void, onArrive: () => void) {
    this.walk = null
    if (this.calm) {
      this.settleOn(land, slot)
      onSwap()
      onArrive()
      return
    }
    this.foot = 0
    play('gust', 0, land.wind)
    this.journey = { land, from: this.land.hour, slot, direction, start: performance.now(), swapped: false, arrived: false, onSwap, onArrive }
  }

  /** One movement: while he walks to the house the camera already heads for the door, until its light fills the screen. */
  goIn(slot: number, door: Door) {
    this.goTo(slot, true)
    const there = this.walk?.seconds ?? 0
    if (!door.outdoors) play('door', there)
    play('light', there + 0.4)
    return this.pass(door, true, (this.walk?.seconds ?? 0) + 0.85)
  }

  /** The same movement backwards. */
  comeOut(door: Door) {
    play('out')
    return this.pass(door, false, 1.25)
  }

  private pass(door: Door, into: boolean, seconds: number) {
    return new Promise<void>((done) => {
      this.passage = { door, into, seconds, done, start: this.calm ? -Infinity : performance.now() }
    })
  }

  closeIn(close: boolean) {
    this.closeTo = close ? 1 : 0
  }

  skip() {
    if (this.journey) {
      this.journey.start = Math.min(this.journey.start, performance.now() - JOURNEY.arrive * 1000)
      return
    }
    if (this.passage) this.passage.start = -Infinity
    if (this.walk) this.spot = this.walk.to
    this.walk = null
    this.eye = { ...this.target }
    this.closeness = this.closeTo
  }

  slide(pixels: number) {
    if (this.travelling || !this.panoWidth) return
    const half = this.parts.view.clientWidth / 2 / this.panoWidth
    this.target = { ...this.target, x: clamp(clamp(this.target.x, half, 1 - half) + pixels / this.panoWidth, half, 1 - half) }
  }

  /** While dragging, the map stays under the finger instead of gliding after it. */
  drag(pixels: number) {
    this.slide(pixels)
    this.eye = { ...this.target }
  }

  private viewOf(slot: number): Point {
    const [x, y, size] = this.land.plots[slot]
    const { clientWidth: width, clientHeight: height } = this.parts.view
    const aim = { x: x / 100, y: (y + 5.2) / 100 }
    if (width <= NARROW) return aim
    // On a wide screen two positions show every house, a phone follows the traveller.
    // In between, as on an upright tablet, the view moves on until the whole house is inside.
    const room = Math.max(0, width / 2 / Math.max(height * 2, width) - size / 400 - 0.02)
    return { ...aim, x: clamp(x < 30 ? 0.4 : 0.62, aim.x - room, aim.x + room) }
  }

  private settleOn(land: Land, slot: number) {
    this.land = land
    this.slot = slot
    this.spot = land.stand[slot][0]
    this.target = this.viewOf(slot)
    this.eye = { ...this.target }
  }

  private advance(now: number) {
    const passed = Math.min(0.05, (now - (this.lastFrame || now)) / 1000)
    this.lastFrame = now

    const journey = this.journey
    if (journey) {
      const seconds = (now - journey.start) / 1000
      if (seconds >= JOURNEY.swap && !journey.swapped) {
        journey.swapped = true
        this.settleOn(journey.land, journey.slot)
        journey.onSwap()
      }
      if (seconds >= JOURNEY.arrive && !journey.arrived) {
        journey.arrived = true
        this.facing = journey.direction
        journey.onArrive()
      }
      if (seconds >= JOURNEY.end) this.journey = null
    }

    if (this.walk) {
      const { from, to, start, seconds } = this.walk
      const part = Math.min(1, (now - start) / 1000 / seconds)
      const gentle = part < 0.5 ? 2 * part ** 2 : 1 - 2 * (1 - part) ** 2
      this.facing = to > from ? 1 : -1
      this.spot = part === 1 ? to : from + (to - from) * (0.35 * gentle + 0.65 * part)
      if (part === 1) this.walk = null
    }

    if (this.eye) {
      const share = this.calm ? 1 : 1 - Math.exp(-passed * 8.5)
      for (const axis of ['x', 'y'] as const) {
        const left = this.target[axis] - this.eye[axis]
        this.eye[axis] = Math.abs(left) < 0.0006 ? this.target[axis] : this.eye[axis] + left * share
      }
    }
    const step = this.calm ? 1 : passed / 0.5
    this.closeness += clamp(this.closeTo - this.closeness, -step, step)

    const passage = this.passage
    if (passage && (now - passage.start) / 1000 >= passage.seconds) {
      // Having gone in, the light stays until this page is gone.
      if (!passage.into) this.passage = null
      passage.done()
    }
  }

  /** Place on the road: x, y and size of a step there. */
  private roadAt(spot: number) {
    const { way, stand } = this.land
    const index = clamp(Math.floor(spot), 0, way.length - 2)
    const part = spot - index
    const point = way[index].map((value, i) => value + (way[index + 1][i] - value) * part)
    // Near a house he leaves the middle of the road and stops at the door.
    for (const [at, x, y] of stand) {
      const near = ease(5, 0, Math.abs(spot - at))
      point[0] += x * near
      point[1] += y * near
    }
    return point
  }

  /** Draws one moment. Everything follows from the clock, so it does not matter how many frames are shown. */
  private draw(now: number) {
    const { view, pano, title } = this.parts
    const width = view.clientWidth
    const height = view.clientHeight
    if (!width || !height) return
    this.eye ??= { ...this.target }
    const narrow = width <= NARROW
    const panoWidth = Math.max(height * (narrow ? 1.38 : 1) * 2, width)
    const panoHeight = panoWidth / 2
    this.panoWidth = panoWidth
    const left = clamp(width / 2 - this.eye.x * panoWidth, width - panoWidth, 0)
    // On a phone the sign above the house has to stay clear of the bars at the top.
    const top = clamp(narrow ? height * 0.455 + 44 - this.eye.y * panoHeight : (height - panoHeight) / 2, height - panoHeight, 0)

    const journey = this.journey
    const seconds = journey ? (now - journey.start) / 1000 : 0
    const [x, y, size] = this.drawHero(now, seconds)

    // Close in on the traveller while he changes maps, on the house before he goes in.
    const zoomed = journey ? ease(0, 0.95, seconds) * (1 - ease(1.95, 3.4, seconds)) : ease(0, 1, this.closeness)
    const house = this.land.plots[this.slot]
    const strength = journey ? Math.min(narrow ? 2.4 : 3, (narrow ? 3.9 : 4.9) / size) : 1.75
    let zoom = strength ** zoomed
    const focusX = ((journey ? x : house[0]) / 100) * panoWidth
    const focusY = ((journey ? y - size * 1.6 : house[1] - 8) / 100) * panoHeight
    const centre = (from: number, to: number, screen: number, full: number) =>
      clamp(from + (to - from) * zoomed, screen / 2 / zoom, full - screen / 2 / zoom)
    let centreX = centre(width / 2 - left, focusX, width, panoWidth)
    let centreY = centre(height / 2 - top, focusY, height, panoHeight)
    const passage = this.passage
    if (passage) {
      const passed = clamp((now - passage.start) / 1000, 0, passage.seconds)
      const part = passed / passage.seconds
      const push = (passage.into ? part : 1 - part) ** 2.2
      const turned = ease(0, 0.4, push)
      const doorX = (passage.door.x / 100) * panoWidth
      const doorY = (passage.door.y / 100) * panoHeight
      zoom *= 5 ** push
      centreX = clamp(centreX + (doorX - centreX) * turned, width / 2 / zoom, panoWidth - width / 2 / zoom)
      centreY = clamp(centreY + (doorY - centreY) * turned, height / 2 / zoom, panoHeight - height / 2 / zoom)
      const lit = passage.into ? clamp((passed - passage.seconds) / 0.62 + 1, 0, 1) : 1 - clamp(passed / 0.75, 0, 1)
      this.drawLight(lit, passage.door.outdoors, width / 2 + (doorX - centreX) * zoom, height / 2 + (doorY - centreY) * zoom)
      // He steps through the door just before the light covers it.
      if (!passage.door.outdoors) {
        const { style } = this.parts.hero
        style.opacity = (Number(style.opacity) * (1 - ease(0.1, 0.45, lit))).toFixed(2)
      }
    } else this.parts.light.style.opacity = '0'
    pano.style.width = `${panoWidth}px`
    pano.style.height = `${panoHeight}px`
    pano.style.setProperty('--map-height', `${panoHeight}px`)
    pano.style.transform = `translate(${(width / 2 - centreX * zoom).toFixed(2)}px,${(height / 2 - centreY * zoom).toFixed(2)}px) scale(${zoom.toFixed(4)})`

    title.style.opacity = journey ? (ease(2.35, 2.8, seconds) * (1 - ease(3.8, 4.35, seconds))).toFixed(3) : '0'
    title.style.transform = `translateY(${((1 - ease(2.35, 2.95, seconds)) * 18).toFixed(1)}px)`

    if (this.calm) return
    if (this.covered) this.wind.clear()
    else {
      const gust = journey && { to: journey.land, from: journey.from, direction: journey.direction, seconds }
      this.wind.draw(now, this.land, gust, width, height)
      // The gust passes in front of the buttons, the drifting leaves behind them.
      this.parts.wind.style.zIndex = gust && seconds < 3 ? '350' : '250'
    }
  }

  /** `part` runs from a glow in the door to a screen full of light. In the street the whole picture brightens instead. */
  private drawLight(part: number, outdoors: boolean, doorX: number, doorY: number) {
    const { view, light } = this.parts
    const width = view.clientWidth
    const height = view.clientHeight
    const x = outdoors ? width / 2 : doorX
    const y = outdoors ? height / 2 : doorY
    const full = (Math.hypot(Math.max(x, width - x), Math.max(y, height - y)) * 1.08) / LIGHT_CORE
    const size = outdoors ? full : 0.12 + full * part ** 2.4
    light.style.opacity = (outdoors ? part : Math.min(1, part * 5)).toFixed(3)
    light.style.transform = `translate(${x.toFixed(1)}px,${y.toFixed(1)}px) scale(${size.toFixed(3)})`
  }

  private drawHero(now: number, seconds: number) {
    const { hero } = this.parts
    const journey = this.journey
    const pace = 11
    let spot = this.spot
    let facing = this.facing
    let walking = Boolean(this.walk)
    if (journey && seconds < JOURNEY.swap) {
      spot += journey.direction * (seconds < 0.25 ? pace * seconds ** 2 * 2 : pace * (seconds - 0.125))
      facing = journey.direction
      walking = true
    } else if (journey && seconds < 3.35) {
      const left = 3.35 - seconds
      spot -= journey.direction * (left < 0.35 ? (pace * left ** 2) / 0.7 : pace * (left - 0.175))
      facing = journey.direction
      walking = true
    }
    const point = this.roadAt(spot)
    const [x, y, size] = point
    // The road winds, so walking on may mean going left on the screen.
    const right = this.roadAt(spot + facing * 0.8)[0] >= x
    const push = journey ? ease(0.75, 1.35, seconds) * (1 - ease(1.9, 2.8, seconds)) : 0
    Object.assign(hero.style, {
      left: `${x}%`,
      top: `${y}%`,
      height: `${(size * 4.66).toFixed(2)}%`,
      zIndex: String(Math.round(y)),
      opacity: '1',
      transform: `translate(-50%,-78%) rotate(${((right ? 6 : -6) * push).toFixed(2)}deg)`,
    })
    const [standing, toRight, toLeft] = Array.from(hero.children) as HTMLElement[]
    standing.style.visibility = walking ? 'hidden' : 'visible'
    toRight.style.visibility = walking && right ? 'visible' : 'hidden'
    toLeft.style.visibility = walking && !right ? 'visible' : 'hidden'
    if (walking) {
      // Two steps in one round of the pictures
      const foot = Math.floor(((now / 1000) * 27) / (WALK_FRAMES / 2))
      if (foot !== this.foot) play('step', 0, this.land.wind)
      this.foot = foot
      const step = Math.floor((now / 1000) * 27) % WALK_FRAMES
      ;(right ? toRight : toLeft).style.transform = `translateX(${(-step * 100) / (WALK_FRAMES + 1)}%)`
    }
    return point
  }
}
