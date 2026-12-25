import './world.css'

const FONTS = 'https://fonts.googleapis.com/css2?family=Fraunces:opsz,wght@9..144,700;9..144,900&family=Noto+Serif+SC:wght@600;700;900&display=swap'

/** Added by script on purpose: without a connection the page appears at once in the system's own serif font. */
export function useToonStyle() {
  if (document.getElementById('toon-fonts')) return
  document.head.append(Object.assign(document.createElement('link'), { id: 'toon-fonts', rel: 'stylesheet', href: FONTS }))
}
