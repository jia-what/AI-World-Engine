import type { Season } from '../api/study'

export type Instrument = 'guitar' | 'kalimba' | 'marimba' | 'bells' | 'keys' | 'piano' | 'flute' | 'ocarina' | 'strings' | 'cello' | 'bass' | 'pad'
  | 'kick' | 'brush' | 'shaker' | 'block' | 'bird' | 'wave' | 'owl' | 'wind'
/** Groups of the accompaniment. Each tune says in `music.ts` what they play. */
export type Layer = 'pick' | 'mallets' | 'bass' | 'pad' | 'drums' | 'nature'

/** Bars are divided by "|". "E5:3" lasts three eighths, "-:2" is a rest. */
export type Section = { chords: string; melody: string; counter?: string }
/** One time through a section: who plays the melody, together if there are two, and who accompanies. */
export type Part = { play: string; lead?: Instrument[]; counter?: Instrument; with: Layer[] }

export type Tune = {
  /** Quarter notes per minute */
  tempo: number
  /** How much later the second of two eighths comes, as a part of an eighth */
  swing: number
  sections: Record<string, Section>
  /** The players come in one after the other, and at the end there is a rest with only the sounds of nature. */
  form: Part[]
}
/** Eighth notes in one bar */
export const BAR = 8
export type TuneName = Season | 'room'

const REST: Section = { chords: 'N N N', melody: '- | - | -' }

/** Written for this project: one tune for each island, and a quiet one for the rooms where one reads and reviews. */
export const TUNES: Record<TuneName, Tune> = {
  /** Light feet on a farm road in the morning */
  spring: {
    tempo: 98, swing: 0.14,
    sections: {
      A: {
        chords: 'D Gmaj7 D A Bm7 Gmaj7 Em7 A',
        melody: `A4:1 D5:1 E5:1 F#5:2 E5:1 D5:2 | B4:1 D5:1 E5:1 G5:2 F#5:1 E5:2 | A5:3 F#5:1 E5:2 D5:2 | E5:3 C#5:1 A4:4
          | A4:1 D5:1 E5:1 F#5:2 E5:1 F#5:2 | G5:3 F#5:1 E5:2 D5:2 | E5:1 F#5:1 G5:1 F#5:2 E5:1 D5:2 | E5:6 -:2`,
        counter: 'F#4:8 | D4:8 | F#4:8 | E4:4 C#4:4 | D4:8 | B4:8 | B4:8 | A4:4 E4:4',
      },
      End: {
        chords: 'D Gmaj7 D A Bm7 Gmaj7 A D',
        melody: `A4:1 D5:1 E5:1 F#5:2 E5:1 D5:2 | B4:1 D5:1 E5:1 G5:2 F#5:1 E5:2 | A5:3 F#5:1 E5:2 D5:2 | E5:3 C#5:1 A4:4
          | A4:1 D5:1 E5:1 F#5:2 A5:3 | B5:3 A5:1 F#5:2 D5:2 | E5:2 F#5:1 E5:3 C#5:2 | D5:6 -:2`,
        counter: 'F#4:8 | D4:8 | F#4:8 | E4:4 C#4:4 | D4:8 | B4:8 | A4:8 | F#4:8',
      },
      B: {
        chords: 'Bm7 F#m7 Gmaj7 D Em7 F#m7 Gmaj7 A',
        melody: `F#5:4 D5:2 F#5:2 | E5:4 C#5:2 A4:2 | D5:3 E5:1 D5:2 B4:2 | A4:6 -:2
          | G5:4 E5:2 G5:2 | A5:3 F#5:1 E5:4 | D5:2 E5:2 F#5:2 B5:2 | A5:6 -:2`,
        counter: 'D4:8 | C#4:8 | B3:8 | F#4:8 | G4:8 | A4:8 | B4:8 | C#5:4 E5:4',
      },
      Rest: REST,
    },
    form: [
      { play: 'A', with: ['pick', 'nature'] },
      { play: 'A', lead: ['flute'], with: ['pick', 'bass'] },
      { play: 'End', lead: ['flute'], with: ['pick', 'bass', 'drums', 'mallets'] },
      { play: 'B', lead: ['ocarina'], counter: 'strings', with: ['pick', 'bass', 'drums', 'pad'] },
      { play: 'End', lead: ['flute', 'kalimba'], counter: 'strings', with: ['pick', 'bass', 'drums', 'mallets'] },
      { play: 'B', lead: ['kalimba'], with: ['pad', 'pick'] },
      { play: 'End', lead: ['ocarina'], counter: 'strings', with: ['pick', 'bass'] },
      { play: 'Rest', with: ['nature'] },
    ],
  },

  /** Wood blocks run ahead, and the band grows until the sun stands high */
  summer: {
    tempo: 116, swing: 0,
    sections: {
      A: {
        chords: 'G F C G G F Am7 D',
        melody: `D5:3 B4:3 D5:2 | C5:3 A4:3 C5:2 | E5:3 D5:1 C5:2 G4:2 | B4:1 D5:1 G5:4 -:2
          | D5:3 G5:3 A5:2 | A5:3 F5:1 C5:4 | E5:2 G5:2 A5:2 C6:2 | A5:6 -:2`,
        counter: 'G4:8 | F4:8 | E4:8 | D4:8 | G4:8 | A4:8 | C5:8 | A4:4 F#4:4',
      },
      B: {
        chords: 'Em7 Bm7 Cmaj7 G Em7 Bm7 C D',
        melody: `B5:3 A5:1 G5:2 E5:2 | F#5:4 D5:4 | E5:3 F#5:1 G5:2 E5:2 | D5:6 -:2
          | B5:3 A5:1 G5:2 B5:2 | A5:3 F#5:1 D5:4 | E5:2 G5:2 C6:2 B5:2 | A5:6 -:2`,
        counter: 'G4:8 | F#4:8 | E4:8 | D4:4 G4:4 | B4:8 | A4:8 | G4:8 | F#4:4 A4:4',
      },
      End: {
        chords: 'G F C G Em7 C D G',
        melody: `D5:3 B4:3 D5:2 | C5:3 A4:3 C5:2 | E5:3 D5:1 C5:2 G4:2 | B4:1 D5:1 G5:4 -:2
          | B5:3 G5:3 E5:2 | G5:3 E5:3 C5:2 | D5:2 E5:1 F#5:3 A5:2 | G5:6 -:2`,
        counter: 'G4:8 | F4:8 | E4:8 | D4:8 | G4:8 | E4:8 | F#4:8 | G4:8',
      },
      Rest: REST,
    },
    form: [
      { play: 'A', with: ['mallets', 'nature'] },
      { play: 'A', lead: ['ocarina'], with: ['mallets', 'bass'] },
      { play: 'End', lead: ['ocarina'], with: ['mallets', 'bass', 'drums', 'pick'] },
      { play: 'B', lead: ['piano'], counter: 'strings', with: ['mallets', 'bass', 'drums', 'pad'] },
      { play: 'End', lead: ['flute', 'piano'], counter: 'strings', with: ['mallets', 'bass', 'drums', 'pick'] },
      { play: 'B', lead: ['flute'], counter: 'strings', with: ['pick', 'bass', 'drums', 'pad', 'mallets'] },
      { play: 'End', lead: ['kalimba'], with: ['mallets', 'pad'] },
      { play: 'Rest', with: ['nature'] },
    ],
  },

  /** A cello in low, golden light. No plucked strings, which belong to spring. */
  autumn: {
    tempo: 80, swing: 0.1,
    sections: {
      A: {
        chords: 'Fmaj7 C/E Dm7 Bb F C Bb C',
        melody: `A4:2 C5:2 F5:3 E5:1 | E5:3 D5:1 C5:2 G4:2 | A4:2 D5:2 F5:3 G5:1 | F5:2 D5:4 C5:2
          | A5:3 G5:1 F5:2 C5:2 | G5:3 F5:1 E5:4 | D5:2 F5:2 G5:2 F5:2 | G5:6 -:2`,
        counter: 'A4:8 | G4:8 | F4:8 | F4:8 | A4:8 | E4:8 | D4:8 | E4:4 G4:4',
      },
      End: {
        chords: 'Fmaj7 C/E Dm7 Bb F Gm7 C F',
        melody: `A4:2 C5:2 F5:3 E5:1 | E5:3 D5:1 C5:2 G4:2 | A4:2 D5:2 F5:3 G5:1 | F5:2 D5:4 C5:2
          | A5:3 G5:1 F5:2 C5:2 | D5:2 F5:2 Bb5:3 A5:1 | G5:3 F5:1 E5:2 G5:2 | F5:6 -:2`,
        counter: 'A4:8 | G4:8 | F4:8 | F4:8 | A4:8 | G4:8 | E4:8 | A4:8',
      },
      B: {
        chords: 'Dm7 Am7 Bbmaj7 F Gm7 Am7 Bb C',
        melody: `D5:3 E5:1 F5:4 | E5:4 C5:2 A4:2 | D5:3 C5:1 D5:2 F5:2 | C5:6 -:2
          | Bb5:4 G5:2 D5:2 | A5:3 G5:1 E5:4 | F5:2 G5:2 A5:2 D6:2 | C6:6 -:2`,
        counter: 'A4:8 | G4:8 | F4:8 | A4:8 | Bb4:8 | C5:8 | F4:8 | E4:4 G4:4',
      },
      Rest: REST,
    },
    form: [
      { play: 'B', lead: ['cello'], with: ['pad', 'nature'] },
      { play: 'A', lead: ['cello'], with: ['pick', 'bass'] },
      { play: 'End', lead: ['piano'], counter: 'strings', with: ['pick', 'bass', 'drums', 'mallets'] },
      { play: 'B', lead: ['cello'], counter: 'strings', with: ['pick', 'bass', 'drums', 'pad'] },
      { play: 'End', lead: ['cello', 'piano'], counter: 'strings', with: ['pick', 'bass', 'drums', 'mallets'] },
      { play: 'B', lead: ['piano'], with: ['pad'] },
      { play: 'End', lead: ['cello'], with: ['pick', 'bass', 'pad'] },
      { play: 'Rest', with: ['nature'] },
    ],
  },

  /** A piano in a snowed-in house, and stars outside */
  winter: {
    tempo: 74, swing: 0,
    sections: {
      A: {
        chords: 'Bm7 Gmaj7 D A Bm7 Gmaj7 Em7 F#m7',
        melody: `F#5:3 B5:3 A5:2 | F#5:6 D5:2 | A5:3 F#5:3 E5:2 | E5:6 -:2
          | F#5:3 B5:3 C#6:2 | D6:4 B5:4 | G5:3 B5:3 A5:2 | A5:4 F#5:2 -:2`,
        counter: 'D4:8 | B3:8 | F#4:8 | C#4:4 E4:4 | F#4:8 | F#4:8 | G4:8 | A4:8',
      },
      B: {
        chords: 'Gmaj7 A Bm7 D/F# Gmaj7 A D D',
        melody: `D6:4 B5:2 F#5:2 | C#6:4 A5:4 | B5:3 C#6:1 D6:4 | A5:6 -:2
          | B5:3 A5:1 G5:2 D5:2 | E5:4 A5:4 | F#5:8 | -:8`,
        counter: 'B4:8 | A4:8 | F#4:8 | F#4:8 | G4:8 | E4:4 C#4:4 | D4:8 | A3:8',
      },
      Rest: REST,
    },
    form: [
      { play: 'A', with: ['pick', 'nature'] },
      { play: 'A', lead: ['bells'], with: ['pick', 'bass'] },
      { play: 'B', lead: ['bells'], with: ['pick', 'bass', 'pad'] },
      { play: 'A', lead: ['flute'], counter: 'strings', with: ['pick', 'bass', 'mallets'] },
      { play: 'B', lead: ['piano', 'bells'], counter: 'strings', with: ['pick', 'bass', 'pad'] },
      { play: 'A', lead: ['piano'], with: ['pad'] },
      { play: 'Rest', with: ['nature'] },
    ],
  },

  room: {
    tempo: 72, swing: 0.2,
    sections: {
      A: {
        chords: 'Cmaj7 Am7 Fmaj7 G6 Em7 Am7 Dm7 G7',
        melody: `E5:3 G5:5 | E5:2 D5:2 C5:4 | A4:3 C5:5 | D5:6 -:2
          | G5:3 B4:5 | C5:2 D5:2 E5:4 | F5:3 D5:5 | D5:2 B4:2 G4:4`,
      },
    },
    form: [
      { play: 'A', lead: ['keys'], with: ['pick', 'bass'] },
      { play: 'A', with: ['pick', 'bass', 'mallets'] },
      { play: 'A', lead: ['kalimba'], with: ['pick', 'bass', 'pad'] },
      { play: 'A', with: ['pick', 'bass'] },
    ],
  },
}

const STEPS: Record<string, number> = { C: 0, D: 2, E: 4, F: 5, G: 7, A: 9, B: 11 }
const step = (name: string) => STEPS[name[0]] + (name[1] === '#' ? 1 : name[1] === 'b' ? -1 : 0)

/** Number of a note on the keyboard, 69 being the A of 440 Hz */
export const noteOf = (name: string) => step(name) + 12 * (Number(name.at(-1)) + 1)

const KINDS: Record<string, number[]> = { '': [0, 4, 7], m: [0, 3, 7], maj7: [0, 4, 7, 11], m7: [0, 3, 7, 10], 6: [0, 4, 7, 9], 7: [0, 4, 7, 10] }
/** The bass note, and the others placed close together around middle C. "N" is no chord. */
export function chordOf(name: string) {
  if (name === 'N') return null
  const [, root, kind, low] = /^([A-G][#b]?)(m7|maj7|m|6|7|)(?:\/([A-G][#b]?))?$/.exec(name)!
  const bass = 36 + ((step(low ?? root) + 12) % 12)
  const tones = KINDS[kind].map((up) => 53 + ((step(root) + up + 12 - 5) % 12)).sort((a, b) => a - b)
  return { bass: bass < 40 ? bass + 12 : bass, tones }
}

export type Note = { at: number; length: number; note: number }
/** Reads a melody bar by bar; `at` and `length` are eighths. */
export function barsOf(melody: string): Note[][] {
  return melody.split('|').map((bar) => {
    let at = 0
    return bar.trim().split(/\s+/).flatMap((word) => {
      const [name, eighths] = word.split(':')
      const begin = at
      at += Number(eighths)
      return name === '-' ? [] : [{ at: begin, length: Number(eighths), note: noteOf(name) }]
    })
  })
}
export const chordsOf = (section: Section) => section.chords.trim().split(/\s+/).map(chordOf)

/** The whole tune written out, bar after bar. `rise` goes up and down once in every part, like a breath. */
export function scoreOf(tune: Tune) {
  return tune.form.flatMap((part) => {
    const section = tune.sections[part.play]
    const chords = chordsOf(section)
    const melody = barsOf(section.melody)
    const counter = section.counter ? barsOf(section.counter) : []
    return chords.map((chord, i) => ({
      index: i, chord, part, melody: melody[i], counter: counter[i] ?? [], rise: Math.sin((Math.PI * (i + 0.5)) / chords.length),
    }))
  })
}
export type Bar = ReturnType<typeof scoreOf>[number]
