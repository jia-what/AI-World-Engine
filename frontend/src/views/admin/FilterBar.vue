<template>
  <div class="bar">
    <div class="chips" role="group" aria-label="筛选">
      <button v-for="[key, name] in options" :key="key" type="button" :aria-pressed="filter === key" @click="filter = key">
        {{ name }}<b>{{ counts?.[key] ?? '–' }}</b>
      </button>
    </div>
    <label class="search">
      <ToonIcon name="search" :size="20" />
      <input v-model="keyword" type="search" class="toon-field" maxlength="64" :placeholder="placeholder" :aria-label="placeholder" />
    </label>
  </div>
</template>

<script setup lang="ts" generic="K extends string">
import ToonIcon from '../../world/ToonIcon.vue'

defineProps<{ options: readonly (readonly [K, string])[]; counts: Record<K, number> | null; placeholder: string }>()
const filter = defineModel<K>('filter', { required: true })
const keyword = defineModel<string>('keyword', { required: true })
</script>

<style scoped>
.bar { display: flex; flex-wrap: wrap; align-items: center; justify-content: space-between; gap: 12px 20px; margin-bottom: 18px }
.chips { display: flex; flex-wrap: wrap; gap: 9px }
.chips button { display: flex; align-items: center; gap: 9px; height: 46px; padding: 0 9px 0 17px; font-size: 17px; font-weight: 900; background: #fffaf0; border: 3px solid var(--ink); border-radius: 17px 15px 18px 14px; box-shadow: 0 4px 0 var(--ink) }
.chips button:hover { background: #f6e3ae }
.chips button:active { transform: translateY(3px); box-shadow: 0 1px 0 var(--ink) }
.chips [aria-pressed='true'], .chips [aria-pressed='true']:hover { background: var(--yellow) }
.chips b { min-width: 30px; padding: 0 7px; line-height: 27px; text-align: center; background: #2b1f1817; border-radius: 10px }
.chips [aria-pressed='true'] b { color: #fff7e2; background: var(--ink) }
.search { position: relative; flex: 0 1 300px }
.search svg { position: absolute; left: 14px; top: 14px; pointer-events: none }
.search input { padding-left: 43px }

@media (max-width: 760px) {
  .bar { gap: 11px; margin-bottom: 14px }
  .chips { gap: 7px }
  .chips button { height: 42px; gap: 6px; padding: 0 6px 0 11px; font-size: 16px }
  .chips b { min-width: 25px; padding: 0 5px }
  .search { flex-basis: 100% }
}
</style>
