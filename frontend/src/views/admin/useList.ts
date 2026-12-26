import { computed, onBeforeUnmount, onMounted, ref, shallowRef, watch, type Ref } from 'vue'
import type { ListPage } from '../../api/management'

/** A list in pages with a filter and a search field. Only the answer to the latest request is shown. */
export function useList<T, F extends string>(
  fetch: (query: { page: number; filter?: F; keyword?: string }) => Promise<ListPage<T, F>>,
  start: { filter?: F; keyword?: string } = {},
) {
  const data = shallowRef<ListPage<T, F> | null>(null)
  const page = ref(1)
  const filter = ref(start.filter ?? 'all') as Ref<F | 'all'>
  const keyword = ref(start.keyword ?? '')
  const loading = ref(false)
  const error = ref('')
  const pages = computed(() => (data.value ? Math.ceil(data.value.counts[filter.value] / data.value.size) : 0))
  let latest = 0
  let timer = 0

  async function load(target = page.value): Promise<void> {
    window.clearTimeout(timer)
    const request = ++latest
    loading.value = true
    error.value = ''
    try {
      const result = await fetch({
        page: target, filter: filter.value === 'all' ? undefined : filter.value, keyword: keyword.value.trim() || undefined,
      })
      if (request !== latest) return
      // The last row of a page may have moved to another filter.
      if (!result.items.length && target > 1) return await load(target - 1)
      data.value = result
      page.value = target
    } catch (failure) {
      if (request === latest) error.value = failure instanceof Error ? failure.message : '列表加载失败'
    } finally {
      if (request === latest) loading.value = false
    }
  }

  watch(filter, () => load(1))
  watch(keyword, () => {
    window.clearTimeout(timer)
    timer = window.setTimeout(() => load(1), 300)
  })
  onMounted(() => load())
  onBeforeUnmount(() => window.clearTimeout(timer))
  return { data, page, pages, filter, keyword, loading, error, load }
}
