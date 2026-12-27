import type { Wind } from '../world/lands'
import { effectLevel, theDesk, type Desk } from './desk'

/** Every sound is made of these two: a tone that may glide, and noise through a filter. Times are seconds. */
type Tone = { f: number; to?: number; at?: number; len: number; gain: number; up?: number; type?: OscillatorType; wet?: number }
type Noise = { f: number; to?: number; at?: number; len: number; gain: number; up?: number; q?: number; type?: BiquadFilterType; wet?: number }

const hiss = new Map<number, AudioBuffer>()
function hissAt(sampleRate: number) {
  let buffer = hiss.get(sampleRate)
  if (!buffer) {
    buffer = new AudioBuffer({ length: sampleRate * 2, numberOfChannels: 1, sampleRate })
    const data = buffer.getChannelData(0)
    for (let i = 0; i < data.length; i++) data[i] = Math.random() * 2 - 1
    hiss.set(sampleRate, buffer)
  }
  return buffer
}

class Kit {
  constructor(private readonly desk: Desk, private readonly start: number) {}

  private shape(source: AudioScheduledSourceNode, last: AudioNode, { at = 0, len, gain, up = 0.004, wet = 0 }: Tone | Noise) {
    const { ctx, effects, hall } = this.desk
    const begin = this.start + at
    const loud = new GainNode(ctx, { gain: 0 })
    loud.gain.setValueAtTime(0, begin)
    loud.gain.linearRampToValueAtTime(gain, begin + up)
    loud.gain.exponentialRampToValueAtTime(0.0001, begin + Math.max(len, up + 0.01))
    last.connect(loud).connect(effects)
    if (wet) loud.connect(new GainNode(ctx, { gain: wet })).connect(hall)
    source.start(begin)
    source.stop(begin + len + 0.02)
  }
  tone(what: Tone) {
    const { f, to, at = 0, len, type = 'sine' } = what
    const source = new OscillatorNode(this.desk.ctx, { type, frequency: f })
    if (to) {
      source.frequency.setValueAtTime(f, this.start + at)
      source.frequency.exponentialRampToValueAtTime(to, this.start + at + len)
    }
    this.shape(source, source, what)
  }
  noise(what: Noise) {
    const { f, to, at = 0, len, q = 1, type = 'bandpass' } = what
    const { ctx } = this.desk
    const source = new AudioBufferSourceNode(ctx, { buffer: hissAt(ctx.sampleRate), loop: true, loopStart: Math.random() })
    const filter = new BiquadFilterNode(ctx, { type, frequency: f, Q: q })
    if (to) {
      filter.frequency.setValueAtTime(f, this.start + at)
      filter.frequency.exponentialRampToValueAtTime(to, this.start + at + len)
    }
    source.connect(filter)
    this.shape(source, filter, what)
  }
  /** A struck bar of wood or metal: the overtones die away faster than the note. */
  bell(f: number, at = 0, gain = 0.2, len = 0.7) {
    this.tone({ f, at, len, gain, wet: 0.5 })
    this.tone({ f: f * 2, at, len: len * 0.5, gain: gain * 0.25 })
    this.tone({ f: f * 5.4, at, len: len * 0.14, gain: gain * 0.16 })
  }
  wood(f: number, at = 0, gain = 0.3) {
    this.tone({ f: f * 1.5, to: f, at, len: 0.09, gain, up: 0.001 })
    this.tone({ f: f * 2.7, at, len: 0.035, gain: gain * 0.35, up: 0.001 })
    this.noise({ f: 2600, at, len: 0.018, gain: gain * 0.4, up: 0.001 })
  }
}

const around = (value: number, part = 0.06) => value * (1 + (Math.random() * 2 - 1) * part)
const G5 = 784, A5 = 880, B5 = 988, D6 = 1175, E6 = 1319, G6 = 1568, C5 = 523, E5 = 659, D5 = 587

/** What a foot sounds like on the ground of each island: grass, sand, dry leaves, snow. */
const GROUND: Record<Wind, [low: number, high: number, length: number, gain: number]> = {
  petal: [420, 2400, 0.07, 0.1], wave: [300, 3400, 0.1, 0.09], red: [380, 2700, 0.08, 0.06], snow: [260, 1500, 0.13, 0.17],
}

const EFFECTS = {
  // ---- keys
  key: (k: Kit) => k.wood(around(300), 0, 0.34),
  go(k: Kit) {
    k.wood(around(210), 0, 0.42)
    k.bell(G5, 0.035, 0.1, 0.3)
    k.bell(D6, 0.095, 0.1, 0.4)
  },
  tap: (k: Kit) => k.wood(around(520), 0, 0.17),
  flip(k: Kit) {
    k.wood(430, 0, 0.2)
    k.wood(640, 0.07, 0.2)
  },
  locked(k: Kit) {
    k.wood(150, 0, 0.36)
    k.noise({ f: 3100, q: 5, at: 0.01, len: 0.05, gain: 0.25 })
    k.wood(130, 0.11, 0.3)
    k.noise({ f: 2700, q: 5, at: 0.12, len: 0.06, gain: 0.22 })
  },
  no(k: Kit) {
    k.tone({ f: 233, to: 208, len: 0.16, gain: 0.2, type: 'triangle' })
    k.tone({ f: 185, to: 156, at: 0.15, len: 0.24, gain: 0.2, type: 'triangle' })
  },

  // ---- talking
  send(k: Kit) {
    k.noise({ f: 700, to: 3200, len: 0.2, gain: 0.16, up: 0.05, q: 1.4 })
    k.tone({ f: 420, to: 880, len: 0.13, gain: 0.13, up: 0.02 })
  },
  pop(k: Kit) {
    k.tone({ f: 330, to: 720, len: 0.09, gain: 0.26, up: 0.006, wet: 0.2 })
    k.tone({ f: 990, at: 0.06, len: 0.12, gain: 0.06 })
  },
  hint: (k: Kit) => [E6, G6, B5 * 2].forEach((f, i) => k.bell(f, i * 0.07, 0.085, 0.6)),
  task(k: Kit) {
    k.bell(D6, 0, 0.17, 0.4)
    k.bell(G6, 0.1, 0.17, 0.8)
  },
  goal: (k: Kit) => [G5, B5, D6, G6].forEach((f, i) => k.bell(f, i * 0.1, 0.16, i === 3 ? 1.3 : 0.5)),
  win(k: Kit) {
    // Three quick notes and a held chord, the way a level ends in a game.
    ;[[G5, 0], [G5, 0.13], [G5, 0.26], [B5, 0.4], [A5, 0.6], [B5, 0.73], [D6, 0.88]].forEach(([f, at]) => {
      k.bell(f, at, 0.12, 0.45)
      k.tone({ f: f / 2, at, len: 0.2, gain: 0.035, up: 0.012, type: 'sawtooth' })
    })
    ;[G5, B5, D6, G6].forEach((f, i) => k.bell(f, 1.12 + i * 0.025, 0.09, 1.8))
    ;[196, 294, 392].forEach((f) => k.tone({ f, at: 1.12, len: 1.3, gain: 0.045, up: 0.03, type: 'triangle', wet: 0.4 }))
    k.noise({ f: 6500, type: 'highpass', at: 1.12, len: 0.9, gain: 0.03, wet: 0.3 })
  },
  /** The conversation is over, but the level is not passed. */
  over: (k: Kit) => [E5, G5, D5, C5].forEach((f, i) => k.bell(f, i * 0.19, 0.15, i === 3 ? 1.3 : 0.5)),

  // ---- answers
  right(k: Kit) {
    k.bell(B5, 0, 0.17, 0.35)
    k.bell(E6, 0.09, 0.2, 0.8)
  },
  wrong(k: Kit) {
    k.tone({ f: 330, to: 311, len: 0.17, gain: 0.17, up: 0.01, type: 'triangle', wet: 0.2 })
    k.tone({ f: 247, to: 220, at: 0.16, len: 0.32, gain: 0.17, up: 0.01, type: 'triangle', wet: 0.2 })
  },
  card(k: Kit) {
    k.noise({ f: 900, to: 3600, len: 0.15, gain: 0.2, up: 0.06, q: 0.8 })
    k.wood(380, 0.17, 0.16)
  },
  /** A typewriter */
  type(k: Kit) {
    k.noise({ f: around(2900, 0.15), len: 0.03, gain: 0.3, up: 0.001, q: 1.2 })
    k.tone({ f: around(240, 0.1), len: 0.04, gain: 0.14, up: 0.001, type: 'triangle' })
  },
  page(k: Kit) {
    k.noise({ f: 1300, to: 4200, len: 0.36, gain: 0.15, up: 0.14, q: 0.7 })
    k.noise({ f: 3800, to: 1400, at: 0.27, len: 0.2, gain: 0.13, up: 0.03, q: 0.8 })
  },
  keep(k: Kit) {
    k.tone({ f: 520, to: 1040, len: 0.12, gain: 0.16, up: 0.01 })
    k.bell(D6, 0.1, 0.12, 0.5)
  },

  // ---- the greenhouse and the luggage hall
  set: (k: Kit) => { k.wood(190, 0, 0.3); k.noise({ f: 900, len: 0.05, gain: 0.12 }) },
  pour(k: Kit) {
    k.noise({ f: 2300, to: 1500, at: 0.25, len: 1.0, gain: 0.09, up: 0.15, q: 0.9 })
    for (let i = 0; i < 16; i++) {
      const f = 700 + Math.random() * 1100
      k.tone({ f, to: f * 1.6, at: 0.32 + i * 0.05 + Math.random() * 0.03, len: 0.06, gain: 0.05 + Math.random() * 0.05, wet: 0.2 })
    }
  },
  grow(k: Kit) {
    k.tone({ f: 260, to: 1040, len: 0.34, gain: 0.13, up: 0.05, type: 'triangle' })
    ;[G5, B5, D6, G6].forEach((f, i) => k.bell(f, 0.2 + i * 0.06, 0.12, 0.7))
  },
  droop: (k: Kit) => k.tone({ f: 440, to: 165, len: 0.5, gain: 0.17, up: 0.03, type: 'triangle', wet: 0.2 }),
  tag: (k: Kit) => { k.noise({ f: 3000, len: 0.04, gain: 0.2 }); k.wood(260, 0.05, 0.28) },
  belt(k: Kit) {
    k.noise({ f: 170, type: 'lowpass', len: 1.05, gain: 0.55, up: 0.2 })
    for (let i = 0; i < 9; i++) k.wood(170 + (i % 2) * 25, 0.05 + i * 0.105, 0.09)
  },

  // ---- the station and the balloon
  stamp(k: Kit) {
    k.tone({ f: 150, to: 52, len: 0.2, gain: 0.7, up: 0.002 })
    k.noise({ f: 700, type: 'lowpass', len: 0.09, gain: 0.5, up: 0.001 })
    k.noise({ f: 2400, at: 0.17, len: 0.12, gain: 0.06, up: 0.05 })
  },
  tear(k: Kit) {
    for (let i = 0; i < 9; i++) k.noise({ f: 2200 + i * 230, at: i * 0.024, len: 0.035, gain: 0.2, up: 0.002, q: 0.8 })
  },
  burner(k: Kit) {
    k.noise({ f: 260, to: 520, type: 'lowpass', len: 0.95, gain: 0.55, up: 0.09 })
    k.noise({ f: 1700, len: 0.6, gain: 0.07, up: 0.06, q: 0.6 })
  },
  checkin(k: Kit) {
    k.bell(1976, 0, 0.1, 0.25)
    k.bell(2637, 0.08, 0.12, 0.8)
  },

  // ---- on the map
  step(k: Kit, ground: Wind = 'petal') {
    const [low, high, len, gain] = GROUND[ground]
    k.noise({ f: around(low, 0.15), type: 'lowpass', len: 0.06, gain: gain * 2.2 })
    k.noise({ f: around(high, 0.12), at: 0.012, len: around(len, 0.2), gain, up: 0.014, q: 0.8 })
  },
  /** Covers the screen after 1.6 seconds, like the picture of it. */
  gust(k: Kit, wind: Wind = 'petal') {
    if (wind === 'wave') {
      k.noise({ f: 240, to: 1500, type: 'lowpass', len: 3.6, gain: 0.55, up: 1.5 })
      k.noise({ f: 4200, to: 1900, at: 1.1, len: 2.6, gain: 0.12, up: 0.5, q: 0.5 })
      return
    }
    const cold = wind === 'snow'
    k.noise({ f: 300, to: cold ? 800 : 620, len: 3.4, gain: cold ? 0.07 : 0.42, up: 1.5, q: 0.7 })
    k.noise({ f: cold ? 520 : 900, to: cold ? 1150 : 2100, at: 0.2, len: 2.7, gain: cold ? 0.8 : 0.12, up: 1.3, q: cold ? 16 : 0.8 })
    if (wind === 'red') {
      for (let i = 0; i < 12; i++) k.noise({ f: 2200 + Math.random() * 1800, at: 0.6 + Math.random() * 1.8, len: 0.05, gain: 0.02 + Math.random() * 0.03, q: 1.5 })
    } else {
      const notes = cold ? [E6 * 2, B5 * 2, G6, D6 * 2] : [D6, B5, G6, A5, E6]
      notes.forEach((f, i) => k.bell(f, 0.8 + i * 0.27, 0.035, 0.9))
    }
  },
  arrive: (k: Kit) => [D5, G5, B5, D6].forEach((f, i) => k.bell(f, i * 0.12, 0.13, i === 3 ? 1.5 : 0.7)),
  door(k: Kit) {
    k.wood(170, 0, 0.3)
    // Old hinges: short knocks of wood that come faster and higher.
    for (let i = 0; i < 13; i++) k.tone({ f: 210 + i * 14, at: 0.07 + i * 0.027 - i * i * 0.0006, len: 0.03, gain: 0.05, type: 'sawtooth' })
    k.wood(230, 0.4, 0.13)
  },
  light: (k: Kit) => [G5, B5, D6, E6, G6].forEach((f, i) => k.bell(f, i * 0.075, 0.055, 1.1)),
  out: (k: Kit) => [G6, D6, B5, G5].forEach((f, i) => k.bell(f, i * 0.085, 0.055, 0.9)),
} satisfies Record<string, (k: Kit, ground?: Wind) => unknown>

export type Effect = keyof typeof EFFECTS
export const EFFECT_NAMES = Object.keys(EFFECTS) as Effect[]

/** Puts an effect on any desk, also on one that only calculates. */
export function perform(desk: Desk, name: Effect, at: number, ground?: Wind) {
  (EFFECTS[name] as (k: Kit, ground?: Wind) => unknown)(new Kit(desk, at), ground)
}

const last = new Map<Effect, number>()
/** Silent until the first click, in a hidden tab and when switched off. */
export function play(name: Effect, delay = 0, ground?: Wind) {
  const desk = theDesk()
  if (!desk || !effectLevel.value || document.hidden || desk.ctx.state !== 'running') return
  const at = desk.ctx.currentTime + delay
  // Two reasons for the same sound at the same moment give one sound.
  if (Math.abs(at - (last.get(name) ?? -1)) < 0.05) return
  last.set(name, at)
  perform(desk, name, at + 0.002, ground)
}
