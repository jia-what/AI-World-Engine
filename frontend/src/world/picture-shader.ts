/**
 * Draws a finished picture so that it lives: leaves sway, water ripples, clouds drift and lamps breathe.
 * The mask knows where. Its left half holds leaves, water and sky, its right half what shines (design/source/motion.py).
 */
export const VERTEX = `attribute vec2 at; varying vec2 v; void main(){ v = at*.5 + .5; gl_Position = vec4(at, 0., 1.); }`

export const FRAGMENT = `precision highp float;
varying vec2 v;
uniform sampler2D picture, mask;
uniform float time, wide;
/** Shade of moving branches, specks in the air, and how far clouds may drift */
uniform float dapple, specks, drift;
uniform vec3 speck;

float hash(vec2 p){ p = fract(p*vec2(123.34, 456.21)); p += dot(p, p + 45.32); return fract(p.x*p.y); }
float noise(vec2 p){ vec2 i = floor(p), f = fract(p); f = f*f*(3. - 2.*f); return mix(mix(hash(i), hash(i + vec2(1., 0.)), f.x), mix(hash(i + vec2(0., 1.)), hash(i + vec2(1.)), f.x), f.y); }

/** One layer of specks. Each lives in a cell, wanders about in it and comes and goes. */
float layer(vec2 p, float size, float seed){
  p.y -= time*.006*(1. + seed); p.x += time*.004*seed;
  vec2 q = p/size, cell = floor(q); float h = hash(cell + seed*17.), k = hash(cell*1.7 + seed*5.);
  if (h > specks) return 0.;
  vec2 at = .5 + .3*vec2(sin(time*(.2 + .3*k) + h*40.), cos(time*(.16 + .3*h) + k*40.));
  float near = length(fract(q) - at)/(.018 + .03*k);
  return smoothstep(1., 0., near)*(.5 + .5*sin(time*(.5 + k) + h*60.));
}

void main(){
  vec2 p = v*vec2(wide, 1.);
  vec3 m = texture2D(mask, vec2(min(v.x*.5, .499), v.y)).rgb;
  float shine = texture2D(mask, vec2(max(.5 + v.x*.5, .501), v.y)).r;

  // Leaves: gusts run over the land, and every branch has its own beat.
  float gust = .35 + .9*noise(vec2(p.x*1.6 - time*.42, p.y*1.2 + time*.05));
  float a = sin(time*1.25 + p.x*10. + p.y*5.), b = sin(time*2.05 + p.x*27. - p.y*13.), c = sin(time*3.3 + p.x*71. + p.y*53.);
  vec2 shift = vec2(a*.5 + b*.32 + c*.18 + .35*gust, b*.16 + c*.16)*.0044*m.r*gust;
  // Water: long waves far apart, seen flat
  shift += vec2(sin(time*1.05 + p.y*110. + 2.*sin(p.x*8. + time*.5)), .3*sin(time*.9 + p.x*34. + p.y*70.))*.0030*m.g;
  shift.x /= wide;
  vec3 colour = texture2D(picture, v + shift).rgb;

  // Clouds: two copies drift the same way and take turns, so none of them has to jump back.
  if (m.b > .01 && drift > 0.) {
    float one = fract(time/26.), two = fract(time/26. + .5), way = drift*m.b;
    vec3 sky = mix(texture2D(picture, v - vec2((one - .5)*way, 0.)).rgb, texture2D(picture, v - vec2((two - .5)*way, 0.)).rgb, abs(2.*one - 1.));
    colour = mix(colour, sky, smoothstep(0., .25, m.b));
  }

  // Sparks on the crests of the water
  float light = dot(colour, vec3(.3, .59, .11));
  float crest = pow(max(0., sin(p.x*46. + time*1.3 + 6.*noise(p*vec2(14., 40.)))*sin(p.y*230. - time*.9 + p.x*13.)), 12.);
  colour += m.g*crest*smoothstep(.45, .85, light)*smoothstep(.5, .75, noise(p*vec2(3., 9.) + time*.08))*.34;

  // Lamps and flames breathe, each in its own time.
  float beat = noise(vec2(time*1.3 + p.x*9., p.y*7. + 3.)) + .5*noise(vec2(time*3.7 + p.y*11., p.x*13.)) - .72;
  colour *= 1. + shine*beat*vec3(.42, .36, .26);

  // The shade of branches wanders over everything that does not shine.
  float shade = noise(p*3.1 + vec2(time*.11, time*.06) + .5*sin(time*.23)) - .5;
  colour *= 1. + dapple*shade*(1. - shine)*(1. - m.b);

  if (specks > 0.) colour += speck*(layer(p, .11, 1.) + .8*layer(p + 3., .17, 2.) + .7*layer(p + 7., .27, 3.))*(1. - .6*light);
  gl_FragColor = vec4(colour, 1.);
}`
