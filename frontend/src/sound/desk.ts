import { ref, watch, type Ref } from 'vue'

/** How loud, from off to loud. Kept in this browser, like the voice. */
export const LOUDNESS = ['关', '小', '中', '大']
const GAINS = [0, 0.4, 0.75, 1.2]

function dial(key: string): Ref<number> {
  let stored: string | null = null
  try { stored = localStorage.getItem(key) } catch { /* Then it starts in the middle. */ }
  const value = ref(stored !== null && Number(stored) in LOUDNESS ? Number(stored) : 2)
  watch(value, (now) => { try { localStorage.setItem(key, String(now)) } catch { /* Forgotten with the page. */ } }, { flush: 'sync' })
  return value
}
export const effectLevel = dial('awe_effects')
export const musicLevel = dial('awe_music')

/** Where everything that sounds is plugged in. */
export type Desk = { ctx: BaseAudioContext; effects: GainNode; music: GainNode; hall: AudioNode }

/** Also used with an offline context, to measure what comes out. */
export function buildDesk(ctx: BaseAudioContext): Desk {
  // Many sounds at once must not crackle.
  const limit = new DynamicsCompressorNode(ctx, { threshold: -8, knee: 6, ratio: 12, attack: 0.002, release: 0.15 })
  limit.connect(ctx.destination)
  const effects = new GainNode(ctx, { gain: GAINS[effectLevel.value] })
  const music = new GainNode(ctx, { gain: GAINS[musicLevel.value] })
  effects.connect(limit)
  music.connect(limit)

  // A small wooden room for the effects. The music brings its own.
  const hall = roomTone(ctx, 0.9)
  hall.connect(effects)
  return { ctx, effects, music, hall }
}

/** The echo of a room: noise that dies away, a little different in each ear. */
export function roomTone(ctx: BaseAudioContext, seconds: number) {
  const buffer = new AudioBuffer({ length: Math.ceil(ctx.sampleRate * seconds), numberOfChannels: 2, sampleRate: ctx.sampleRate })
  for (const side of [0, 1]) {
    const data = buffer.getChannelData(side)
    let soft = 0
    for (let i = 0; i < data.length; i++) {
      const part = i / data.length
      // Far echoes are duller than near ones.
      soft += (Math.random() * 2 - 1 - soft) * (0.6 - 0.45 * part)
      data[i] = soft * (1 - part) ** 3
    }
  }
  return new ConvolverNode(ctx, { buffer })
}

let desk: (Desk & { ctx: AudioContext }) | null = null
/** Counts up when the sound becomes available. */
export const awake = ref(false)

/** Browsers allow sound only after the first click or key. */
export function wake() {
  if (desk || !('AudioContext' in window)) return
  const ctx = new AudioContext({ latencyHint: 'interactive' })
  desk = { ...buildDesk(ctx), ctx }
  if (ctx.state === 'suspended') void ctx.resume().catch(() => {})
  document.addEventListener('visibilitychange', () => { void (document.hidden ? ctx.suspend() : ctx.resume()).catch(() => {}) })
  awake.value = true
}
export const theDesk = () => desk

const turn = (knob: 'effects' | 'music', level: number) => desk?.[knob].gain.setTargetAtTime(GAINS[level], desk.ctx.currentTime, 0.03)
watch(effectLevel, (level) => turn('effects', level), { flush: 'sync' })
watch(musicLevel, (level) => turn('music', level), { flush: 'sync' })
