import { onBeforeUnmount, ref } from 'vue'

/** Both features come from the browser. Nothing is recorded or uploaded by this application itself. */
export const canSpeak = 'speechSynthesis' in window

export function speak(text: string) {
  if (!canSpeak) return
  stopSpeaking()
  const utterance = new SpeechSynthesisUtterance(text)
  utterance.lang = 'en-US'
  // The language alone is enough on most systems. An installed English voice makes it certain.
  const voice = speechSynthesis.getVoices().find((item) => item.lang.replace('_', '-').startsWith('en-'))
  if (voice) utterance.voice = voice
  speechSynthesis.speak(utterance)
}

export function stopSpeaking() {
  if (canSpeak) speechSynthesis.cancel()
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
