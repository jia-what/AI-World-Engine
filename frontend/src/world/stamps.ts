import { picture } from './pictures'

/** The pictures a learner can choose from. The server knows the same names. */
export const STAMPS = {
  sail: '帆船', light: '灯塔', bike: '单车', tent: '帐篷',
  scope: '望远镜', palm: '椰树', castle: '沙堡', case: '行李箱',
} as const
export type Stamp = keyof typeof STAMPS

export const stampPicture = (name: string) => picture(`stamp-${name}`) ?? picture('stamp-sail')
