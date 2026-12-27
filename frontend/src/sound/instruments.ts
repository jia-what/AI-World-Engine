import type { Instrument } from './tunes'

const cache = new Map<string, AudioBuffer>()
/** A long walk through all the islands must not fill the memory. */
export const tidy = () => { if (cache.size > 260) cache.clear() }
const SOFT: Instrument[] = ['pad', 'strings', 'cello', 'wave', 'wind']

/** Each note is calculated once, when it is first needed. */
export function sample(instrument: Instrument, note: number) {
  const key = `${instrument} ${note}`
  let buffer = cache.get(key)
  if (!buffer) {
    // Soft sounds have nothing up there, and take long to calculate.
    const rate = SOFT.includes(instrument) ? 16000 : 24000
    const data = MAKE[instrument](440 * 2 ** ((note - 69) / 12), rate, note)
    level(data, 0.8)
    // The very end must not click.
    const fade = Math.floor(rate * 0.03)
    for (let i = 0; i < fade; i++) data[data.length - 1 - i] *= i / fade
    buffer = new AudioBuffer({ length: data.length, numberOfChannels: 1, sampleRate: rate })
    buffer.copyToChannel(data, 0)
    cache.set(key, buffer)
  }
  return buffer
}

type Wave = Float32Array
function level(data: Wave, peak: number) {
  let top = 0
  for (const value of data) top = Math.max(top, Math.abs(value))
  if (top) for (let i = 0; i < data.length; i++) data[i] *= peak / top
}

/** A sum of overtones: how high, how strong, and how many seconds until it has all but gone. */
function struck(f: number, rate: number, seconds: number, parts: [times: number, strength: number, decay: number][], knock = 0) {
  const data = new Float32Array(Math.ceil(rate * seconds))
  for (const [times, strength, decay] of parts) {
    if (f * times > rate * 0.45) continue
    const turn = (2 * Math.PI * f * times) / rate
    const fall = Math.exp(-5 / (decay * rate))
    let loud = strength
    for (let i = 0; i < data.length && loud > 0.0004; i++, loud *= fall) data[i] += Math.sin(turn * i) * loud * Math.min(1, i / (rate * 0.0015))
  }
  let soft = 0
  for (let i = 0; i < rate * 0.012 && knock; i++) {
    soft += (Math.random() * 2 - 1 - soft) * 0.35
    data[i] += soft * knock * (1 - i / (rate * 0.012))
  }
  return data
}

/** A plucked string: a burst of noise runs round in a loop and loses its sharpness on the way. */
function plucked(f: number, rate: number, seconds: number, ring: number) {
  const data = new Float32Array(Math.ceil(rate * seconds))
  const period = rate / f - 0.5
  const whole = Math.floor(period - 0.1)
  const rest = period - whole
  const tune = (1 - rest) / (1 + rest)
  const keep = 10 ** (-3 / (f * ring))
  let soft = 0
  let sum = 0
  for (let i = 0; i < whole; i++) sum += data[i] = soft += (Math.random() * 2 - 1 - soft) * 0.42
  // Without a constant part the string swings around its rest position.
  for (let i = 0; i < whole; i++) data[i] -= sum / whole
  let mild = 0
  for (let i = whole; i < data.length; i++) {
    const before = mild
    mild = keep * 0.5 * (data[i - whole] + (i > whole ? data[i - whole - 1] : 0))
    data[i] = tune * mild + before - tune * data[i - 1] * Number(i > whole)
  }
  return data
}

function blown(f: number, rate: number, seconds: number, rise: number, parts: number[], shake: number, breath: number) {
  const data = new Float32Array(Math.ceil(rate * seconds))
  // One swing of the tone, looked up instead of calculated again for every moment
  const swing = new Float32Array(2048)
  for (let i = 0; i < 2048; i++) parts.forEach((strength, n) => { swing[i] += strength * Math.sin((2 * Math.PI * (n + 1) * i) / 2048) })
  let turn = 0
  let air = 0
  for (let i = 0; i < data.length; i++) {
    const t = i / rate
    turn += (f * (1 + (shake && shake * Math.min(1, t / 0.5) * Math.sin(2 * Math.PI * 4.8 * t)))) / rate
    turn -= Math.floor(turn)
    const place = turn * 2048
    const left = Math.floor(place)
    const now = swing[left] + (swing[(left + 1) & 2047] - swing[left]) * (place - left)
    if (breath) air += (Math.random() * 2 - 1 - air) * 0.3
    data[i] = (now + air * breath) * Math.min(1, t / rise)
  }
  return data
}

/** Noise whose sharpness and strength follow the time; 1 lets everything through. */
function noise(rate: number, seconds: number, shape: (t: number) => [sharp: number, loud: number], thin = false) {
  const data = new Float32Array(Math.ceil(rate * seconds))
  let soft = 0
  for (let i = 0; i < data.length; i++) {
    const [sharp, loud] = shape(i / rate)
    const now = Math.random() * 2 - 1
    soft += (now - soft) * sharp
    data[i] = (thin ? now - soft : soft) * loud
  }
  return data
}
/** A few short whistles. Every number is another bird. */
function whistled(which: number, rate: number) {
  const data = new Float32Array(Math.ceil(rate * 1.3))
  const high = 2300 + (which % 5) * 330
  const calls = 2 + (which % 4)
  for (let n = 0; n < calls; n++) {
    const begin = Math.floor(rate * n * (0.13 + (which % 3) * 0.05))
    const length = Math.floor(rate * (0.07 + ((which + n) % 3) * 0.025))
    let angle = 0
    for (let i = 0; i < length && begin + i < data.length; i++) {
      const part = i / length
      angle += (2 * Math.PI * high * (1 + 0.22 * Math.sin(Math.PI * part * (1 + (which + n) % 2)))) / rate
      data[begin + i] += Math.sin(angle) * Math.sin(Math.PI * part) ** 2 * (1 - n * 0.12)
    }
  }
  return data
}

/** Wind round the corner of a house: a thin tone in the noise that wanders up and down. Every number is another gust. */
function howling(which: number, rate: number) {
  const seconds = 7
  const data = new Float32Array(rate * seconds)
  const bands = [1, 1.52].map((times) => ({ times, low: 0, band: 0 }))
  for (let i = 0; i < data.length; i++) {
    const t = i / rate
    const centre = 560 + 170 * Math.sin(t * 0.9 + which * 2) + 90 * Math.sin(t * 2.3 + which)
    const input = Math.random() * 2 - 1
    let sum = 0
    for (const one of bands) {
      const f = 2 * Math.sin((Math.PI * centre * one.times) / rate)
      one.low += f * one.band
      one.band += f * (input - one.low - 0.045 * one.band)
      sum += one.band / one.times ** 2
    }
    data[i] = sum * Math.sin((Math.PI * t) / seconds) ** 2 * (0.7 + 0.3 * Math.sin(t * 1.7 + which))
  }
  return data
}
/** Hoo, hoo-hoo */
function hooting(rate: number) {
  const data = new Float32Array(Math.ceil(rate * 2.2))
  for (const [begin, length] of [[0, 0.42], [0.72, 0.2], [1, 0.55]]) {
    let angle = 0
    for (let i = 0; i < rate * length; i++) {
      const part = i / (rate * length)
      angle += (2 * Math.PI * (345 + 26 * Math.sin(Math.PI * part))) / rate
      data[Math.floor(rate * begin) + i] += (Math.sin(angle) + 0.08 * Math.sin(2 * angle)) * Math.sin(Math.PI * part) ** 1.3
    }
  }
  return data
}

const MAKE: Record<Instrument, (f: number, rate: number, note: number) => Wave> = {
  guitar: (f, rate) => plucked(f, rate, 2.4, 2.2),
  kalimba: (f, rate) => struck(f, rate, 1.8, [[1, 1, 1.6], [2, 0.1, 0.7], [5.4, 0.14, 0.14], [8.9, 0.05, 0.06]], 0.2),
  marimba: (f, rate) => struck(f, rate, 1.2, [[1, 1, 0.9], [3.93, 0.22, 0.22], [9.2, 0.07, 0.07]], 0.16),
  bells: (f, rate) => struck(f, rate, 2.8, [[1, 1, 2.6], [2, 0.22, 1.6], [3, 0.16, 0.9], [6.3, 0.09, 0.28]], 0.04),
  keys: (f, rate) => struck(f, rate, 2.6, [[1, 1, 2.6], [2, 0.3, 1.3], [3, 0.1, 0.8], [7, 0.035, 0.18]], 0.05),
  bass: (f, rate) => struck(f, rate, 1.7, [[1, 1, 1.7], [2, 0.42, 1], [3, 0.14, 0.5]], 0.05),
  piano: (f, rate) => struck(f, rate, 3, [1, 2, 3, 4, 5, 6, 7].map((n) => [n * Math.sqrt(1 + 0.0004 * n * n), n ** -1.25, 3 / n ** 0.7]), 0.12),
  flute: (f, rate) => blown(f, rate, 4.6, 0.07, [1, 0.22, 0.09, 0.03], 0.0045, 0.05),
  // Like the soft lead of an old games console
  ocarina: (f, rate) => blown(f, rate, 4.6, 0.035, [1, 0.04, 0.2, 0.02, 0.07], 0.004, 0.015),
  cello: (f, rate) => blown(f, rate, 5, 0.1, [1, 0.62, 0.4, 0.24, 0.17, 0.1, 0.07, 0.04], 0.0042, 0.012),
  strings: (f, rate) => {
    const [one, two, three] = [0.9965, 1, 1.0037].map((off) => blown(f * off, rate, 5, 0.28, [1, 0.5, 0.33, 0.2, 0.13, 0.08], 0.002, 0))
    return one.map((value, i) => value + two[i] + three[i])
  },
  kick: (_, rate) => {
    const data = new Float32Array(Math.ceil(rate * 0.22))
    let angle = 0
    for (let i = 0; i < data.length; i++) {
      const t = i / rate
      angle += (2 * Math.PI * (52 + 95 * Math.exp(-t * 38))) / rate
      data[i] = Math.sin(angle) * Math.exp(-t * 17)
    }
    return data
  },
  brush: (_, rate) => noise(rate, 0.2, (t) => [0.75, Math.min(1, t / 0.004) * Math.exp(-t * 26)]),
  shaker: (_, rate) => noise(rate, 0.1, (t) => [0.5, Math.min(1, t / 0.012) * Math.exp(-t * 48)], true),
  block: (f, rate) => struck(f, rate, 0.12, [[1, 1, 0.09], [2.7, 0.35, 0.03]], 0.2),
  bird: (_, rate, note) => whistled(note, rate),
  wave: (_, rate) => noise(rate, 6, (t) => [0.04 + 0.2 * Math.sin((Math.PI * t) / 6) ** 2, Math.sin((Math.PI * t) / 6) ** 2]),
  wind: (_, rate, note) => howling(note, rate),
  owl: (_, rate) => hooting(rate),
  pad: (f, rate) => {
    // Two slightly different pitches make it float.
    const [one, two] = [f * 0.9985, f * 1.0015].map((pitch) => blown(pitch, rate, 6.2, 1.1, [1, 0.35, 0.16, 0.07], 0, 0))
    return one.map((value, i) => value + two[i])
  },
}
