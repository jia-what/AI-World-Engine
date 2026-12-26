import { describe, expect, it } from 'vitest'
import { levelBefore, type Chapter, type Season, type Step } from '../src/api/study'
import { chapterNumber, chapterOf, CHART, hourOf, inLight, ISLANDS, islandAt, landOf, PLOTS } from '../src/world/lands'
import { firstStop, toLevels } from '../src/world/levels'
import { inventNames, presetNames } from '../src/world/names'
import { picture } from '../src/world/pictures'

const SEASONS: Season[] = ['spring', 'summer', 'autumn', 'winter']
let id = 0
const step = (status: Step['status'], plot = 1): Step => ({
  number: 1, plot, scenarioId: ++id, title: `关卡 ${id}`, goal: '', status, instanceId: null, hasPrep: true, place: 'house',
  tasks: [], level: null, passedLevels: [],
})
const chapter = (...islands: Step[][]): Chapter => ({
  id: 1, title: '启程', islands: SEASONS.map((season, i) => ({ season, title: season, steps: islands[i] ?? [] })),
})

describe('关卡', () => {
  it('接着没聊完的那一关，而不是第一个开着的', () => {
    const levels = toLevels([chapter([step('done', 1), step('ready', 3), step('started', 5)], [step('locked')])])
    expect(levels.map((level) => level.state)).toEqual(['done', 'open', 'next', 'locked'])
    expect(levels.map((level) => [level.map, level.slot])).toEqual([[0, 0], [0, 2], [0, 4], [1, 0]])
  })

  it('没有聊到一半的，就从第一个开着的继续；全部通过以后没有下一关', () => {
    expect(toLevels([chapter([step('done')], [step('ready'), step('ready')])]).map((level) => level.state)).toEqual(['done', 'next', 'open'])
    expect(toLevels([chapter([step('done')])]).some((level) => level.state === 'next')).toBe(false)
    expect(toLevels([])).toEqual([])
  })

  it('第二章的岛接着第一章往下数', () => {
    const levels = toLevels([chapter([step('done')]), chapter([], [step('ready')])])
    expect(levels[1].map).toBe(ISLANDS + 1)
  })

  it('旅人停在该玩的那一关，其次是开着的，再其次是最后通过的', () => {
    const levels = toLevels([chapter([step('done'), step('ready')], [step('ready'), step('done')], [step('done'), step('done')], [step('locked'), step('locked')])])
    expect(firstStop(levels, 0)).toBe(levels[1])
    expect(firstStop(levels, 1)).toBe(levels[2])
    expect(firstStop(levels, 2)).toBe(levels[5])
    expect(firstStop(levels, 3)).toBe(levels[6])
    expect(firstStop(levels, 4)).toBeUndefined()
  })

  it('锁着的关卡说得出要先通过哪一关，跨岛也一样', () => {
    const before = step('ready')
    const locked = step('locked')
    const chapters = [chapter([step('ready'), before], [locked])]
    expect(levelBefore(chapters, locked.scenarioId)).toBe(before.title)
    expect(levelBefore(chapters, before.scenarioId)).toBeUndefined()
    expect(levelBefore(chapters, -1)).toBeUndefined()
  })
})

describe('地图', () => {
  it('每章四个岛按春夏秋冬排，每三章轮一遍白天、黄昏、夜晚', () => {
    expect([0, 1, 2, 3].map((map) => landOf(map).season)).toEqual(SEASONS)
    expect([0, 1, 2, 3].map(hourOf)).toEqual(['day', 'dusk', 'night', 'day'])
    expect(chapterOf(ISLANDS * 2 - 1)).toBe(1)
    expect(landOf(ISLANDS).picture).toBe(inLight(landOf(0).picture, 'dusk'))
    const chapters = [chapter(), chapter([], [step('ready')])]
    expect(islandAt(chapters, ISLANDS + 1)).toBe(chapters[1].islands[1])
  })

  it('十二张地图和三种时辰的大地图都有图', () => {
    for (let map = 0; map < ISLANDS * 3; map++) expect(picture(landOf(map).picture), landOf(map).picture).toBeTruthy()
    for (const { picture: name } of Object.values(CHART)) {
      for (const hour of ['day', 'dusk', 'night'] as const) expect(picture(inLight(name, hour)), `${name} ${hour}`).toBeTruthy()
    }
  })

  it('每块地都有位置、停步点，并且都在图里', () => {
    for (let map = 0; map < ISLANDS; map++) {
      const land = landOf(map)
      expect(land.plots).toHaveLength(PLOTS)
      expect(land.stand).toHaveLength(PLOTS)
      for (const [x, y] of land.plots) expect(x > 0 && x < 100 && y > 0 && y < 100).toBe(true)
      for (const [point] of land.stand) expect(land.way[point]).toBeDefined()
    }
    for (const { plots, signs } of Object.values(CHART)) {
      expect(plots.map((isle) => isle.length)).toEqual(Array(ISLANDS).fill(PLOTS))
      expect(signs).toHaveLength(ISLANDS)
    }
  })
})

describe('章节', () => {
  it('章号写成中文数字', () => {
    expect([0, 9, 10, 19, 20, 98, 99].map(chapterNumber)).toEqual(['第一章', '第十章', '第十一章', '第二十章', '第二十一章', '第九十九章', '第 100 章'])
  })

  it('前三章有现成的名字，被占用或更往后就要另起', () => {
    expect(presetNames(0, new Set())?.title).toBe('启程')
    expect(presetNames(0, new Set(['椰风海湾']))).toBeNull()
    expect(presetNames(3, new Set())).toBeNull()
  })

  it('随机起的名字不重复，用完了就往后编号', () => {
    const used = new Set<string>()
    for (let i = 0; i < 120; i++) {
      const { title, islands } = inventNames(used)
      for (const name of [title, ...islands]) {
        expect(used.has(name)).toBe(false)
        used.add(name)
      }
    }
  })
})
