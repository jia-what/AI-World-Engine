import { onUnmounted, reactive, watch, type Ref } from 'vue'

/**
 * The room an element has on the screen: its width, and the height from its top edge down to `below` pixels above
 * the bottom. Zero until the element is there. Pages use it to show just as many items as fit.
 */
export function useRoom(el: Ref<HTMLElement | undefined>, below: () => number) {
  const room = reactive({ width: 0, height: 0, narrow: false })
  function measure() {
    if (!el.value) return
    const box = el.value.getBoundingClientRect()
    room.narrow = window.innerWidth <= 760
    room.width = box.width
    room.height = window.innerHeight - (box.top + window.scrollY) - below()
  }
  watch(el, measure, { flush: 'post' })
  window.addEventListener('resize', measure)
  onUnmounted(() => window.removeEventListener('resize', measure))
  return room
}

/** The page on which the first item of the old page is found once pages have another size. */
export const samePlace = (page: number, oldSize: number, newSize: number) => Math.floor(((page - 1) * oldSize) / newSize) + 1
