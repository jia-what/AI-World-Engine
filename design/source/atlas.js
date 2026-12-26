// The signpost that stands at a map's end.
import * as T from 'three'
import { K, reseed, group, mesh, ball, plate, sweep, rockGeo, shrub, facing, BUSH, lantern, lamp } from './kit.js'
import { hour } from './hours.js'
import { alone } from './pass.js'

/** Wooden arrow sign, blank, so the page can write the next map's name on it. */
export const post = alone((scene) => { reseed(515); facing.v = [0.1, 0.5, 1]; scene.add(group(() => {
  mesh(sweep([[0, 0, 0], [0.03, 1.4, 0], [0, 3.0, 0]], (t) => 0.13 - 0.02 * t, { seg: 14, disp: (q, t) => 0.06 * Math.sin(q * 4 + t * 12) }), '#8a5b3a', K.WOOD); ball(0, 3.02, 0, 0.13, '#a5764c', K.WOOD, [1, 0.6, 1])
  group((g) => { g.rotation.z = -0.02; plate([[-1.85, 0], [1.35, 0], [1.95, 0.46], [1.35, 0.92], [-1.85, 0.92], [-1.66, 0.46]], 0.13, '#cf9f62', K.WOOD, 0, 1.72, 0.12, 0.03); for (const x of [-0.16, 0.16]) for (const y of [1.9, 2.46]) ball(x * 0.6, y, 0.29, 0.035, '#4b3b32', K.METAL) }, 0, 0, 0)
  for (const [x, z, s] of [[-0.42, 0.2, 0.24], [0.36, 0.28, 0.2], [0.05, 0.42, 0.15], [-0.15, -0.3, 0.22]]) { const m = mesh(rockGeo(s * 31, 4), '#b3a68c', K.ROCK, x, s * 0.3, z); m.scale.setScalar(s) }
  if (hour.v !== 'day') { lantern(-1.35, 2.72, 0.34, 1.15); lamp(-0.4, 2.7, 1.9, 4.6, 1.5) }
  shrub(BUSH[0], -0.75, 0, 0.05, 0.42, 1); shrub(BUSH[1], 0.8, 0, 0.0, 0.36, 2)
})); scene.traverse((o) => { if (o.isMesh && o.position.y > 1) o.castShadow = false }) }, 5, 0.12)
