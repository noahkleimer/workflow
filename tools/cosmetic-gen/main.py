"""Erzeugt die Cape-Texturen (6 Frames je Cape) in den Ressourcen-Ordner der Mod. Benötigt Pillow."""
import os, sys

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)

import capes

DEFAULT_OUT = os.path.normpath(os.path.join(
    HERE, '..', '..', 'src', 'main', 'resources', 'assets', 'levoracosmetics', 'textures'))
OUT = sys.argv[1] if len(sys.argv) > 1 else DEFAULT_OUT
os.makedirs(OUT, exist_ok=True)

count = 0
for name, fn in capes.GENERATORS.items():
    for f in range(6):
        fn(f).save(os.path.join(OUT, f'{name}_{f}.png'))
        count += 1
print(f'generated {count} textures -> {OUT}')
