/**
 * Opening lines and preparation are written for three bands instead of five levels, which leaves less to check.
 * Must match the bands in DialogueLevel.java.
 */
export type Band = 'basic' | 'middle' | 'high'

export const BANDS: { key: Band; name: string; range: string; levels: string[] }[] = [
  { key: 'basic', name: '入门', range: 'A1–A2', levels: ['A1', 'A2'] },
  { key: 'middle', name: '进阶', range: 'B1–B2', levels: ['B1', 'B2'] },
  { key: 'high', name: '高阶', range: 'C1', levels: ['C1'] },
]
