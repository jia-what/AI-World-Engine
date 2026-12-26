import { picture } from './pictures'

/** How far the plant of a word has grown. The server decides it by how long the word is remembered, in Growth.java. */
export const STAGES = ['刚发芽', '长叶子了', '有花苞了', '开花了']
/** What the plant needs next. */
export const CARE = ['能记住 3 天以上，就会长出叶子', '能记住 10 天以上，就会长出花苞', '能记住 30 天以上，就会开花', '已经记牢了，忘记的话会蔫下去']

// Words that were saved one after the other get different kinds, so a shelf is never all the same.
const FLOWERS = [
  ['daisy-red', '红色雏菊'], ['tulip-pink', '粉色郁金香'], ['sunflower-gold', '金色向日葵'], ['hyacinth-violet', '紫色风信子'],
  ['hydrangea-blue', '蓝色绣球'], ['rose-red', '红色玫瑰'], ['lily-white', '白色百合'], ['bellflower-blue', '蓝色风铃草'],
  ['daisy-yellow', '黄色雏菊'], ['tulip-orange', '橙色郁金香'], ['sunflower-rust', '橘红向日葵'], ['hyacinth-pink', '粉色风信子'],
  ['hydrangea-pink', '粉色绣球'], ['rose-peach', '蜜桃色玫瑰'], ['lily-coral', '橙色百合'], ['bellflower-lilac', '淡紫风铃草'],
  ['daisy-purple', '紫色雏菊'], ['tulip-white', '白色郁金香'],
]
const kindOf = (wordId: number) => FLOWERS[wordId % FLOWERS.length]

/** Every word keeps its own flower from seedling to bloom. */
export const flowerOf = (wordId: number) => kindOf(wordId)[1]
export const plantName = (wordId: number, stage: number) => `plant-${kindOf(wordId)[0]}-${stage}`
export const plantOf = (wordId: number, stage: number) => picture(plantName(wordId, stage))
