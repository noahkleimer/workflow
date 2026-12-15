"""Generate all anime-series textures into the mod resource folder (CI build step)."""
import os, sys

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)

from PIL import Image  # noqa: F401  (items.py nutzt PIL)
import capes, capes2, items

DEFAULT_OUT = os.path.normpath(os.path.join(
    HERE, '..', '..', 'src', 'main', 'resources', 'assets', 'levoracosmetics', 'textures'))
OUT = sys.argv[1] if len(sys.argv) > 1 else DEFAULT_OUT
os.makedirs(OUT, exist_ok=True)

count = 0
for cname, fn in list(capes.GENERATORS.items()) + list(capes2.GENERATORS.items()):
    for f in range(6):
        fn(f).save(os.path.join(OUT, f'{cname}_{f}.png'))
        count += 1
for wname, fn in items.WINGS.items():
    fn().save(os.path.join(OUT, f'{wname}.png'))
    count += 1
for ename, fn in items.EMBLEMS.items():
    fn().save(os.path.join(OUT, f'{ename}.png'))
    count += 1
for sname in items.SHOE_PALS:
    items.shoes(sname).save(os.path.join(OUT, f'{sname}.png'))
    count += 1
print(f'generated {count} textures -> {OUT}')
