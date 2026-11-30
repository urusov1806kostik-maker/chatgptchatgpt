"""Block/item models (Blockbench-compatible JSON), blockstates, sounds.json and particle definitions."""
import json
import os

A = None  # assets/realcraft root
MC = 'minecraft:block/'


def write(path, obj):
    full = os.path.join(A, path)
    os.makedirs(os.path.dirname(full), exist_ok=True)
    with open(full, 'w', encoding='utf-8') as f:
        json.dump(obj, f, indent=2, ensure_ascii=False)


def box(frm, to, tex, faces=None, light=None, rot=None, name=None):
    """A cuboid with Blockbench-style auto UVs. tex: '#key' for all faces, or dict per face."""
    x1, y1, z1 = frm
    x2, y2, z2 = to
    def cu(v):
        return max(0.0, min(16.0, v))
    uvs = {
        'north': [cu(16 - x2), cu(16 - y2), cu(16 - x1), cu(16 - y1)],
        'south': [cu(x1), cu(16 - y2), cu(x2), cu(16 - y1)],
        'east': [cu(16 - z2), cu(16 - y2), cu(16 - z1), cu(16 - y1)],
        'west': [cu(z1), cu(16 - y2), cu(z2), cu(16 - y1)],
        'up': [cu(x1), cu(z1), cu(x2), cu(z2)],
        'down': [cu(x1), cu(16 - z2), cu(x2), cu(16 - z1)],
    }
    fs = {}
    for f in (faces or ['north', 'south', 'east', 'west', 'up', 'down']):
        t = tex.get(f, tex.get('side', tex.get('all'))) if isinstance(tex, dict) else tex
        if t is None:
            continue
        uv = uvs[f]
        if uv[0] == uv[2]:
            if uv[2] < 16: uv[2] += 1
            else: uv[0] -= 1
        if uv[1] == uv[3]:
            if uv[3] < 16: uv[3] += 1
            else: uv[1] -= 1
        fs[f] = {'uv': uv, 'texture': t}
        if f == 'down' and y1 == 0:
            fs[f]['cullface'] = 'down'
    e = {'from': list(frm), 'to': list(to), 'faces': fs}
    if name:
        e['name'] = name
    if rot:
        e['rotation'] = rot
    if light:
        e['neoforge_data'] = {'block_light': light, 'sky_light': light}
    return e


def model(textures, elements, parent='minecraft:block/block', render='minecraft:cutout', extra=None):
    m = {'parent': parent, 'render_type': render, 'textures': textures, 'elements': elements}
    if extra:
        m.update(extra)
    return m


def legs(tex, h=12, inset=1, w=2):
    a, b = inset, 16 - inset - w
    return [box([x, 0, z], [x + w, h, z + w], tex, name='leg') for x in (a, b) for z in (a, b)]


# ------------------------------------------------------------------------------------------------------------ stations

def stations():
    m = {}
    m['chopping_stump'] = model({'particle': MC + 'oak_log', 'bark': MC + 'oak_log', 'top': MC + 'oak_log_top', 'inner': MC + 'stripped_oak_log'}, [
        box([1, 0, 1], [15, 12, 15], {'side': '#bark', 'up': '#top', 'down': '#top'}, name='stump'),
        box([0, 0, 4], [1, 3, 8], '#bark', name='root'), box([15, 0, 9], [16, 2, 12], '#bark', name='root'),
        box([5, 0, 0], [8, 2, 1], '#bark', name='root'), box([9, 0, 15], [12, 3, 16], '#bark', name='root'),
        box([11, 12, 3], [12, 13.5, 5], '#inner', name='chip'),
    ])
    m['carpenter_table'] = model({'particle': MC + 'oak_planks', 'top': 'realcraft:block/carpenter_top', 'leg': MC + 'oak_log', 'iron': MC + 'iron_block', 'dark': MC + 'dark_oak_planks'}, [
        box([0, 12, 0], [16, 14, 16], '#top', name='top'),
        *legs('#leg', 12),
        box([2, 3, 2], [14, 4, 14], '#dark', name='shelf'),
        box([11, 9, 0], [15, 12, 2], '#iron', name='vise'), box([12.5, 10, -1.5], [13.5, 11, 0], '#iron', name='vise_screw'),
        box([1, 14, 14.5], [15, 17, 15.5], '#dark', name='tool_rack'),
        box([3, 14.5, 13.5], [4, 16.5, 14.5], '#iron', name='hook'), box([12, 14.5, 13.5], [13, 16.5, 14.5], '#iron', name='hook'),
    ])
    m['sawmill'] = model({'particle': MC + 'spruce_planks', 'top': 'realcraft:block/sawmill_top', 'leg': MC + 'spruce_log', 'iron': MC + 'iron_block', 'stone': MC + 'smooth_stone'}, [
        box([0, 12, 0], [7.25, 14, 16], '#top', name='top_l'), box([8.75, 12, 0], [16, 14, 16], '#top', name='top_r'),
        *legs('#leg', 12),
        box([5, 4, 3], [11, 9, 13], '#stone', name='motor_housing'),
        box([7, 9, 7], [9, 12, 9], '#iron', name='axle'),
        box([2, 3, 2], [14, 4, 14], '#top', name='shelf'),
    ])
    m['sawmill_blade'] = model({'particle': 'realcraft:block/saw_blade', 'blade': 'realcraft:block/saw_blade'}, [
        box([7.75, 0, 0], [8.25, 16, 16], {'east': '#blade', 'west': '#blade'}, faces=['east', 'west'], name='blade')])
    forge_els = lambda coal, light: [
        box([0, 0, 0], [16, 9, 16], {'side': '#bricks', 'up': '#bricks', 'down': '#bricks'}, name='base'),
        box([0, 9, 0], [16, 11, 2], '#bricks', name='rim'), box([0, 9, 14], [16, 11, 16], '#bricks', name='rim'),
        box([0, 9, 2], [2, 11, 14], '#bricks', name='rim'), box([14, 9, 2], [16, 11, 14], '#bricks', name='rim'),
        box([2, 9, 2], [14, 10, 14], coal, faces=['up'], light=light, name='coals'),
        box([3, 11, 12], [13, 16, 16], '#bricks', name='hood'),
        box([5.5, 16, 13], [10.5, 22, 16], '#iron', name='chimney'),
        box([-1.5, 3, 5], [0, 7, 11], '#leather', name='bellows'), box([-3, 4.5, 7], [-1.5, 5.5, 9], '#plank', name='bellows_handle'),
        box([4, 2, -0.5], [12, 6, 0], {'north': '#coal_front'}, faces=['north'], light=light, name='ash_door'),
    ]
    forge_tex = {'particle': MC + 'stone_bricks', 'bricks': 'realcraft:block/forge_bricks', 'iron': MC + 'anvil', 'leather': MC + 'brown_wool', 'plank': MC + 'oak_planks'}
    m['forge'] = model(dict(forge_tex, coal='realcraft:block/forge_coals', coal_front='realcraft:block/forge_coals'), forge_els('#coal', None))
    m['forge_lit'] = model(dict(forge_tex, coal='realcraft:block/forge_coals_lit', coal_front='realcraft:block/forge_coals_lit'), forge_els('#coal', 15))
    m['smithing_anvil'] = model({'particle': MC + 'anvil', 'body': MC + 'anvil', 'top': MC + 'anvil_top', 'log': MC + 'oak_log', 'log_top': MC + 'oak_log_top'}, [
        box([2, 0, 2], [14, 6, 14], {'side': '#log', 'up': '#log_top', 'down': '#log_top'}, name='stump'),
        box([4, 6, 4], [12, 8, 12], '#body', name='foot'),
        box([5, 8, 6], [11, 11, 10], '#body', name='waist'),
        box([1, 11, 4], [15, 16, 12], {'side': '#body', 'up': '#top', 'down': '#body'}, name='face'),
        box([-1.5, 13, 6], [1, 16, 10], '#body', name='horn'),
        box([15, 14, 5], [16.5, 16, 11], '#body', name='heel'),
    ])
    m['quench_tub'] = model({'particle': MC + 'spruce_planks', 'plank': MC + 'spruce_planks', 'iron': MC + 'iron_block', 'inner': MC + 'stripped_spruce_log'}, [
        box([1, 0, 1], [15, 1, 15], '#plank', name='bottom'),
        box([1, 1, 1], [15, 12, 2], '#plank', name='wall'), box([1, 1, 14], [15, 12, 15], '#plank', name='wall'),
        box([1, 1, 2], [2, 12, 14], '#plank', name='wall'), box([14, 1, 2], [15, 12, 14], '#plank', name='wall'),
        box([0.5, 2, 0.5], [15.5, 3, 15.5], '#iron', faces=['north', 'south', 'east', 'west'], name='hoop'),
        box([0.5, 9, 0.5], [15.5, 10, 15.5], '#iron', faces=['north', 'south', 'east', 'west'], name='hoop'),
    ], render='minecraft:cutout')
    m['stonemason_table'] = model({'particle': MC + 'stone_bricks', 'base': MC + 'stone_bricks', 'top': 'realcraft:block/stonemason_top', 'top_side': MC + 'smooth_stone_slab_side', 'log': MC + 'spruce_log'}, [
        box([1, 0, 1], [15, 11, 15], '#base', name='base'),
        box([0, 11, 0], [16, 14, 16], {'side': '#top_side', 'up': '#top', 'down': '#top'}, name='slab'),
        box([12, 14, 1], [15, 15, 4], '#base', name='offcut'),
    ])
    m['kitchen_table'] = model({'particle': MC + 'birch_planks', 'top': MC + 'birch_planks', 'leg': MC + 'birch_log', 'board': 'realcraft:block/kitchen_board', 'bowl': MC + 'spruce_planks'}, [
        box([0, 12, 0], [16, 14, 16], '#top', name='top'),
        *legs('#leg', 12),
        box([2, 14, 2], [14, 14.5, 12], '#board', name='cutting_board'),
        box([12, 14, 12.5], [15, 16, 15.5], '#bowl', name='bowl'),
        box([2, 3, 2], [14, 4, 14], '#top', name='shelf'),
    ])
    stove_els = lambda front: [
        box([0, 0, 0], [16, 14, 16], {'side': '#bricks', 'north': front, 'up': '#bricks', 'down': '#bricks'}, name='body'),
        box([0, 14, 0], [16, 15, 16], {'side': '#plate', 'up': '#plate_top'}, name='hotplate'),
        box([11, 15, 12], [14, 25, 15], '#plate', name='flue'),
    ]
    stove_tex = {'particle': MC + 'bricks', 'bricks': MC + 'bricks', 'plate': MC + 'anvil', 'plate_top': MC + 'smoker_top'}
    m['kitchen_stove'] = model(dict(stove_tex, front=MC + 'smoker_front'), stove_els('#front'))
    m['kitchen_stove_lit'] = model(dict(stove_tex, front=MC + 'smoker_front_on'), stove_els('#front'))
    m['millstone'] = model({'particle': MC + 'stone_bricks', 'base': MC + 'stone_bricks', 'top': MC + 'smooth_stone', 'trough': MC + 'spruce_planks'}, [
        box([1, 0, 1], [15, 8, 15], {'side': '#base', 'up': '#top', 'down': '#base'}, name='base'),
        box([0, 6, 0], [16, 8, 2], '#trough', name='trough'), box([0, 6, 14], [16, 8, 16], '#trough', name='trough'),
        box([7, 2, -1.5], [9, 6, 0], '#trough', name='spout'),
    ])
    m['millstone_runner'] = model({'particle': MC + 'smooth_stone', 'stone': 'realcraft:block/millstone_top', 'side': MC + 'smooth_stone_slab_side', 'stick': MC + 'oak_log'}, [
        box([2, 8, 2], [14, 12, 14], {'side': '#side', 'up': '#stone', 'down': '#stone'}, name='runner'),
        box([7, 12, 7], [9, 13, 9], '#stick', name='eye'),
        box([11.5, 12, 7.5], [12.5, 17, 8.5], '#stick', name='handle'),
    ])
    m['weaving_loom'] = model({'particle': MC + 'oak_planks', 'frame': MC + 'oak_log', 'plank': MC + 'oak_planks', 'warp': 'realcraft:block/loom_warp', 'cloth': MC + 'white_wool'}, [
        box([0, 0, 1], [2, 16, 3], '#frame', name='post'), box([14, 0, 1], [16, 16, 3], '#frame', name='post'),
        box([0, 0, 13], [2, 12, 15], '#frame', name='post'), box([14, 0, 13], [16, 12, 15], '#frame', name='post'),
        box([0, 14, 1], [16, 16, 3], '#plank', name='top_beam'),
        box([0, 10, 3], [2, 12, 13], '#plank', name='side_rail'), box([14, 10, 3], [16, 12, 13], '#plank', name='side_rail'),
        box([2, 6, 0], [14, 8, 3], '#cloth', name='cloth_beam'),
        box([2, 8, 1.5], [14, 14, 2.5], {'north': '#warp', 'south': '#warp'}, faces=['north', 'south'], name='warp'),
        box([2, 10.5, 2.5], [14, 11, 13], '#warp', faces=['up', 'down'], name='warp_back'),
        box([2, 1, 2], [14, 2, 14], '#plank', name='treadle'),
    ])
    m['sewing_table'] = model({'particle': MC + 'dark_oak_planks', 'top': MC + 'dark_oak_planks', 'mat': 'realcraft:block/sewing_top', 'leg': MC + 'dark_oak_log', 'pin': MC + 'red_wool', 'spool': MC + 'white_wool'}, [
        box([0, 12, 0], [16, 14, 16], {'side': '#top', 'up': '#mat', 'down': '#top'}, name='top'),
        *legs('#leg', 12),
        box([12.5, 14, 12.5], [14.5, 15.5, 14.5], '#pin', name='pin_cushion'),
        box([1.5, 14, 12.5], [3, 16, 14], '#spool', name='spool'),
        box([2, 3, 2], [14, 4, 14], '#top', name='shelf'),
    ])
    m['pottery_wheel'] = model({'particle': MC + 'oak_planks', 'plank': MC + 'oak_planks', 'log': MC + 'oak_log', 'iron': MC + 'iron_block'}, [
        box([0, 0, 0], [16, 2, 16], '#plank', name='kick_wheel'),
        box([1, 2, 1], [15, 6, 15], '#plank', name='frame'),
        box([7, 6, 7], [9, 8, 9], '#iron', name='shaft'),
        box([0, 2, 12], [16, 3, 16], '#log', name='seat'),
    ])
    m['pottery_wheel_head'] = model({'particle': MC + 'terracotta', 'head': 'realcraft:block/pottery_head', 'side': MC + 'smooth_stone_slab_side'}, [
        box([2, 8, 2], [14, 10, 14], {'side': '#side', 'up': '#head', 'down': '#head'}, name='wheel_head'),
        box([3, 10, 3], [13, 10.1, 13], '#head', faces=['up'], name='slip'),
    ])
    m['alchemy_table'] = model({'particle': MC + 'dark_oak_planks', 'top': 'realcraft:block/alchemy_top', 'leg': MC + 'dark_oak_log', 'base': MC + 'brewing_stand_base', 'iron': MC + 'iron_block', 'shelf': MC + 'bookshelf', 'copper': MC + 'cut_copper'}, [
        box([0, 12, 0], [16, 14, 16], '#top', name='top'),
        *legs('#leg', 12),
        box([5, 9, 0], [11, 12, 6], '#copper', name='burner'),
        box([1, 14, 14], [15, 18, 16], '#shelf', name='back_shelf'),
        box([6, 14, 5], [10, 14.5, 9], {'all': '#base'}, name='trivet'),
        box([2, 3, 2], [14, 4, 14], '#top', name='shelf'),
    ])
    m['mechanism_table'] = model({'particle': MC + 'smooth_stone', 'top': 'realcraft:block/mechanism_top', 'side': MC + 'smooth_stone_slab_side', 'leg': MC + 'iron_block', 'red': MC + 'redstone_block'}, [
        box([0, 12, 0], [16, 14, 16], {'side': '#side', 'up': '#top', 'down': '#side'}, name='top'),
        *legs('#leg', 12, 1, 2),
        box([1, 14, 13.5], [4, 15.5, 15.5], '#red', name='redstone_box'),
        box([2, 5, 2], [14, 6, 14], '#side', name='shelf'),
    ])
    m['assembly_workbench'] = model({'particle': MC + 'oak_planks', 'top': 'realcraft:block/assembly_top', 'side': MC + 'oak_planks', 'leg': MC + 'oak_log', 'iron': MC + 'iron_block', 'front': MC + 'crafting_table_front'}, [
        box([0, 12, 0], [16, 14, 16], {'side': '#side', 'up': '#top', 'down': '#side'}, name='top'),
        *legs('#leg', 12, 0, 3),
        box([3, 5, 1], [13, 11, 15], {'side': '#side', 'north': '#front', 'south': '#front'}, name='cabinet'),
        box([13, 9, -1], [16, 12, 1], '#iron', name='vise'),
    ])
    m['mortar'] = model({'particle': MC + 'stone', 'stone': MC + 'stone', 'smooth': MC + 'smooth_stone'}, [
        box([4, 0, 4], [12, 1, 12], '#smooth', name='bottom'),
        box([4, 1, 4], [12, 5, 5], '#stone', name='wall'), box([4, 1, 11], [12, 5, 12], '#stone', name='wall'),
        box([4, 1, 5], [5, 5, 11], '#stone', name='wall'), box([11, 1, 5], [12, 5, 11], '#stone', name='wall'),
    ])
    m['casting_table'] = model({'particle': MC + 'smooth_stone', 'base': MC + 'stone_bricks', 'top': 'realcraft:block/casting_top', 'side': MC + 'smooth_stone_slab_side', 'sand': MC + 'sand'}, [
        box([1, 0, 1], [15, 10, 15], '#base', name='base'),
        box([0, 10, 0], [16, 12, 16], {'side': '#side', 'up': '#top', 'down': '#top'}, name='slab'),
        box([2, 12, 3], [14, 12.2, 13], '#sand', faces=['up'], name='sand_bed'),
    ])
    m['ground_spot'] = {'textures': {'particle': MC + 'coarse_dirt'}, 'elements': []}
    m['trip_hammer'] = model({'particle': MC + 'oak_log', 'log': MC + 'oak_log', 'iron': MC + 'iron_block', 'red': MC + 'redstone_block', 'plank': MC + 'oak_planks'}, [
        box([1, 2, 6], [3, 16, 10], '#log', name='post'), box([13, 2, 6], [15, 16, 10], '#log', name='post'),
        box([1, 14, 6], [15, 16, 10], '#plank', name='beam'),
        box([6, 11, 5], [10, 15, 11], '#iron', name='cam'),
        box([7, 15, 7], [9, 16, 9], '#red', name='trigger'),
    ])
    m['ceramic_vase'] = model({'particle': 'realcraft:block/ceramic_vase', 'c': 'realcraft:block/ceramic_vase', 't': MC + 'terracotta'}, [
        box([5, 0, 5], [11, 1, 11], '#t', name='foot'),
        box([4, 1, 4], [12, 9, 12], {'side': '#c', 'up': '#t', 'down': '#t'}, name='body'),
        box([6, 9, 6], [10, 12, 10], {'side': '#c', 'up': '#t', 'down': '#t'}, name='neck'),
        box([5, 12, 5], [11, 14, 11], {'side': '#t', 'up': '#t', 'down': '#t'}, name='lip'),
    ])
    sm = lambda front: [
        box([0, 0, 0], [16, 3, 16], '#side', name='floor'),
        box([0, 3, 0], [16, 16, 3], {'side': '#side', 'north': front, 'up': '#top'}, name='front_wall'),
        box([0, 3, 13], [16, 16, 16], {'side': '#side', 'up': '#top'}, name='back_wall'),
        box([0, 3, 3], [3, 16, 13], {'side': '#side', 'up': '#top'}, name='left_wall'),
        box([13, 3, 3], [16, 16, 13], {'side': '#side', 'up': '#top'}, name='right_wall'),
        box([3, 2.9, 3], [13, 3, 13], '#inner', faces=['up'], name='hearth'),
    ]
    st = {'particle': 'realcraft:block/smelter_side', 'side': 'realcraft:block/smelter_side', 'top': 'realcraft:block/smelter_top', 'inner': MC + 'magma'}
    m['smelter'] = model(dict(st, front='realcraft:block/smelter_front'), sm('#front'))
    m['smelter_lit'] = model(dict(st, front='realcraft:block/smelter_front_lit'), sm('#front'))
    m['faucet'] = model({'particle': 'realcraft:block/faucet', 'b': 'realcraft:block/faucet', 'i': MC + 'iron_block', 'r': MC + 'red_terracotta'}, [
        box([5, 6, 9], [11, 7.5, 16], '#b', name='trough'),
        box([5, 7.5, 9], [6, 10, 16], '#b', name='side'), box([10, 7.5, 9], [11, 10, 16], '#b', name='side'),
        box([6.5, 10, 12], [9.5, 10.5, 13], '#i', name='valve_stem'), box([5.5, 10.5, 12], [10.5, 11.5, 13], '#r', name='valve_handle'),
        box([6, 5, 9], [10, 6, 10.5], '#b', name='lip'),
    ])
    return m


STATION_IDS = ['chopping_stump', 'carpenter_table', 'sawmill', 'forge', 'smithing_anvil', 'quench_tub', 'stonemason_table',
               'kitchen_table', 'kitchen_stove', 'millstone', 'weaving_loom', 'sewing_table', 'pottery_wheel', 'alchemy_table',
               'mechanism_table', 'assembly_workbench', 'mortar', 'casting_table']
LIT_MODELS = {'forge', 'kitchen_stove'}
ROT = {'north': 0, 'east': 90, 'south': 180, 'west': 270}


def blockstates():
    for sid in STATION_IDS + ['ground_spot']:
        variants = {}
        for f, r in ROT.items():
            for lit in ('false', 'true'):
                name = f'realcraft:block/{sid}' + ('_lit' if lit == 'true' and sid in LIT_MODELS else '')
                v = {'model': name}
                if r:
                    v['y'] = r
                variants[f'facing={f},lit={lit}'] = v
        write(f'blockstates/{sid}.json', {'variants': variants})
    variants = {}
    for f, r in ROT.items():
        for p in ('false', 'true'):
            v = {'model': 'realcraft:block/trip_hammer'}
            if r:
                v['y'] = r
            variants[f'facing={f},powered={p}'] = v
    write('blockstates/trip_hammer.json', {'variants': variants})
    variants = {}
    for f, r in ROT.items():
        for lit in ('false', 'true'):
            v = {'model': 'realcraft:block/smelter' + ('_lit' if lit == 'true' else '')}
            if r:
                v['y'] = r
            variants[f'facing={f},lit={lit}'] = v
    write('blockstates/smelter.json', {'variants': variants})
    variants = {}
    for f, r in ROT.items():
        for p in ('false', 'true'):
            v = {'model': 'realcraft:block/faucet'}
            if r:
                v['y'] = r
            variants[f'facing={f},powered={p}'] = v
    write('blockstates/faucet.json', {'variants': variants})
    write('blockstates/ceramic_vase.json', {'variants': {'': {'model': 'realcraft:block/ceramic_vase'}}})


HOT_ITEMS = ['iron_plate', 'gold_plate', 'iron_shears_blade', 'molten_glass'] + \
            [f'{m}_{p}' for m in ('iron', 'gold') for p in ('pickaxe_head', 'axe_head', 'shovel_head', 'hoe_head', 'sword_blade')]


def item_models(item_names, tool_names):
    for n in item_names:
        if n.endswith('_hot') or n.startswith('smithing_tongs_loaded'):
            parent = 'minecraft:item/handheld' if n.startswith('smithing_tongs') else 'minecraft:item/generated'
            write(f'models/item/{n}.json', {'parent': parent, 'textures': {'layer0': f'realcraft:item/{n}'}})
            continue
        parent = 'minecraft:item/handheld' if n in tool_names else 'minecraft:item/generated'
        mdl = {'parent': parent, 'textures': {'layer0': f'realcraft:item/{n}'}}
        if n in HOT_ITEMS:
            mdl['overrides'] = [{'predicate': {'realcraft:hot': 1}, 'model': f'realcraft:item/{n}_hot'}]
        if n == 'smithing_tongs':
            mdl['overrides'] = [{'predicate': {'realcraft:loaded': 0.5}, 'model': 'realcraft:item/smithing_tongs_loaded_cold'},
                                {'predicate': {'realcraft:loaded': 1}, 'model': 'realcraft:item/smithing_tongs_loaded_hot'}]
        write(f'models/item/{n}.json', mdl)
    for sid in STATION_IDS + ['trip_hammer', 'ceramic_vase', 'smelter', 'faucet']:
        write(f'models/item/{sid}.json', {'parent': f'realcraft:block/{sid}'})


def vanilla_hot_overrides(out_root):
    """Override vanilla ingot models so hot ingots glow in the inventory."""
    for v in ('iron_ingot', 'gold_ingot', 'copper_ingot'):
        path = os.path.join(out_root, 'minecraft/models/item', f'{v}.json')
        os.makedirs(os.path.dirname(path), exist_ok=True)
        with open(path, 'w') as f:
            json.dump({'parent': 'minecraft:item/generated', 'textures': {'layer0': f'minecraft:item/{v}'},
                       'overrides': [{'predicate': {'realcraft:hot': 1}, 'model': f'realcraft:item/hot/{v}_hot'}]}, f, indent=2)
        write(f'models/item/hot/{v}_hot.json', {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'realcraft:item/hot/{v}_hot'}})


# Each mod sound is a mix of fitting vanilla samples with tuned pitch/volume.
SOUNDS = {
    'chop': [('dig/wood1', 1.0, 0.9), ('dig/wood2', 1.0, 0.85), ('dig/wood3', 1.0, 0.95), ('dig/wood4', 1.0, 0.8), ('mob/zombie/woodbreak', 0.25, 1.4)],
    'saw': [('block/grindstone/grindstone1', 0.6, 1.5), ('block/grindstone/grindstone2', 0.6, 1.6), ('item/brush/brushing_generic1', 1.0, 0.6)],
    'plane': [('item/axe/strip1', 0.8, 1.3), ('item/axe/strip2', 0.8, 1.2), ('item/axe/strip3', 0.8, 1.4)],
    'drill': [('block/grindstone/grindstone3', 0.5, 1.9), ('item/axe/scrape1', 0.7, 1.6)],
    'carve': [('item/axe/strip3', 0.8, 1.5), ('item/axe/strip4', 0.8, 1.6), ('dig/wood2', 0.6, 1.4)],
    'join': [('block/smithing_table/smithing_table1', 0.7, 1.1), ('dig/wood1', 0.8, 1.2), ('block/smithing_table/smithing_table2', 0.7, 1.0)],
    'forge_hit': [('random/anvil_use', 0.45, 1.25), ('random/anvil_land', 0.35, 1.6), ('random/anvil_use', 0.45, 1.4)],
    'chisel': [('dig/stone1', 0.9, 1.5), ('dig/stone2', 0.9, 1.6), ('dig/stone3', 0.9, 1.45), ('ui/stonecutter/cut1', 0.5, 1.2)],
    'crush': [('dig/stone1', 1.0, 0.8), ('dig/stone4', 1.0, 0.75), ('dig/gravel1', 1.0, 0.9)],
    'polish': [('ui/stonecutter/cut2', 0.6, 1.3), ('item/brush/brushing_generic2', 0.8, 1.2)],
    'cut': [('mob/sheep/shear', 0.6, 1.4), ('item/axe/scrape2', 0.5, 1.8)],
    'knead': [('mob/slime/small1', 0.6, 0.8), ('mob/slime/small2', 0.6, 0.9), ('block/honeyblock/slide1', 0.4, 1.2)],
    'roll': [('block/honeyblock/slide2', 0.5, 1.4), ('dig/cloth1', 0.7, 0.8)],
    'mix': [('block/honeyblock/slide3', 0.4, 1.6), ('block/cauldron/dye1', 0.6, 1.3)],
    'grind': [('block/grindstone/grindstone1', 0.5, 1.2), ('dig/gravel2', 0.7, 1.5)],
    'mill': [('block/grindstone/grindstone2', 0.6, 0.7), ('block/grindstone/grindstone3', 0.6, 0.75)],
    'weave': [('ui/loom/select_pattern1', 0.7, 1.0), ('ui/loom/select_pattern2', 0.7, 1.1), ('ui/loom/take_result1', 0.5, 1.0)],
    'sew': [('step/cloth1', 0.8, 1.4), ('step/cloth2', 0.8, 1.5), ('step/cloth3', 0.8, 1.3)],
    'shape': [('block/mud/step1', 0.8, 1.0), ('block/mud/step2', 0.8, 1.1), ('block/mud/break1', 0.5, 1.3)],
    'paint': [('item/brush/brushing_generic1', 0.8, 1.3), ('item/brush/brushing_generic3', 0.8, 1.4)],
    'assemble': [('block/chiseled_bookshelf/insert1', 0.8, 1.2), ('block/chiseled_bookshelf/insert2', 0.8, 1.3), ('random/click', 0.3, 1.6)],
    'bind': [('step/cloth4', 0.8, 1.1), ('dig/cloth2', 0.7, 1.2)],
    'sizzle': [('random/fizz', 0.35, 1.4), ('block/campfire/crackle1', 0.6, 1.2)],
    'bubble': [('block/brewing_stand/brew1', 0.5, 1.2), ('block/bubble_column/bubble1', 0.6, 1.1), ('block/bubble_column/bubble2', 0.6, 1.3)],
    'quench': [('random/fizz', 0.9, 0.8), ('random/fizz', 0.9, 1.0), ('block/fire/extinguish' if False else 'random/fizz', 0.7, 0.7)],
    'bellows': [('mob/ghast/fireball4', 0.25, 0.6), ('block/furnace/fire_crackle1', 0.7, 1.0)],
    'complete': [('random/pop', 0.6, 0.8), ('block/smithing_table/smithing_table3', 0.5, 1.2)],
    'place': [('dig/wood1', 0.4, 1.6), ('step/stone1', 0.5, 1.4)],
    'take': [('random/pop', 0.5, 1.4)],
    'forge_roar': [('fire/fire', 0.7, 0.7), ('block/furnace/fire_crackle2', 0.8, 0.9), ('block/blastfurnace/blastfurnace1', 0.4, 1.0)],
}


def sounds(asset_index):
    known = set()
    if asset_index:
        with open(asset_index) as f:
            for k in json.load(f)['objects']:
                if k.startswith('minecraft/sounds/'):
                    known.add(k[len('minecraft/sounds/'):-4])
    out = {}
    for name, entries in SOUNDS.items():
        lst = []
        for (path, vol, pitch) in entries:
            if known and path not in known:
                raise SystemExit(f'unknown vanilla sound {path}')
            lst.append({'name': f'minecraft:{path}', 'volume': vol, 'pitch': pitch})
        out[f'station.{name}'] = {'subtitle': f'subtitles.realcraft.{name}', 'sounds': lst}
    write('sounds.json', out)


def particles():
    write('particles/spark.json', {'textures': [f'realcraft:spark_{i}' for i in range(4)]})
    write('particles/steam.json', {'textures': [f'realcraft:steam_{i}' for i in range(4)]})
    write('particles/ember.json', {'textures': ['realcraft:ember']})


def generate(assets_root, item_names, tool_names, asset_index):
    global A
    A = os.path.join(assets_root, 'realcraft')
    for name, mdl in stations().items():
        write(f'models/block/{name}.json', mdl)
    blockstates()
    item_models(item_names, tool_names)
    vanilla_hot_overrides(assets_root)
    sounds(asset_index)
    particles()
