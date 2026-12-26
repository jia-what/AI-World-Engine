<template>
  <div class="chapter" :class="{ tall }">
    <LivePicture class="sea" :name="inLight(chart.picture, hour)" :alt="alt" />
    <template v-for="(houses, island) in islands" :key="island">
      <template v-for="(house, i) in houses" :key="i">
        <div class="spot" :class="spotClass?.(island, i + 1)" :style="boxOf(island, i)">
          <img v-if="house" class="house" :src="picture(inLight(`m-${placeKey(house.place)}`, hour))" alt="" draggable="false" />
          <slot name="spot" :island="island" :plot="i + 1" :house="house" />
        </div>
        <div v-if="house" class="tag" :style="tagOf(island, i, house)"><slot name="tag" :island="island" :plot="i + 1" :house="house" /></div>
      </template>
      <div class="sign" :style="{ left: `${chart.signs[island][0]}%`, top: `${chart.signs[island][1]}%` }"><slot name="sign" :island="island" /></div>
    </template>
  </div>
</template>

<script setup lang="ts" generic="H extends { place: string }">
import { computed, type HTMLAttributes } from 'vue'
import { CHART, inLight, type Hour } from './lands'
import LivePicture from './LivePicture.vue'
import { picture } from './pictures'
import { placeKey, PLACES } from './places'

/** The big map of one chapter: `islands` lists the houses of each island by plot, null for a free one. */
const props = defineProps<{
  islands: (H | null)[][]
  tall: boolean
  hour: Hour
  alt: string
  spotClass?: (island: number, plot: number) => HTMLAttributes['class']
}>()

const chart = computed(() => (props.tall ? CHART.tall : CHART.wide))
function boxOf(island: number, i: number) {
  const [x, y, height] = chart.value.plots[island][i]
  return { left: `${x}%`, top: `${y}%`, height: `${height}%`, zIndex: Math.round(y) }
}
function tagOf(island: number, i: number, house: H) {
  const [x, y, height] = chart.value.plots[island][i]
  // The picture hangs 78 % above its point on the ground.
  return { left: `${x}%`, top: `${(y - height * (0.78 - PLACES[placeKey(house.place)].tip / 100)).toFixed(2)}%` }
}
</script>

<style scoped>
/* What stands on the map can take its size from the width of the map (cqw). */
.chapter { position: relative; container-type: inline-size; aspect-ratio: 1.6; user-select: none }
.chapter.tall { aspect-ratio: 0.44444 }
.sea { display: block; width: 100%; height: 100% }
.spot { position: absolute; aspect-ratio: 1; transform: translate(-50%, -78%); pointer-events: none }
.house { display: block; width: 100%; height: 100%; transform-origin: 50% 80% }
.tag { position: absolute; z-index: 200; transform: translate(-50%, -100%); pointer-events: none }
.sign { position: absolute; z-index: 150; transform: translate(-50%, -50%) }
</style>
