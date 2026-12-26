<template>
  <fieldset :disabled="disabled">
    <legend>{{ label }}</legend>
    <label v-for="level in DIFFICULTIES" :key="level" :data-level="level">
      <input v-model="model" type="radio" :value="level" /><span>{{ level }}</span>
    </label>
  </fieldset>
</template>

<script setup lang="ts">
import { DIFFICULTIES } from '../../world/difficulty'

defineProps<{ label: string; disabled?: boolean }>()
const model = defineModel<string>({ required: true })
</script>

<style scoped>
fieldset { display: flex; flex-wrap: wrap; gap: 7px; min-width: 0; margin: 0; padding: 0; border: 0 }
legend { margin-bottom: 6px; padding: 0; font-weight: 900 }
label { position: relative; cursor: pointer }
input { position: absolute; inset: 0; width: 100%; height: 100%; margin: 0; opacity: 0; cursor: inherit }
span { display: block; min-width: 50px; font-size: 17px; font-weight: 900; line-height: 36px; text-align: center; background: #fffaf0; border: 2.5px solid #a8977d; border-radius: 13px 11px 14px 10px }
label:hover span { border-color: var(--ink) }
input:checked + span { background: var(--level); border-color: var(--ink); box-shadow: 0 3px 0 var(--ink) }
input:focus-visible + span { outline: 3px solid var(--blue); outline-offset: 2px }
fieldset:disabled { opacity: 0.6 }
</style>
