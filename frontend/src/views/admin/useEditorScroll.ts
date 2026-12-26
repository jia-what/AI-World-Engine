import { nextTick, watch } from 'vue'

/** An editor takes the place of its list: it starts at the top, and closing it leads back to the same row. */
export function useEditorScroll(open: () => boolean) {
  let before = 0
  watch(open, async (now) => {
    const work = document.querySelector('.work')
    if (!work) return
    if (now) before = work.scrollTop
    await nextTick()
    work.scrollTop = now ? 0 : before
  })
}
