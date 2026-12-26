import { onBeforeUnmount, ref } from 'vue'

/** Both features come from the browser. Nothing is recorded or uploaded by this application itself. */
export const canSpeak = 'speechSynthesis' in window

export function speak(text: string, rate = 1) {
  if (!canSpeak) return
  stopSpeaking()
  const utterance = new SpeechSynthesisUtterance(text)
  utterance.lang = 'en-US'
  utterance.rate = rate
  // The language alone is enough on most systems. An installed English voice makes it certain.
  const voice = speechSynthesis.getVoices().find((item) => item.lang.replace('_', '-').startsWith('en-'))
  if (voice) utterance.voice = voice
  speechSynthesis.speak(utterance)
}

export function stopSpeaking() {
  round++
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
  const rank = (voice: SpeechSynthesisVoice) => (/natural/i.test(voice.name) ? 0 : voice.localService ? 1 : 2)
  const english = all.filter((voice) => /^en\b/i.test(voice.lang.replace('_', '-'))).sort((a, b) => rank(a) - rank(b))
  return { all, english }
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
    let watch = setTimeout(() => resolve(false), 5000)
    utterance.onstart = () => {
      clearTimeout(watch)
      watch = setTimeout(() => resolve(false), 8000 + text.length * 200)
    }
    const finish = (heard: boolean) => {
      clearTimeout(watch)
      resolve(heard)
    }
    utterance.onend = () => finish(true)
    utterance.onerror = () => finish(false)
    current = utterance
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
