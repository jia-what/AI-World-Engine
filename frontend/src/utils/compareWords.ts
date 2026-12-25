export type WordPart = { text: string; same: boolean }

// Matches the server rule: case and punctuation are not differences.
const normalize = (word: string) => word.replace(/[’‘]/g, "'").toLowerCase().replace(/[^\p{L}\p{N}']/gu, '')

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
