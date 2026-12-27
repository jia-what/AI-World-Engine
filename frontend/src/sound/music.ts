import type { Hour } from '../world/lands'
import { roomTone, type Desk } from './desk'
import { sample, tidy } from './instruments'
import { BAR, scoreOf, TUNES, type Bar, type Instrument, type Layer, type Tune, type TuneName } from './tunes'

type Event = { at: number; instrument: Instrument; note: number; gain: number; length: number; side: number }

/** Later chapters are played in the evening and at night: slower, and softer at the top. */
const LIGHT: Record<Hour, { pace: number; bright: number }> = {
  day: { pace: 1, bright: 9000 }, dusk: { pace: 0.93, bright: 4200 }, night: { pace: 0.86, bright: 2600 },
}
const VOICES: Record<Instrument, number> = {
  guitar: 0.23, kalimba: 0.24, marimba: 0.24, bells: 0.17, keys: 0.2, piano: 0.24, flute: 0.115, ocarina: 0.12, strings: 0.07, cello: 0.13, bass: 0.24, pad: 0.05,
  kick: 0.3, brush: 0.1, shaker: 0.07, block: 0.08, bird: 0.085, wave: 0.2, owl: 0.04, wind: 0.07,
}
/** These sound as long as they are held. The others are struck once and ring on. */
const HELD: Partial<Record<Instrument, number>> = { pad: 1.3, strings: 0.45, cello: 0.24, flute: 0.16, ocarina: 0.12 }
const DRUMS: Instrument[] = ['kick', 'brush', 'shaker', 'block', 'bird', 'wave', 'owl', 'wind']

type Add = (instrument: Instrument, at: number, note: number, gain?: number, length?: number, side?: number) => void
type Chord = { bass: number; low: number; middle: number; high: number; tones: number[]; bar: number }
type Play = (add: Add, chord: Chord) => void
const beat = (add: Add, instrument: Instrument, times: number[], gain: number, side = 0, note = 60) => times.forEach((at, i) => add(instrument, at, note, i % 2 ? gain * 0.8 : gain, 1, side))
const soft: Play = (add, { tones }) => tones.forEach((note, i) => add('pad', 0, note, 0.9, 8, (i - 1) * 0.4))

/** What the groups play in one bar. Times and lengths are eighths. */
const LAYERS: Record<TuneName, Partial<Record<Layer, Play>>> = {
  spring: {
    pick: (add, { low, middle, high }) => [low, high, middle, high, low + 12, high, middle, high].forEach((note, at) => add('guitar', at, note, at % 4 ? 0.6 : 0.85, 3, -0.3)),
    // The bass skips instead of walking.
    bass: (add, { bass }) => { add('bass', 0, bass, 0.95, 2); add('bass', 3, bass + 12, 0.45, 1); add('bass', 4, bass + 7, 0.7, 2); add('bass', 7, bass + 12, 0.4, 1) },
    mallets: (add, { low, high, bar }) => (bar % 2 ? [[1, high], [3, low + 12], [6, high]] : [[3, high], [5, low + 12]]).forEach(([at, note]) => add('kalimba', at, note + 12, 0.32, 2, 0.4)),
    pad: soft,
    drums: (add) => { beat(add, 'kick', [0, 4], 0.7); beat(add, 'brush', [2, 6], 0.7, 0.1); beat(add, 'shaker', [1, 3, 5, 7], 0.8, 0.3) },
    nature: (add, { bar }) => { add('bird', 1 + (bar * 3) % 5, 60 + bar * 7, 1, 8, 0.6); if (bar % 2) add('bird', 6, 63 + bar * 5, 0.6, 8, -0.7) },
  },
  summer: {
    mallets: (add, { low, middle, high }) => [low, middle, high, low + 12, middle, high, low + 12, high].forEach((note, at) => add('marimba', at, note + 12, [0, 3, 6].includes(at) ? 0.75 : 0.42, 1, 0.3)),
    pick: (add, { tones }) => [2, 4, 5, 7].forEach((at) => tones.forEach((note, i) => add('guitar', at + i * 0.05, note + 12, at === 4 ? 0.42 : 0.3, 0.9, -0.35))),
    bass: (add, { bass }) => { add('bass', 0, bass, 1, 2); add('bass', 3, bass, 0.75, 2); add('bass', 6, bass + 7, 0.75, 1.5) },
    pad: soft,
    drums: (add) => { beat(add, 'kick', [0, 3, 4], 0.85); beat(add, 'brush', [2, 6], 0.95, 0.1); beat(add, 'shaker', [0, 1, 2, 3, 4, 5, 6, 7], 0.8, -0.3); beat(add, 'block', [3, 6], 0.7, 0.5, 79) },
    nature: (add, { bar }) => { if (bar % 3 === 0) add('wave', 0, 60, 1, 20, bar % 2 ? 0.3 : -0.3) },
  },
  autumn: {
    // Bass, chord, bass, chord: a slow country dance
    pick: (add, { tones }) => [2, 6].forEach((at) => tones.forEach((note, i) => add('piano', at + i * 0.03, note, at === 2 ? 0.34 : 0.27, 1, 0.25))),
    bass: (add, { bass, bar }) => { add('bass', 0, bass, 0.95, 2.5); add('bass', 4, bass + 7, 0.7, 2); if (bar % 4 === 3) add('bass', 7, bass + 5, 0.4, 1) },
    mallets: (add, { high, low, bar }) => { if (bar % 2) { add('keys', 5, high + 12, 0.4, 2, 0.45); add('keys', 7, low + 12, 0.34, 2, 0.45) } },
    pad: soft,
    drums: (add) => { beat(add, 'kick', [0, 5], 0.5); beat(add, 'brush', [2, 6], 0.45, 0.1) },
    nature: (add, { bar }) => { if (bar % 4 === 1) add('owl', 2, 60, 1, 8, bar % 8 === 1 ? 0.6 : -0.6) },
  },
  winter: {
    pick: (add, { bass, low, middle, high }) => [bass + 12, low, middle, high, low + 12, high, middle, low].forEach((note, at) => add('piano', at, note, at ? 0.34 : 0.5, 4, -0.15)),
    bass: (add, { bass }) => add('bass', 0, bass, 0.65, 7),
    mallets: (add, { low, high, bar }) => (bar % 2 ? [[2, high], [5, low + 12]] : [[7, high]]).forEach(([at, note]) => add('bells', at, note + 12, 0.28, 4, 0.5)),
    pad: soft,
    nature: (add, { bar }) => { if (bar % 2 === 0) add('wind', 0, 60 + (bar % 3), 1, 24, bar % 4 ? 0.5 : -0.5) },
  },
  room: {
    pick: (add, { tones }) => {
      tones.forEach((note, i) => add('keys', 0.06 * i, note, 0.55, 6, -0.2))
      tones.slice(1).forEach((note, i) => add('keys', 3 + 0.06 * i, note, 0.32, 4, -0.2))
    },
    bass: (add, { bass, bar }) => { add('bass', 0, bass, 0.8, 5); add('bass', 5, bass + (bar % 2 ? 7 : 0), 0.45, 3) },
    mallets: (add, { tones, bar }) => { if (bar % 2) add('kalimba', 5, tones.at(-1)! + 12, 0.35, 3, 0.3) },
    pad: soft,
  },
}

/** Where the melody stands. Only the melody has an echo. */
const LEAD = 0.12

function eventsOf(name: TuneName, { index, chord, part, melody, counter, rise }: Bar): Event[] {
  const out: Event[] = []
  const add: Add = (instrument, at, note, gain = 1, length = 4, side = 0) => { out.push({ at, instrument, note, gain, length, side }) }
  const tones = chord?.tones ?? [60, 64, 67]
  // Whoever plays without a melody may come forward.
  const alone = !part.lead && name !== 'room'
  const here = { bass: chord?.bass ?? 48, low: tones[0], middle: tones[1], high: tones[2], tones, bar: index }
  for (const layer of part.with) if (chord || layer === 'nature') LAYERS[name][layer]?.(alone && layer !== 'nature' ? (instrument, at, note, gain = 1, length, side) => add(instrument, at, note, gain * 1.7, length, side) : add, here)
  part.lead?.forEach((instrument, second) => melody.forEach(({ at, length, note }) => add(instrument, at, instrument === 'cello' ? note - 12 : note, (at ? 0.92 : 1) * (second ? 0.5 : 0.9 + 0.12 * rise), length, second ? -0.25 : LEAD)))
  if (part.counter) for (const { at, length, note } of counter) add(part.counter, at, note, 0.75 + 0.35 * rise, length, -0.35)
  return out
}

/** Strength while somebody speaks */
const HUSHED = 0.18
/** So that all tunes seem equally loud */
const EVEN: Partial<Record<TuneName, number>> = { spring: 0.82, summer: 0.72, autumn: 0.9, winter: 1.05 }

/** One tune that goes round and round until it is stopped. */
export class Player {
  private readonly out: GainNode
  private readonly dry: BiquadFilterNode
  private readonly sides = new Map<number, AudioNode>()
  private readonly tune: Tune
  private readonly echo: DelayNode
  private readonly full: number
  private readonly score: Bar[]
  private readonly eighth: number
  private bar = 0
  private next = 0
  private timer: ReturnType<typeof setInterval> | undefined
  private stopped = false
  private quiet = false
  private readonly sounding = new Set<AudioBufferSourceNode>()

  constructor(private readonly desk: Desk, private readonly name: TuneName, hour: Hour = 'day') {
    const { ctx, music } = desk
    this.tune = TUNES[name]
    this.full = EVEN[name] ?? 1
    this.score = scoreOf(this.tune)
    this.eighth = 30 / (this.tune.tempo * LIGHT[hour].pace)
    this.out = new GainNode(ctx, { gain: 0 })
    this.out.connect(music)
    this.dry = new BiquadFilterNode(ctx, { type: 'lowpass', frequency: LIGHT[hour].bright, Q: 0.3 })
    this.dry.connect(this.out)
    this.dry.connect(roomTone(ctx, 2.2)).connect(new GainNode(ctx, { gain: 0.3 })).connect(this.out)
    // The melody comes back softly three eighths later, and once more after that.
    this.echo = new DelayNode(ctx, { maxDelayTime: 2, delayTime: this.eighth * 3 })
    this.echo.connect(new GainNode(ctx, { gain: 0.32 })).connect(this.echo)
    this.echo.connect(new BiquadFilterNode(ctx, { type: 'lowpass', frequency: 2600 })).connect(new GainNode(ctx, { gain: 0.26 })).connect(this.dry)
  }

  /** Fades in. */
  open(at: number) {
    this.next = at
    this.out.gain.setValueAtTime(0, at)
    this.out.gain.linearRampToValueAtTime(this.quiet ? HUSHED : this.full, at + 1.6)
  }

  /** Writes down what is played until then. A little ahead, because a page's clock is not steady enough for music. */
  fill(until: number) {
    // After a long pause it goes on from now.
    if (this.next < this.desk.ctx.currentTime) this.next = this.desk.ctx.currentTime + 0.1
    while (this.next < until) {
      for (const event of eventsOf(this.name, this.score[this.bar % this.score.length])) this.strike(event, this.next)
      this.next += BAR * this.eighth
      this.bar++
    }
  }

  private strike({ at, instrument, note, gain, length, side }: Event, bar: number) {
    const { ctx } = this.desk
    // Nobody plays like a machine.
    const late = Math.floor(at) % 2 ? this.tune.swing : 0
    const when = Math.max(ctx.currentTime, bar + (at + late) * this.eighth + Math.random() * 0.012)
    const loud = gain * VOICES[instrument] * (0.92 + Math.random() * 0.16)
    const source = new AudioBufferSourceNode(ctx, { buffer: sample(instrument, note) })
    const hand = new GainNode(ctx, { gain: loud })
    // Struck and plucked notes ring on, held ones end with their length.
    const held = HELD[instrument]
    const drum = DRUMS.includes(instrument)
    const end = when + (drum ? source.buffer!.duration : (length + (held ? 0 : 1.5)) * this.eighth)
    const fade = held ?? 0.35
    hand.gain.setValueAtTime(loud, end - (held ? 0.05 : 0))
    hand.gain.linearRampToValueAtTime(0, end + fade)
    source.connect(hand).connect(this.place(side))
    if (side === LEAD) hand.connect(this.echo)
    source.start(when)
    source.stop(end + fade + 0.02)
    this.sounding.add(source)
    source.onended = () => { this.sounding.delete(source); hand.disconnect() }
  }
  private place(side: number) {
    let place = this.sides.get(side)
    if (!place) {
      place = new StereoPannerNode(this.desk.ctx, { pan: side })
      place.connect(this.dry)
      this.sides.set(side, place)
    }
    return place
  }

  /** First every note is calculated, one at a time, so that nothing on the screen gets stuck. */
  async start() {
    const { ctx } = this.desk
    const needed = new Map<string, [Instrument, number]>()
    for (const bar of this.score) for (const { instrument, note } of eventsOf(this.name, bar)) needed.set(`${instrument} ${note}`, [instrument, note])
    tidy()
    for (const [instrument, note] of needed.values()) {
      sample(instrument, note)
      await new Promise((resolve) => setTimeout(resolve))
      if (this.stopped) return
    }
    this.open(ctx.currentTime + 0.1)
    const more = () => this.fill(ctx.currentTime + 1.5)
    more()
    this.timer = setInterval(more, 400)
  }
  stop(seconds = 1) {
    this.stopped = true
    clearInterval(this.timer)
    const { currentTime } = this.desk.ctx
    this.out.gain.cancelScheduledValues(currentTime)
    this.out.gain.setTargetAtTime(0, currentTime, seconds / 4)
    for (const source of this.sounding) source.stop(currentTime + seconds)
    setTimeout(() => this.out.disconnect(), seconds * 1000 + 1500)
  }
  /** Steps back while somebody speaks. */
  hush(quiet: boolean) {
    this.quiet = quiet
    if (!this.timer) return
    const { currentTime } = this.desk.ctx
    this.out.gain.cancelScheduledValues(currentTime)
    this.out.gain.setTargetAtTime(quiet ? HUSHED : this.full, currentTime, quiet ? 0.12 : 0.6)
  }
}
