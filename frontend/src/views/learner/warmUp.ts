import type { PrepItem } from '../../api/prep'

export type Question = {
  item: PrepItem
  ask: string
  text: string
  /** Language of the options. */
  lang: 'en' | 'zh'
  options: string[]
  answer: string
}

const LENGTH = 6

function shuffle<T>(list: T[]) {
  const result = [...list]
  for (let i = result.length - 1; i > 0; i--) {
    const j = Math.floor(Math.random() * (i + 1))
    ;[result[i], result[j]] = [result[j], result[i]]
  }
  return result
}

/** One question with up to three wrong options from items of the same kind, or none if there is no wrong option. */
function question(item: PrepItem, others: PrepItem[], toEnglish: boolean): Question[] {
  const side = (one: PrepItem) => (toEnglish ? one.content : one.meaning)
  const other = (one: PrepItem) => (toEnglish ? one.meaning : one.content)
  const answer = side(item)
  const text = other(item)
  if (!answer || !text) return []
  // Two words with the same meaning would both be right, so one is never offered against the other.
  const wrong = new Set(shuffle(others).filter((one) => side(one) && side(one) !== answer && other(one) !== text)
    .map((one) => side(one)!))
  if (!wrong.size) return []
  const ask = !toEnglish ? '是什么意思' : item.kind === 'sentence' ? '这句话怎么说' : '用英语怎么说'
  return [{ item, ask, text, lang: toEnglish ? 'en' : 'zh', answer, options: shuffle([answer, ...[...wrong].slice(0, 3)]) }]
}

/** Warm-up questions come from the preparation material itself, so a new scenario needs no extra work. */
export function warmUp(items: PrepItem[]): Question[] {
  const words = shuffle(items.filter((item) => item.kind === 'word'))
  const sentences = shuffle(items.filter((item) => item.kind === 'sentence'))
  const fromWords = words.flatMap((word, i) => question(word, words, i % 2 === 0))
  const fromSentences = sentences.flatMap((sentence) => question(sentence, sentences, true))
  // Two words, one sentence, and again. Whatever is left over fills the gaps.
  const result: Question[] = []
  while (result.length < LENGTH && (fromWords.length || fromSentences.length)) {
    const sentenceTurn = result.length % 3 === 2
    const [first, second] = sentenceTurn ? [fromSentences, fromWords] : [fromWords, fromSentences]
    result.push((first.shift() ?? second.shift())!)
  }
  return result
}
