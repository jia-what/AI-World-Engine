import { describe, expect, test } from 'vitest'
import { BAR, barsOf, chordOf, chordsOf, noteOf, scoreOf, TUNES } from '../src/sound/tunes'

const sections = Object.entries(TUNES).flatMap(([name, tune]) => Object.entries(tune.sections)
  .filter(([key]) => key !== 'Rest').map(([key, section]) => ({ name: `${name} ${key}`, section })))

describe('the tunes', () => {
  test('names of notes', () => {
    expect([noteOf('A4'), noteOf('C4'), noteOf('F#5'), noteOf('Bb4')]).toEqual([69, 60, 78, 70])
  })

  test('chords', () => {
    expect(chordOf('G')!.tones.map((note) => note % 12).sort((a, b) => a - b)).toEqual([2, 7, 11])
    expect(chordOf('D/F#')!.bass % 12).toBe(6)
    expect(chordOf('Cmaj7')!.tones).toHaveLength(4)
    expect(chordOf('N')).toBeNull()
  })

  test.each(sections)('$name: every bar is full and has its chord', ({ section }) => {
    for (const line of [section.melody, section.counter].filter((one) => one !== undefined)) {
      const bars = line.split('|')
      expect(chordsOf(section)).toHaveLength(bars.length)
      for (const bar of bars) {
        const eighths = bar.trim().split(/\s+/).reduce((sum, word) => sum + Number(word.split(':')[1]), 0)
        expect(eighths, bar).toBe(BAR)
      }
    }
  })

  // A long note a semitone above the chord would sound like a mistake, and so would two lines that rub against each other.
  test.each(sections)('$name: melody, second line and chords fit', ({ section }) => {
    const chords = chordsOf(section)
    const counter = section.counter ? barsOf(section.counter) : []
    barsOf(section.melody).forEach((bar, i) => {
      for (const { at, length, note } of [...bar, ...(counter[i] ?? [])].filter((one) => one.at === 0 || one.length >= 3)) {
        const own = chords[i]!.tones.map((tone) => (note - tone + 120) % 12)
        if (!own.includes(0)) expect(own.some((gap) => gap === 1), `bar ${i + 1}, eighth ${at}, ${length} long`).toBe(false)
      }
      for (const low of counter[i] ?? []) {
        const rubbing = bar.filter((high) => high.length >= 2 && high.at < low.at + low.length && low.at < high.at + high.length && [1, 11].includes((high.note - low.note + 120) % 12))
        expect(rubbing, `bar ${i + 1}`).toEqual([])
      }
    })
  })

  test.each(Object.entries(TUNES))('%s: every part names a section, and every season ends in a rest', (name, tune) => {
    expect(scoreOf(tune).length).toBeGreaterThanOrEqual(32)
    if (name !== 'room') expect(tune.form.at(-1)!.play).toBe('Rest')
  })
})
