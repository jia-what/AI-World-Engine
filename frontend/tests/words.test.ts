import { describe, expect, it } from 'vitest'
import { compareWords, isEnglish, markChanges } from '../src/utils/compareWords'

const wrong = (answer: string, expected: string) =>
  compareWords(answer, expected).answer.filter((part) => !part.same).map((part) => part.text)

describe('逐词对照', () => {
  it('大小写、标点和弯引号不算错', () => {
    expect(wrong("i'd like a coffee", 'I’d like a coffee, please.')).toEqual([])
    expect(wrong('HELLO!', 'hello')).toEqual([])
  })

  it('连字符按空格算', () => {
    expect(wrong('check in', 'check-in')).toEqual([])
  })

  it('只标出不一样的词，两边各标各的', () => {
    const { answer, expected } = compareWords('I has a reservation', 'I have a reservation')
    expect(answer.map((part) => part.same)).toEqual([true, false, true, true])
    expect(expected.map((part) => part.same)).toEqual([true, false, true, true])
  })

  it('漏写一个词，后面的不会跟着错', () => {
    const { answer, expected } = compareWords('I have reservation for tonight', 'I have a reservation for tonight')
    expect(answer.every((part) => part.same)).toBe(true)
    expect(expected.filter((part) => !part.same).map((part) => part.text)).toEqual(['a'])
  })

  it('缩写和完整写法是一回事', () => {
    expect(wrong('Okay, I will take it', "Okay, I'll take it")).toEqual([])
    expect(wrong("I can't go, it's late", 'I cannot go. It is late.')).toEqual([])
    const { answer, expected } = compareWords('I will takes it', "I'll take it")
    expect(answer.map((part) => part.same)).toEqual([true, true, false, true])
    expect(expected.map((part) => part.same)).toEqual([true, false, true])
    expect(wrong("John's book", 'John is book')).toEqual(["John's"])
  })

  it('空答案全错，单独的破折号不算错', () => {
    expect(compareWords('', 'Good morning').expected.every((part) => !part.same)).toBe(true)
    expect(wrong('Yes – thanks', 'Yes thanks')).toEqual([])
  })
})

describe('是不是英语', () => {
  it('名字、数字和夹一两个外语词都算英语', () => {
    for (const text of ['rocket', '28', 'My name is 李明.', 'I want 牛肉面, please', 'Let’s go!']) expect(isEnglish(text), text).toBe(true)
  })
  it('整句中文不算', () => {
    for (const text of ['火车', '28号走', '就坐火箭去', 'OK 我们坐火车去北京']) expect(isEnglish(text), text).toBe(false)
  })
})

describe('批改标记', () => {
  it('缩写改成完整写法也照样标出来', () => {
    expect(markChanges("I'll go", 'I will go')).toEqual([{ removed: "I'll", added: 'I will' }, { kept: 'go' }])
  })

  it('改了的词成对出现，没改的原样留下', () => {
    expect(markChanges('He go to school.', 'He goes to school.')).toEqual([
      { kept: 'He' }, { removed: 'go', added: 'goes' }, { kept: 'to' }, { kept: 'school.' },
    ])
  })

  it('这里标点和大小写也算改动', () => {
    expect(markChanges('i am fine', 'I am fine.')).toEqual([{ removed: 'i', added: 'I' }, { kept: 'am' }, { removed: 'fine', added: 'fine.' }])
  })

  it('完全一样就没有改动', () => {
    expect(markChanges('See you soon.', 'See you soon.').every((mark) => 'kept' in mark)).toBe(true)
  })

  it('原句和改后的句子都能从标记里还原', () => {
    const original = 'Yesterday I go to bank and open account'
    const corrected = 'Yesterday I went to the bank and opened an account.'
    const marks = markChanges(original, corrected)
    const read = (side: 'removed' | 'added') => marks.map((mark) => ('kept' in mark ? mark.kept : mark[side])).filter(Boolean).join(' ')
    expect(read('removed')).toBe(original)
    expect(read('added')).toBe(corrected)
  })
})
