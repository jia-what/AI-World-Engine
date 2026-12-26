"""Makes the masks that tell the page what moves in a picture: motion-<picture>.webp beside the pictures of the frontend.

In the browser first run  await motions()  at http://127.0.0.1:5196/world.html and at http://127.0.0.1:5196/rooms.html
Then: python design/source/motion.py    needs Pillow and NumPy
The left half of a mask holds leaves, water and sky as red, green and blue, the right half what shines.
"""
import json
import pathlib

import numpy as np
from PIL import Image, ImageFilter

HERE = pathlib.Path(__file__).resolve().parent
WORLD = HERE.parents[1] / 'frontend' / 'src'
PICTURES = WORLD / 'assets' / 'world'
LANDS = {land['season']: land for land in json.loads((WORLD / 'world' / 'lands.json').read_text(encoding='utf-8'))}
SEASONS = {'land-spring': 'spring', 'land-summer': 'summer', 'landB0': 'autumn', 'landC0': 'winter'}


def soft(values, radius):
    picture = Image.fromarray((np.clip(values, 0, 1) * 255).astype(np.uint8)).filter(ImageFilter.GaussianBlur(radius))
    return np.asarray(picture).astype(np.float32) / 255


def inner(values, radius):
    """Nothing at the edge and outside of it, everything well inside."""
    return np.clip(soft(values, radius) * 2 - 1, 0, 1)


def open_sky(sky, width):
    """Clouds drift by up to 1.5 % of the width, so nothing solid may be nearer, however thin: a mast, a bird, a leaf."""
    picture = Image.fromarray((sky * 255).astype(np.uint8)).point(lambda value: 255 if value > 250 else 0)
    clear = picture.filter(ImageFilter.MinFilter(2 * round(0.016 * width) + 1))
    return inner(np.asarray(clear).astype(np.float32) / 255, 0.012 * width)


for source in sorted((HERE / 'out').glob('x-motion-*.webp')):
    name = source.stem.removeprefix('x-motion-')
    lamps = json.loads((HERE / 'out' / f'x-lamps-{name}.webp').read_text(encoding='utf-8'))
    width, height = lamps['W'], lamps['H']
    raw = np.fromfile(source, dtype=np.uint8).reshape(height, width, 4).astype(np.float32) / 255
    leaves, water, sky, shine = (raw[..., i] for i in range(4))
    # On the big maps every tree is far away, and still it should move.
    leaves = soft(leaves * (2.6 if name.startswith('atlas') else 1), 2.5)
    # The trees that the page lays over the traveller have to stay where they are.
    season = next((s for land, s in SEASONS.items() if name.startswith(land)), None)
    for i, (left, top, wide, high, _) in enumerate(LANDS[season]['front'] if season else []):
        size = round(wide / 100 * width), round(high / 100 * height)
        cut = Image.open(PICTURES / f'front-{season}-{i + 1}.webp').getchannel('A').resize(size)
        still = np.zeros((height, width), np.float32)
        x, y = round(left / 100 * width), round(top / 100 * height)
        part = np.asarray(cut).astype(np.float32)[:height - y, :width - x] / 255
        still[y:y + part.shape[0], x:x + part.shape[1]] = part
        leaves *= 1 - np.clip(soft(still, 5) * 3, 0, 1)
    glow = np.clip(soft(shine, 3) + soft(shine, 14) * 0.8, 0, 1)
    rows, columns = np.mgrid[0:height, 0:width]
    for x, y, r, _ in lamps['glow']:
        far = np.hypot(columns - x / 100 * width, rows - y / 100 * height) / (r / 100 * height)
        glow = np.maximum(glow, np.clip(1 - far, 0, 1) ** 1.6 * 0.9)
    moves = np.dstack([leaves, inner(water, 2), open_sky(sky, width)])
    both = np.hstack([moves, np.dstack([glow] * 3)])
    Image.fromarray((np.clip(both, 0, 1) * 255).astype(np.uint8)).save(PICTURES / f'motion-{name}.webp', quality=80, method=6)
    print(name, [round(float(v.mean()), 3) for v in (*np.moveaxis(moves, 2, 0), glow)], (PICTURES / f'motion-{name}.webp').stat().st_size // 1024, 'KB')
