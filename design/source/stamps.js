// The pictures on the stamps: one thing each that a traveller remembers. stamps.py puts them on their paper.
import { K, rnd, group, ball, bench, shrub, plant, mesh, rockGeo, sweep, box, BUSH, fence } from './kit.js'
import { aloft, lighthouse } from './journey.js'
import { palmShape, sailboat, parasol, castle, surfboard, starfish } from './coast.js'
import { bicycle, telescope } from './interiors.js'
import { tent, campfire } from './outside.js'

/** A little island to stand on, cut off by the lower edge of the stamp. */
const ground = (c, r = 5, y = 0) => ball(0, y - 1.2, 0, 1, c, K.GRASS, [r, 1.2, r * 0.7])
const bushes = (list) => list.forEach(([x, z, s], i) => shrub(BUSH[i % BUSH.length], x, 0, z, s, i * 2.1))
const rocks = (list) => list.forEach(([x, y, z, s], i) => { const m = mesh(rockGeo(i + 3, 3), '#a89a88', K.ROCK, x, y, z); m.scale.setScalar(s) })
const wave = (y, z, c, k = 0.45) => mesh(sweep(Array.from({ length: 25 }, (_, i) => [-9 + i * 0.75, y + (i % 2 ? 0.24 : -0.16), z]), () => k, { seg: 14, steps: 160 }), c, K.PLASTER)
const sea = () => { wave(-0.75, 1.8, '#2c7f9e', 0.7); wave(-0.3, 0.9, '#4aa6b8', 0.6); wave(0.0, -1.4, '#7cc4c6', 0.5); box(0, -5, 1.4, 20, 4.4, 1.6, '#2c7f9e', K.PLASTER, 0.05) }

const make = (F, mid, fn, pitch = 0.12, seed = 77) => aloft(fn, F, mid, pitch, { seed })
export const stamps = {
  'stamp-light': make(12.2, 4.7, () => { ball(0, -1.5, 0, 1, '#8b8f7c', K.ROCK, [5, 1.7, 3]); rocks([[-2.6, 0, 1.4, 0.8], [2.7, -0.1, 1.2, 0.95], [3.7, -0.4, 0.4, 0.8], [-3.7, -0.4, 0.4, 0.7]]); lighthouse(); bushes([[2.4, 0.6, 0.8], [-2.3, 0.5, 0.75]]) }),
  'stamp-sail': make(8.6, 3.35, () => { group(() => sailboat({ hull: '#c9503c', band: '#fbf1dc', sail: '#fdf6e4', stripe: '#e2a93f' }), 0, -0.1, 0, 0.24, 1); group(sea, 0, -0.1, 0, 0, 0.8) }, 0.06),
  'stamp-bike': make(1.9, 0.56, () => { ground('#8fb653', 2.6); bicycle(0.02, 0, 0, 0.2, '#c9452d', 1.12); bushes([[-1.05, -0.5, 0.42], [1.12, -0.55, 0.46], [0.75, -0.7, 0.34]]) }),
  'stamp-scope': make(4.4, 1.92, () => { ground('#56608f', 3.4); group(telescope, 0, 0, 0, 0, 1.12) }),
  'stamp-tent': make(4.1, 1.35, () => { ground('#7fa650', 4.4); tent(-0.55, -0.4, 0.42, '#d9663a', 1.1); group(campfire, 1.65, 0, 1.3, 0, 0.72); bushes([[-2.5, 0, 0.8], [2.4, -0.7, 0.9]]) }, 0.16),
  'stamp-palm': make(10.4, 4.0, () => { ground('#f0d79c', 6.4); plant(palmShape(26, { h: 7.6, lean: 1.8 }), -1.6, -0.1, -0.4, 0.86, 2.6); parasol(1.7, 0, 0.8, { r: 2, h: 3.0, tilt: 0.14 }); starfish(-2.4, 0.06, 2.0, 0.4, '#ee7f63', 0.5) }),
  'stamp-castle': make(3.9, 1.35, () => { ground('#f0d79c', 3.6); castle(-0.35, 0, 0, 1.2); surfboard(1.55, 0.1, -0.5, -0.2, '#2f8f98', '#fdf4e0'); ball(-1.75, 0.34, 0.6, 0.34, '#d9503c', K.CLOTH) }, 0.18),
}
