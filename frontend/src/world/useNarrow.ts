import { onBeforeUnmount, ref } from 'vue'

/** True on phones, where the big map stands upright. */
export function useNarrow() {
  const query = window.matchMedia('(max-width: 760px)')
  const narrow = ref(query.matches)
  const update = () => { narrow.value = query.matches }
  query.addEventListener('change', update)
  onBeforeUnmount(() => query.removeEventListener('change', update))
  return narrow
}
