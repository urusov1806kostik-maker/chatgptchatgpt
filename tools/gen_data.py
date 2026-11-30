"""Recipes, tags, loot tables and loot modifiers for RealCraft.

Two kinds of physical recipes are produced:
  * hand-written craft chains (forging, food, textiles, ceramics, glass, primitive tools...)
  * automatic conversion of every vanilla crafting-table recipe to the station where that craft belongs.
Anything not converted is still assemblable on the Universal Assembly Workbench (grid fallback in code).
"""
import json
import os
from collections import OrderedDict

D = None           # data root (src/main/resources/data)
VANILLA = None     # extracted vanilla jar root
STATS = {}

WOODS = ['oak', 'spruce', 'birch', 'jungle', 'acacia', 'dark_oak', 'mangrove', 'cherry', 'bamboo', 'crimson', 'warped']
LOG_TAG = {w: f'#minecraft:{w}_logs' for w in ['oak', 'spruce', 'birch', 'jungle', 'acacia', 'dark_oak', 'mangrove', 'cherry']}
LOG_TAG.update({'crimson': '#minecraft:crimson_stems', 'warped': '#minecraft:warped_stems', 'bamboo': '#minecraft:bamboo_blocks'})
COLORS = ['white', 'orange', 'magenta', 'light_blue', 'yellow', 'lime', 'pink', 'gray', 'light_gray', 'cyan', 'purple',
          'blue', 'brown', 'green', 'red', 'black']

T = {
    'axe': '#minecraft:axes', 'hammer': '#realcraft:tools/hammers', 'saw': '#realcraft:tools/saws', 'chisel': '#realcraft:tools/chisels',
    'knife': '#realcraft:tools/knives', 'plane': '#realcraft:tools/planes', 'drill': '#realcraft:tools/drills',
    'needle': '#realcraft:tools/needles', 'pincers': '#realcraft:tools/pincers', 'pestle': '#realcraft:tools/pestles',
    'pin': '#realcraft:tools/rolling_pins', 'brush': '#realcraft:tools/paint_brushes', 'knap': '#realcraft:tools/knapping',
    'shears': '#c:tools/shears', None: None,
}


def write(path, obj):
    full = os.path.join(D, path)
    os.makedirs(os.path.dirname(full), exist_ok=True)
    with open(full, 'w', encoding='utf-8') as f:
        json.dump(obj, f, indent=2, ensure_ascii=False)


def ing(spec, count=1):
    """'minecraft:stick' | '#tag' | dict | list  ->  sized ingredient JSON."""
    if isinstance(spec, str):
        d = {'tag': spec[1:]} if spec.startswith('#') else {'item': spec if ':' in spec else 'minecraft:' + spec}
        d['count'] = count
        return d
    if isinstance(spec, dict):
        d = dict(spec)
        d['count'] = count
        return d
    return {'ingredient': [({'tag': x[1:]} if x.startswith('#') else {'item': x}) if isinstance(x, str) else x for x in spec], 'count': count}


def tool_json(t):
    if t is None:
        return None
    if t.startswith('#'):
        return {'tag': t[1:]}
    return {'item': t}


def res(item, count=1, components=None):
    r = {'id': item if ':' in item else 'minecraft:' + item, 'count': count}
    if components:
        r['components'] = components
    return r


def working(name, station, ingredients, result, tool=None, action='assemble', work=4, time=0, heat=0, category=None):
    """ingredients: list of (spec, count)."""
    r = OrderedDict()
    r['type'] = 'realcraft:working'
    r['station'] = station
    r['ingredients'] = [ing(s, c) for (s, c) in ingredients]
    tj = tool_json(T.get(tool, tool))
    if tj:
        r['tool'] = tj
    r['action'] = action
    if work:
        r['work'] = round(float(work), 1)
    if time:
        r['time'] = time
    if heat:
        r['heat'] = heat
    r['result'] = result if isinstance(result, dict) else res(result)
    if category:
        r['category'] = category
    write(f'realcraft/recipe/{name}.json', r)
    STATS[station] = STATS.get(station, 0) + 1


def shaped(name, pattern, key, result, count=1, category='misc'):
    k = {}
    for c, spec in key.items():
        k[c] = {'tag': spec[1:]} if spec.startswith('#') else {'item': spec if ':' in spec else 'minecraft:' + spec}
    write(f'realcraft/recipe/{name}.json', {'type': 'minecraft:crafting_shaped', 'category': category, 'pattern': pattern, 'key': k,
                                           'result': {'id': result if ':' in result else 'realcraft:' + result, 'count': count}})


def shapeless(name, items, result, count=1):
    write(f'realcraft/recipe/{name}.json', {'type': 'minecraft:crafting_shapeless', 'category': 'misc',
                                           'ingredients': [{'tag': s[1:]} if s.startswith('#') else {'item': s} for s in items],
                                           'result': {'id': result, 'count': count}})


# ===================================================================================================== hand-written


def primitive():
    g = 'ground_spot'
    working('ground/flint_blade', g, [('flint', 1)], res('realcraft:flint_blade', 1), 'knap', 'knap', 3)
    working('ground/cordage', g, [('realcraft:plant_fiber', 3)], 'realcraft:cordage', None, 'bind', 3)
    working('ground/cordage_from_string', g, [('string', 2)], 'realcraft:cordage', None, 'bind', 2)
    working('ground/flint_knife', g, [('stick', 1), ('realcraft:flint_blade', 1)], 'realcraft:flint_knife', None, 'bind', 3)
    working('ground/flint_hatchet', g, [('stick', 2), ('realcraft:flint_blade', 2), ('realcraft:cordage', 1)], 'realcraft:flint_hatchet', None, 'bind', 4)
    working('ground/flint_chisel', g, [('stick', 1), ('realcraft:flint_blade', 1), ('realcraft:cordage', 1)], 'realcraft:flint_chisel', None, 'bind', 3)
    working('ground/stone_hammer', g, [('stick', 2), ('#c:cobblestones', 1), ('realcraft:cordage', 1)], 'realcraft:stone_hammer', None, 'bind', 4)
    working('ground/bow_drill', g, [('stick', 2), ('realcraft:cordage', 1), ('realcraft:flint_blade', 1)], 'realcraft:bow_drill', None, 'bind', 3)
    working('ground/bone_needle', g, [('bone', 1)], 'realcraft:bone_needle', 'knife', 'carve', 4)
    working('ground/torch', g, [('stick', 1), ('#minecraft:coals', 1)], res('torch', 4), None, 'bind', 2)
    working('ground/assembly_workbench', g, [('#minecraft:planks', 4), ('stick', 2), ('realcraft:cordage', 2)],
            'realcraft:assembly_workbench', 'hammer', 'join', 6)
    working('ground/chopping_stump', g, [('#minecraft:logs', 1)], 'realcraft:chopping_stump', 'axe', 'carve', 4)
    for m in ('stone',):
        for part, extra in (('pickaxe', 2), ('axe', 2), ('shovel', 2), ('hoe', 2), ('sword', 1)):
            head = f'realcraft:{m}_{part}_head' if part != 'sword' else f'realcraft:{m}_sword_blade'
            working(f'ground/{m}_{part}', g, [(head, 1), ('stick', extra), ('realcraft:cordage', 1)], f'{m}_{part}', None, 'bind', 4)
    for w in WOODS:
        if w == 'bamboo':
            continue
        working(f'ground/{w}_planks', g, [(LOG_TAG[w], 1)], res(f'{w}_planks', 2), 'axe', 'chop', 5)


def wood():
    for w in WOODS:
        planks = f'{w}_planks'
        if w == 'bamboo':
            working('sawmill/bamboo_planks', 'sawmill', [('#minecraft:bamboo_blocks', 1)], res(planks, 3), 'saw', 'saw', 3)
            continue
        working(f'sawmill/{w}_planks', 'sawmill', [(LOG_TAG[w], 1)], res(planks, 6), 'saw', 'saw', 5)
        stem = w in ('crimson', 'warped')
        log, wood_ = (f'{w}_stem', f'{w}_hyphae') if stem else (f'{w}_log', f'{w}_wood')
        working(f'carpenter/stripped_{log}', 'carpenter_table', [(log, 1)], f'stripped_{log}', 'plane', 'plane', 3)
        working(f'carpenter/stripped_{wood_}', 'carpenter_table', [(wood_, 1)], f'stripped_{wood_}', 'plane', 'plane', 3)
    working('carpenter/stripped_bamboo_block', 'carpenter_table', [('bamboo_block', 1)], 'stripped_bamboo_block', 'plane', 'plane', 3)
    working('sawmill/stick', 'sawmill', [('#minecraft:planks', 1)], res('stick', 3), 'saw', 'saw', 2)
    working('stump/stick', 'chopping_stump', [('#minecraft:planks', 1)], res('stick', 2), 'axe', 'split', 2)
    working('carpenter/paper', 'carpenter_table', [('realcraft:paper_pulp', 3)], res('paper', 4), None, 'press', 4)
    working('carpenter/painting', 'carpenter_table', [('realcraft:cloth', 1), ('stick', 4)], res('painting', 2), 'brush', 'paint', 6)
    working('carpenter/firework_rocket', 'carpenter_table', [('paper', 1), ('gunpowder', 1)],
            res('firework_rocket', 3, {'minecraft:fireworks': {'flight_duration': 1}}), None, 'assemble', 3)
    working('carpenter/firework_rocket_2', 'carpenter_table', [('paper', 1), ('gunpowder', 2)],
            res('firework_rocket', 3, {'minecraft:fireworks': {'flight_duration': 2}}), None, 'assemble', 4)
    working('carpenter/firework_rocket_3', 'carpenter_table', [('paper', 1), ('gunpowder', 3)],
            res('firework_rocket', 3, {'minecraft:fireworks': {'flight_duration': 3}}), None, 'assemble', 5)
    # tool assembly from heads
    for m, mat in (('iron', 'iron'), ('gold', 'golden'), ('stone', 'stone')):
        for part, sticks in (('pickaxe', 2), ('axe', 2), ('shovel', 2), ('hoe', 2)):
            working(f'carpenter/{mat}_{part}', 'carpenter_table', [(f'realcraft:{m}_{part}_head', 1), ('stick', sticks)], f'{mat}_{part}', 'hammer', 'join', 4)
        working(f'carpenter/{mat}_sword', 'carpenter_table', [(f'realcraft:{m}_sword_blade', 1), ('stick', 1)], f'{mat}_sword', 'hammer', 'join', 4)
    for part, n, sticks in (('pickaxe', 3, 2), ('axe', 3, 2), ('shovel', 1, 2), ('hoe', 2, 2), ('sword', 2, 1)):
        working(f'carpenter/diamond_{part}', 'carpenter_table', [('realcraft:cut_diamond', n), ('stick', sticks)], f'diamond_{part}', 'hammer', 'join', 6)


def stone():
    s = 'stonemason_table'
    working('stonemason/cobblestone', s, [('stone', 1)], 'cobblestone', 'hammer', 'crush', 3)
    working('stonemason/gravel', s, [('cobblestone', 1)], 'gravel', 'hammer', 'crush', 4)
    working('stonemason/sand', s, [('gravel', 1)], 'sand', 'hammer', 'crush', 4)
    working('stonemason/flint', s, [('gravel', 1)], 'flint', 'chisel', 'chisel', 3)
    working('stonemason/cobbled_deepslate', s, [('deepslate', 1)], 'cobbled_deepslate', 'hammer', 'crush', 4)
    working('stonemason/cut_diamond', s, [('diamond', 1)], 'realcraft:cut_diamond', 'chisel', 'chisel', 8)
    working('stonemason/cut_emerald', s, [('emerald', 1)], 'realcraft:cut_emerald', 'chisel', 'chisel', 8)
    working('stonemason/emerald_block_cut', s, [('realcraft:cut_emerald', 9)], 'emerald_block', 'hammer', 'join', 6)
    working('stonemason/quartz_polish', s, [('quartz_block', 1)], 'smooth_quartz', 'chisel', 'polish', 4)
    for part, n in (('pickaxe_head', 3), ('axe_head', 3), ('shovel_head', 1), ('hoe_head', 2), ('sword_blade', 2)):
        working(f'stonemason/stone_{part}', s, [('#c:cobblestones', n)], f'realcraft:stone_{part}', 'chisel', 'chisel', 3 + n)


def forging():
    a = 'smithing_anvil'
    for m, ingot, heat in (('iron', 'iron_ingot', 650), ('gold', 'gold_ingot', 450)):
        for part, n, w in (('pickaxe_head', 3, 9), ('axe_head', 3, 9), ('shovel_head', 1, 5), ('hoe_head', 2, 6), ('sword_blade', 2, 9)):
            working(f'anvil/{m}_{part}', a, [(ingot, n)], f'realcraft:{m}_{part}', 'hammer', 'hammer', w, heat=heat, category='forging')
        working(f'anvil/{m}_plate', a, [(ingot, 1)], f'realcraft:{m}_plate', 'hammer', 'hammer', 4, heat=heat, category='forging')
        mat = 'golden' if m == 'gold' else m
        for piece, n, w in (('helmet', 5, 8), ('chestplate', 8, 12), ('leggings', 7, 10), ('boots', 4, 6)):
            working(f'anvil/{mat}_{piece}', a, [(f'realcraft:{m}_plate', n)], f'{mat}_{piece}', 'hammer', 'join', w, category='forging')
    working('anvil/light_weighted_pressure_plate', a, [('gold_ingot', 2)], 'light_weighted_pressure_plate', 'hammer', 'hammer', 4, heat=450)
    working('anvil/iron_shears_blade', a, [('iron_ingot', 1)], res('realcraft:iron_shears_blade', 2), 'hammer', 'hammer', 5, heat=650)
    working('anvil/shears', a, [('realcraft:iron_shears_blade', 2)], 'shears', 'hammer', 'join', 3)
    hot_items = [
        ('bucket', [('iron_ingot', 3)], 1, 8), ('iron_bars', [('iron_ingot', 3)], 8, 6), ('chain', [('iron_ingot', 1), ('iron_nugget', 2)], 1, 5),
        ('iron_door', [('iron_ingot', 6)], 3, 10), ('iron_trapdoor', [('iron_ingot', 4)], 1, 8), ('minecart', [('iron_ingot', 5)], 1, 10),
        ('cauldron', [('iron_ingot', 7)], 1, 12), ('heavy_weighted_pressure_plate', [('iron_ingot', 2)], 1, 4),
    ]
    for item, ings, count, w in hot_items:
        working(f'anvil/{item}', a, ings, res(item, count), 'hammer', 'hammer', w, heat=650, category='forging')
    for piece, n, w in (('helmet', 5, 8), ('chestplate', 8, 12), ('leggings', 7, 10), ('boots', 4, 6)):
        working(f'anvil/diamond_{piece}', a, [('realcraft:cut_diamond', n)], f'diamond_{piece}', 'hammer', 'join', w, category='forging')
    working('anvil/iron_nuggets', a, [('iron_ingot', 1)], res('iron_nugget', 9), 'chisel', 'cut', 3)
    working('anvil/gold_nuggets', a, [('gold_ingot', 1)], res('gold_nugget', 9), 'chisel', 'cut', 3)
    # forge heating / firing
    f = 'forge'
    for item, result, heat, time in (
            ('sand', 'realcraft:molten_glass', 900, 60), ('red_sand', 'realcraft:molten_glass', 900, 60),
            ('realcraft:unfired_brick', 'brick', 600, 60), ('clay_ball', 'brick', 600, 80),
            ('realcraft:unfired_flower_pot', 'flower_pot', 600, 80), ('realcraft:unfired_vase', 'realcraft:ceramic_vase', 650, 100),
            ('realcraft:unfired_bottle_mold', 'realcraft:bottle_mold', 600, 80), ('realcraft:unfired_pane_mold', 'realcraft:pane_mold', 600, 80),
            ('realcraft:unfired_block_mold', 'realcraft:block_mold', 600, 80), ('clay', 'terracotta', 700, 100),
            ('raw_iron', 'iron_ingot', 1000, 120), ('raw_gold', 'gold_ingot', 900, 100), ('raw_copper', 'copper_ingot', 900, 100),
            ('cobblestone', 'stone', 800, 100), ('stone', 'smooth_stone', 900, 100), ('netherrack', 'nether_brick', 700, 80),
            ('wet_sponge', 'sponge', 300, 60), ('#minecraft:logs_that_burn', 'charcoal', 500, 120), ('cactus', 'green_dye', 400, 80),
            ('kelp', 'dried_kelp', 250, 40), ('ancient_debris', 'netherite_scrap', 1300, 160), ('chorus_fruit', 'popped_chorus_fruit', 600, 80)):
        name = item.split(':')[-1].lstrip('#')
        working(f'forge/{name}', f, [(item, 1)], result, None, 'heat', 0, time=time, heat=heat, category='heating')
    # casting molten glass
    c = 'casting_table'
    working('casting/glass_bottle', c, [('realcraft:bottle_mold', 1), ('realcraft:molten_glass', 1)], res('glass_bottle', 3), None, 'cast', 0, time=50, heat=700)
    working('casting/glass_pane', c, [('realcraft:pane_mold', 1), ('realcraft:molten_glass', 1)], res('glass_pane', 6), None, 'cast', 0, time=50, heat=700)
    working('casting/glass', c, [('realcraft:block_mold', 1), ('realcraft:molten_glass', 1)], res('glass', 1), None, 'cast', 0, time=50, heat=700)
    working('casting/tinted_glass', c, [('realcraft:block_mold', 1), ('realcraft:molten_glass', 1), ('amethyst_shard', 2)], res('tinted_glass', 1), None, 'cast', 0, time=70, heat=700)
    for col in COLORS:
        working(f'casting/{col}_stained_glass', c, [('realcraft:block_mold', 1), ('realcraft:molten_glass', 1), (f'{col}_dye', 1)], res(f'{col}_stained_glass', 1), None, 'cast', 0, time=60, heat=700)
        working(f'casting/{col}_stained_glass_pane', c, [('realcraft:pane_mold', 1), ('realcraft:molten_glass', 1), (f'{col}_dye', 1)], res(f'{col}_stained_glass_pane', 6), None, 'cast', 0, time=60, heat=700)


def pottery():
    p = 'pottery_wheel'
    for name, n, w in (('unfired_brick', 1, 2), ('unfired_flower_pot', 3, 6), ('unfired_vase', 4, 8),
                       ('unfired_bottle_mold', 2, 5), ('unfired_pane_mold', 3, 5), ('unfired_block_mold', 4, 6)):
        working(f'pottery/{name}', p, [('clay_ball', n)], f'realcraft:{name}', None, 'shape', w)
    working('pottery/clay', p, [('clay_ball', 4)], 'clay', None, 'shape', 3)


def kitchen():
    m = 'millstone'
    working('mill/flour', m, [('wheat', 1)], 'realcraft:flour', None, 'mill', 3)
    working('mill/sugar', m, [('sugar_cane', 1)], res('sugar', 2), None, 'mill', 3)
    working('mill/paper_pulp', m, [('sugar_cane', 3)], res('realcraft:paper_pulp', 3), None, 'mill', 5)
    working('mill/bone_meal', m, [('bone', 1)], res('bone_meal', 4), None, 'mill', 4)
    working('mill/gravel_flint', m, [('gravel', 1)], 'flint', None, 'mill', 4)
    k = 'kitchen_table'
    working('kitchen/dough', k, [('realcraft:flour', 3), ('water_bucket', 1)], res('realcraft:dough', 3), None, 'knead', 6)
    working('kitchen/flat_dough', k, [('realcraft:dough', 1)], 'realcraft:flat_dough', 'pin', 'roll', 3)
    working('kitchen/cookie_dough', k, [('realcraft:dough', 2), ('cocoa_beans', 1)], 'realcraft:cookie_dough', None, 'knead', 4)
    working('kitchen/raw_cookies', k, [('realcraft:cookie_dough', 1)], 'realcraft:raw_cookies', 'knife', 'cut', 4)
    working('kitchen/cake_batter', k, [('realcraft:flour', 2), ('sugar', 2), ('#c:eggs', 1), ('milk_bucket', 1)], 'realcraft:cake_batter', None, 'mix', 8)
    working('kitchen/pumpkin_slice', k, [('pumpkin', 1)], res('realcraft:pumpkin_slice', 4), 'knife', 'cut', 4)
    working('kitchen/pumpkin_seeds', k, [('realcraft:pumpkin_slice', 1)], res('pumpkin_seeds', 2), 'knife', 'cut', 2)
    working('kitchen/raw_pumpkin_pie', k, [('realcraft:pumpkin_slice', 2), ('sugar', 1), ('#c:eggs', 1), ('realcraft:flat_dough', 1)], 'realcraft:raw_pumpkin_pie', None, 'assemble', 5)
    working('kitchen/melon_slices', k, [('melon', 1)], res('melon_slice', 7), 'knife', 'cut', 4)
    working('kitchen/beef_slices', k, [('beef', 1)], res('beef', 1), 'knife', 'cut', 2)
    s = 'kitchen_stove'
    working('stove/bread', s, [('realcraft:dough', 1)], 'bread', None, 'cook', 0, time=100)
    working('stove/bread_flat', s, [('realcraft:flat_dough', 1)], 'bread', None, 'cook', 0, time=80)
    working('stove/cookies', s, [('realcraft:raw_cookies', 1)], res('cookie', 8), None, 'cook', 0, time=80)
    working('stove/cake', s, [('realcraft:cake_batter', 1)], 'cake', None, 'cook', 0, time=160)
    working('stove/pumpkin_pie', s, [('realcraft:raw_pumpkin_pie', 1)], 'pumpkin_pie', None, 'cook', 0, time=120)
    working('stove/mushroom_stew', s, [('bowl', 1), ('red_mushroom', 1), ('brown_mushroom', 1)], 'mushroom_stew', None, 'cook', 0, time=100)
    working('stove/beetroot_soup', s, [('bowl', 1), ('beetroot', 6)], 'beetroot_soup', None, 'cook', 0, time=100)
    working('stove/rabbit_stew', s, [('bowl', 1), ('cooked_rabbit', 1), ('carrot', 1), ('baked_potato', 1), (['minecraft:red_mushroom', 'minecraft:brown_mushroom'], 1)],
            'rabbit_stew', None, 'cook', 0, time=140)
    working('stove/rabbit_stew_red', s, [('bowl', 1), ('cooked_rabbit', 1), ('carrot', 1), ('baked_potato', 1), ('red_mushroom', 1)],
            'rabbit_stew', None, 'cook', 0, time=140)


def textiles():
    l = 'weaving_loom'
    working('loom/thread_from_wool', l, [('white_wool', 1)], res('realcraft:thread', 4), None, 'spin', 3)
    working('loom/thread_from_string', l, [('string', 2)], res('realcraft:thread', 1), None, 'spin', 2)
    working('loom/cloth', l, [('realcraft:thread', 4)], 'realcraft:cloth', None, 'weave', 6)
    working('loom/string', l, [('realcraft:plant_fiber', 4)], res('string', 1), None, 'spin', 4)
    s = 'sewing_table'
    working('sewing/leather_panel', s, [('leather', 1)], res('realcraft:leather_panel', 2), 'knife', 'cut', 3)
    for piece, n, th, w in (('helmet', 5, 2, 8), ('chestplate', 8, 3, 12), ('leggings', 7, 3, 10), ('boots', 4, 2, 6)):
        working(f'sewing/leather_{piece}', s, [('realcraft:leather_panel', n), ('realcraft:thread', th)], f'leather_{piece}', 'needle', 'sew', w)
    working('sewing/leather_horse_armor', s, [('realcraft:leather_panel', 10), ('realcraft:thread', 4)], 'leather_horse_armor', 'needle', 'sew', 12)
    working('sewing/book', s, [('paper', 3), ('realcraft:leather_panel', 1), ('realcraft:thread', 1)], 'book', 'needle', 'sew', 5)
    working('sewing/white_bed_cloth', s, [('realcraft:cloth', 3), ('#minecraft:planks', 3)], 'white_bed', 'needle', 'sew', 6)


def casting():
    """Smelter melting recipes, casting-table recipes and stone casting molds."""
    def melt(name, inp, metal, amount, time):
        i = {'tag': inp[1:]} if inp.startswith('#') else {'item': inp if ':' in inp else 'minecraft:' + inp}
        write(f'realcraft/recipe/melting/{name}.json', {'type': 'realcraft:melting', 'input': i, 'metal': metal, 'amount': amount, 'time': time})
        STATS['melting'] = STATS.get('melting', 0) + 1

    def cast(name, mold, metal, amount, result, count=1, hot=True):
        write(f'realcraft/recipe/metal_casting/{name}.json', {'type': 'realcraft:casting', 'mold': {'item': mold}, 'metal': metal, 'amount': amount,
                                                       'result': res(result, count), 'time': 20 + amount // 10, 'hot': hot})
        STATS['casting'] = STATS.get('casting', 0) + 1

    for metal, ingot, nugget, block, raw, raw_block, ore in (
            ('iron', 'iron_ingot', 'iron_nugget', 'iron_block', 'raw_iron', 'raw_iron_block', '#c:ores/iron'),
            ('gold', 'gold_ingot', 'gold_nugget', 'gold_block', 'raw_gold', 'raw_gold_block', '#c:ores/gold'),
            ('copper', 'copper_ingot', None, 'copper_block', 'raw_copper', 'raw_copper_block', '#c:ores/copper')):
        melt(f'{metal}_ingot', ingot, metal, 100, 50)
        melt(f'{metal}_block', block, metal, 900, 220)
        melt(f'{metal}_raw', raw, metal, 130, 70)
        melt(f'{metal}_raw_block', raw_block, metal, 1170, 260)
        melt(f'{metal}_ore', ore, metal, 200, 100)
        if nugget:
            melt(f'{metal}_nugget', nugget, metal, 11, 10)
        cast(f'{metal}_ingot', 'realcraft:ingot_mold', metal, 100, ingot)
        cast(f'{metal}_block', 'realcraft:block_mold', metal, 900, block)
        if nugget:
            cast(f'{metal}_nugget', 'realcraft:nugget_mold', metal, 11, nugget, 1, False)
    for metal, mat, part in (('iron', 'iron', 'iron'), ('gold', 'golden', 'gold')):
        melt(f'{metal}_plate', f'realcraft:{part}_plate', metal, 100, 50)
        cast(f'{metal}_plate', 'realcraft:plate_mold', metal, 100, f'realcraft:{part}_plate')
        for p, amount in (('pickaxe_head', 300), ('axe_head', 300), ('shovel_head', 100), ('hoe_head', 200), ('sword_blade', 200)):
            melt(f'{metal}_{p}', f'realcraft:{part}_{p}', metal, amount, 80)
            cast(f'{metal}_{p}', f'realcraft:{p}_mold', metal, amount, f'realcraft:{part}_{p}')
        # recycling worn tools and armour
        for t, amount in (('pickaxe', 300), ('axe', 300), ('shovel', 100), ('hoe', 200), ('sword', 200),
                          ('helmet', 500), ('chestplate', 800), ('leggings', 700), ('boots', 400)):
            melt(f'recycle_{mat}_{t}', f'{mat}_{t}', metal, amount, 100)
    for item, amount in (('bucket', 300), ('iron_door', 200), ('minecart', 500), ('cauldron', 700), ('anvil', 3100), ('iron_bars', 37),
                         ('chain', 111), ('shears', 200), ('iron_trapdoor', 400), ('heavy_weighted_pressure_plate', 200)):
        melt(f'recycle_{item}', item, 'iron', amount, 120)
    melt('netherite_ingot', 'netherite_ingot', 'netherite', 100, 80)
    melt('netherite_block', 'netherite_block', 'netherite', 900, 300)
    cast('netherite_ingot', 'realcraft:ingot_mold', 'netherite', 100, 'netherite_ingot')
    cast('netherite_block', 'realcraft:block_mold', 'netherite', 900, 'netherite_block')
    for item, amount in (('#c:sands', 100), ('glass', 100), ('glass_pane', 37), ('glass_bottle', 33), ('realcraft:molten_glass', 100)):
        melt('glass_' + item.split(':')[-1].lstrip('#'), item, 'glass', amount, 60)
    cast('glass_bottle', 'realcraft:bottle_mold', 'glass', 100, 'glass_bottle', 3, False)
    cast('glass_pane', 'realcraft:pane_mold', 'glass', 100, 'glass_pane', 6, False)
    cast('glass_block', 'realcraft:block_mold', 'glass', 100, 'glass', 1, False)
    for k in ('ingot', 'nugget', 'plate', 'pickaxe_head', 'axe_head', 'shovel_head', 'hoe_head', 'sword_blade'):
        working(f'stonemason/{k}_mold', 'stonemason_table', [('smooth_stone', 1)], f'realcraft:{k}_mold', 'chisel', 'chisel', 6, category='casting')


# ===================================================================================================== vanilla conversion

SKIP = {'bread', 'cake', 'cookie', 'pumpkin_pie', 'paper', 'mushroom_stew', 'beetroot_soup', 'rabbit_stew', 'suspicious_stew',
        'bucket', 'iron_bars', 'chain', 'iron_door', 'iron_trapdoor', 'minecart', 'cauldron', 'heavy_weighted_pressure_plate',
        'light_weighted_pressure_plate', 'shears', 'leather_horse_armor'}
for _m in ('iron', 'golden', 'diamond', 'stone', 'netherite'):
    for _t in ('pickaxe', 'axe', 'shovel', 'hoe', 'sword'):
        SKIP.add(f'{_m}_{_t}')
for _m in ('iron', 'golden', 'diamond', 'leather', 'chainmail'):
    for _t in ('helmet', 'chestplate', 'leggings', 'boots'):
        SKIP.add(f'{_m}_{_t}')

CARPENTER = {
    'crafting_table': ('hammer', 'join'), 'chest': ('hammer', 'join'), 'barrel': ('hammer', 'join'), 'bookshelf': ('hammer', 'join'),
    'lectern': ('hammer', 'join'), 'chiseled_bookshelf': ('knife', 'carve'), 'composter': ('hammer', 'join'), 'beehive': ('hammer', 'join'),
    'loom': ('hammer', 'join'), 'cartography_table': ('hammer', 'join'), 'fletching_table': ('hammer', 'join'), 'smithing_table': ('hammer', 'join'),
    'ladder': ('drill', 'drill'), 'scaffolding': (None, 'bind'), 'item_frame': ('hammer', 'join'), 'glow_item_frame': (None, 'assemble'),
    'painting': ('brush', 'paint'), 'armor_stand': ('hammer', 'join'), 'bowl': ('knife', 'carve'), 'bow': ('knife', 'carve'),
    'crossbow': ('hammer', 'join'), 'arrow': ('knife', 'carve'), 'spectral_arrow': (None, 'assemble'), 'fishing_rod': (None, 'bind'),
    'carrot_on_a_stick': (None, 'bind'), 'warped_fungus_on_a_stick': (None, 'bind'), 'shield': ('hammer', 'join'), 'torch': (None, 'bind'),
    'soul_torch': (None, 'bind'), 'campfire': ('hammer', 'join'), 'soul_campfire': ('hammer', 'join'), 'jukebox': ('drill', 'drill'),
    'stick': ('saw', 'saw'), 'bamboo_mosaic': ('knife', 'carve'), 'map': (None, 'assemble'), 'writable_book': ('needle', 'sew'),
    'bundle': ('needle', 'sew'), 'chest_minecart': ('hammer', 'join'), 'tripwire_hook': ('pincers', 'assemble'),
    'decorated_pot': None, 'flower_pot': ('hammer', 'join'), 'redstone_torch': (None, 'bind'),
}
SEWING = {'book': ('needle', 'sew'), 'lead': ('needle', 'sew'), 'leather': ('needle', 'sew'), 'saddle': ('needle', 'sew'), 'white_wool': None}
ANVIL = {'iron_block', 'gold_block', 'copper_block', 'iron_nugget', 'gold_nugget', 'iron_ingot', 'gold_ingot', 'copper_ingot',
         'netherite_ingot', 'netherite_block', 'anvil', 'lantern', 'soul_lantern', 'lightning_rod', 'flint_and_steel', 'spyglass',
         'brush', 'mace', 'raw_iron_block', 'raw_gold_block', 'raw_copper_block', 'raw_iron', 'raw_gold', 'raw_copper', 'chainmail'}
MECHANISM = {'compass', 'clock', 'recovery_compass', 'tnt', 'piston', 'sticky_piston', 'observer', 'repeater', 'comparator', 'dispenser',
             'dropper', 'hopper', 'rail', 'powered_rail', 'detector_rail', 'activator_rail', 'redstone_lamp', 'crafter', 'lever',
             'daylight_detector', 'target', 'note_block', 'trapped_chest', 'tnt_minecart', 'hopper_minecart', 'furnace_minecart',
             'redstone_block', 'redstone', 'calibrated_sculk_sensor', 'beacon', 'conduit', 'end_crystal', 'lodestone', 'respawn_anchor'}
KITCHEN = {'golden_carrot', 'golden_apple', 'glistering_melon_slice', 'fermented_spider_eye', 'magma_cream', 'pumpkin_seeds', 'melon',
           'melon_seeds', 'hay_block', 'wheat', 'dried_kelp_block', 'dried_kelp', 'honey_block', 'honey_bottle', 'honeycomb_block',
           'sugar', 'slime_block', 'slime_ball', 'fire_charge', 'packed_mud', 'snow', 'snow_block', 'bone_block', 'mushroom_stew',
           'pumpkin', 'jack_o_lantern', 'carved_pumpkin', 'nether_wart_block', 'cocoa_beans', 'beetroot', 'baked_potato', 'kelp',
           'wind_charge', 'leather'}
MORTAR = {'bone_meal', 'blaze_powder', 'ender_eye', 'gunpowder', 'glowstone_dust', 'sugar', 'wind_charge'}
STONE_WORDS = ('stone', 'brick', 'cobble', 'deepslate', 'blackstone', 'basalt', 'andesite', 'diorite', 'granite', 'tuff', 'quartz',
               'sandstone', 'prismarine', 'purpur', 'end_stone', 'terracotta', 'mud', 'calcite', 'dripstone', 'amethyst', 'magma',
               'glowstone', 'sea_lantern', 'obsidian', 'copper', 'nether', 'concrete', 'furnace', 'smoker', 'grindstone', 'enchanting',
               'clay', 'coal_block', 'diamond_block', 'emerald_block', 'lapis_block', 'lapis_lazuli', 'diamond', 'emerald', 'resin')


def classify(n, cat, ings, total, out_count):
    """Returns (station, tool, action, work) or None for the generic grid fallback."""
    if n in SKIP:
        return None
    if n.endswith('_dye'):
        return ('mortar', 'pestle', 'grind', 3)
    if n in MORTAR and n != 'sugar':
        return ('mortar', 'pestle', 'grind', 3 + total * 0.3)
    if n == 'sugar':
        return ('kitchen_table', None, 'mix', 2)
    is_wood = any(n.startswith(w + '_') or n.startswith('stripped_' + w + '_') for w in WOODS)
    if is_wood or n in ('bamboo_planks', 'bamboo_raft', 'bamboo_chest_raft'):
        if n.endswith('_planks'):
            return ('chopping_stump', 'axe', 'chop', 4)
        if n.endswith(('_slab', '_stairs', '_button', '_pressure_plate')):
            return ('sawmill', 'saw', 'saw', 2 + total * 0.4)
        if n.endswith(('_door', '_trapdoor', '_fence_gate')):
            return ('carpenter_table', 'hammer', 'join', 4 + total * 0.3)
        if n.endswith('_fence'):
            return ('carpenter_table', 'drill', 'drill', 4 + total * 0.3)
        if n.endswith(('_sign', '_hanging_sign')):
            return ('carpenter_table', 'knife', 'carve', 4 + total * 0.3)
        if n.endswith(('_chest_boat', '_chest_raft')):
            return ('carpenter_table', 'hammer', 'join', 4)
        if n.endswith(('_boat', '_raft')):
            return ('carpenter_table', 'knife', 'carve', 8)
        if n.endswith(('_wood', '_hyphae')):
            return ('carpenter_table', 'hammer', 'join', 3)
        if n.endswith('_mosaic'):
            return ('carpenter_table', 'knife', 'carve', 3)
    if n == 'stick':
        return ('chopping_stump', 'axe', 'split', 2)
    if n in ('glass_pane', 'coal', 'ender_chest', 'brewing_stand', 'end_rod') or n.endswith('stained_glass_pane'):
        return ('stonemason_table', 'chisel', 'chisel', 3 + total * 0.3) if n != 'brewing_stand' and n != 'ender_chest' else ('stonemason_table', 'hammer', 'join', 5)
    if n == 'moss_carpet':
        return ('weaving_loom', None, 'weave', 2)
    if n.startswith('wooden_'):
        return ('carpenter_table', 'knife', 'carve', 6)
    col = next((c for c in COLORS if n.startswith(c + '_')), None)
    has_dye = any('_dye' in json.dumps(i) for i in ings)
    if col:
        rest = n[len(col) + 1:]
        if rest == 'stained_glass_pane' and not has_dye:
            return ('stonemason_table', 'chisel', 'chisel', 4)
        if rest in ('wool', 'carpet', 'bed', 'candle') and has_dye:
            return ('sewing_table', 'brush', 'paint', 3)
        if rest == 'carpet':
            return ('weaving_loom', None, 'weave', 3)
        if rest == 'bed':
            return ('sewing_table', 'needle', 'sew', 6)
        if rest == 'banner':
            return ('weaving_loom', None, 'weave', 6)
        if rest in ('stained_glass', 'stained_glass_pane', 'terracotta', 'concrete_powder', 'glazed_terracotta') and has_dye:
            return ('stonemason_table', 'brush', 'paint', 3)
        if rest == 'wool':
            return ('weaving_loom', None, 'weave', 4)
        if rest.endswith('shulker_box'):
            return None
    if n == 'white_wool' or n == 'string':
        return ('weaving_loom', None, 'weave', 4)
    if n == 'candle':
        return ('sewing_table', None, 'bind', 2)
    if n in SEWING and SEWING[n]:
        t, a = SEWING[n]
        return ('sewing_table', t, a, 4 + total * 0.3)
    if n in CARPENTER:
        if CARPENTER[n] is None:
            return None
        t, a = CARPENTER[n]
        return ('carpenter_table', t, a, 3 + total * 0.35)
    if n in ANVIL:
        if out_count >= 9:
            return ('smithing_anvil', 'chisel', 'cut', 3)
        return ('smithing_anvil', 'hammer', 'join', 3 + total * 0.4)
    if cat == 'redstone' or n in MECHANISM or n.endswith('_minecart') or n.endswith('rail'):
        return ('mechanism_table', 'pincers', 'assemble', 3 + total * 0.4)
    if n in KITCHEN or cat == 'food':
        if out_count > total:
            return ('kitchen_table', 'knife', 'cut', 2 + total * 0.3)
        return ('kitchen_table', None, 'mix', 2 + total * 0.3)
    if n == 'clay':
        return ('pottery_wheel', None, 'shape', 3)
    if any(w in n for w in STONE_WORDS) or cat == 'building':
        if total >= 4 and out_count < total:
            return ('stonemason_table', 'hammer', 'join', 2 + total * 0.4)
        return ('stonemason_table', 'chisel', 'chisel', 2 + total * 0.4)
    return None


SLOTS = {'ground_spot': 4, 'chopping_stump': 2, 'carpenter_table': 6, 'sawmill': 1, 'smithing_anvil': 4, 'stonemason_table': 4,
         'kitchen_table': 6, 'weaving_loom': 4, 'sewing_table': 6, 'pottery_wheel': 1, 'mechanism_table': 9, 'mortar': 2}


def norm_item(spec):
    if isinstance(spec, dict):
        return spec
    return spec


def convert_vanilla():
    rdir = os.path.join(VANILLA, 'data/minecraft/recipe')
    converted = skipped = 0
    for fn in sorted(os.listdir(rdir)):
        with open(os.path.join(rdir, fn)) as f:
            r = json.load(f)
        t = r.get('type')
        if t not in ('minecraft:crafting_shaped', 'minecraft:crafting_shapeless'):
            continue
        result = r['result']
        rid = result['id']
        n = rid.split(':')[1]
        out_count = result.get('count', 1)
        counts = OrderedDict()
        specs = {}
        if t == 'minecraft:crafting_shaped':
            for row in r['pattern']:
                for ch in row:
                    if ch == ' ':
                        continue
                    key = json.dumps(r['key'][ch], sort_keys=True)
                    specs[key] = r['key'][ch]
                    counts[key] = counts.get(key, 0) + 1
        else:
            for i in r['ingredients']:
                key = json.dumps(i, sort_keys=True)
                specs[key] = i
                counts[key] = counts.get(key, 0) + 1
        total = sum(counts.values())
        cl = classify(n, r.get('category', 'misc'), list(specs.values()), total, out_count)
        if cl is None:
            skipped += 1
            continue
        station, tool, action, work = cl
        if len(counts) > SLOTS.get(station, 6):
            skipped += 1
            continue
        if station == 'sawmill' and len(counts) > 1:
            station = 'carpenter_table'
        if station in ('pottery_wheel', 'mortar') and len(counts) > SLOTS[station]:
            skipped += 1
            continue
        ingredients = [(specs[k], c) for k, c in counts.items()]
        working(f'converted/{fn[:-5]}', station, ingredients, {'id': rid, 'count': out_count, **({'components': result['components']} if 'components' in result else {})},
                tool, action, round(work, 1), category='vanilla')
        converted += 1
    return converted, skipped


# ===================================================================================================== crafting (grid) recipes for mod blocks & tools

def station_crafting():
    sc = lambda n, p, k, c=1: shaped(n, p, k, n, c)
    sc('chopping_stump', ['L'], {'L': '#minecraft:logs'})
    sc('carpenter_table', ['PPP', 'S S', 'S S'], {'P': '#minecraft:planks', 'S': 'stick'})
    sc('sawmill', ['III', 'PPP', 'L L'], {'I': 'iron_ingot', 'P': '#minecraft:planks', 'L': '#minecraft:logs'})
    sc('forge', ['C C', 'CKC', 'CCC'], {'C': '#c:cobblestones', 'K': '#minecraft:coals'})
    sc('smithing_anvil', ['III', ' I ', 'LLL'], {'I': 'iron_ingot', 'L': '#minecraft:logs'})
    sc('quench_tub', ['P P', 'I I', 'PPP'], {'P': '#minecraft:planks', 'I': 'iron_nugget'})
    sc('stonemason_table', ['CCC', 'P P', 'P P'], {'C': '#c:cobblestones', 'P': '#minecraft:planks'})
    sc('kitchen_table', ['WWW', 'P P', 'P P'], {'W': '#minecraft:wooden_slabs', 'P': '#minecraft:planks'})
    sc('kitchen_stove', ['III', 'CFC', 'CCC'], {'I': 'iron_ingot', 'C': '#c:cobblestones', 'F': 'furnace'})
    sc('millstone', [' S ', 'CCC', 'CCC'], {'S': 'stick', 'C': '#c:cobblestones'})
    sc('weaving_loom', ['PPP', 'TTT', 'P P'], {'P': '#minecraft:planks', 'T': 'string'})
    sc('sewing_table', ['WWW', 'P P', 'P P'], {'W': '#minecraft:wool', 'P': '#minecraft:planks'})
    sc('pottery_wheel', ['CSC', 'PPP'], {'C': 'clay_ball', 'S': 'stick', 'P': '#minecraft:planks'})
    sc('alchemy_table', ['GBG', 'PPP', 'P P'], {'G': 'glass_bottle', 'B': 'brewing_stand', 'P': '#minecraft:planks'})
    sc('mechanism_table', ['RRR', 'III', 'P P'], {'R': 'redstone', 'I': 'iron_ingot', 'P': '#minecraft:planks'})
    sc('assembly_workbench', ['PPP', 'PCP', 'L L'], {'P': '#minecraft:planks', 'C': 'realcraft:cordage', 'L': '#minecraft:logs'})
    sc('mortar', ['S S', ' S '], {'S': '#c:cobblestones'})
    sc('casting_table', ['AAA', 'C C', 'CCC'], {'A': '#minecraft:sand', 'C': '#c:cobblestones'})
    sc('smelter', ['BBB', 'BFB', 'BBB'], {'B': 'bricks', 'F': 'furnace'})
    sc('faucet', ['BIB'], {'B': 'brick', 'I': 'iron_ingot'})
    sc('trip_hammer', ['PPP', 'I I', 'LRL'], {'P': '#minecraft:planks', 'I': 'iron_ingot', 'L': '#minecraft:logs', 'R': 'redstone'})
    # tools
    sc('iron_hammer', ['III', ' S ', ' S '], {'I': 'iron_ingot', 'S': 'stick'})
    sc('diamond_hammer', ['DDD', ' S ', ' S '], {'D': 'realcraft:cut_diamond', 'S': 'stick'})
    sc('iron_saw', ['  S', ' IS', 'II '], {'I': 'iron_ingot', 'S': 'stick'})
    sc('diamond_saw', ['  S', ' DS', 'DD '], {'D': 'realcraft:cut_diamond', 'S': 'stick'})
    sc('iron_chisel', ['I', 'S'], {'I': 'iron_ingot', 'S': 'stick'})
    sc('diamond_chisel', ['D', 'S'], {'D': 'realcraft:cut_diamond', 'S': 'stick'})
    sc('iron_knife', [' I', 'S '], {'I': 'iron_ingot', 'S': 'stick'})
    sc('diamond_knife', [' D', 'S '], {'D': 'realcraft:cut_diamond', 'S': 'stick'})
    sc('iron_plane', ['SIS', 'PPP'], {'S': 'stick', 'I': 'iron_ingot', 'P': '#minecraft:planks'})
    sc('diamond_plane', ['SDS', 'PPP'], {'S': 'stick', 'D': 'realcraft:cut_diamond', 'P': '#minecraft:planks'})
    sc('iron_drill', ['P  ', ' S ', '  I'], {'P': '#minecraft:planks', 'S': 'stick', 'I': 'iron_ingot'})
    sc('diamond_drill', ['P  ', ' S ', '  D'], {'P': '#minecraft:planks', 'S': 'stick', 'D': 'realcraft:cut_diamond'})
    sc('iron_needle', ['N', 'N'], {'N': 'iron_nugget'})
    sc('rolling_pin', ['SPS'], {'S': 'stick', 'P': '#minecraft:planks'})
    sc('stone_pestle', ['C', 'S'], {'C': '#c:cobblestones', 'S': 'stick'})
    sc('paint_brush', ['W', 'N', 'S'], {'W': '#minecraft:wool', 'N': 'iron_nugget', 'S': 'stick'})
    sc('smithing_tongs', ['I I', ' I ', 'S S'], {'I': 'iron_ingot', 'S': 'stick'})
    sc('iron_pincers', ['N N', ' I ', 'S S'], {'N': 'iron_nugget', 'I': 'iron_ingot', 'S': 'stick'})
    sc('stone_hammer', ['CCC', ' S ', ' S '], {'C': '#c:cobblestones', 'S': 'stick'})
    shapeless('craftsmans_book', ['minecraft:book', 'minecraft:flint'], 'realcraft:craftsmans_book')


# ===================================================================================================== tags, loot

def tags(item_ids):
    t = lambda name, values, kind='item': write(f'realcraft/tags/{kind}/{name}.json', {'replace': False, 'values': values})
    R = lambda *n: [f'realcraft:{x}' for x in n]
    t('tools/hammers', R('stone_hammer', 'iron_hammer', 'diamond_hammer'))
    t('tools/saws', R('iron_saw', 'diamond_saw'))
    t('tools/chisels', R('flint_chisel', 'iron_chisel', 'diamond_chisel'))
    t('tools/knives', R('flint_knife', 'iron_knife', 'diamond_knife'))
    t('tools/planes', R('iron_plane', 'diamond_plane'))
    t('tools/drills', R('bow_drill', 'iron_drill', 'diamond_drill'))
    t('tools/needles', R('bone_needle', 'iron_needle'))
    t('tools/pincers', R('iron_pincers'))
    t('tools/tongs', R('smithing_tongs'))
    t('tools/pestles', R('stone_pestle'))
    t('tools/rolling_pins', R('rolling_pin'))
    t('tools/paint_brushes', R('paint_brush'))
    t('tools/knapping', ['minecraft:flint', 'minecraft:cobblestone', 'minecraft:cobbled_deepslate', 'minecraft:stone', 'realcraft:stone_hammer'])
    t('ground_workable', ['minecraft:flint', 'realcraft:flint_blade', 'minecraft:stick', 'realcraft:plant_fiber', 'realcraft:cordage',
                          'minecraft:string', 'minecraft:bone', 'minecraft:coal', 'minecraft:charcoal', 'minecraft:feather'])
    heat = ['minecraft:iron_ingot', 'minecraft:gold_ingot', 'minecraft:copper_ingot', 'minecraft:iron_nugget', 'minecraft:gold_nugget',
            'minecraft:netherite_ingot', 'realcraft:iron_plate', 'realcraft:gold_plate', 'realcraft:iron_shears_blade']
    heat += [f'realcraft:{m}_{p}' for m in ('iron', 'gold') for p in ('pickaxe_head', 'axe_head', 'shovel_head', 'hoe_head', 'sword_blade')]
    t('heatable', heat)
    write('minecraft/tags/item/axes.json', {'replace': False, 'values': ['realcraft:flint_hatchet']})
    write('c/tags/item/tools/shears.json', {'replace': False, 'values': ['minecraft:shears']})
    write('minecraft/tags/item/enchantable/durability.json', {'replace': False, 'values': [x for x in item_ids if x in TOOL_IDS]})
    stone = ['forge', 'smithing_anvil', 'stonemason_table', 'kitchen_stove', 'millstone', 'mortar', 'casting_table', 'trip_hammer', 'ceramic_vase',
             'smelter', 'faucet']
    wood = ['chopping_stump', 'carpenter_table', 'sawmill', 'quench_tub', 'kitchen_table', 'weaving_loom', 'sewing_table', 'pottery_wheel',
            'alchemy_table', 'assembly_workbench', 'mechanism_table']
    write('minecraft/tags/block/mineable/pickaxe.json', {'replace': False, 'values': [f'realcraft:{x}' for x in stone]})
    write('minecraft/tags/block/mineable/axe.json', {'replace': False, 'values': [f'realcraft:{x}' for x in wood]})


TOOL_IDS = []


def loot(block_ids):
    for b in block_ids:
        write(f'realcraft/loot_table/blocks/{b}.json', {
            'type': 'minecraft:block',
            'pools': [{'rolls': 1, 'bonus_rolls': 0, 'entries': [{'type': 'minecraft:item', 'name': f'realcraft:{b}'}],
                       'conditions': [{'condition': 'minecraft:survives_explosion'}]}]})
    for grass, chance in (('short_grass', 0.3), ('tall_grass', 0.5), ('fern', 0.25)):
        write(f'realcraft/loot_modifiers/plant_fiber_{grass}.json', {
            'type': 'realcraft:add_item', 'item': 'realcraft:plant_fiber', 'count': 1,
            'conditions': [{'condition': 'neoforge:loot_table_id', 'loot_table_id': f'minecraft:blocks/{grass}'},
                           {'condition': 'minecraft:random_chance', 'chance': chance}]})
    write('neoforge/loot_modifiers/global_loot_modifiers.json', {
        'replace': False, 'entries': [f'realcraft:plant_fiber_{g}' for g in ('short_grass', 'tall_grass', 'fern')]})


def generate(data_root, vanilla_root, item_ids, block_ids, tool_ids):
    global D, VANILLA
    D = data_root
    VANILLA = vanilla_root
    TOOL_IDS.extend(tool_ids)
    primitive()
    wood()
    stone()
    forging()
    pottery()
    kitchen()
    textiles()
    casting()
    conv, skip = convert_vanilla()
    station_crafting()
    tags(item_ids)
    loot(block_ids)
    empty_structure(os.path.join(D, 'realcraft/structure/empty.nbt'), (7, 6, 7))
    return conv, skip, dict(STATS)


def empty_structure(path, size=(5, 5, 5)):
    """Writes a minimal gzipped NBT structure (all air) used as the GameTest template."""
    import gzip
    import struct

    def s(name):
        b = name.encode('utf-8')
        return struct.pack('>H', len(b)) + b

    out = bytearray()
    out += b'\x0a' + s('')
    out += b'\x03' + s('DataVersion') + struct.pack('>i', 3955)
    out += b'\x09' + s('size') + b'\x03' + struct.pack('>i', 3) + b''.join(struct.pack('>i', v) for v in size)
    out += b'\x09' + s('palette') + b'\x0a' + struct.pack('>i', 1) + b'\x08' + s('Name') + s('minecraft:air') + b'\x00'
    out += b'\x09' + s('blocks') + b'\x0a' + struct.pack('>i', 0)
    out += b'\x09' + s('entities') + b'\x0a' + struct.pack('>i', 0)
    out += b'\x00'
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with gzip.open(path, 'wb') as f:
        f.write(bytes(out))
