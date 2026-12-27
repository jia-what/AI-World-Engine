import { onBeforeUnmount, ref, watch } from 'vue'

/** Both features come from the browser. Nothing is recorded or uploaded by this application itself. */
export const canSpeak = 'speechSynthesis' in window

// ---- what the learner has chosen, kept in this browser because every browser has other voices
const AUTO = 'awe_auto_speak'
const VOICE = 'awe_voice'
function kept(key: string) {
  try { return localStorage.getItem(key) } catch { return null }
}
/** The partner's lines are read aloud as soon as they appear. */
export const autoSpeak = ref(kept(AUTO) !== 'off')
/** Name of the voice, or empty for the best one there is */
export const voiceName = ref(kept(VOICE) ?? '')
watch(autoSpeak, (on) => { try { localStorage.setItem(AUTO, on ? 'on' : 'off') } catch { /* Then it is forgotten with the page. */ } })
watch(voiceName, (name) => { try { localStorage.setItem(VOICE, name) } catch { /* as above */ } })

/** Somebody is talking, so the music steps back. */
export const speaking = ref(false)

export async function speak(text: string, rate = 1) {
  if (!canSpeak) return
  stopSpeaking()
  const mine = round
  const { english } = await englishVoices()
  const first = english.find((voice) => voice.name === voiceName.value) ?? english[0]
  // Natural voices come from the internet. One that is installed helps out when they cannot be reached.
  const spare = english.find((voice) => voice.localService && voice !== first)
  for (const voice of spare ? [first, spare] : [first]) {
    if (round !== mine || await say(text, voice, rate, 1) || round !== mine) return
    speechSynthesis.cancel()
  }
}

export function stopSpeaking() {
  round++
  speaking.value = false
  if (canSpeak) speechSynthesis.cancel()
}

/** Goes up whenever speaking stops, so that a dialogue notices it has been interrupted. */
let round = 0
/** Kept here because Chrome forgets the events of an utterance nobody refers to. */
let current: SpeechSynthesisUtterance | null = null

const WOMEN = /female|aria|jenny|zira|samantha|ava\b|emma|michelle|sonia|libby|susan|hazel|karen|moira|tessa|victoria/i
const MEN = /\bmale|guy\b|david|mark\b|ryan|daniel|alex\b|andrew|brian|christopher|eric\b|roger|steffan|thomas|george|james/i

/** Browsers load their voices late. The best ones come first, those that need a foreign server last. */
async function englishVoices() {
  let all = speechSynthesis.getVoices()
  if (!all.length) {
    await new Promise<void>((resolve) => {
      speechSynthesis.addEventListener('voiceschanged', () => resolve(), { once: true })
      setTimeout(resolve, 1500)
    })
    all = speechSynthesis.getVoices()
  }
  return { all, english: sortVoices(all) }
}

const accent = (voice: { lang: string }) => voice.lang.replace('_', '-').slice(3, 5).toUpperCase()
/** English ones only: natural before mechanical, American and British before the others. */
export function sortVoices<V extends { name: string; lang: string; localService: boolean }>(all: V[]) {
  const rank = (voice: V) => (isNatural(voice) ? 0 : voice.localService ? 10 : 20) + (['US', 'GB'].indexOf(accent(voice)) + 3) % 3
  return all.filter((voice) => /^en\b/i.test(voice.lang.replace('_', '-'))).sort((a, b) => rank(a) - rank(b))
}
const isNatural = (voice: { name: string }) => /natural/i.test(voice.name)
const ACCENTS: Record<string, string> = { US: '美式', GB: '英式', AU: '澳式', CA: '加拿大', IN: '印度', IE: '爱尔兰', NZ: '新西兰' }

/** The voices to choose from, with a name short enough for a button. */
export async function voiceChoices(most = 8) {
  if (!canSpeak) return []
  const { english } = await englishVoices()
  return english.slice(0, most).map((voice) => ({
    name: voice.name,
    label: voice.name.replace(/^(Microsoft|Google)\s+/i, '').replace(/\s+(Online\b.*|\(.*|-\s.*|Desktop.*)$/i, '').replace(/Multilingual$/, ''),
    about: [ACCENTS[accent(voice)], isNatural(voice) ? '自然' : ''].filter(Boolean).join(' · '),
  }))
}

/** Some systems name no voices at all and still speak; only a list without English is a clear no. */
export async function canSpeakEnglish() {
  if (!canSpeak) return false
  const { all, english } = await englishVoices()
  return !all.length || english.length > 0
}

function say(text: string, voice: SpeechSynthesisVoice | undefined, rate: number, pitch: number) {
  return new Promise<boolean>((resolve) => {
    const utterance = new SpeechSynthesisUtterance(text)
    utterance.lang = voice?.lang ?? 'en-US'
    if (voice) utterance.voice = voice
    utterance.rate = rate
    utterance.pitch = pitch
    // An unreachable voice may neither start nor report an error.
    let watch = setTimeout(() => finish(false), 5000)
    utterance.onstart = () => {
      clearTimeout(watch)
      watch = setTimeout(() => finish(false), 8000 + text.length * 200)
    }
    const finish = (heard: boolean) => {
      clearTimeout(watch)
      if (current === utterance) speaking.value = false
      resolve(heard)
    }
    utterance.onend = () => finish(true)
    utterance.onerror = () => finish(false)
    current = utterance
    speaking.value = true
    speechSynthesis.speak(current)
  })
}

/**
 * Reads a dialogue with one voice for each speaker. Every line starts with "W: " or "M: ".
 * Resolves to true at the end and to false when it was stopped. Throws when nothing could be heard.
 */
export async function speakDialogue(script: string, rate: number) {
  stopSpeaking()
  const mine = round
  const { english } = await englishVoices()
  const local = english.filter((voice) => voice.localService)
  // When the best voices fail, those installed on the device get a try.
  for (const voices of local.length && local.length < english.length ? [english, local] : [english]) {
    const woman = voices.find((voice) => WOMEN.test(voice.name)) ?? voices.find((voice) => !MEN.test(voice.name)) ?? voices[0]
    const man = voices.find((voice) => !WOMEN.test(voice.name) && MEN.test(voice.name)) ?? voices.find((voice) => voice !== woman) ?? woman
    const same = woman === man
    let heard = true
    for (const line of script.split('\n')) {
      if (round !== mine) return false
      const female = line.startsWith('W')
      heard = await say(line.slice(3), female ? woman : man, rate, same ? (female ? 1.25 : 0.75) : 1)
      if (round !== mine) return false
      if (!heard) break
      await new Promise((resolve) => setTimeout(resolve, 300))
    }
    if (heard) return round === mine
    speechSynthesis.cancel()
  }
  throw new Error('这次没能读出来，可以再试一次，或换用 Edge 浏览器')
}


// Not part of TypeScript's DOM types yet.
type Recognition = {
  lang: string
  onresult: (event: { results: ArrayLike<ArrayLike<{ transcript: string }>> }) => void
  onerror: (event: { error: string }) => void
  onend: () => void
  start(): void
  abort(): void
  stop(): void
}
const browser = window as unknown as Record<string, (new () => Recognition) | undefined>
const RecognitionClass = browser.SpeechRecognition || browser.webkitSpeechRecognition

const PROBLEMS: Record<string, string> = {
  'not-allowed': '没有麦克风权限，请在浏览器地址栏中允许使用麦克风',
  'service-not-allowed': '当前浏览器不允许语音识别，请直接输入文字',
  'audio-capture': '没有找到麦克风',
  'no-speech': '没有听到声音，请再试一次',
  network: '连接不上浏览器的语音识别服务，请直接输入文字，或换用 Edge 浏览器',
}

/** Listens for one utterance. The learner still reviews the text before sending it. */
export function useDictation(onText: (text: string) => void, onProblem: (message: string) => void) {
  const listening = ref(false)
  let current: Recognition | null = null

  function toggle() {
    if (current) {
      current.stop()
      return
    }
    if (!RecognitionClass) return
    stopSpeaking()
    const recognition = new RecognitionClass()
    recognition.lang = 'en-US'
    recognition.onresult = (event) => {
      const text = Array.from(event.results, (result) => result[0].transcript).join(' ').trim()
      if (text) onText(text)
    }
    recognition.onerror = ({ error }) => {
      if (error !== 'aborted') onProblem(PROBLEMS[error] || '语音识别失败，请直接输入文字')
    }
    recognition.onend = () => {
      current = null
      listening.value = false
    }
    current = recognition
    listening.value = true
    try {
      recognition.start()
    } catch {
      recognition.onend()
      onProblem('语音识别失败，请直接输入文字')
    }
  }

  function cancel() {
    if (!current) return
    current.onresult = () => {}
    current.abort()
  }

  onBeforeUnmount(cancel)
  return { supported: Boolean(RecognitionClass), listening, toggle, cancel }
}
