<template>
  <div class="over" role="dialog" aria-modal="true" aria-label="声音设置" @click.self="emit('close')" @keydown.esc="emit('close')">
    <section class="toon-card">
      <h2>声音</h2>
      <div class="auto">
        <p><b>自动朗读</b><small>对方一说话就读出来</small></p>
        <button ref="toggle" type="button" class="switch" role="switch" :aria-checked="autoSpeak" aria-label="自动朗读" @click="flip"><i /></button>
      </div>
      <SoundLevels effects-only class="effects" />
      <h3>换个声音</h3>
      <p v-if="loading" role="status">正在找这个浏览器里的声音…</p>
      <p v-else-if="!voices.length">这个浏览器没有可选的英语声音。换用 Edge 浏览器，会有更自然的声音。</p>
      <template v-else>
        <div class="voices" role="group" aria-label="朗读的声音">
          <button type="button" :aria-pressed="!chosen" @click="pick('')">自动选择<small>挑最好的一个</small></button>
          <button v-for="voice in voices" :key="voice.name" type="button" :aria-pressed="chosen === voice.name" @click="pick(voice.name)">{{ voice.label }}<small>{{ voice.about }}</small></button>
        </div>
        <p class="tip">点一个就能试听。{{ natural ? '带“自然”的更像真人，需要联网。' : '觉得声音太机械，可以换用 Edge 浏览器，那里有更自然的声音。' }}</p>
      </template>
      <button type="button" class="toon-key is-go" @click="emit('close')">好了</button>
    </section>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, onUnmounted, ref } from 'vue'
import SoundLevels from '../../world/SoundLevels.vue'
import { autoSpeak, speak, stopSpeaking, voiceChoices, voiceName } from '../../utils/speech'

/** Whether lines are read aloud by themselves, and by whom. `rate` is the speed of the chosen difficulty. */
const props = defineProps<{ rate?: number }>()
const emit = defineEmits<{ close: [] }>()

const toggle = ref<HTMLButtonElement>()
const loading = ref(true)
const voices = ref<Awaited<ReturnType<typeof voiceChoices>>>([])
/** A voice from another browser is not in the list, so the best one is used. */
const chosen = computed(() => (voices.value.some((voice) => voice.name === voiceName.value) ? voiceName.value : ''))
const natural = computed(() => voices.value.some((voice) => voice.about.includes('自然')))

onMounted(async () => {
  toggle.value?.focus()
  voices.value = await voiceChoices()
  loading.value = false
})
onUnmounted(stopSpeaking)

function flip() {
  autoSpeak.value = !autoSpeak.value
  if (!autoSpeak.value) stopSpeaking()
}
function pick(name: string) {
  voiceName.value = name
  void speak('Hello! Nice to meet you. How are you today?', props.rate)
}
</script>

<style scoped>
.over { position: absolute; inset: 0; z-index: 380; display: grid; place-items: center; padding: 20px; background: #2b1f1899 }
section { width: 100%; max-width: 560px; max-height: 100%; box-sizing: border-box; padding: 24px 28px 30px; overflow-y: auto }
h2 { margin: 0; font-size: 28px; line-height: 1.3; font-weight: 900; letter-spacing: 0.05em }
h3 { margin: 18px 0 8px; font-size: 18px; font-weight: 900 }
p { margin: 0; font-weight: 600 }
.auto { display: flex; align-items: center; justify-content: space-between; gap: 16px; margin-top: 12px; padding: 12px 16px; background: #fffdf6; border: 2.5px solid var(--ink); border-radius: 16px 14px 17px 13px }
.auto b { font-size: 18px; font-weight: 900 }
small { display: block; font-size: 15px; font-weight: 600; color: var(--soft) }
.switch { flex: none; position: relative; width: 70px; height: 38px; background: #d9cbb0; border: 3px solid var(--ink); border-radius: 19px; transition: background-color 0.18s }
.switch i { position: absolute; left: 3px; top: 3px; width: 26px; height: 26px; background: #fffaf0; border: 3px solid var(--ink); border-radius: 50%; box-sizing: border-box; transition: transform 0.22s cubic-bezier(0.2, 1.8, 0.4, 1) }
.switch[aria-checked='true'] { background: var(--on) }
.switch[aria-checked='true'] i { transform: translateX(32px) }

.effects { margin-top: 12px }
.voices { display: grid; grid-template-columns: repeat(auto-fill, minmax(145px, 1fr)); gap: 10px }
.voices button { min-height: 58px; padding: 6px 12px; text-align: left; font-size: 17px; font-weight: 900; line-height: 1.3; color: var(--ink); background: #fffdf6; border: 2.5px solid var(--ink); border-radius: 14px 12px 15px 11px }
.voices button:hover { background: #f6e3ae }
.voices button[aria-pressed='true'] { color: #fff8e6; background: var(--blue) }
.voices button[aria-pressed='true'] small { color: #dcebf0 }
.tip { margin-top: 10px; font-size: 15px; color: var(--soft) }
.toon-key { margin-top: 18px }
@media (max-width: 760px) { section { padding: 20px 18px 26px } }
@media (prefers-reduced-motion: reduce) { .switch, .switch i { transition: none } }
</style>
