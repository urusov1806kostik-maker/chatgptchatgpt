"""Regenerates all RealCraft assets and data.

usage: python3 tools/gen_all.py <extracted vanilla client jar dir> [asset index json]
The vanilla jar is only read (textures for derived sprites, recipe JSONs for conversion); nothing from it is copied
except tinted variants of three ingot textures.
"""
import os
import shutil
import sys

sys.path.insert(0, os.path.dirname(__file__))
import gen_textures, gen_assets, gen_data, gen_lang, gen_3d, gen_v2, gen_v3  # noqa: E402

gen_assets.STATION_IDS += gen_v2.STATIONS_V2

ROOT = os.path.join(os.path.dirname(__file__), '..', 'src', 'main', 'resources')
ASSETS = os.path.join(ROOT, 'assets')
DATA = os.path.join(ROOT, 'data')

TOOLS = ['stone_hammer', 'iron_hammer', 'diamond_hammer', 'iron_saw', 'diamond_saw', 'flint_chisel', 'iron_chisel', 'diamond_chisel',
         'flint_knife', 'iron_knife', 'diamond_knife', 'iron_plane', 'diamond_plane', 'bow_drill', 'iron_drill', 'diamond_drill',
         'bone_needle', 'iron_needle', 'rolling_pin', 'stone_pestle', 'paint_brush', 'smithing_tongs', 'iron_pincers', 'flint_hatchet']
BLOCKS = gen_assets.STATION_IDS + ['trip_hammer', 'ceramic_vase', 'smelter', 'faucet']
MOLDS = [f'{k}_mold' for k in ('ingot', 'nugget', 'plate', 'pickaxe_head', 'axe_head', 'shovel_head', 'hoe_head', 'sword_blade')]


def main():
    vanilla = sys.argv[1]
    index = sys.argv[2] if len(sys.argv) > 2 else None
    for d in (os.path.join(ASSETS, 'realcraft'), os.path.join(ASSETS, 'minecraft'), DATA):
        shutil.rmtree(d, ignore_errors=True)
    items, logo = gen_textures.generate(ASSETS, vanilla)
    logo.save(os.path.join(ROOT, 'realcraft_logo.png'))
    names = sorted(items)
    gen_assets.generate(ASSETS, names, set(TOOLS), index)
    three_d = gen_3d.generate(ASSETS, vanilla)
    gen_lang.NAMES.update(gen_v2.LANG)
    gen_lang.NAMES.update(gen_v3.LANG)
    en = gen_lang.generate(ASSETS)
    item_ids = [f'realcraft:{n}' for n in names if not n.endswith('_hot') and not n.startswith('smithing_tongs_loaded')] + [f'realcraft:{m}' for m in MOLDS]
    conv, skip, stats = gen_data.generate(DATA, vanilla, item_ids + [f'realcraft:{b}' for b in BLOCKS], BLOCKS, [f'realcraft:{t}' for t in TOOLS])
    v2 = gen_v2.generate(ASSETS, DATA, vanilla)
    item_ids += [f'realcraft:{n}' for n in v2]
    item_ids += [f'realcraft:{n}' for n in gen_v3.generate(ASSETS, DATA, vanilla)]
    missing = [i for i in item_ids if f'item.realcraft.{i.split(":")[1]}' not in en]
    print(f'3D item models: {len(three_d)}')
    print(f'items: {len(item_ids)}  converted vanilla recipes: {conv}  left to workbench fallback: {skip}')
    print('recipes per station:', stats)
    if missing:
        raise SystemExit(f'missing translations: {missing}')


if __name__ == '__main__':
    main()
