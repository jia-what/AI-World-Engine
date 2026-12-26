/** The four things a conversation is judged by, in this order. */
export const SKILLS: Record<string, string> = { grammar: '语法', words: '用词', tone: '得体', tasks: '任务完成' }

/** Must list the same names as ErrorType.java. */
export const MISTAKES: Record<string, string> = {
  tense: '时态', agreement: '主谓一致', number: '单复数', article: '冠词', preposition: '介词', structure: '句子结构',
  word: '用词', spelling: '拼写', tone: '语气',
}
