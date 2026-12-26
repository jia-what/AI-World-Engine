<template>
  <fieldset class="pick">
    <legend class="sr">选择难度</legend>
    <div class="steps">
      <label v-for="item in DIFFICULTIES" :key="item" :class="[item, { on: item === model }]">
        <input v-model="model" type="radio" :name="name" :value="item" :disabled="disabled" />
        <span>{{ item }}</span>
        <i v-if="passed?.includes(item)"><ToonIcon name="check" :size="13" :weight="4.4" /><span class="sr">已通过</span></i>
      </label>
    </div>
    <p>{{ ABOUT[model] }}</p>
  </fieldset>
</template>

<script setup lang="ts">
import { useId } from 'vue'
import { ABOUT, DIFFICULTIES } from '../../world/difficulty'
import ToonIcon from '../../world/ToonIcon.vue'

/** Five steps going up. `passed` puts a tick on those the learner has managed. */
defineProps<{ passed?: string[]; disabled?: boolean }>()
const model = defineModel<string>({ required: true })
const name = useId()
</script>

<style scoped>
.pick { min-width: 0; margin: 0; padding: 0; border: 0 }
.sr, input { position: absolute; width: 1px; height: 1px; margin: 0; overflow: hidden; clip-path: inset(50%) }
.steps { display: flex; align-items: flex-end; gap: 6px }
label { --c: #cfe3b4; position: relative; flex: 1 1 0; max-width: 84px; display: grid; place-items: center; height: 40px; font-size: 18px; font-weight: 900; line-height: 1; color: var(--soft); background: #fffaf0; border: 3px solid var(--ink); border-radius: 13px 11px 6px 7px; box-shadow: inset 0 -6px 0 var(--c), 0 4px 0 var(--ink); cursor: pointer; transition: transform 0.35s cubic-bezier(0.2, 2.3, 0.4, 1), background-color 0.15s; touch-action: manipulation }
label > span { padding-bottom: 5px }
.A2 { --c: #b9dce0; height: 43px }
.B1 { --c: #f6d06a; height: 46px }
.B2 { --c: #f0a873; height: 49px }
.C1 { --c: #e0806c; height: 52px }
label:hover { transform: translateY(-2px) }
label:active { transform: translateY(3px) scale(1.03, 0.92) }
.on { color: var(--ink); background: var(--c); transform: translateY(-4px); box-shadow: inset 0 3px 0 #ffffff70, 0 8px 0 var(--ink) }
.on:hover { transform: translateY(-4px) }
label:has(:focus-visible) { outline: 4px solid var(--blue); outline-offset: 3px }
label:has(:disabled) { cursor: default }
i { position: absolute; right: -6px; top: -9px; display: grid; place-items: center; width: 22px; height: 22px; color: #fff; background: var(--on); border: 2.5px solid var(--ink); border-radius: 50% }
p { margin: 10px 0 0; font-size: 15px; line-height: 1.4; font-weight: 700; color: var(--soft) }

@media (max-width: 760px) and (max-height: 740px) {
  .A2, .B1, .B2, .C1 { height: 41px }
  .B1, .B2 { height: 43px }
  .C1 { height: 45px }
  p { margin-top: 8px }
}
@media (prefers-reduced-motion: reduce) {
  label { transition: none }
}
</style>
