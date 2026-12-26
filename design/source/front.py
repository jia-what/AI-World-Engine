"""Finds the trees and rises that stand between the camera and the traveller, so that he walks behind them.

In the browser at http://127.0.0.1:5196 run: await depth('land-spring'), the same with summer, autumn and winter.
Then: python design/source/front.py
It writes one mask per group of trees into the frontend, and their places into `front` of lands.json.
The page lays the landscape itself over the traveller there, so one mask serves for day, dusk and night.
Needs Pillow and NumPy.
"""
import json
import math
import pathlib

import numpy as np
from PIL import Image, ImageFilter

HERE = pathlib.Path(__file__).resolve().parent
WORLD = HERE.parents[1] / 'frontend' / 'src'
PICTURES = WORLD / 'assets' / 'world'
W, H, FAR = 5120, 2560, 460
# One unit seen upright from the camera of the islands: percent of the height, times the distance
UNIT = 100 * math.cos(math.atan2(13.1, 75)) / (2 * math.tan(math.radians(17)))
# As in MapScene.ts: size of his picture, and where in it his feet are
TALL, FEET = 4.66, 0.78
# The outline of his figure within the square picture, a little generous
LEFT, RIGHT, TOP = 0.12, 0.88, 0.02
MARGIN = 1.6


def ease(a, b, x):
    t = min(1, max(0, (x - a) / (b - a)))
    return t * t * (3 - 2 * t)


def places(land):
    """Everywhere he can be, in steps shorter than he is wide."""
    way, stand = land['way'], land['stand']
    for i in range((len(way) - 1) * 4 + 1):
        spot = i / 4
        at = min(int(spot), len(way) - 2)
        x, y, size = (a + (b - a) * (spot - at) for a, b in zip(way[at][:3], way[at + 1][:3]))
        for stop, dx, dy in stand:
            near = ease(5, 0, abs(spot - stop))
            x, y = x + dx * near, y + dy * near
        yield spot, x, y, size


def grown(mask, by):
    """Wider by so many points, or narrower if negative."""
    picture = Image.fromarray(mask.astype(np.uint8) * 255)
    return np.asarray(picture.filter((ImageFilter.MaxFilter if by > 0 else ImageFilter.MinFilter)(abs(by) * 2 + 1))) > 0


def groups(mask, cell=16):
    """Boxes around what lies together, as (slices, mask of the box)."""
    small = mask.reshape(H // cell, cell, W // cell, cell).any((1, 3))
    names, count = np.zeros(small.shape, int), 0
    for start in zip(*np.nonzero(small)):
        if names[start]:
            continue
        count += 1
        names[start], todo = count, [start]
        while todo:
            row, column = todo.pop()
            for r in range(max(0, row - 1), min(small.shape[0], row + 2)):
                for c in range(max(0, column - 1), min(small.shape[1], column + 2)):
                    if small[r, c] and not names[r, c]:
                        names[r, c] = count
                        todo.append((r, c))
    for n in range(1, count + 1):
        rows, columns = np.nonzero(names == n)
        box = np.s_[int(rows.min()) * cell:int(rows.max() + 1) * cell, int(columns.min()) * cell:int(columns.max() + 1) * cell]
        yield box, mask[box] & (names == n).repeat(cell, 0).repeat(cell, 1)[box]


def fronts(season, land):
    raw = np.fromfile(HERE / 'out' / f'x-depth-land-{season}.webp', dtype=np.uint8).reshape(H, W, 2).astype(np.float32)
    far = (raw[..., 1] + raw[..., 0] / 255) / 255 * FAR
    # The lowest place that a point hides, and the highest one that it does not
    hides, clear = np.zeros((H, W), np.float32), np.full((H, W), 999, np.float32)
    for _, x, y, size in places(land):
        tall = size * TALL / 100 * H
        cx, foot = x / 100 * W, y / 100 * H
        top = foot - tall * (FEET - TOP)
        a, b = max(0, int(cx - tall * (0.5 - LEFT))), min(W, int(cx + tall * (RIGHT - 0.5)))
        c, d = max(0, int(top)), min(H, int(foot))
        if a >= b or c >= d:
            continue
        nearer = far[c:d, a:b] < UNIT / size - MARGIN
        part = hides[c:d, a:b]
        part[nearer] = np.maximum(part[nearer], y)
        part = clear[c:d, a:b]
        part[~nearer] = np.minimum(part[~nearer], y)
    return hides, clear


if __name__ == '__main__':
    lands = json.loads((WORLD / 'world' / 'lands.json').read_text(encoding='utf-8'))
    for land in lands:
        season = land['season']
        for old in PICTURES.glob(f'front-{season}-*.webp'):
            old.unlink()
        hides, clear = fronts(season, land)
        solid = grown(grown(hides > 0, -2), 2)
        found = []
        for box, here in groups(solid):
            if here.sum() < 700:
                continue
            rows, columns = box
            y0, y1, x0, x1 = max(0, rows.start - 16), min(H, rows.stop + 16), max(0, columns.start - 16), min(W, columns.stop + 16)
            # On the page he stands at the level round(y), and in front of a layer of the same level.
            low, high = np.rint(hides[box]).astype(int) + 1, np.rint(clear[box]).astype(int)
            wrong = here & (high < low)
            left = here & ~wrong
            while left.sum() > 60:
                level = int(high[left].min())
                level = min(level, int(low[left].max()))
                part = left & (low <= level)
                left &= ~part
                if part.sum() < 60:
                    continue
                alone = np.zeros((H, W), bool)
                alone[box] = part
                # The drawn outline runs a little outside the tree.
                mask = Image.fromarray(grown(alone[y0:y1, x0:x1], 3).astype(np.uint8) * 255)
                mask = mask.resize((mask.width // 2, mask.height // 2), Image.BOX)
                picture = Image.new('RGBA', mask.size)
                picture.putalpha(mask)
                found.append([round(float(v), 3) for v in (x0 / W * 100, y0 / H * 100, (x1 - x0) / W * 100, (y1 - y0) / H * 100)] + [level])
                picture.save(PICTURES / f'front-{season}-{len(found)}.webp', lossless=True, method=6)
            if wrong.sum() > 60:
                print('  ', season, len(found), int(wrong.sum()), 'points should be both before and behind him')
        land['front'] = found
        print(season, len(found), 'groups', sum(file.stat().st_size for file in PICTURES.glob(f'front-{season}-*.webp')) // 1024, 'KB', found)
    text = '[\n' + ',\n'.join('  ' + json.dumps(row, separators=(',', ':')) for row in lands) + '\n]\n'
    (WORLD / 'world' / 'lands.json').write_text(text, encoding='utf-8', newline='\n')
