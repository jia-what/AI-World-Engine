export type WordPart = { text: string; same: boolean }

// Matches the server rule: case and punctuation are not differences.
const normalize = (word: string) => word.replace(/[’‘]/g, "'").toLowerCase().replace(/[^\p{L}\p{N}']/gu, '')

export type Mark = { kept: string } | { removed: string; added: string }

/** One line with the changes in place, the way a teacher marks a sheet. Case and punctuation count here. */
export function markChanges(original: string, corrected: string): Mark[] {
  const { answer: left, expected: right } = compareWords(original, corrected)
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

/** Marks which words two sentences share, in order (longest common subsequence). */
export function compareWords(answer: string, expected: string): { answer: WordPart[]; expected: WordPart[] } {
  // Hyphens separate words on the server too, so "check-in" equals "check in".
  const split = (text: string) => text.split(/\s+|(?<=-)/).filter(Boolean)
  const left = split(answer)
  const right = split(expected)
  const a = left.map(normalize)
  const b = right.map(normalize)
  const common = Array.from({ length: a.length + 1 }, () => new Array<number>(b.length + 1).fill(0))
  for (let i = a.length - 1; i >= 0; i--) {
    for (let j = b.length - 1; j >= 0; j--) {
      common[i][j] = a[i] === b[j] ? common[i + 1][j + 1] + 1 : Math.max(common[i + 1][j], common[i][j + 1])
    }
  }
  // A token without letters, such as a lone dash, is never a mistake.
  const leftParts = left.map((text, i) => ({ text, same: !a[i] }))
  const rightParts = right.map((text, j) => ({ text, same: !b[j] }))
  for (let i = 0, j = 0; i < a.length && j < b.length;) {
    if (a[i] === b[j]) {
      leftParts[i++].same = true
      rightParts[j++].same = true
    } else if (common[i + 1][j] >= common[i][j + 1]) i++
    else j++
  }
  return { answer: leftParts, expected: rightParts }
}
