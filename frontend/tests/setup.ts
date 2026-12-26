// The rules under test need no page, only these two things of a browser.
import { beforeEach } from 'vitest'

const kept = new Map<string, string>()
const storage = {
  getItem: (key: string) => kept.get(key) ?? null,
  setItem: (key: string, value: string) => void kept.set(key, String(value)),
  removeItem: (key: string) => void kept.delete(key),
}
Object.defineProperty(globalThis, 'localStorage', { value: storage, configurable: true })
Object.defineProperty(globalThis, 'window', {
  value: Object.assign(new EventTarget(), {
    localStorage: storage, setTimeout: setTimeout.bind(globalThis), clearTimeout: clearTimeout.bind(globalThis),
  }),
  configurable: true,
})

beforeEach(() => kept.clear())
