<template>
  <div class="notice-text">
    <component :is="part.tag" v-for="(part, i) in parts" :key="i">
      <template v-if="part.tag === 'ul' || part.tag === 'ol'"><li v-for="(block, n) in part.blocks" :key="n"><Spans :spans="block.spans" /></li></template>
      <Spans v-else :spans="part.blocks[0].spans" />
    </component>
  </div>
</template>

<script setup lang="ts">
import { computed, h, type FunctionalComponent } from 'vue'
import type { NoticeBlock, NoticeSpan } from '../api/notices'

/** The text of a notice, built from its blocks. It never passes through HTML, so nothing in it can run. */
const props = defineProps<{ blocks: NoticeBlock[] }>()

const Spans: FunctionalComponent<{ spans: NoticeSpan[] }> = ({ spans }) => spans.map((span) => {
  const words = span.bold ? h('b', span.text) : span.text
  return span.link ? h('a', { href: span.link, target: '_blank', rel: 'noopener noreferrer' }, [words]) : words
})
Spans.props = ['spans']

/** Points that follow each other make one list. */
const parts = computed(() => {
  const result: { tag: string; blocks: NoticeBlock[] }[] = []
  for (const block of props.blocks) {
    const tag = block.kind === 'h' ? 'h3' : block.kind
    const last = result[result.length - 1]
    if (last?.tag === tag && (tag === 'ul' || tag === 'ol')) last.blocks.push(block)
    else result.push({ tag, blocks: [block] })
  }
  return result
})
</script>

<style>
/* Shared with the editor, so that writing already looks like the result. Browsers take 600 and more for bold already,
   and their command for bold text would then turn it off. */
.notice-text { font-size: 17px; line-height: 1.6; font-weight: 500; overflow-wrap: anywhere }
.notice-text > * { margin: 0 0 8px }
.notice-text > :last-child { margin-bottom: 0 }
.notice-text h3 { font-size: 19px; font-weight: 900; line-height: 1.4 }
.notice-text b { font-weight: 900 }
.notice-text ul, .notice-text ol { padding-left: 1.5em }
.notice-text ul { list-style: disc }
.notice-text ol { list-style: decimal }
.notice-text a { font-weight: 900; color: #1f5075; text-decoration: underline; text-underline-offset: 3px }
</style>
