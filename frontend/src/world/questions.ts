import type { QuestionKind } from '../api/questions'

/** What the question bank needs to know about each kind. The server checks the same rules. */
export const QUESTION_KINDS: Record<QuestionKind, { name: string; body?: string; hint: string; questions: number }> = {
  use: { name: '选词', hint: '一句话里空一处，考语法和用词。空的地方写成 ___。', questions: 1 },
  notice: { name: '读短文', body: '短文', hint: '一段告示、留言或邮件，配一道理解题。', questions: 1 },
  cloze: { name: '短文填空', body: '短文', hint: '一篇短文挖五个空，按顺序写成 [1] 到 [5]。', questions: 5 },
  dialogue: { name: '听对话', body: '对话', hint: '每人一行，女声以 W: 开头，男声以 M: 开头，由浏览器读出来。', questions: 1 },
}
