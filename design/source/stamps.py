"""Cuts the stamps for the profile page out of the finished pictures.

python stamps.py    needs Pillow; writes stamp-*.webp next to the pictures of the frontend
"""
import random
from pathlib import Path
from PIL import Image, ImageDraw

WORLD = Path(__file__).resolve().parents[2] / 'frontend/src/assets/world'
SIZE = (320, 240)
DAY, NIGHT = ((94, 166, 207), (220, 235, 196)), ((20, 28, 63), (93, 107, 160))
# name: picture, part of it (left, top, width; the height follows), sky behind it
STAMPS = {
    'meadow': ('landA0', (250, 130, 1240), None),
    'maple': ('landB0', (1180, 60, 1240), None),
    'snow': ('landC0', (1180, 60, 1240), None),
    'home': ('room-gate', (560, 10, 1000), None),
    'greenhouse': ('room-greenhouse', (620, 0, 1160), None),
    'balloon': ('balloon', (-330, -30, 1500), DAY),
    'star': ('isle-star', (110, 195, 780), NIGHT),
    'aurora': ('isle-aurora', (80, 20, 860), NIGHT),
}


def sky(top, bottom):
    picture = Image.new('RGB', SIZE)
    draw = ImageDraw.Draw(picture)
    for y in range(SIZE[1]):
        draw.line([(0, y), (SIZE[0], y)], tuple(round(a + (b - a) * y / SIZE[1]) for a, b in zip(top, bottom)))
    if (top, bottom) == NIGHT:
        dots = random.Random(4)
        for _ in range(38):
            x, y, r = dots.uniform(0, SIZE[0]), dots.uniform(0, 170), dots.choice((0.6, 0.9, 1.4))
            draw.ellipse((x - r, y - r, x + r, y + r), (255, 246, 214))
    return picture


for name, (source, (left, top, width), behind) in STAMPS.items():
    part = Image.open(WORLD / f'{source}.webp').convert('RGBA').crop((left, top, left + width, top + width * 3 // 4))
    part = part.resize(SIZE, Image.LANCZOS)
    stamp = sky(*behind) if behind else Image.new('RGB', SIZE)
    stamp.paste(part, mask=part)
    stamp.save(WORLD / f'stamp-{name}.webp', quality=86, method=6)
