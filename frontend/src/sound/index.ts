import { shallowRef, watch } from 'vue'
import type { Router } from 'vue-router'
import type { Season } from '../api/study'
import { useAuthStore } from '../stores/auth'
import { speaking } from '../utils/speech'
import type { Hour } from '../world/lands'
import { awake, musicLevel, theDesk, wake } from './desk'
import { play, type Effect } from './effects'
import { Player } from './music'
import type { TuneName } from './tunes'

export { play } from './effects'

/** The island on screen. The map page says which one it is. */
export const island = shallowRef<{ season: Season; hour: Hour } | null>(null)

/** Rooms where one reads and reviews. In a conversation and in the level test one has to listen, so there is no music. */
const QUIET = ['scenarios', 'scenario-prep', 'vocabulary', 'corrections', 'my-learning', 'review', 'review-sentences', 'analytics', 'profile']

const PRESSABLE = 'button, a[href], [role="button"], summary'
/** What a key sounds like. `data-sound` names another effect, or "none" when the page plays its own. */
function soundOf(key: Element): Effect | null {
  const own = (key as HTMLElement).dataset.sound
  if (own) return own === 'none' ? null : own as Effect
  if (key.matches('.toon-key.is-go')) return 'go'
  if (key.matches('.toon-key')) return 'key'
  return key.matches('[role="switch"]') ? 'flip' : 'tap'
}

/** Called once. Nothing sounds before the first click, and the pages for administrators stay silent. */
export function startSound(router: Router) {
  const working = () => Boolean(router.currentRoute.value.meta.admin)
  let pressed: { key: Element; at: number } | null = null
  const press = (event: Event) => {
    wake()
    const key = (event.target as Element | null)?.closest?.(PRESSABLE)
    if (!key || working() || key.matches(':disabled, [aria-disabled="true"]')) return
    // A mouse button sounds when it goes down, as the key moves. A finger may only want to scroll.
    if (event.type === 'pointerdown') {
      if ((event as PointerEvent).pointerType !== 'mouse' || (event as PointerEvent).button) return
      pressed = { key, at: event.timeStamp }
    } else if (pressed?.key === key && event.timeStamp - pressed.at < 1500) {
      pressed = null
      return
    }
    const sound = soundOf(key)
    if (sound) play(sound)
  }
  document.addEventListener('pointerdown', press, true)
  document.addEventListener('click', press, true)
  document.addEventListener('keydown', wake, true)

  let player: Player | null = null
  watch(() => {
    if (!awake.value || !musicLevel.value) return ''
    const name = String(router.currentRoute.value.name ?? '')
    if (name === 'study') return island.value ? `${island.value.season} ${island.value.hour}` : ''
    // Visitors have no menu in which to turn it off.
    return QUIET.includes(name) && useAuthStore().isAuthenticated ? 'room day' : ''
  }, (tune) => {
    player?.stop()
    player = null
    const desk = theDesk()
    if (!tune || !desk) return
    const [name, hour] = tune.split(' ') as [TuneName, Hour]
    player = new Player(desk, name, hour)
    void player.start()
    if (speaking.value) player.hush(true)
  }, { immediate: true })
  watch(speaking, (now) => player?.hush(now))
}
