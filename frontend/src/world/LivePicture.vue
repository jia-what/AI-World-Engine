<template>
  <span class="live">
    <img :src="picture(name)" :alt="alt" decoding="sync" draggable="false" />
    <canvas v-if="shown" ref="sheet" :class="{ on: running }" aria-hidden="true" />
  </span>
</template>

<script setup lang="ts">
import { computed, nextTick, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { loadPicture, picture } from './pictures'
import { FRAGMENT, VERTEX } from './picture-shader'

/**
 * A painted background that moves a little. It takes the place of an <img>: size, object-fit and object-position are
 * set on it from outside. Without WebGL, on slow computers or when less movement is wanted, the picture stays still.
 */
const props = withDefaults(defineProps<{
  name: string
  alt?: string
  /** Another picture covers this one at the moment. */
  paused?: boolean
  /** It may be enlarged later, so it is drawn as finely as it was painted. */
  fine?: boolean
}>(), { alt: '', paused: false, fine: false })

const calm = window.matchMedia('(prefers-reduced-motion: reduce)')
const sheet = ref<HTMLCanvasElement>()
const running = ref(false)
const failed = ref(false)
const still = ref(calm.matches)
const shown = computed(() => !still.value && !failed.value && !props.paused)

const FRAME = 1000 / 30
/** Everything a picture needs beyond its mask */
function moodOf(name: string) {
  if (/^(chart|desk|pad)$/.test(name)) return { dapple: 0.16, specks: 0.15, speck: [0.5, 0.45, 0.3], drift: 0 }
  if (name.startsWith('atlas')) return { dapple: name.endsWith('night') ? 0.12 : 0.2, specks: 0, speck: [0, 0, 0], drift: 0.02 }
  // On the islands petals, leaves and snow are in the air already.
  if (name.startsWith('land')) return { dapple: 0.1, specks: 0, speck: [0, 0, 0], drift: 0.03 }
  if (OPEN_AIR.test(name)) return { dapple: 0.12, specks: 0.45, speck: [0.6, 0.55, 0.3], drift: 0.03 }
  return { dapple: 0.14, specks: 0.6, speck: name === 'room-stars' ? [0.35, 0.45, 0.75] : [0.62, 0.5, 0.3], drift: 0.012 }
}
const OPEN_AIR = /^room-(camp|bazaar|beach|yard|park|trail|directions|gate)$/

type Drawing = { gl: WebGLRenderingContext; time: WebGLUniformLocation | null; size: [number, number] }
let drawing: Drawing | null = null
let frame = 0
let last = 0
let slow = 0
/** Share of the size at which it is drawn, less on a slow computer */
let share = 1
let turn = 0
let seen = true

function stop() {
  cancelAnimationFrame(frame)
  running.value = false
  drawing?.gl.getExtension('WEBGL_lose_context')?.loseContext()
  drawing = null
}

function program(gl: WebGLRenderingContext) {
  const made = gl.createProgram()!
  for (const [kind, text] of [[gl.VERTEX_SHADER, VERTEX], [gl.FRAGMENT_SHADER, FRAGMENT]] as const) {
    const shader = gl.createShader(kind)!
    gl.shaderSource(shader, text)
    gl.compileShader(shader)
    gl.attachShader(made, shader)
  }
  gl.linkProgram(made)
  if (!gl.getProgramParameter(made, gl.LINK_STATUS)) throw new Error(gl.getProgramInfoLog(made) ?? 'shader')
  return made
}

function texture(gl: WebGLRenderingContext, unit: number, image: TexImageSource | null) {
  gl.activeTexture(gl.TEXTURE0 + unit)
  gl.bindTexture(gl.TEXTURE_2D, gl.createTexture())
  gl.pixelStorei(gl.UNPACK_FLIP_Y_WEBGL, true)
  if (image) gl.texImage2D(gl.TEXTURE_2D, 0, gl.RGB, gl.RGB, gl.UNSIGNED_BYTE, image)
  else gl.texImage2D(gl.TEXTURE_2D, 0, gl.RGB, 1, 1, 0, gl.RGB, gl.UNSIGNED_BYTE, new Uint8Array(3))
  for (const side of [gl.TEXTURE_WRAP_S, gl.TEXTURE_WRAP_T]) gl.texParameteri(gl.TEXTURE_2D, side, gl.CLAMP_TO_EDGE)
  for (const filter of [gl.TEXTURE_MIN_FILTER, gl.TEXTURE_MAG_FILTER]) gl.texParameteri(gl.TEXTURE_2D, filter, gl.LINEAR)
}

async function start() {
  const mine = ++turn
  stop()
  if (!shown.value) return
  const { name } = props
  const mask = `motion-${name}`
  const [image, moves] = await Promise.all([loadPicture(name), picture(mask) ? loadPicture(mask) : null]).catch(() => [null, null])
  await nextTick()
  const canvas = sheet.value
  if (mine !== turn || !image || !canvas) return
  try {
    const gl = canvas.getContext('webgl', { alpha: false, antialias: false, powerPreference: 'low-power' })
    if (!gl) throw new Error('no WebGL')
    const made = program(gl)
    gl.useProgram(made)
    gl.bindBuffer(gl.ARRAY_BUFFER, gl.createBuffer())
    gl.bufferData(gl.ARRAY_BUFFER, new Float32Array([-1, -1, 3, -1, -1, 3]), gl.STATIC_DRAW)
    const at = gl.getAttribLocation(made, 'at')
    gl.enableVertexAttribArray(at)
    gl.vertexAttribPointer(at, 2, gl.FLOAT, false, 0, 0)
    texture(gl, 0, image)
    texture(gl, 1, moves)
    const place = (key: string) => gl.getUniformLocation(made, key)
    const mood = moodOf(name)
    gl.uniform1i(place('picture'), 0)
    gl.uniform1i(place('mask'), 1)
    gl.uniform1f(place('wide'), image.naturalWidth / image.naturalHeight)
    gl.uniform1f(place('dapple'), mood.dapple)
    gl.uniform1f(place('specks'), mood.specks)
    gl.uniform1f(place('drift'), mood.drift)
    gl.uniform3fv(place('speck'), mood.speck)
    drawing = { gl, time: place('time'), size: [image.naturalWidth, image.naturalHeight] }
    canvas.addEventListener('webglcontextlost', () => { if (mine === turn) failed.value = true }, { once: true })
  } catch {
    failed.value = true
    return
  }
  measure()
  last = slow = 0
  frame = requestAnimationFrame(tick)
}

/** As many points as are seen, but never more than were painted. */
function measure() {
  if (!drawing || !sheet.value) return
  const [width, height] = drawing.size
  const { clientWidth, clientHeight } = sheet.value
  const needed = props.fine ? 1 : Math.max(clientWidth / width, clientHeight / height) * window.devicePixelRatio
  const size = Math.min(1, needed) * share
  const across = Math.max(1, Math.round(width * size))
  // Setting the size clears the drawing, even when it stays the same.
  const down = Math.max(1, Math.round(height * size))
  if (sheet.value.width === across && sheet.value.height === down) return
  sheet.value.width = across
  sheet.value.height = down
  drawing.gl.viewport(0, 0, across, down)
  if (running.value) paint(performance.now())
}

function tick(now: number) {
  frame = requestAnimationFrame(tick)
  if (!drawing || !seen || now - last < FRAME - 4) return
  // Far fewer pictures than wanted for two seconds: first drawn more coarsely, then not at all.
  const passed = now - last
  last = now
  slow = Math.max(0, slow + (passed > 60 && passed < 1000 ? passed : -passed))
  if (slow > 2000) {
    slow = 0
    if (share < 0.6) {
      failed.value = true
      return
    }
    share = 0.5
    measure()
  }
  paint(now)
  running.value = true
}

function paint(now: number) {
  if (!drawing) return
  drawing.gl.uniform1f(drawing.time, (now / 1000) % 3600)
  drawing.gl.drawArrays(drawing.gl.TRIANGLES, 0, 3)
}

const sight = new IntersectionObserver(([entry]) => { seen = entry.isIntersecting })
const size = new ResizeObserver(measure)
const setStill = () => { still.value = calm.matches }
watch([() => props.name, shown], start, { flush: 'post' })
watch(sheet, (now, before) => {
  for (const watcher of [sight, size]) {
    if (before) watcher.unobserve(before)
    if (now) watcher.observe(now)
  }
})
onMounted(() => {
  if (sheet.value) {
    sight.observe(sheet.value)
    size.observe(sheet.value)
  }
  calm.addEventListener('change', setStill)
  void start()
})
onBeforeUnmount(() => {
  turn++
  stop()
  sight.disconnect()
  calm.removeEventListener('change', setStill)
  size.disconnect()
})
</script>

<style scoped>
/* Any position set from outside wins. */
:where(.live) { position: relative; display: block }
.live { overflow: hidden }
/* Both follow what is set on the element from outside. */
img, canvas { position: absolute; inset: 0; display: block; width: 100%; height: 100%; object-fit: inherit; object-position: inherit }
canvas { opacity: 0; transition: opacity 0.7s }
canvas.on { opacity: 1 }
</style>
