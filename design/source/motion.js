// What can move in a finished picture: leaves and grass, water, open sky and everything that shines.
// The page bends the picture itself a little in these places, see frontend/src/world/LivePicture.vue.
import * as E from './engine.js'

const REST = { dome: 0, kuwahara: null, finish: null, ss: 2, transparent: false }
const read = (cv) => cv.getContext('2d').getImageData(0, 0, cv.width, cv.height).data
/** Red: leaves, less far away and less for grass. Green: water. Blue: sky. */
const MOVES = (reach) => `void main(){ float s = isSky(v), k = floor(texture2D(tM, v).b*20. + .5), near = clamp(${reach.toFixed(1)}/Z(v), .25, 1.);
  float leaf = k == 18. ? 1. : k == 20. ? .5 : 0.; gl_FragColor = vec4((1. - s)*leaf*near, (1. - s)*(k == 8. ? 1. : 0.), s, 1.); }`
const SHINES = 'void main(){ gl_FragColor = vec4(vec3((1. - isSky(v))*texture2D(tM, v).r), 1.); }'

/**
 * Saves four bytes for every point as x-motion-<file>, and the size with the lamps as x-lamps-<file>. motion.py makes the masks.
 * @param reach how far away leaves still move with full strength
 */
export async function motion(style, W, H, file, reach) {
  const [a, b] = [await E.shoot({ ...style(W, H), ...REST, comp: MOVES(reach) }), await E.shoot({ ...style(W, H), ...REST, comp: SHINES })].map(read)
  const raw = new Uint8Array(W * H * 4)
  for (let i = 0; i < W * H; i++) { raw[i * 4] = a[i * 4]; raw[i * 4 + 1] = a[i * 4 + 1]; raw[i * 4 + 2] = a[i * 4 + 2]; raw[i * 4 + 3] = b[i * 4] }
  await fetch('/save/x-motion-' + file, { method: 'POST', body: raw })
  await fetch('/save/x-lamps-' + file, { method: 'POST', body: JSON.stringify({ W, H, glow: style(W, H).nodes?.glow ?? [] }) })
}
