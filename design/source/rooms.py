"""Install finished pictures for conversations: python design/source/rooms.py cinema camp

Takes out/r-<name>.webp, copies it as room-<name>.webp to pictures/ and the frontend, and cuts the postcard card-<name>.webp.
"""
import shutil
import sys
from pathlib import Path

from PIL import Image

HERE = Path(__file__).parent
WORLD = HERE.parents[1] / 'frontend/src/assets/world'

for name in sys.argv[1:]:
    source = HERE / f'out/r-{name}.webp'
    for folder in (HERE.parent / 'pictures', WORLD):
        shutil.copyfile(source, folder / f'room-{name}.webp')
    picture = Image.open(source).convert('RGB')
    width, height = picture.size
    side = (width - height * 3 // 2) // 2
    picture.crop((side, 0, width - side, height)).resize((780, 520), Image.LANCZOS).save(WORLD / f'card-{name}.webp', quality=84, method=6)
    print(name, picture.size)
