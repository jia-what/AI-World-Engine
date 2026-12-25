const urls = import.meta.glob<string>('../assets/world/*.webp', { eager: true, import: 'default', query: '?url' })

export function picture(name: string) {
  return urls[`../assets/world/${name}.webp`]
}

// Holding on to the images keeps them decoded, so nothing flashes when a map appears.
const loaded = new Map<string, Promise<HTMLImageElement>>()

export function loadPicture(name: string) {
  let entry = loaded.get(name)
  if (!entry) {
    const image = new Image()
    image.src = picture(name)
    entry = image.decode().then(() => image)
    // A failed download may be tried again later.
    entry.catch(() => loaded.delete(name))
    loaded.set(name, entry)
  }
  return entry
}

/** Resolves when every picture is there or has failed: a missing house must not block the page. */
export const loadPictures = (names: string[]) => Promise.allSettled(names.map(loadPicture))
