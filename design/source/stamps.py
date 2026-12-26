"""Puts the drawings of stamps.js on their paper: sun rays in two colours behind one thing, and a pale rim.

In the browser at http://127.0.0.1:5196 run for every name:  await go('stamp-light', { W: 960, H: 720 })
Then: python design/source/stamps.py    needs Pillow; writes stamp-*.webp next to the pictures of the frontend
"""
import math
from pathlib import Path

from PIL import Image, ImageDraw

HERE = Path(__file__).resolve().parent
WORLD = HERE.parents[1] / 'frontend/src/assets/world'
SIZE = (960, 720)
# name: the two colours of the rays, where they meet
STAMPS = {
    'light': ('#f2b25c', '#f7c77d', (0.5, 0.2)),
    'sail': ('#8fd0cf', '#b4e1d6', (0.5, 0.62)),
    'bike': ('#f6dc8c', '#fbeab4', (0.5, 0.66)),
    'scope': ('#27376f', '#31458a', (0.5, 0.18)),
    'tent': ('#f4a07a', '#f8b896', (0.52, 0.72)),
    'palm': ('#f58f86', '#f9aca0', (0.34, 0.3)),
    'castle': ('#6cb7d6', '#8bcae2', (0.5, 0.75)),
    'case': ('#9cc48a', '#b6d5a2', (0.5, 0.55)),
}
STARS = [(0.1, 0.16, 7), (0.2, 0.42, 5), (0.3, 0.12, 5), (0.71, 0.1, 6), (0.84, 0.3, 8), (0.92, 0.12, 5), (0.76, 0.52, 5), (0.12, 0.62, 5), (0.32, 0.6, 4)]


def paper(dark, light, middle):
    big = [n * 2 for n in SIZE]
    picture = Image.new('RGB', big, dark)
    draw = ImageDraw.Draw(picture)
    x, y = big[0] * middle[0], big[1] * middle[1]
    for i in range(0, 28, 2):
        a, b = i * math.tau / 28 + 0.06, (i + 1) * math.tau / 28 + 0.06
        draw.polygon([(x, y), *[(x + math.cos(q) * 3000, y + math.sin(q) * 3000) for q in (a, b)]], fill=light)
    return picture.resize(SIZE, Image.LANCZOS)


for name, look in STAMPS.items():
    stamp = paper(*look)
    if name == 'scope':
        draw = ImageDraw.Draw(stamp)
        for x, y, r in STARS:
            x, y = x * SIZE[0], y * SIZE[1]
            draw.polygon([(x + math.cos(k * math.pi / 4) * r * (2.2 if k % 2 == 0 else 0.7), y + math.sin(k * math.pi / 4) * r * (2.2 if k % 2 == 0 else 0.7)) for k in range(8)], fill='#ffe9ad')
    if name == 'case':
        thing = Image.open(WORLD / 'case-a.webp').convert('RGBA')
        thing = thing.crop(thing.getbbox())
        height = round(SIZE[1] * 0.74)
        thing = thing.resize((round(thing.width * height / thing.height), height), Image.LANCZOS)
        place = ((SIZE[0] - thing.width) // 2, round(SIZE[1] * 0.13))
    else:
        thing, place = Image.open(HERE / 'out' / f'stamp-{name}.webp').convert('RGBA'), (0, 0)
    stamp.paste(thing, place, thing)
    ImageDraw.Draw(stamp).rectangle((14, 14, SIZE[0] - 15, SIZE[1] - 15), outline='#fff6df', width=7)
    stamp.resize((480, 360), Image.LANCZOS).save(WORLD / f'stamp-{name}.webp', quality=88, method=6)
