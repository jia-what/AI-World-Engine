import { picture } from './pictures'

/** The pictures a learner can choose from. The server knows the same names. */
export const STAMPS = {
  meadow: '湖畔绿野', maple: '红叶山谷', snow: '雪松小镇', home: '茅草小屋',
  greenhouse: '花房', balloon: '热气球', star: '观星岛', aurora: '极光岛',
} as const
export type Stamp = keyof typeof STAMPS

export const stampPicture = (name: string) => picture(`stamp-${name}`) ?? picture('stamp-meadow')
