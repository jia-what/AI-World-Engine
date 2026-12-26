// Time of day: chapter one is drawn in daylight, the next ones at dusk and at night.
import * as T from 'three'
const V = (x, y, z) => new T.Vector3(x, y, z)

/** Set before a scene is built: windows and lamps light up by it. */
export const hour = { v: 'day' }
export const LAMPS = 64

const DAY = { hr: 0, glare: 1, rim: V(0.50, 0.40, 0.20), beam: V(1, 0.84, 0.55), wat: V(1, 1, 1), inkA: V(0.20, 0.125, 0.09), inkB: V(0.34, 0.26, 0.26), shade: V(0.13, 0.17, 0.13), glow: V(1, 0.72, 0.34), glit: new T.Vector3(0, 0, 0), slant: 0, ray: new T.Vector4(0, 0, 0, 0), rayz: 0, aur: 0, moon: new T.Vector3(0, 0, 0) }
/** `key` is the direction of the light, `power` the strength of lamps. */
export const HOURS = {
  day: { uniforms: DAY },
  dusk: { key: [0.84, 0.42, 0.40], power: 0.42, uniforms: { ...DAY, hr: 1, glare: 0.75, rim: V(0.85, 0.42, 0.16), beam: V(1, 0.80, 0.46), wat: V(0.92, 0.78, 0.98), shade: V(0.20, 0.12, 0.20), lit: V(1.40, 0.90, 0.56), dim: V(0.56, 0.44, 0.62), hazeA: V(0.80, 0.60, 0.68), hazeB: V(1.0, 0.74, 0.46) } },
  night: { key: [0.58, 0.80, 0.42], power: 1.1, uniforms: { ...DAY, hr: 2, glare: 0.4, rim: V(0.16, 0.26, 0.44), beam: V(0.62, 0.76, 1.0), wat: V(0.30, 0.40, 0.62), inkA: V(0.045, 0.055, 0.12), inkB: V(0.12, 0.13, 0.22), shade: V(0.03, 0.05, 0.13), lit: V(0.46, 0.60, 0.90), dim: V(0.17, 0.23, 0.44), hazeA: V(0.17, 0.26, 0.46), hazeB: V(0.38, 0.49, 0.70) } },
}

/** What the hour changes in a picture. A scene may give its own values for an hour in `hours`. */
export function atHour(scene, o) {
  const now = HOURS[hour.v], own = o.hours?.[hour.v] || {}, places = [], colours = []
  scene.updateMatrixWorld(true)
  if (now.power) scene.traverse((n) => { const l = n.userData.lamp; if (!l || places.length >= LAMPS) return; const p = n.getWorldPosition(V()), s = n.getWorldScale(V()).x; places.push(new T.Vector4(p.x, p.y, p.z, l.r * s)); colours.push(new T.Vector3(...(l.c || [1.55, 0.82, 0.30])).multiplyScalar(l.k * now.power)) })
  const lampN = places.length; while (places.length < LAMPS) { places.push(new T.Vector4(0, -999, 0, 1)); colours.push(V(0, 0, 0)) }
  return { key: own.key || now.key || o.key, uniforms: { ...now.uniforms, ...own.uniforms, lampP: places, lampC: colours, lampN } }
}

// ---- shader text
export const LAMPLIGHT = `uniform float hr, glare, aur, slant; uniform vec3 rim, beam, wat, shade, glow, glit, moon; uniform vec4 lampP[${LAMPS}]; uniform vec3 lampC[${LAMPS}]; uniform int lampN;
  vec3 lamps(vec3 w, vec3 n3){ vec3 s = vec3(0.); for(int i=0;i<${LAMPS};i++){ if(i >= lampN) break; vec3 d = lampP[i].xyz - w; float q = length(d)/lampP[i].w; if(q < 1.) s += lampC[i]*pow(1.-q*q, 2.)*(.35 + .65*max(0., dot(n3, normalize(d)))); } return s/(1.+.32*s); }
  vec3 heaven(vec2 v, float ds, vec2 sun){ vec2 q = vec2(v.x*2., v.y*1.9), w = vec2(fbm(q*2.1+3.), fbm(q*2.1+9.)), cs = vec2(1.7,6.4); float cl = fbm(q*cs + w*1.1 + 2.), li = fbm(q*cs + w*1.1 + 2. + vec2(0.,-.10)), t = v.y; vec3 c;
    if(hr < 1.5) { c = mix(vec3(1.,.70,.40), vec3(.97,.54,.46), smoothstep(.74,.86,t)); c = mix(c, vec3(.78,.44,.58), smoothstep(.84,.95,t)); c = mix(c, vec3(.42,.36,.66), smoothstep(.94,1.05,t)); c = mix(c, vec3(1.,.84,.50), exp(-ds*ds*7.)*.85);
      vec3 k = mix(vec3(1.,.72,.52), vec3(.76,.42,.56), smoothstep(.36,.66,li)); k = mix(k, vec3(1.,.88,.58), exp(-ds*ds*9.)*.8); c = mix(c, k, smoothstep(.47,.60,cl)*.85); float r = length((v-sun)*vec2(2.,1.)); c = mix(c, vec3(1.,.97,.82), smoothstep(.042,.036,r)); c += vec3(1.,.70,.36)*exp(-r*r*90.)*.35; }
    else { c = mix(vec3(.30,.46,.66), vec3(.13,.22,.46), smoothstep(.74,.88,t)); c = mix(c, vec3(.055,.09,.26), smoothstep(.86,1.02,t)); float b = fbm(vec2(q.x*1.6 + q.y*2.4, q.y*3. - q.x*.8)*1.6 + 4.); c += vec3(.16,.15,.28)*smoothstep(.40,.72,b)*smoothstep(.45,.0, abs(fract(q.x*.5 + q.y*.55 + .1)-.5));
      vec3 k = mix(vec3(.42,.54,.78), vec3(.12,.18,.36), smoothstep(.36,.62,li)); c = mix(c, k, smoothstep(.52,.68,cl)*(aur > .5 ? .25 : .55)); c += vec3(.40,.52,.80)*exp(-ds*ds*16.)*.55;
      if(aur > .5) for(int i=0;i<3;i++){ float f = float(i), y0 = .850 + .026*f + .030*sin(v.x*(5.+2.*f) + f*2.3) + .03*(fbm(vec2(v.x*4.+f*7., 2.))-.5), h2 = v.y - y0, st = 1.35*smoothstep(.16,.78, fbm(vec2(v.x*(38.+9.*f) + 1.5*sin(v.y*30.), f*5.))); float g = smoothstep(-.006,.012,h2)*exp(-max(h2,0.)*(8.+3.*f))*st*(.55 + .45*sin(v.x*3.1 + f*1.7)); c += mix(vec3(.22,.95,.62), vec3(.56,.34,.92), smoothstep(.01,.10,h2))*g*1.1; } }
    return c; }
`
export const STARS = `uniform float hr, aur, gs, rayz; uniform vec3 inkA, inkB, glow, moon; uniform vec4 ray;
  vec3 night(vec3 c, vec2 v){ vec2 q = v*vec2(px.y/px.x, 1.); float dim2 = smoothstep(.70,.86, v.y);
    for(int k=0;k<3;k++){ float s = k==0 ? 150. : k==1 ? 74. : 30.; vec2 g = q*s + float(k)*17.3, id = floor(g), f = fract(g)-.5; float r = h(id+3.1); if(r < (k==2 ? .90 : .86)) continue; vec2 o = (vec2(h(id+7.7), h(id+1.9))-.5)*.6; float d = length(f-o), z = (k==0 ? .10 : k==1 ? .085 : .050)*(.6+.8*h(id+5.5)); float b = smoothstep(z, z*.25, d); if(k==2) b += .55*smoothstep(.016,.0,abs(f.x-o.x))*smoothstep(.20,.0,abs(f.y-o.y)) + .55*smoothstep(.016,.0,abs(f.y-o.y))*smoothstep(.20,.0,abs(f.x-o.x)); c = mix(c, mix(vec3(.80,.90,1.), vec3(1.,.92,.74), h(id+9.)), clamp(b,0.,1.)*dim2*(k==0 ? .55 : .95)); }
    if(moon.z > 0.) { vec2 d = (v-moon.xy)*vec2(px.y/px.x, 1.)/moon.z; float r = length(d); float m = smoothstep(1.02,.97,r); float cr = smoothstep(.50,.62, fbm(d*1.7+5.)); vec3 k = mix(vec3(1.,.97,.86), vec3(.80,.82,.84), cr*.75); k *= .86 + .14*smoothstep(1.,.2,length(d-vec2(-.25,.25))); c = mix(c + vec3(.55,.66,.90)*exp(-r*r*.16)*.42, k, m); } return c; }
  float halo(vec2 v, float w0){ float s = 0.; for(int k=0;k<4;k++){ float r = (k==0 ? 7. : k==1 ? 16. : k==2 ? 30. : 50.)*gs; for(int i=0;i<12;i++){ float t = float(i)*.5236 + float(k)*.26; s += texture2D(tM, v + vec2(cos(t), sin(t))*r*px).r*(k==0 ? .40 : k==1 ? .28 : k==2 ? .20 : .12); } } return s/7.5; }
`
