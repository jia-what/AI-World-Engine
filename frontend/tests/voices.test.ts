import { describe, expect, it } from 'vitest'
import { sortVoices } from '../src/utils/speech'

const voice = (name: string, lang: string, localService = false) => ({ name, lang, localService })

describe('朗读的声音', () => {
  it('自然的在前，美式、英式在前，不是英语的不要', () => {
    const sorted = sortVoices([
      voice('Microsoft David', 'en-US', true), voice('Google UK English Female', 'en-GB'), voice('Microsoft Huihui', 'zh-CN', true),
      voice('Microsoft Natasha Online (Natural)', 'en-AU'), voice('Microsoft Sonia Online (Natural)', 'en-GB'), voice('Microsoft Aria Online (Natural)', 'en_US'),
    ])
    expect(sorted.map((one) => one.name.split(' ')[1])).toEqual(['Aria', 'Sonia', 'Natasha', 'David', 'UK'])
  })
})
