import type { Season } from '../api/study'

export type ChapterNames = { title: string; islands: string[] }

/** The first three chapters have names of their own. */
const PRESETS: ChapterNames[] = [
  { title: '启程', islands: ['湖畔绿野', '椰风海湾', '红叶山谷', '雪原小镇'] },
  { title: '归航', islands: ['晚风草甸', '落日沙滩', '落霞枫林', '暮雪村'] },
  { title: '星夜', islands: ['萤火湖湾', '星海渔港', '月下枫谷', '极光雪原'] },
]

/** Every first word goes with every second one. */
const WORDS: Record<Season | 'chapter', [string, string]> = {
  chapter: ['追 听 逐 寻 望 踏 问 拾 乘 观', '风 潮 云 光 海 雪 月 星 浪 霞'],
  spring: ['薄雾 新芽 和风 细雨 晨光 落英 春水 青藤', '花溪 草甸 田园 竹林 湖畔 花谷 绿坡 茶山'],
  summer: ['远帆 白沙 碧波 蝉鸣 晴空 珊瑚 海鸥 阳光', '海湾 沙滩 椰林 渔港 礁岛 浅滩 船坞 海岸'],
  autumn: ['金穗 落霞 霜叶 桂香 秋水 晚枫 橡果 暖阳', '山谷 枫林 果园 麦田 石桥 山丘 村落 牧场'],
  winter: ['初雪 寒星 冰晶 松涛 白桦 银霜 暖炉 雪夜', '小镇 雪原 冰湖 山村 松林 驿站 木屋 峡谷'],
}

function invent(kind: Season | 'chapter', used: Set<string>) {
  const [first, second] = WORDS[kind].map((words) => words.split(' '))
  const free = first.flatMap((a) => second.map((b) => a + b)).filter((name) => !used.has(name))
  if (free.length) return free[Math.floor(Math.random() * free.length)]
  // Every combination is taken: count on.
  let n = 2
  while (used.has(first[0] + second[0] + n)) n++
  return first[0] + second[0] + n
}

/** Names nobody has used yet, put together at random. */
export function inventNames(used: Set<string>): ChapterNames {
  return {
    title: invent('chapter', used),
    islands: (['spring', 'summer', 'autumn', 'winter'] as const).map((season) => invent(season, used)),
  }
}

/** The names prepared for this chapter, or null when somebody has to choose. */
export function presetNames(index: number, used: Set<string>) {
  const names = PRESETS[index]
  return names && ![names.title, ...names.islands].some((name) => used.has(name)) ? names : null
}
