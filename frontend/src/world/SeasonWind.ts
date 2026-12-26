import type { Hour, Land, Wind } from './lands'
import { loadPicture } from './pictures'

/** Seconds after the start of a journey. The wind covers the whole screen at `swap`. */
export const JOURNEY = { swap: 1.6, arrive: 3.4, end: 4.6 }

/** Goes from 0 to 1 while x goes from a to b, starting and stopping gently. */
export function ease(a: number, b: number, x: number) {
  const t = Math.min(1, Math.max(0, (x - a) / (b - a)))
  return t * t * t * (t * (6 * t - 15) + 10)
}

/** `to` is the land whose season blows, `from` the light in which the journey began. */
export type Gust = { to: Land; from: Hour; direction: 1 | -1; seconds: number }

type Speck = {
  /** When it passes the middle of the screen, relative to the change of maps. */
  delay: number
  height: number
  /** 0 is far away and small, 1 is close, large and fast. */
  depth: number
  shape: number
  spin: number
  flip: number
  phase: number
  sway: number
}

const SNOWFLAKES = 460
const DROPS = 300
const LEAVES = 150
/** How many are always in the air */
const DRIFTING: Record<Wind, number> = { petal: 22, wave: 4, red: 11, snow: 90 }
const COVER: Record<Wind, string> = { petal: '#f0a9bd', wave: '#3fb4c8', red: '#a63c26', snow: '#dbe7f1' }
const BANKS: Record<Wind, string> = { petal: 'bank-petal', wave: 'bank-wave', red: 'bank-red', snow: 'drift' }
/** What the light of the evening lays over leaves and snow, and how much of it. */
const SHADE: Record<Hour, [colour: string, share: number]> = { day: ['#000', 0], dusk: ['#d0673f', 0.26], night: ['#17285f', 0.5] }
const FIREFLIES = 16
/** Cells of the leaf picture, row by row: 0 to 7 are maple leaves, 8 to 12 green leaves, 13 and 14 pink and white petals. */
const LEAF: Record<Wind, [from: number, count: number]> = { petal: [13, 2], wave: [8, 5], red: [0, 8], snow: [0, 0] }

/** The same scatter every time. Only the clock moves it, so any moment can be drawn directly. */
function scatter(): Speck[] {
  let seed = 20261
  const random = () => (seed = (seed * 16807) % 2147483647) / 2147483647
  return Array.from({ length: SNOWFLAKES }, () => ({
    delay: (random() + random() + random() - 1.5) * 0.85 + 0.14,
    height: random(),
    depth: random() ** 2.2,
    shape: random(),
    spin: (random() - 0.5) * 9,
    flip: 3 + random() * 6,
    phase: random() * 6.28,
    sway: 0.02 + random() * 0.07,
  }))
}

function softDot(colour: string) {
  const dot = Object.assign(document.createElement('canvas'), { width: 64, height: 64 })
  const context = dot.getContext('2d')!
  const light = context.createRadialGradient(32, 32, 0, 32, 32, 32)
  light.addColorStop(0, '#fff')
  light.addColorStop(0.42, `${colour}f0`)
  light.addColorStop(1, `${colour}00`)
  context.fillStyle = light
  context.fillRect(0, 0, 64, 64)
  return dot
}

/** Petals, spray, leaves or snow on a canvas above the map: a few all the time, a wall of them between two maps. */
export class SeasonWind {
  private readonly specks = scatter()
  private readonly dot = softDot('#ffffff')
  private readonly spark = softDot('#e2ff7a')
  private readonly pictures: Record<string, ImageBitmap | HTMLImageElement> = {}
  /** Pictures the graphics card has not seen yet. */
  private unseen: (ImageBitmap | HTMLImageElement)[] = []
  private empty = true

  constructor(private readonly canvas: HTMLCanvasElement) {}

  /** The pictures total about 2 MB, so they are fetched after the map itself. */
  async load() {
    await Promise.allSettled(['blown', ...Object.values(BANKS)].map(async (name) => {
      if (this.pictures[name]) return
      const image = await loadPicture(name)
      const bitmap = await createImageBitmap(image).catch(() => image)
      this.pictures[name] = bitmap
      this.unseen.push(bitmap)
      // Shrunk while drawing, the outline of a small leaf would break up into dots.
      if (name === 'blown') this.pictures.small = await createImageBitmap(image, { resizeWidth: 512, resizeHeight: 128, resizeQuality: 'high' }).catch(() => bitmap)
    }))
  }

  clear() {
    if (this.empty) return
    this.empty = true
    this.canvas.getContext('2d')!.clearRect(0, 0, this.canvas.width, this.canvas.height)
  }

  draw(now: number, here: Land, gust: Gust | null, width: number, height: number) {
    const density = Math.min(1.5, window.devicePixelRatio || 1)
    const [w, h] = [Math.round(width * density), Math.round(height * density)]
    if (this.canvas.width !== w || this.canvas.height !== h) Object.assign(this.canvas, { width: w, height: h })
    const context = this.canvas.getContext('2d')!
    context.setTransform(density, 0, 0, density, 0, 0)
    context.clearRect(0, 0, width, height)
    this.empty = false
    const unit = Math.min(1.15, Math.max(0.7, height / 800))

    // Drawing a picture once, invisibly, avoids a stutter in the first gust.
    const next = gust ? undefined : this.unseen.pop()
    if (next) {
      context.globalAlpha = 0.004
      context.drawImage(next, 0, 0, width, height)
    }

    const seconds = gust?.seconds ?? 0
    const calmness = !gust ? 1 : seconds < JOURNEY.swap ? 1 - ease(0, 0.6, seconds) : ease(2.6, 3.8, seconds)
    if (calmness > 0.01) this.drift(context, now / 1000, here.wind, calmness, unit, width, height)
    if (gust) this.blow(context, gust, unit, width, height)
    // On the way into the next chapter the light changes while the leaves cover the screen.
    const turned = gust ? ease(1.1, 2.1, seconds) : 1
    if (gust) this.shade(context, gust.from, 1 - turned, width, height)
    this.shade(context, gust ? gust.to.hour : here.hour, turned, width, height)
    if (here.hour === 'night' && (here.wind === 'petal' || here.wind === 'red')) this.glow(context, now / 1000, calmness, unit, width, height)
    context.globalAlpha = 1
  }

  /** Colours only what has been drawn; the map behind the canvas has its own light. */
  private shade(context: CanvasRenderingContext2D, hour: Hour, part: number, width: number, height: number) {
    const [colour, share] = SHADE[hour]
    if (!share || part < 0.01) return
    context.save()
    context.globalCompositeOperation = 'source-atop'
    context.globalAlpha = share * part
    context.fillStyle = colour
    context.fillRect(0, 0, width, height)
    context.restore()
  }

  /** Fireflies: each wanders around its place and lights up now and then. */
  private glow(context: CanvasRenderingContext2D, time: number, alpha: number, unit: number, width: number, height: number) {
    for (const { shape, height: level, depth, phase, flip } of this.specks.slice(100, 100 + FIREFLIES)) {
      const light = Math.max(0, Math.sin(time * (0.5 + flip * 0.08) + phase)) ** 1.5 * alpha
      if (light < 0.02) continue
      const x = (shape + 0.03 * Math.sin(time * 0.31 + phase) + 0.012 * Math.sin(time * 1.1 + flip)) * width
      const y = (0.4 + 0.52 * level + 0.03 * Math.cos(time * 0.43 + flip)) * height
      const radius = (3 + 3 * depth) * unit
      context.globalAlpha = 0.22 * light
      context.drawImage(this.spark, x - radius * 4, y - radius * 4, radius * 8, radius * 8)
      context.globalAlpha = light
      context.drawImage(this.spark, x - radius, y - radius, radius * 2, radius * 2)
    }
  }

  private drift(context: CanvasRenderingContext2D, time: number, here: Wind, alpha: number, unit: number,
    width: number, height: number) {
    for (const speck of this.specks.slice(0, DRIFTING[here])) {
      const { depth, phase } = speck
      const fall = (0.05 + 0.05 * depth) * (here === 'snow' ? 1.5 : 1)
      const across = speck.shape * 5 - time * 0.018 * (1 + depth) + 0.02 * Math.sin(time * 0.9 + phase)
      const x = ((((across % 1.1) + 1.1) % 1.1) - 0.05) * width
      const y = (((speck.height * 7 + time * fall) % 1.2) - 0.1) * height
      if (here === 'snow') {
        this.flake(context, x, y, (1.8 + depth * 4.5) * unit, 1, 0, 0.9 * alpha)
      } else {
        this.leaf(context, speck, here, x, y, (here === 'petal' ? 13 + 15 * depth : 24 + 26 * depth) * unit, time * speck.spin * 0.12 + phase,
          0.35 + 0.65 * Math.abs(Math.cos(time * speck.flip * 0.2 + phase)), alpha)
      }
    }
  }

  private blow(context: CanvasRenderingContext2D, gust: Gust, unit: number, width: number, height: number) {
    const { to: { wind }, seconds } = gust
    const sign = -gust.direction
    const passed = seconds - JOURNEY.swap

    // Behind the leaves, a plain wash closes any gap at the moment the maps change.
    const wash = ease(1.3, 1.53, seconds) * (1 - ease(1.67, 1.9, seconds))
    if (wash > 0) {
      context.globalAlpha = wash
      context.fillStyle = COVER[wind]
      context.fillRect(0, 0, width, height)
    }

    const bank = this.pictures[BANKS[wind]]
    if (bank) {
      for (const [size, slowness, flip, lift] of [[2.5, 0.72, -1, 0.05], [2.9, 0.66, 1, -0.04]]) {
        const n = passed / slowness
        if (Math.abs(n) >= 1) continue
        const bankWidth = Math.max(width * size, height * 2.35)
        context.save()
        context.globalAlpha = 1
        context.translate(width / 2 + sign * ((bankWidth + width) / 2) * (0.85 * n + 0.15 * n ** 3),
          height / 2 + height * (lift + 0.05 * Math.sin(seconds * 5 + size)))
        context.scale(-sign, flip)
        context.drawImage(bank, -bankWidth / 2, -bankWidth / 4, bankWidth, bankWidth / 2)
        context.restore()
      }
    }

    for (const speck of this.specks.slice(0, wind === 'snow' ? SNOWFLAKES : wind === 'wave' ? DROPS : LEAVES)) {
      const { depth, phase } = speck
      const time = passed - speck.delay
      const speed = width * (0.75 + 1.1 * depth) + 420 + 700 * depth
      const x = width / 2 + sign * time * speed
      const y = (speck.height * 1.1 - 0.05 + speck.sway * Math.sin(time * 5 + phase) + time * 0.1) * height
      if (wind === 'snow' || wind === 'wave') {
        if (x < -160 || x > width + 160) continue
        this.flake(context, x, y + Math.abs(time) * time * speed * 0.05, (2.2 + 26 * depth ** 2 + 5 * depth) * unit,
          1.5 + 2.6 * (1 - depth), sign * 0.17, (0.95 - 0.35 * depth) * (0.7 + 0.3 * speck.shape))
        continue
      }
      const size = (30 + (wind === 'petal' ? 130 : 250) * depth) * unit
      if (x < -size || x > width + size) continue
      const turn = phase + time * speck.spin
      const flat = 0.3 + 0.7 * Math.abs(Math.cos(time * speck.flip + phase))
      // Fast leaves in front leave a short trail.
      for (const step of depth > 0.3 ? [2, 1] : []) {
        this.leaf(context, speck, wind, x - sign * speed * 0.009 * step, y, size, turn - speck.spin * 0.012 * step,
          flat, 0.22)
      }
      this.leaf(context, speck, wind, x, y, size, turn, flat, 1)
    }
  }

  private flake(context: CanvasRenderingContext2D, x: number, y: number, radius: number, stretch: number,
    turn: number, alpha: number) {
    context.save()
    context.globalAlpha = alpha
    context.translate(x, y)
    context.rotate(turn)
    context.drawImage(this.dot, -radius * stretch, -radius, 2 * radius * stretch, 2 * radius)
    context.restore()
  }

  private leaf(context: CanvasRenderingContext2D, speck: Speck, wind: Wind, x: number, y: number, size: number,
    turn: number, flat: number, alpha: number) {
    const sheet = (size < 80 && this.pictures.small) || this.pictures.blown
    if (!sheet) return
    const [from, count] = LEAF[wind]
    const place = from + Math.floor(((speck.shape * 7.3) % 1) * count)
    const cell = sheet.height / 2
    context.save()
    context.globalAlpha = alpha
    context.translate(x, y)
    context.rotate(turn)
    context.scale(1, flat)
    context.drawImage(sheet, (place % 8) * cell, Math.floor(place / 8) * cell, cell, cell, -size / 2, -size / 2, size, size)
    context.restore()
  }
}
