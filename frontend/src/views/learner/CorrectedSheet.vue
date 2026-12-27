<template>
  <div class="marked">
    <!-- There is nothing to mark word by word when it was not said in English. -->
    <p v-if="!english" class="line own">{{ item.originalText }}</p>
    <p v-else class="line" lang="en">
      <template v-for="(mark, i) in marks" :key="i">
        <template v-if="'kept' in mark">{{ mark.kept }}</template>
        <ruby v-else :class="{ insert: !mark.removed }"><del>{{ mark.removed || '‸' }}</del><rt>{{ mark.added }}</rt></ruby>
        {{ ' ' }}
      </template>
    </p>
    <h3>{{ english ? '建议表达' : '用英语可以这样说' }} <small v-if="item.source === 'mock'">模拟结果</small></h3>
    <p class="good" lang="en">{{ item.correctedText }}<SpeakButton :text="item.correctedText" /></p>
    <h3>修改说明 <MistakeTag :type="item.errorType" /></h3>
    <p class="why">{{ item.explanation }}</p>
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import type { SentenceCorrection } from '../../api/corrections'
import SpeakButton from '../../components/SpeakButton.vue'
import MistakeTag from '../../world/MistakeTag.vue'
import { isEnglish, markChanges } from '../../utils/compareWords'

/** A typed sentence with the red pen on it. */
const props = defineProps<{ item: SentenceCorrection }>()
const english = computed(() => isEnglish(props.item.originalText))
const marks = computed(() => markChanges(props.item.originalText, props.item.correctedText))
</script>

<style scoped>
.marked { overflow-wrap: anywhere }
.line { margin: 0; padding-top: 8px; font-family: 'Courier New', Consolas, monospace; font-size: 23px; line-height: 2.3 }
.own { font-family: inherit; line-height: 1.6 }
ruby { ruby-align: center }
del { text-decoration: line-through 3px #c9341f }
.insert del { color: #c9341f; text-decoration: none }
rt { overflow-wrap: normal; font-family: 'Fraunces Variable', serif; font-size: 20px; font-style: italic; font-weight: 900; color: #b52d1a }
h3 { margin: 12px 0 0; font-size: 16px; font-weight: 900; color: var(--soft) }
h3 :deep(.tag) { margin-left: 6px }
h3 small { margin-left: 6px; padding: 1px 8px; font-size: 14px; border: 2px solid currentColor; border-radius: 8px }
.good { margin: 0; font-size: 20px; color: #356021 }
.why { margin: 0; font-size: 18px; white-space: pre-wrap }
@media (max-width: 760px) { .line { font-size: 19px } .good { font-size: 18px } .why { font-size: 17px } }
</style>
