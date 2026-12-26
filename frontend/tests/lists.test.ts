import { readFileSync } from 'node:fs'
import { describe, expect, it, vi } from 'vitest'
import { createRenderer, defineComponent, h, nextTick } from 'vue'
import type { ListPage } from '../src/api/management'
import { BANDS } from '../src/views/admin/bands'
import { useList } from '../src/views/admin/useList'
import { DIFFICULTIES } from '../src/world/difficulty'
import { CARE, flowerOf, plantOf, STAGES } from '../src/world/growth'
import { picture } from '../src/world/pictures'
import { isOutdoors, placeKey, PLACES, roomOf, ROOMS } from '../src/world/places'
import { QUESTION_KINDS } from '../src/world/questions'
import { samePlace } from '../src/world/room'
import { MISTAKES } from '../src/world/skills'
import { STAMPS, stampPicture } from '../src/world/stamps'

const java = (path: string) => readFileSync(new URL(`../../backend/src/main/java/com/aiworldengine/${path}`, import.meta.url), 'utf8')
/** The names inside `"a|b" + "|c"` after `NAME =` */
const names = (source: string, constant: string) =>
  [...source.match(new RegExp(`${constant} =([^;]*);`))![1].matchAll(/"([^"]*)"/g)].map((part) => part[1]).join('').split('|').filter(Boolean)

describe('前后端的名单一致', () => {
  const draft = java('modules/scenario/application/ScenarioDraft.java')

  it('地点', () => {
    expect([...names(draft, 'OWN_PLACES'), ...names(draft, ' PLACES')].sort()).toEqual(Object.keys(PLACES).sort())
  })

  it('室内外画面，并且每一张都画好了', () => {
    const rooms = ROOMS.flatMap((group) => group.rooms.map(([room]) => room))
    expect(rooms.sort()).toEqual(names(draft, 'ROOMS').sort())
  })

  it('错误类型', () => {
    const source = java('modules/correction/domain/ErrorType.java')
    expect([...source.matchAll(/\b([A-Z]+)\(Skill\./g)].map((match) => match[1].toLowerCase()).sort()).toEqual(Object.keys(MISTAKES).sort())
  })

  it('邮票和题型', () => {
    expect(java('modules/user/api/UserAccountController.java')).toContain(`"${Object.keys(STAMPS).join('|')}"`)
    const kinds = java('modules/leveltest/application/QuestionBankService.java').match(/QUESTIONS = Map\.of\(([^)]*)\)/)![1]
    expect(Object.fromEntries([...kinds.matchAll(/"(\w+)", (\d)/g)].map((match) => [match[1], Number(match[2])])))
      .toEqual(Object.fromEntries(Object.entries(QUESTION_KINDS).map(([kind, { questions }]) => [kind, questions])))
  })

  it('难度分段', () => {
    expect(BANDS.flatMap((band) => band.levels)).toEqual([...DIFFICULTIES])
    expect(java('modules/runtime/domain/DialogueLevel.java')).toContain(`List.of(${BANDS.map((band) => `"${band.key}"`).join(', ')})`)
  })
})

describe('画面', () => {
  it('每种房子三种光线都有图，通用房子每个情景固定用一张画面', () => {
    for (const [name, place] of Object.entries(PLACES)) {
      for (const room of [place.room].flat()) expect(picture(`room-${room}`), `${name} ${room}`).toBeTruthy()
    }
    expect(roomOf('house', null, 4)).toBe(roomOf('house', null, 4))
    expect(new Set([0, 1, 2].map((id) => roomOf('house', null, id))).size).toBe(3)
  })

  it('选了画面就用选的，不认识的地点和画面退回默认', () => {
    expect(roomOf('coffee', 'beach')).toBe('room-beach')
    expect(roomOf('coffee', 'moon')).toBe('room-coffee')
    expect(placeKey('castle')).toBe('house')
    expect([isOutdoors('coffee'), isOutdoors('coffee', 'park'), isOutdoors('directions')]).toEqual([false, true, true])
  })

  it('每种花的每个阶段、每枚邮票都有图', () => {
    const kinds = new Set<string>()
    for (let id = 0; id < 18; id++) {
      kinds.add(flowerOf(id))
      STAGES.forEach((_, stage) => expect(plantOf(id, stage), `${flowerOf(id)} ${stage}`).toBeTruthy())
    }
    expect(kinds.size).toBe(18)
    expect(flowerOf(18)).toBe(flowerOf(0))
    expect(CARE).toHaveLength(STAGES.length)
    for (const stamp of Object.keys(STAMPS)) expect(picture(`stamp-${stamp}`), stamp).toBeTruthy()
    expect(stampPicture('gone')).toBe(picture('stamp-sail'))
  })
})

describe('分页列表', () => {
  const page = (items: number[], all: number): ListPage<number, 'open'> => ({ items, counts: { all, open: 1 }, size: 2 } as never)
  /** Runs the composable inside a component without a page to draw on. */
  function mount(fetch: Parameters<typeof useList<number, 'open'>>[0]) {
    let list!: ReturnType<typeof useList<number, 'open'>>
    const node = () => ({})
    const { createApp } = createRenderer<object, object>({
      createElement: node, createText: node, createComment: node, insert() {}, remove() {}, setText() {}, setElementText() {},
      patchProp() {}, parentNode: () => null, nextSibling: () => null,
    })
    createApp(defineComponent({ setup() { list = useList(fetch); return () => h('i') } })).mount({})
    return list
  }
  const settled = async () => { for (let i = 0; i < 5; i++) await nextTick() }

  it('只显示最后一次请求的结果', async () => {
    const waiting: ((value: ListPage<number, 'open'>) => void)[] = []
    const list = mount(() => new Promise((resolve) => waiting.push(resolve)))
    void list.load(2)
    waiting[1](page([3, 4], 5))
    await settled()
    waiting[0](page([1, 2], 5))
    await settled()
    expect([list.data.value?.items, list.page.value, list.pages.value]).toEqual([[3, 4], 2, 3])
  })

  it('最后一页空了就退回前一页', async () => {
    const list = mount(async ({ page: at }) => (at === 2 ? page([], 2) : page([1, 2], 2)))
    await list.load(2)
    expect([list.data.value?.items, list.page.value]).toEqual([[1, 2], 1])
  })

  it('打字停下来才搜索，而且从第一页开始', async () => {
    vi.useFakeTimers()
    // The page kept its own copy of the timers.
    Object.assign(window, { setTimeout, clearTimeout })
    const fetch = vi.fn(async () => page([1], 1))
    const list = mount(fetch)
    await settled()
    fetch.mockClear()
    for (const text of ['h', 'ho', ' hotel ']) {
      list.keyword.value = text
      await nextTick()
      vi.advanceTimersByTime(100)
    }
    expect(fetch).not.toHaveBeenCalled()
    await vi.advanceTimersByTimeAsync(300)
    expect(fetch).toHaveBeenCalledTimes(1)
    expect(fetch).toHaveBeenCalledWith({ page: 1, filter: undefined, keyword: 'hotel' })
    vi.useRealTimers()
  })

  it('换了每页个数，仍然翻在原来的地方', () => {
    expect(samePlace(3, 10, 5)).toBe(5)
    expect(samePlace(5, 5, 10)).toBe(3)
    expect(samePlace(1, 8, 3)).toBe(1)
  })
})
