"""3D item models (Blockbench-format elements), material textures, casting molds, molten metal and
richer station textures."""
import json
import math
import os
import random
from PIL import Image, ImageDraw

import gen_textures as gt

A = None       # assets/realcraft
V = None       # vanilla root
R = random.Random(1234)


def save(img, rel):
    p = os.path.join(A, 'textures', rel)
    os.makedirs(os.path.dirname(p), exist_ok=True)
    img.save(p)


def write(rel, obj):
    p = os.path.join(A, rel)
    os.makedirs(os.path.dirname(p), exist_ok=True)
    with open(p, 'w') as f:
        json.dump(obj, f, indent=2)


def van(path):
    return Image.open(os.path.join(V, 'assets/minecraft/textures', path)).convert('RGBA')


def clamp(v):
    return max(0, min(255, int(v)))


# ------------------------------------------------------------------------------------------------ material textures

def noise_tex(base, var=14, streak=None, glint=None, seed=0):
    rnd = random.Random(seed)
    img = Image.new('RGBA', (16, 16))
    px = img.load()
    for y in range(16):
        for x in range(16):
            n = rnd.randint(-var, var)
            if streak == 'v':
                n += int(math.sin(x * 1.7 + seed) * var * 0.8)
            elif streak == 'h':
                n += int(math.sin(y * 1.3 + seed) * var * 0.8)
            r, g, b = base
            if glint and (x + y * 3 + seed) % glint == 0:
                n += 45
            px[x, y] = (clamp(r + n), clamp(g + n), clamp(b + n), 255)
    return img


def facets(pal):
    img = Image.new('RGBA', (16, 16))
    px = img.load()
    p = gt.PAL[pal]
    for y in range(16):
        for x in range(16):
            band = ((x // 4) + (y // 4)) % 3
            sh = [2, 3, 4][band]
            if (x % 4 == 0) or (y % 4 == 0):
                sh = 1
            if (x, y) in ((5, 5), (9, 2), (13, 10)):
                sh = 4
            px[x, y] = p[sh] + (255,)
    return img


def weave(base_pal, stripes=False):
    img = Image.new('RGBA', (16, 16))
    px = img.load()
    p = gt.PAL[base_pal]
    for y in range(16):
        for x in range(16):
            sh = 3 if (x + y) % 2 == 0 else 2
            if stripes and y % 3 == 0:
                sh = 4
            px[x, y] = p[sh] + (255,)
    return img


def mold_top(mask_img, base):
    """Stone/terracotta mold top: the shape is pressed in as a dark cavity with a lit lower rim."""
    img = base.copy()
    px = img.load()
    m = mask_img.convert('RGBA').load()
    for y in range(16):
        for x in range(16):
            if m[x, y][3] > 0:
                r, g, b, _ = px[x, y]
                px[x, y] = (int(r * 0.35), int(g * 0.33), int(b * 0.32), 255)
    for y in range(16):
        for x in range(16):
            if m[x, y][3] > 0 and y > 0 and m[x, y - 1][3] == 0:
                r, g, b, _ = px[x, y]
                px[x, y] = (int(r * 0.6), int(g * 0.6), int(b * 0.6), 255)
            if m[x, y][3] == 0 and y > 0 and m[x, y - 1][3] > 0:
                r, g, b, _ = px[x, y]
                px[x, y] = (clamp(r * 1.25), clamp(g * 1.25), clamp(b * 1.25), 255)
    return img


def shape_mask(kind):
    sp = gt.Sprite()
    if kind == 'ingot':
        sp.rect('iron', 3, 6, 12, 10, 2)
    elif kind == 'nugget':
        for (cx, cy) in ((5, 6), (10, 6), (5, 11), (10, 11)):
            sp.ellipse('iron', cx, cy, 1.8, 1.6)
    elif kind == 'plate':
        sp.rect('iron', 3, 3, 12, 12, 2)
    else:
        return gt.part(kind, 'iron')
    return sp.render(outline=False, bevel=False)


def molten_strip(frames=16):
    img = Image.new('RGBA', (16, 16 * frames))
    px = img.load()
    for f in range(frames):
        t = f / frames * 2 * math.pi
        for y in range(16):
            for x in range(16):
                v = (math.sin(x * 0.55 + t) + math.sin(y * 0.7 - t * 1.3) + math.sin((x + y) * 0.35 + t * 0.7)) / 3
                g = 205 + int(v * 45)
                if (x * 3 + y * 5 + f) % 23 == 0:
                    g = 255
                px[x, y + f * 16] = (clamp(g + 10), clamp(g), clamp(g - 12), 255)
    return img


# ------------------------------------------------------------------------------------------------ derived block textures

def soot(img, strength=0.55, top_dark=True):
    out = img.copy()
    px = out.load()
    for y in range(16):
        for x in range(16):
            r, g, b, a = px[x, y]
            k = 1 - strength * ((16 - y) / 16 if top_dark else y / 16) * (0.6 + R.random() * 0.4)
            px[x, y] = (clamp(r * k), clamp(g * k * 0.97), clamp(b * k * 0.95), a)
    return out


def overlay_lines(img, pts, color):
    out = img.copy()
    d = ImageDraw.Draw(out)
    for (a, b) in pts:
        d.line([a, b], fill=color)
    return out


def sprinkle(img, color, n, seed=5):
    out = img.copy()
    px = out.load()
    rnd = random.Random(seed)
    for _ in range(n):
        x, y = rnd.randrange(16), rnd.randrange(16)
        px[x, y] = color
    return out


def station_textures():
    T = {}
    T['carpenter_top'] = sprinkle(overlay_lines(van('block/oak_planks.png'), [((2, 3), (12, 3)), ((12, 3), (12, 9))], (60, 40, 20, 255)),
                                  (222, 190, 130, 255), 14)
    T['kitchen_board'] = overlay_lines(van('block/stripped_oak_log.png'), [((3, 4), (9, 10)), ((6, 3), (13, 8)), ((2, 11), (7, 13))], (120, 88, 50, 255))
    T['stonemason_top'] = sprinkle(overlay_lines(van('block/smooth_stone.png'), [((2, 2), (6, 6)), ((10, 3), (13, 6)), ((4, 11), (9, 12))], (95, 95, 95, 255)),
                                   (210, 210, 210, 255), 18)
    T['forge_bricks'] = soot(van('block/stone_bricks.png'), 0.5)
    T['sawmill_top'] = sprinkle(van('block/spruce_planks.png'), (214, 180, 120, 255), 26, 9)
    T['alchemy_top'] = sprinkle(sprinkle(van('block/dark_oak_planks.png'), (120, 60, 160, 255), 6, 3), (60, 140, 90, 255), 5, 8)
    T['pottery_head'] = overlay_lines(van('block/terracotta.png'), [((2, 8), (14, 8)), ((8, 2), (8, 14)), ((4, 4), (12, 12))], (165, 110, 85, 255))
    T['millstone_top'] = overlay_lines(van('block/smooth_stone.png'), [((8, 8), (1, 3)), ((8, 8), (14, 2)), ((8, 8), (15, 12)), ((8, 8), (3, 15))], (105, 105, 105, 255))
    T['casting_top'] = overlay_lines(van('block/smooth_stone.png'), [((1, 8), (14, 8))], (70, 70, 70, 255))
    bricks = van('block/bricks.png')
    T['smelter_side'] = soot(bricks, 0.45)
    front = soot(bricks, 0.45)
    d = ImageDraw.Draw(front)
    d.rectangle((3, 7, 12, 13), fill=(30, 26, 24, 255))
    for x in (5, 8, 11):
        d.line([(x, 7), (x, 13)], fill=(90, 90, 95, 255))
    T['smelter_front'] = front
    lit = front.copy()
    d2 = ImageDraw.Draw(lit)
    for x in range(4, 12):
        for y in range(8, 13):
            if x not in (5, 8, 11):
                lit.putpixel((x, y), (255, 120 + (x * y) % 90, 20, 255))
    T['smelter_front_lit'] = lit
    T['smelter_top'] = soot(van('block/bricks.png'), 0.6, top_dark=False)
    T['faucet'] = soot(van('block/bricks.png'), 0.3)
    for k, v in T.items():
        save(v, f'block/{k}.png')
    save(molten_strip(), 'block/molten_metal.png')
    with open(os.path.join(A, 'textures/block/molten_metal.png.mcmeta'), 'w') as f:
        json.dump({'animation': {'frametime': 3, 'interpolate': True}}, f)


# ------------------------------------------------------------------------------------------------ 3D item models

def box(frm, to, tex, faces=None):
    x1, y1, z1 = frm
    x2, y2, z2 = to
    cu = lambda v: max(0.0, min(16.0, v))
    uvs = {'north': [cu(16 - x2), cu(16 - y2), cu(16 - x1), cu(16 - y1)], 'south': [cu(x1), cu(16 - y2), cu(x2), cu(16 - y1)],
           'east': [cu(16 - z2), cu(16 - y2), cu(16 - z1), cu(16 - y1)], 'west': [cu(z1), cu(16 - y2), cu(z2), cu(16 - y1)],
           'up': [cu(x1), cu(z1), cu(x2), cu(z2)], 'down': [cu(x1), cu(16 - z2), cu(x2), cu(16 - z1)]}
    fs = {}
    for f in (faces or uvs.keys()):
        t = tex.get(f, tex.get('side')) if isinstance(tex, dict) else tex
        uv = uvs[f]
        if uv[0] == uv[2]:
            if uv[2] < 16: uv[2] += 1
            else: uv[0] -= 1
        if uv[1] == uv[3]:
            if uv[3] < 16: uv[3] += 1
            else: uv[1] -= 1
        fs[f] = {'uv': uv, 'texture': t}
    return {'from': list(frm), 'to': list(to), 'faces': fs}


DISPLAY_OBJECT = {
    'gui': {'rotation': [30, 225, 0], 'translation': [0, 0, 0], 'scale': [0.75, 0.75, 0.75]},
    'ground': {'rotation': [0, 0, 0], 'translation': [0, 3, 0], 'scale': [0.4, 0.4, 0.4]},
    'fixed': {'rotation': [0, 0, 0], 'translation': [0, 0, 0], 'scale': [0.9, 0.9, 0.9]},
    'head': {'rotation': [0, 0, 0], 'translation': [0, 13, 7], 'scale': [1, 1, 1]},
    'thirdperson_righthand': {'rotation': [75, 45, 0], 'translation': [0, 2.5, 0], 'scale': [0.45, 0.45, 0.45]},
    'thirdperson_lefthand': {'rotation': [75, 45, 0], 'translation': [0, 2.5, 0], 'scale': [0.45, 0.45, 0.45]},
    'firstperson_righthand': {'rotation': [0, 45, 0], 'translation': [0, 2, 0], 'scale': [0.5, 0.5, 0.5]},
    'firstperson_lefthand': {'rotation': [0, 225, 0], 'translation': [0, 2, 0], 'scale': [0.5, 0.5, 0.5]},
}
# tools modelled upright (handle along Y, working end on top)
DISPLAY_TOOL = {
    'gui': {'rotation': [20, -40, -40], 'translation': [0, 0, 0], 'scale': [0.85, 0.85, 0.85]},
    'ground': {'rotation': [0, 0, 0], 'translation': [0, 2, 0], 'scale': [0.5, 0.5, 0.5]},
    'fixed': {'rotation': [0, 0, 0], 'translation': [0, 0, 0], 'scale': [1, 1, 1]},
    'thirdperson_righthand': {'rotation': [0, 90, 0], 'translation': [0, 3.5, 1], 'scale': [0.85, 0.85, 0.85]},
    'thirdperson_lefthand': {'rotation': [0, -90, 0], 'translation': [0, 3.5, 1], 'scale': [0.85, 0.85, 0.85]},
    'firstperson_righthand': {'rotation': [0, -80, 20], 'translation': [1.5, 3, 0], 'scale': [0.7, 0.7, 0.7]},
    'firstperson_lefthand': {'rotation': [0, 100, -20], 'translation': [1.5, 3, 0], 'scale': [0.7, 0.7, 0.7]},
}


def model3d(name, textures, elements, display=DISPLAY_OBJECT, overrides=None):
    m = {'parent': 'minecraft:block/block', 'gui_light': 'side', 'textures': textures, 'elements': elements, 'display': display}
    m['textures'].setdefault('particle', next(iter(textures.values())))
    if overrides:
        m['overrides'] = overrides
    write(f'models/item/{name}.json', m)


def hammer(name, head):
    model3d(name, {'h': 'realcraft:item/3d/handle', 'm': f'realcraft:item/3d/{head}'}, [
        box([7.25, 0, 7.25], [8.75, 12, 8.75], '#h'),
        box([7, 0, 7], [9, 1.5, 9], '#m'),
        box([4, 11, 6], [12, 15, 10], '#m'),
        box([3.5, 11.5, 6.5], [4, 14.5, 9.5], '#m'),
        box([12, 11.5, 6.5], [12.5, 14.5, 9.5], '#m'),
    ], DISPLAY_TOOL)


def generate(assets_root, vanilla_root):
    global A, V
    A = os.path.join(assets_root, 'realcraft')
    V = vanilla_root
    mats = {
        'handle': noise_tex((112, 78, 42), 12, 'v', seed=1), 'iron': noise_tex((196, 196, 200), 10, 'h', 7, 2),
        'diamond': noise_tex((70, 220, 200), 12, 'h', 6, 3), 'stone': noise_tex((128, 128, 128), 16, seed=4),
        'gold': noise_tex((240, 196, 50), 10, 'h', 6, 5), 'mold_stone': noise_tex((150, 150, 146), 10, seed=6),
        'clay': noise_tex((158, 164, 180), 8, seed=7), 'terracotta': noise_tex((176, 96, 58), 9, seed=8),
        'dough': noise_tex((232, 206, 156), 7, seed=9), 'sack': weave('rope'), 'thread': weave('cloth', True),
        'cloth': weave('cloth'), 'leather': noise_tex((150, 86, 46), 10, seed=10), 'gem_diamond': facets('diamond'),
        'gem_emerald': facets('emerald'), 'batter': noise_tex((246, 238, 214), 5, seed=11), 'dark_wood': noise_tex((82, 58, 32), 10, 'v', seed=12),
        'iron_hot': noise_tex((240, 222, 170), 12, 'h', 5, 13), 'gold_hot': noise_tex((250, 232, 150), 10, 'h', 5, 14),
        'glass_hot': noise_tex((255, 170, 60), 16, seed=15),
    }
    for k, v in mats.items():
        save(v, f'item/3d/{k}.png')

    # tools
    hammer('stone_hammer', 'stone')
    hammer('iron_hammer', 'iron')
    hammer('diamond_hammer', 'diamond')
    model3d('rolling_pin', {'h': 'realcraft:item/3d/dark_wood', 'w': 'realcraft:item/3d/handle'}, [
        box([7.25, 0, 7.25], [8.75, 3, 8.75], '#h'), box([6, 3, 6], [10, 13, 10], '#w'), box([7.25, 13, 7.25], [8.75, 16, 8.75], '#h')], DISPLAY_TOOL)
    model3d('stone_pestle', {'s': 'realcraft:item/3d/stone'}, [
        box([7, 0, 7], [9, 9, 9], '#s'), box([6, 9, 6], [10, 13, 10], '#s'), box([6.5, 13, 6.5], [9.5, 14, 9.5], '#s')], DISPLAY_TOOL)

    # metal plates (with glowing hot variant)
    for m in ('iron', 'gold'):
        for hot in (False, True):
            name = f'{m}_plate' + ('_hot' if hot else '')
            tex = f'realcraft:item/3d/{m}' + ('_hot' if hot else '')
            ov = None if hot else [{'predicate': {'realcraft:hot': 1}, 'model': f'realcraft:item/{m}_plate_hot'}]
            model3d(name, {'m': tex}, [box([2, 0, 3], [14, 1.5, 13], '#m'), box([3, 1.5, 4], [13, 1.8, 12], '#m')], overrides=ov)

    # gems
    for g, t in (('cut_diamond', 'gem_diamond'), ('cut_emerald', 'gem_emerald')):
        model3d(g, {'g': f'realcraft:item/3d/{t}'}, [
            box([7, 0, 7], [9, 2, 9], '#g'), box([5.5, 2, 5.5], [10.5, 4, 10.5], '#g'), box([4, 4, 4], [12, 7, 12], '#g'),
            box([5.5, 7, 5.5], [10.5, 9, 10.5], '#g')])

    # food & textiles
    model3d('dough', {'d': 'realcraft:item/3d/dough'}, [box([4, 0, 4], [12, 4, 12], '#d'), box([5, 4, 5], [11, 6, 11], '#d'), box([6.5, 6, 6.5], [9.5, 6.6, 9.5], '#d')])
    model3d('flat_dough', {'d': 'realcraft:item/3d/dough'}, [box([2, 0, 3], [14, 1, 13], '#d'), box([3, 1, 4], [13, 1.4, 12], '#d')])
    model3d('flour', {'s': 'realcraft:item/3d/sack', 'r': 'realcraft:item/3d/handle', 'f': 'realcraft:item/3d/batter'}, [
        box([4, 0, 4], [12, 8, 12], '#s'), box([5, 8, 5], [11, 9, 11], '#s'), box([6.5, 9, 6.5], [9.5, 10.5, 9.5], '#r'),
        box([5.5, 10.5, 5.5], [10.5, 11.5, 10.5], '#s'), box([6, 11.5, 6], [10, 11.8, 10], '#f')])
    model3d('cake_batter', {'w': 'realcraft:item/3d/dark_wood', 'b': 'realcraft:item/3d/batter'}, [
        box([3, 0, 3], [13, 1, 13], '#w'), box([2, 1, 2], [14, 5, 3], '#w'), box([2, 1, 13], [14, 5, 14], '#w'),
        box([2, 1, 3], [3, 5, 13], '#w'), box([13, 1, 3], [14, 5, 13], '#w'), box([3, 1, 3], [13, 4.2, 13], '#b')])
    model3d('thread', {'w': 'realcraft:item/3d/handle', 't': 'realcraft:item/3d/thread'}, [
        box([5, 0, 5], [11, 1, 11], '#w'), box([6, 1, 6], [10, 8, 10], '#t'), box([5, 8, 5], [11, 9, 11], '#w')])
    model3d('cloth', {'c': 'realcraft:item/3d/cloth'}, [box([2, 0, 3], [14, 2, 13], '#c'), box([3, 2, 4], [13, 3.5, 12], '#c'), box([4, 3.5, 5], [12, 4.5, 11], '#c')])
    model3d('leather_panel', {'l': 'realcraft:item/3d/leather'}, [box([2, 0, 2], [14, 0.8, 14], '#l')])

    # unfired / fired clay shapes
    for name, tex in (('unfired_flower_pot', 'clay'), ('unfired_vase', 'clay')):
        if 'pot' in name:
            els = [box([5, 0, 5], [11, 6, 11], '#c'), box([4, 5, 4], [12, 7, 12], '#c')]
        else:
            els = [box([5, 0, 5], [11, 1, 11], '#c'), box([4, 1, 4], [12, 8, 12], '#c'), box([6, 8, 6], [10, 11, 10], '#c'), box([5, 11, 5], [11, 13, 11], '#c')]
        model3d(name, {'c': f'realcraft:item/3d/{tex}'}, els)

    # casting molds: a block of stone with the shape pressed into its top
    stone_base = mats['mold_stone']
    clay_base = mats['terracotta']
    import gen_textures
    molds = {'ingot': shape_mask('ingot'), 'nugget': shape_mask('nugget'), 'plate': shape_mask('plate')}
    for k in ('pickaxe_head', 'axe_head', 'shovel_head', 'hoe_head', 'sword_blade'):
        molds[k] = shape_mask(k)
    for k, mask in molds.items():
        save(mold_top(mask, stone_base), f'item/3d/mold_{k}.png')
        model3d(f'{k}_mold', {'s': 'realcraft:item/3d/mold_stone', 't': f'realcraft:item/3d/mold_{k}'},
                [box([1, 0, 1], [15, 4, 15], {'side': '#s', 'up': '#t', 'down': '#s'})])
    # fired clay molds (bottle / pane / block) and their unfired versions
    bottle = gen_textures.Sprite()
    bottle.rect('iron', 7, 3, 8, 5, 2)
    bottle.rect('iron', 5, 6, 10, 12, 2)
    clay_shapes = {'bottle': bottle.render(outline=False, bevel=False), 'pane': shape_mask('plate'), 'block': shape_mask('plate')}
    for k, mask in clay_shapes.items():
        save(mold_top(mask, clay_base), f'item/3d/mold_{k}_fired.png')
        save(mold_top(mask, mats['clay']), f'item/3d/mold_{k}_unfired.png')
        model3d(f'{k}_mold', {'s': 'realcraft:item/3d/terracotta', 't': f'realcraft:item/3d/mold_{k}_fired'},
                [box([1, 0, 1], [15, 4, 15], {'side': '#s', 'up': '#t', 'down': '#s'})])
        model3d(f'unfired_{k}_mold', {'s': 'realcraft:item/3d/clay', 't': f'realcraft:item/3d/mold_{k}_unfired'},
                [box([1, 0, 1], [15, 4, 15], {'side': '#s', 'up': '#t', 'down': '#s'})])
    # molten glass blob
    for hot in ('', '_hot'):
        model3d('molten_glass' + hot, {'g': 'realcraft:item/3d/glass_hot'}, [box([4, 0, 4], [12, 3, 12], '#g'), box([5.5, 3, 5.5], [10.5, 5, 10.5], '#g')],
                overrides=None if hot else [{'predicate': {'realcraft:hot': 1}, 'model': 'realcraft:item/molten_glass_hot'}])
    station_textures()
    return set(['stone_hammer', 'iron_hammer', 'diamond_hammer', 'rolling_pin', 'stone_pestle', 'iron_plate', 'iron_plate_hot', 'gold_plate',
                'gold_plate_hot', 'cut_diamond', 'cut_emerald', 'dough', 'flat_dough', 'flour', 'cake_batter', 'thread', 'cloth', 'leather_panel',
                'unfired_flower_pot', 'unfired_vase', 'molten_glass', 'molten_glass_hot'] +
               [f'{k}_mold' for k in molds] + [f'{k}_mold' for k in clay_shapes] + [f'unfired_{k}_mold' for k in clay_shapes])


def mold_icons(out_items):
    """2D icons for molds are not needed (3D models), but keep textures for particles."""
    return out_items
