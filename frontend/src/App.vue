<template>
  <main v-if="route.meta.fullScreen" class="app-full">
    <!-- "Practise again" opens another conversation at the same kind of address, which has to start afresh. -->
    <RouterView :key="String(route.params.instanceId ?? '')" />
  </main>
  <template v-else>
    <main class="app-main"><RouterView /></main>
    <TravelBars />
  </template>
</template>

<script setup lang="ts">
import { useRoute } from 'vue-router'
import { startCheckIn } from './world/checkin'
import TravelBars from './world/TravelBars.vue'

startCheckIn()

// Pages that fill the window show their own scene and place the navigation in it themselves.
const route = useRoute()
</script>
