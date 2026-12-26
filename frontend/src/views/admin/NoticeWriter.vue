<template>
  <div class="writer">
    <div class="tools" role="toolbar" aria-label="格式">
      <button v-for="tool in TOOLS" :key="tool.name" type="button" :disabled="disabled" @mousedown.prevent @click="apply(tool)">
        <b v-if="tool.name === '加粗'">加粗</b><template v-else>{{ tool.name }}</template>
      </button>
    </div>
    <p v-if="linking" class="link">
      <input ref="address" v-model="link" class="toon-field" type="url" maxlength="500" placeholder="https://…" aria-label="链接地址" @keydown.enter.prevent="addLink" @keydown.esc="linking = false" />
      <button type="button" class="toon-link" @click="addLink">加上链接</button>
      <button type="button" class="toon-link" @click="linking = false">取消</button>
      <span v-if="problem" role="alert">{{ problem }}</span>
    </p>
    <div ref="field" class="field notice-text" :contenteditable="!disabled" role="textbox" aria-multiline="true" aria-label="公告内容"
      @input="read" @paste.prevent="paste" @drop.prevent />
  </div>
</template>

<script setup lang="ts">
import { nextTick, onMounted, ref } from 'vue'
import type { NoticeBlock, NoticeSpan } from '../../api/notices'

/**
 * A small text editor. The browser does the editing; after every change the text is read back into blocks, and only
 * those are kept. Whatever else the browser puts into the field has no way out of it.
 */
defineProps<{ disabled?: boolean }>()
const blocks = defineModel<NoticeBlock[]>({ required: true })

type Tool = { name: string; command: string; value?: string }
const TOOLS: Tool[] = [
  { name: '加粗', command: 'bold' },
  { name: '小标题', command: 'formatBlock', value: 'h3' },
  { name: '正文', command: 'formatBlock', value: 'p' },
  { name: '列表', command: 'insertUnorderedList' },
  { name: '编号', command: 'insertOrderedList' },
  { name: '链接', command: 'link' },
]
const field = ref<HTMLElement>()
const address = ref<HTMLInputElement>()
const linking = ref(false)
const link = ref('')
const problem = ref('')
let marked: Range | undefined

const run = (command: string, value?: string) => document.execCommand(command, false, value)

async function apply({ command, value }: Tool) {
  const selection = getSelection()
  if (!field.value!.contains(selection?.anchorNode ?? null)) field.value!.focus()
  if (command !== 'link') {
    run(command, value)
    read()
    return
  }
  marked = getSelection()!.getRangeAt(0).cloneRange()
  link.value = marked.startContainer.parentElement?.closest('a')?.getAttribute('href') ?? ''
  problem.value = ''
  linking.value = true
  await nextTick()
  address.value?.focus()
}

function addLink() {
  const url = link.value.trim()
  if (!/^https?:\/\/[^\s<>"]+$/.test(url)) {
    problem.value = '链接要以 http:// 或 https:// 开头'
    return
  }
  field.value!.focus()
  const selection = getSelection()!
  selection.removeAllRanges()
  selection.addRange(marked!)
  // Without marked words the address itself becomes the text.
  if (marked!.collapsed) {
    run('insertText', url)
    selection.setBaseAndExtent(selection.focusNode!, selection.focusOffset - url.length, selection.focusNode!, selection.focusOffset)
  }
  run('createLink', url)
  selection.collapseToEnd()
  linking.value = false
  read()
}

function paste(event: ClipboardEvent) {
  run('insertText', event.clipboardData?.getData('text/plain') ?? '')
}

type Style = { kind: NoticeBlock['kind']; bold: boolean; link: string | null }

function read() {
  const result: NoticeBlock[] = []
  let open: NoticeBlock | null = null
  const visit = (node: Node, style: Style) => {
    if (node.nodeType === Node.TEXT_NODE) {
      const text = (node.textContent ?? '').replace(/[\u00a0\n]/g, ' ')
      if (!text) return
      if (!open) result.push(open = { kind: style.kind, spans: [] })
      const last: NoticeSpan | undefined = open.spans[open.spans.length - 1]
      if (last?.bold === style.bold && last.link === style.link) last.text += text
      else open.spans.push({ text, bold: style.bold, link: style.link })
    } else if (node instanceof HTMLElement) {
      const block = /^(P|DIV|H\d|UL|OL|LI|BR|BLOCKQUOTE)$/.test(node.tagName)
      if (block) open = null
      const href = node.tagName === 'A' ? node.getAttribute('href') : null
      const next: Style = {
        kind: /^H\d$/.test(node.tagName) ? 'h' : node.tagName === 'UL' ? 'ul' : node.tagName === 'OL' ? 'ol' : style.kind,
        bold: style.bold || /^(B|STRONG)$/.test(node.tagName),
        link: href && /^https?:\/\//.test(href) ? href : style.link,
      }
      node.childNodes.forEach((child) => visit(child, next))
      if (block) open = null
    }
  }
  field.value!.childNodes.forEach((node) => visit(node, { kind: 'p', bold: false, link: null }))
  blocks.value = result.filter((block) => block.spans.some((span) => span.text.trim()))
}

onMounted(() => {
  let list: HTMLElement | undefined
  for (const block of blocks.value) {
    const listed = block.kind === 'ul' || block.kind === 'ol'
    if (list?.localName !== block.kind) list = undefined
    if (listed && !list) field.value!.append(list = document.createElement(block.kind))
    const line = document.createElement(listed ? 'li' : block.kind === 'h' ? 'h3' : 'p')
    for (const span of block.spans) {
      let part: Node = document.createTextNode(span.text)
      for (const tag of [span.bold && 'b', span.link && 'a']) {
        if (!tag) continue
        const around = document.createElement(tag)
        if (tag === 'a') around.setAttribute('href', span.link!)
        around.append(part)
        part = around
      }
      line.append(part)
    }
    ;(list ?? field.value!).append(line)
  }
  if (!blocks.value.length) field.value!.append(Object.assign(document.createElement('p'), { innerHTML: '<br>' }))
  run('defaultParagraphSeparator', 'p')
  run('styleWithCSS', 'false')
})
</script>

<style scoped>
.tools { display: flex; flex-wrap: wrap; gap: 7px; margin-bottom: 9px }
.tools button { height: 38px; padding: 0 13px; font-size: 16px; font-weight: 700; background: #fffaf0; border: 2.5px solid var(--ink); border-radius: 12px 10px 13px 9px }
.tools button:hover:not(:disabled) { background: var(--yellow) }
.link { display: flex; flex-wrap: wrap; align-items: center; gap: 9px; margin: 0 0 9px }
.link input { flex: 1 1 240px; width: auto; height: 42px }
.link span { width: 100%; font-weight: 900; color: #8f2b1e }
.field { min-height: 220px; padding: 12px 18px; background: #fffaf0; border: 3px solid var(--ink); border-radius: 16px 14px 17px 13px; box-shadow: inset 0 3px 0 #2b1f181a }
.field:focus { outline: 3px solid var(--blue); outline-offset: 1px }
</style>
