"""Copies the finished maps into the frontend and writes their coordinates.

In the browser at http://127.0.0.1:5196 first save the coordinates that go('land-…'), go('atlas') and go('atlas-tall')
return as `nodes` (see design/README.md), then run: python design/source/install.py
Afterwards run front.py for the trees in front of the road.
The same pictures at dusk and at night have the coordinates of the day: python design/source/install.py hours
"""
import json
import pathlib
import sys
from concurrent.futures import ThreadPoolExecutor

from PIL import Image

HERE = pathlib.Path(__file__).resolve().parent
OUT = HERE / 'out'
WORLD = HERE.parents[1] / 'frontend' / 'src'
PICTURES = WORLD / 'assets' / 'world'
WINDOWS = 12


def saved(name):
    return json.loads((OUT / f'{name}.webp').read_text(encoding='utf-8'))


def stops(land):
    """The point of the road nearest to each house, and how far beside it the traveller stops."""
    found = []
    for i, (x, y, _) in enumerate(land['stand']):
        middle = (i + 1) * 24
        near = min(range(max(0, middle - WINDOWS), min(len(land['way']), middle + WINDOWS)),
                   key=lambda k: abs(land['way'][k][0] - x))
        px, py = land['way'][near][:2]
        found.append([near, round(x - px, 2), round(y - py, 2)])
    return found


def land(season, picture, wind, nodes):
    # What stands before the road is found by front.py afterwards.
    return {'season': season, 'wind': wind, 'picture': picture,
            'plots': [[x, y, round(h * 0.86, 2)] for x, y, h in nodes['plots']],
            'stand': stops(nodes), 'way': [point[:3] for point in nodes['way']], 'front': []}


def shrink(name, quality=84, to=None):
    Image.open(OUT / f'{name}.webp').save(PICTURES / f'{to or name}.webp', quality=quality, method=6)


def hours():
    days = {'land-autumn': 'landB0', 'land-winter': 'landC0'}
    work = []
    for hour in ('dusk', 'night'):
        for pattern, quality in (('land-*', 84), ('atlas*', 84), ('p-*', 86), ('m-*', 86), ('post', 86)):
            for file in OUT.glob(f'{pattern}-{hour}.webp'):
                day = file.stem.removesuffix(f'-{hour}')
                work.append((file.stem, quality, f'{days.get(day, day)}-{hour}'))
    with ThreadPoolExecutor(6) as pool:
        list(pool.map(lambda job: shrink(*job), work))
    print(len(work), 'pictures,', sum((PICTURES / f'{name}.webp').stat().st_size for *_, name in work) // 1024, 'KB')


if __name__ == '__main__' and sys.argv[1:] == ['hours']:
    hours()
elif __name__ == '__main__':
    lands, maps = saved('x-lands'), saved('x-nodes')
    old = {entry['picture']: entry for entry in json.loads((WORLD / 'world' / 'lands.json').read_text(encoding='utf-8'))}
    rows = [land('spring', 'land-spring', 'petal', lands['land-spring']),
            land('summer', 'land-summer', 'wave', lands['land-summer']),
            {'season': 'autumn', **{k: old['landB0'][k] for k in ('wind', 'picture', 'plots', 'stand', 'way', 'front')}},
            {'season': 'winter', **{k: old['landC0'][k] for k in ('wind', 'picture', 'plots', 'stand', 'way', 'front')}}]
    text = '[\n' + ',\n'.join('  ' + json.dumps(row, separators=(',', ':')) for row in rows) + '\n]\n'
    (WORLD / 'world' / 'lands.json').write_text(text, encoding='utf-8', newline='\n')
    text = '{\n' + ',\n'.join(f'  "{k}": ' + json.dumps(v, separators=(',', ':')) for k, v in maps.items()) + '\n}\n'
    (WORLD / 'world' / 'chapter.json').write_text(text, encoding='utf-8', newline='\n')
    for name in ('land-spring', 'land-summer', 'atlas', 'atlas-tall', 'bank-petal'):
        shrink(name)
    shrink('bank-wave', 80)
    for file in OUT.glob('m-*.webp'):
        shrink(file.stem, 86)
    for file in sorted(PICTURES.glob('*')):
        if file.stem.startswith(('m-', 'land', 'atlas', 'bank')):
            print(file.name, file.stat().st_size // 1024, 'KB')
