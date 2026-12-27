export type WordPart = { text: string; same: boolean }

// Matches the server rule: case and punctuation are not differences.
const normalize = (word: string) => word.replace(/[’‘]/g, "'").toLowerCase().replace(/[^\p{L}\p{N}']/gu, '')

/** The same list as AnswerText on the server: "I'll" and "I will" are one and the same. */
const SHORT_FORMS: [RegExp, string][] = [
  [/^won't$/, 'will not'], [/^(can't|cannot)$/, 'can not'], [/^shan't$/, 'shall not'], [/n't$/, ' not'], [/'ll$/, ' will'], [/'re$/, ' are'],
  [/'ve$/, ' have'], [/^i'm$/, 'i am'], [/'d$/, ' would'], [/^let's$/, 'let us'], [/^(it|he|she|that|there|here|what|where|who|how)'s$/, '$1 is'],
]
const writtenOut = (word: string) => SHORT_FORMS.reduce((text, [form, full]) => text.replace(form, full), word).split(' ')

/** Said in English, apart from a name or a word or two. The server judges by the same rule, see EnglishText. */
export function isEnglish(text: string) {
  const foreign = (text.match(/\p{L}/gu) ?? []).filter((letter) => !/\p{Script=Latin}/u.test(letter)).length
  const words = (text.match(/[a-z]+(?:['’][a-z]+)*/gi) ?? []).length
  return !foreign || (words > 0 && foreign <= words + 1)
}

export type Mark = { kept: string } | { removed: string; added: string }

/** One line with the changes in place, the way a teacher marks a sheet. Case and punctuation count here. */
export function markChanges(original: string, corrected: string): Mark[] {
  const { answer: left, expected: right } = compareWords(original, corrected, false)
  const marks: Mark[] = []
  let i = 0
  let j = 0
  while (i < left.length || j < right.length) {
    const removed: string[] = []
    const added: string[] = []
    while (i < left.length && (!left[i].same || !normalize(left[i].text))) removed.push(left[i++].text)
    while (j < right.length && (!right[j].same || !normalize(right[j].text))) added.push(right[j++].text)
    if (removed.join(' ') === added.join(' ')) {
      if (removed.length) marks.push({ kept: removed.join(' ') })
    } else marks.push({ removed: removed.join(' '), added: added.join(' ') })
    if (i < left.length && j < right.length) {
      const from = left[i++].text
      const to = right[j++].text
      marks.push(from === to ? { kept: from } : { removed: from, added: to })
    }
  }
  return marks
}

/**
 * Marks which words two sentences share, in order (longest common subsequence).
 * With `open`, short forms are compared written out, so one word may stand for two.
 */
export function compareWords(answer: string, expected: string, open = true): { answer: WordPart[]; expected: WordPart[] } {
  // Hyphens separate words on the server too, so "check-in" equals "check in".
  const split = (text: string) => text.split(/\s+|(?<=-)/).filter(Boolean)
  const left = split(answer)
  const right = split(expected)
  const pieces = (words: string[]) => words.flatMap((word, from) => (open ? writtenOut(normalize(word)) : [normalize(word)]).map((text) => ({ text, from })))
  const a = pieces(left)
  const b = pieces(right)
  const common = Array.from({ length: a.length + 1 }, () => new Array<number>(b.length + 1).fill(0))
  for (let i = a.length - 1; i >= 0; i--) {
    for (let j = b.length - 1; j >= 0; j--) {
      common[i][j] = a[i].text === b[j].text ? common[i + 1][j + 1] + 1 : Math.max(common[i + 1][j], common[i][j + 1])
    }
  }
  // A token without letters, such as a lone dash, is never a mistake.
  const missed = [a, b].map((side) => new Set(side.filter((piece) => piece.text)))
  for (let i = 0, j = 0; i < a.length && j < b.length;) {
    if (a[i].text === b[j].text) {
      missed[0].delete(a[i++])
      missed[1].delete(b[j++])
    } else if (common[i + 1][j] >= common[i][j + 1]) i++
    else j++
  }
  const parts = (words: string[], lost: Set<{ from: number }>) => {
    const wrong = new Set([...lost].map((piece) => piece.from))
    return words.map((text, i) => ({ text, same: !wrong.has(i) }))
  }
  return { answer: parts(left, missed[0]), expected: parts(right, missed[1]) }
}
