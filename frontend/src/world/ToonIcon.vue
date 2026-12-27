<template>
  <svg aria-hidden="true" :width="size" :height="size" viewBox="0 0 24 24" :fill="fill" stroke="currentColor"
    :stroke-width="weight" stroke-linecap="round" stroke-linejoin="round"><path :d="SHAPES[name]" /></svg>
</template>

<script setup lang="ts">
withDefaults(defineProps<{ name: keyof typeof SHAPES; size?: number; weight?: number; fill?: string }>(), {
  size: 24, weight: 2.5, fill: 'none',
})
</script>

<script lang="ts">
const SHAPES = {
  flag: 'M5 21V3M5 4h15v10h-7l-3 3v-3H5',
  flame: 'M12 2c1 4 6 6 6 12a6 6 0 0 1-12 0c0-3 2-4 2-7 2 1 3 2 3 4 1-2 1-5 1-9z',
  cards: 'M8 3h12v15H8zM8 6L4 7l2 14 10-1v-2',
  cup: 'M7 3h10v6a5 5 0 0 1-10 0zM7 5H3c0 4 2 5 4 5M17 5h4c0 4-2 5-4 5M12 14v4M8 21h8l-1-3H9z',
  map: 'M3 6l6-2 6 2 6-2v14l-6 2-6-2-6 2zM9 4v14M15 6v14',
  talk: 'M4 5h16v11H11l-5 4v-4H4z',
  book: 'M5 4h11a3 3 0 0 1 3 3v13H8a3 3 0 0 1-3-3zM9 9h6',
  pen: 'M4 20l1-5L16 4l4 4L9 19zM13 7l4 4',
  chart: 'M5 20v-7M12 20V5M19 20v-10',
  left: 'M15 5l-7 7 7 7',
  right: 'M9 5l7 7-7 7',
  up: 'M5 15l7-7 7 7',
  down: 'M5 9l7 7 7-7',
  back: 'M14 5l-7 7 7 7M8 12h12',
  mute: 'M4 9.5v5h4l5 4v-13l-5 4zM16.5 9.5l5 5M21.5 9.5l-5 5',
  sound: 'M4 9.5v5h4l5 4v-13l-5 4zM16.5 9a4 4 0 0 1 0 6M19 6.5a8 8 0 0 1 0 11',
  check: 'M5 13l5 5 9-11',
  play: 'M7 5l11 7-11 7z',
  lock: 'M6 11h12v9H6zM8.5 11V7.5a3.5 3.5 0 0 1 7 0V11',
  log: 'M4 5h16v11H11l-5 4v-4H4zM8 9h8M8 12h5',
  pause: 'M8 5v14M16 5v14',
  mic: 'M12 3a3 3 0 0 1 3 3v5a3 3 0 0 1-6 0V6a3 3 0 0 1 3-3zM5.5 11a6.5 6.5 0 0 0 13 0M12 17.5V21',
  close: 'M6 6l12 12M18 6L6 18',
  people: 'M9 11a3.5 3.5 0 1 0 0-7 3.5 3.5 0 0 0 0 7zM2.5 20c0-4 2.5-6 6.5-6s6.5 2 6.5 6M16 4.5a3.5 3.5 0 0 1 0 6.3M18 14.5c2.3.8 3.5 2.7 3.5 5.5',
  plus: 'M12 5v14M5 12h14',
  search: 'M10.5 17a6.5 6.5 0 1 0 0-13 6.5 6.5 0 0 0 0 13zM15.5 15.5L21 21',
  spark: 'M12 3l2 6.5 6.5 2.5-6.5 2.5-2 6.5-2-6.5-6.5-2.5 6.5-2.5z',
  more: 'M5 12h.01M12 12h.01M19 12h.01',
  dials: 'M4 7h7M17 7h3M4 17h3M13 17h7M14 4.5v5M10 14.5v5',
  file: 'M6 3h8l5 5v13H6zM14 3v5h5M12.5 11v6M10 14.5l2.5 2.5 2.5-2.5',
  bell: 'M6 16V11a6 6 0 0 1 12 0v5l1.5 2h-15zM10 21h4',
}
</script>
