"""RealCraft — Advanced Crafting Expansion resources: textures, models, blockstates, recipes, tags, loot and lang."""
import json
import os
import random

from PIL import Image, ImageDraw, ImageEnhance

import gen_textures as gt
import gen_assets as ga
import gen_data as gd
import gen_3d as g3

A = None   # assets/realcraft
D = None   # data
V = None   # vanilla root
MC = 'minecraft:block/'

ALLOY_PAL = {
    'bronze': [(0x4a, 0x2a, 0x10), (0x8c, 0x58, 0x24), (0xc0, 0x84, 0x3c), (0xdc, 0xa8, 0x5c), (0xf4, 0xd4, 0x90)],
    'brass': [(0x50, 0x3c, 0x08), (0x9c, 0x7c, 0x20), (0xd4, 0xb2, 0x40), (0xec, 0xd2, 0x6c), (0xff, 0xf0, 0xb0)],
    'steel': [(0x22, 0x26, 0x2c), (0x4e, 0x56, 0x60), (0x86, 0x90, 0x9c), (0xb4, 0xbe, 0xc8), (0xe4, 0xec, 0xf4)],
    'hardened_steel': [(0x14, 0x18, 0x22), (0x34, 0x3c, 0x4c), (0x5c, 0x68, 0x7c), (0x86, 0x94, 0xaa), (0xbc, 0xc8, 0xdc)],
    'reinforced_copper': [(0x4c, 0x1e, 0x10), (0x94, 0x44, 0x26), (0xcc, 0x6a, 0x42), (0xe8, 0x92, 0x6a), (0xfc, 0xc4, 0xa0)],
}
GLOW = {'bronze': (255, 150, 60), 'brass': (255, 210, 90), 'steel': (255, 235, 190), 'hardened_steel': (255, 220, 170), 'reinforced_copper': (255, 120, 70)}
for k, v in ALLOY_PAL.items():
    gt.PAL[k] = v
gt.PAL['white'] = [(0x8a, 0x8a, 0x8a), (0xc8, 0xc8, 0xc8), (0xe4, 0xe4, 0xe4), (0xf2, 0xf2, 0xf2), (0xff, 0xff, 0xff)]
gt.PAL['blue'] = [(0x10, 0x24, 0x50), (0x1c, 0x3c, 0x80), (0x2c, 0x58, 0xb0), (0x50, 0x80, 0xd8), (0x9c, 0xc0, 0xf0)]

STATIONS_V2 = ['drying_rack', 'painter_table', 'jeweler_table', 'wood_vise', 'smith_vise']
STORAGE = ['tool_rack', 'shelf', 'sword_stand', 'tool_stand', 'parts_crate', 'produce_basket', 'wood_rack', 'ingot_rack', 'clothes_hook']
KINETIC = ['shaft', 'wooden_gear', 'iron_gear', 'brass_gear', 'pulley', 'hand_crank', 'water_wheel', 'windmill']
MACHINES = ['mechanical_saw', 'crusher', 'press', 'auto_hammer', 'drill_press', 'mixer']
COLORS = gd.COLORS
GEMS = {'diamond': 'realcraft:cut_diamond', 'emerald': 'realcraft:cut_emerald', 'amethyst': 'minecraft:amethyst_shard',
        'quartz': 'minecraft:quartz', 'lapis': 'minecraft:lapis_lazuli'}
JEWELRY = ['ring', 'bracelet', 'amulet', 'medallion', 'crown', 'chain', 'brooch']


def save(img, rel):
    p = os.path.join(A, 'textures', rel)
    os.makedirs(os.path.dirname(p), exist_ok=True)
    img.save(p)


def write(rel, obj, root=None):
    p = os.path.join(root or A, rel)
    os.makedirs(os.path.dirname(p), exist_ok=True)
    with open(p, 'w', encoding='utf-8') as f:
        json.dump(obj, f, indent=2, ensure_ascii=False)


def van(path):
    return Image.open(os.path.join(V, 'assets/minecraft/textures', path)).convert('RGBA')


def tint_img(img, rgb, k=1.0):
    out = img.copy()
    px = out.load()
    for y in range(out.height):
        for x in range(out.width):
            r, g, b, a = px[x, y]
            l = (r * 0.3 + g * 0.59 + b * 0.11) / 255
            f = 0.35 + l * 0.9 * k
            px[x, y] = (min(255, int(rgb[0] * f)), min(255, int(rgb[1] * f)), min(255, int(rgb[2] * f)), a)
    return out


def gray(img, bright=1.25):
    g = ImageEnhance.Color(img).enhance(0.0)
    return ImageEnhance.Brightness(g).enhance(bright)


def hot_variant(img, glow):
    out = img.copy().convert('RGBA')
    px = out.load()
    for y in range(out.height):
        for x in range(out.width):
            r, g, b, a = px[x, y]
            if a == 0:
                continue
            l = (r * 0.3 + g * 0.59 + b * 0.11) / 255
            # bright, nearly white-hot base with a hint of the alloy's own hue; tinted by temperature in game
            px[x, y] = (min(255, int(205 + l * 50)), min(255, int(170 + l * 70 + (glow[1] - 180) * 0.15)), min(255, int(90 + l * 140 + (glow[2] - 120) * 0.2)), a)
    return out


# ============================================================================================ item sprites

def ingot(pal):
    sp = gt.Sprite()
    for y in range(5, 12):
        for x in range(2, 15):
            if (y - 5) * 0.8 > (x - 2) and False:
                continue
            if x < 2 + (11 - y) * 0.4 or x > 14 - (y - 5) * 0.3:
                continue
            sp.set(x, y, pal, 4 if y == 5 else 3 if y < 8 else 2)
    return sp.render()


def fittings(pal):
    sp = gt.Sprite()
    for (x0, y0) in ((2, 2), (9, 2), (2, 9), (9, 9)):
        sp.rect(pal, x0, y0, x0 + 4, y0 + 1, 3)
        sp.rect(pal, x0, y0, x0 + 1, y0 + 4, 2)
        sp.set(x0 + 2, y0 + 2, 'iron', 4)
    return sp.render()


def kit():
    sp = gt.Sprite()
    sp.rect('wood', 2, 6, 13, 13, lambda x, y: 3 if y == 6 else 2)
    sp.rect('darkwood', 6, 3, 9, 5, 2)
    sp.rect('iron', 4, 8, 6, 11, 3)
    sp.rect('red', 9, 8, 11, 11, 3)
    return sp.render()


def engraver():
    sp = gt.Sprite()
    gt.handle(sp, 7, 'darkwood', 1.3)
    sp.shape('steel', lambda u, v: 7 <= u <= 15.5 and abs(v) <= (0.55 if u < 13.5 else 0.55 - (u - 13.5) * 0.25), lambda u, v: 3.4 - v)
    return sp.render()


def ladle(filled):
    sp = gt.Sprite()
    gt.handle(sp, 9, 'iron', 0.7)
    sp.ellipse('iron', 11.3, 4.7, 3.8, 3.4, lambda dx, dy: 3 - dy)
    img = sp.render()
    if filled:
        d = ImageDraw.Draw(img)
        d.ellipse((9, 3, 13, 6), fill=(255, 255, 255, 255))
    return img


def liquid_layer(box):
    img = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    ImageDraw.Draw(img).rectangle(box, fill=(255, 255, 255, 255))
    return img


def jug():
    sp = gt.Sprite()
    prof = {2: 1.5, 3: 2, 4: 2.5, 5: 3.5, 6: 4.5, 7: 5, 8: 5, 9: 5, 10: 4.6, 11: 4, 12: 3.4, 13: 3}
    for y, w in prof.items():
        for x in range(16):
            if abs(x + 0.5 - 7.5) <= w:
                sp.set(x, y, 'terracotta', 3 if x < 7 else 2)
    for y in range(5, 10):
        sp.set(13, y, 'terracotta', 2)
    sp.set(12, 5, 'terracotta', 2)
    sp.set(12, 9, 'terracotta', 2)
    return sp.render()


def pot():
    sp = gt.Sprite()
    sp.ellipse('wood', 8, 10, 6.5, 4, lambda dx, dy: 2.6 - dy)
    return sp.render()


def paper(pal, lines):
    sp = gt.Sprite()
    sp.rect(pal, 2, 2, 13, 13, lambda x, y: 3 if (x + y) % 7 else 4)
    img = sp.render()
    if lines:
        d = ImageDraw.Draw(img)
        for y in (5, 8, 11):
            d.line([(4, y), (11, y)], fill=(230, 240, 255, 255))
        d.line([(5, 4), (5, 11)], fill=(230, 240, 255, 255))
    return img


def belt():
    sp = gt.Sprite()
    for y in range(16):
        for x in range(16):
            r = ((x + 0.5 - 8) / 6.5) ** 2 + ((y + 0.5 - 8) / 5) ** 2
            if 0.62 <= r <= 1.0:
                sp.set(x, y, 'leather', 3 if y < 8 else 2)
    sp.rect('gold', 6, 11, 9, 13, 3)
    sp.rect('iron', 2, 6, 3, 9, 3)
    return sp.render()


def pouch():
    sp = gt.Sprite()
    sp.ellipse('leather', 8, 9.5, 5.5, 5, lambda dx, dy: 3 - dy)
    sp.rect('leather', 6, 3, 9, 5, 2)
    sp.rect('rope', 5, 5, 10, 5, 3)
    return sp.render()


def stick_gray():
    sp = gt.Sprite()
    gt.handle(sp, 14, 'white', 1.0)
    return sp.render()


def strip():
    sp = gt.Sprite()
    sp.shape('white', lambda u, v: 1 <= u <= 15 and abs(v - 0.6 * __import__('math').sin(u * 0.8)) <= 0.8, lambda u, v: 3 - v)
    return sp.render()


def coil(pal):
    sp = gt.Sprite()
    import math
    for y in range(16):
        for x in range(16):
            r = math.hypot(x + 0.5 - 8, y + 0.5 - 8)
            if 2.5 <= r <= 6 and int(r * 1.6) % 2 == 0:
                sp.set(x, y, pal, 3 if x < 8 else 2)
    return sp.render(outline=False)


def rod(pal):
    sp = gt.Sprite()
    sp.shape(pal, lambda u, v: 1 <= u <= 15 and abs(v) <= 0.9, lambda u, v: 3.4 - v)
    return sp.render()


def timber():
    sp = gt.Sprite()
    for k in range(3):
        sp.shape('darkwood', lambda u, v, k=k: 1 <= u <= 14.5 and abs(v - (k - 1) * 2.2) <= 1.0, lambda u, v: 3 - v * 0.2)
    return sp.render()


def herbs():
    sp = gt.Sprite()
    import math
    for k, off in enumerate([-2.5, 0, 2.5]):
        for y in range(3, 14):
            x = int(8 + off + math.sin(y * 0.5 + k) * 1.2)
            sp.set(x, y, 'fiber', 2 if y > 6 else 1)
    sp.rect('rope', 6, 10, 9, 11, 3)
    for (x, y) in [(5, 3), (8, 2), (11, 4)]:
        sp.set(x, y, 'pumpkin', 3)
    return sp.render(outline=False)


def jerky():
    sp = gt.Sprite()
    sp.shape('leather', lambda u, v: 2 <= u <= 14 and abs(v) <= 1.6 + 0.4 * __import__('math').sin(u), lambda u, v: 3 - v * 0.5)
    return sp.render()


def dried_apple():
    sp = gt.Sprite()
    sp.ellipse('pumpkin', 8, 8, 5, 5, lambda dx, dy: 3 - dy)
    sp.ellipse('dough', 8, 8, 3, 3, lambda dx, dy: 3)
    sp.set(8, 8, 'darkwood', 1)
    return sp.render()


def jewelry(kind):
    """layer0: gold metal; layer1 (returned second): white gem area tinted by the gem colour."""
    sp = gt.Sprite()
    gem = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    d = ImageDraw.Draw(gem)
    import math
    if kind == 'ring':
        for y in range(16):
            for x in range(16):
                r = math.hypot(x + 0.5 - 8, (y + 0.5 - 9) * 1.3)
                if 3.2 <= r <= 5.2:
                    sp.set(x, y, 'gold', 3 if y < 9 else 2)
        d.rectangle((7, 2, 9, 4), fill=(255, 255, 255, 255))
    elif kind == 'bracelet':
        for y in range(16):
            for x in range(16):
                r = math.hypot((x + 0.5 - 8) * 0.8, (y + 0.5 - 8) * 1.4)
                if 4 <= r <= 5.6:
                    sp.set(x, y, 'gold', 3 if y < 8 else 2)
        d.rectangle((7, 3, 9, 5), fill=(255, 255, 255, 255))
        d.rectangle((7, 11, 9, 13), fill=(255, 255, 255, 255))
    elif kind in ('amulet', 'medallion', 'chain'):
        for t in range(40):
            a = math.pi * t / 39
            x, y = 8 + 6 * math.cos(a), 2 + 6 * math.sin(a)
            sp.set(int(x), int(y), 'gold', 3 if t % 2 else 2)
        if kind != 'chain':
            rr = 3.4 if kind == 'medallion' else 2.4
            sp.ellipse('gold', 8, 11.5, rr, rr, lambda dx, dy: 3 - dy)
            d.ellipse((7, 10, 9, 12) if kind == 'amulet' else (6, 9, 10, 13), fill=(255, 255, 255, 255))
    elif kind == 'crown':
        sp.rect('gold', 2, 9, 13, 12, lambda x, y: 3 if y < 11 else 2)
        for x0 in (2, 6, 10, 13):
            sp.rect('gold', x0 - 1 if x0 > 2 else x0, 5, x0 if x0 > 2 else x0 + 1, 8, 3)
        d.rectangle((7, 10, 8, 11), fill=(255, 255, 255, 255))
        d.rectangle((3, 10, 3, 10), fill=(255, 255, 255, 255))
        d.rectangle((12, 10, 12, 10), fill=(255, 255, 255, 255))
    elif kind == 'brooch':
        sp.ellipse('gold', 8, 8, 5, 4, lambda dx, dy: 3 - dy)
        d.ellipse((6, 6, 10, 10), fill=(255, 255, 255, 255))
    return sp.render(), gem


def textures():
    items = {}
    for a, pal in ALLOY_PAL.items():
        items[f'{a}_ingot'] = ingot(a)
    for m in ('bronze', 'steel', 'hardened_steel'):
        for p in ('pickaxe_head', 'axe_head', 'shovel_head', 'hoe_head', 'sword_blade'):
            items[f'{m}_{p}'] = gt.part(p, m)
    hot = {}
    for n, img in list(items.items()):
        mat = max((x for x in ALLOY_PAL if n.startswith(x + '_')), key=len)
        hot[n + '_hot'] = hot_variant(img, GLOW[mat])
    items.update(hot)
    items['bronze_fittings'] = fittings('bronze')
    items['steel_fittings'] = fittings('steel')
    items['maintenance_kit'] = kit()
    items['steel_saw'] = gt.saw('steel')
    items['steel_chisel'] = gt.chisel('steel')
    items['steel_knife'] = gt.knife('steel')
    items['engraver'] = engraver()
    items['ladle'] = ladle(False)
    items['ladle_liquid'] = liquid_layer((9, 3, 13, 6))
    items['clay_jug'] = jug()
    items['clay_jug_liquid'] = liquid_layer((5, 3, 10, 4))
    items['unfired_jug'] = tint_img(jug(), (0x9e, 0xa4, 0xb5))
    items['unfired_crucible'] = gt.clay_shape('pot', 'clay')
    items['paint_pot'] = pot()
    items['paint_pot_paint'] = liquid_layer((4, 7, 11, 8))
    items['blank_blueprint'] = paper('blue', False)
    items['blueprint'] = paper('blue', True)
    items['craftsmans_belt'] = belt()
    items['leather_pouch'] = pouch()
    items['tool_handle'] = stick_gray()
    items['leather_strip'] = strip()
    items['gold_wire'] = coil('gold')
    items['iron_rod'] = rod('iron')
    items['drive_belt'] = coil('leather')
    items['seasoned_timber'] = timber()
    items['dried_herbs'] = herbs()
    items['jerky'] = jerky()
    items['dried_apple'] = dried_apple()
    for k in JEWELRY:
        a, b = jewelry(k)
        items[k] = a
        items[k + '_gem'] = b
    for n, img in items.items():
        save(img, f'item/{n}.png')
    # blocks
    iron = van('block/iron_block.png')
    for a, pal in ALLOY_PAL.items():
        save(tint_img(iron, pal[3], 1.0), f'block/{a}_block.png')
    save(gray(van('block/oak_planks.png'), 1.45), 'block/painted_planks.png')
    save(gray(van('block/oak_door_bottom.png'), 1.45), 'block/painted_door_bottom.png')
    save(gray(van('block/oak_door_top.png'), 1.45), 'block/painted_door_top.png')
    save(g3.sprinkle(g3.sprinkle(van('block/birch_planks.png'), (200, 40, 40, 255), 6, 2), (40, 90, 200, 255), 6, 4), 'block/painter_top.png')
    vel = Image.new('RGBA', (16, 16))
    rnd = random.Random(3)
    for y in range(16):
        for x in range(16):
            n = rnd.randint(-8, 8)
            vel.putpixel((x, y), (40 + n, 30 + n, 90 + n, 255))
    save(vel, 'block/jeweler_top.png')
    belt_tex = Image.new('RGBA', (16, 16))
    for y in range(16):
        for x in range(16):
            belt_tex.putpixel((x, y), (48, 48, 52, 255) if (y // 2) % 2 else (64, 64, 70, 255))
    save(belt_tex, 'block/conveyor_belt.png')
    return items


# ============================================================================================ models

def m(name, textures, els, render='minecraft:cutout'):
    write(f'models/block/{name}.json', ga.model(textures, els, render=render))


def tinted(e):
    for f in e['faces'].values():
        f['tintindex'] = 0
    return e


def models():
    box = ga.box
    legs = ga.legs
    m('drying_rack', {'particle': MC + 'spruce_log', 'p': MC + 'spruce_log', 'b': MC + 'stripped_spruce_log', 'r': MC + 'rope' if False else MC + 'spruce_planks'}, [
        box([0, 0, 6], [2, 16, 10], '#p'), box([14, 0, 6], [16, 16, 10], '#p'), box([0, 0, 4], [3, 1, 12], '#p'), box([13, 0, 4], [16, 1, 12], '#p'),
        box([2, 13, 7], [14, 14.5, 9], '#b')])
    m('painter_table', {'particle': MC + 'birch_planks', 't': 'realcraft:block/painter_top', 'l': MC + 'birch_log', 'p': MC + 'birch_planks', 'c': MC + 'white_wool'}, [
        box([0, 12, 0], [16, 14, 16], {'side': '#p', 'up': '#t', 'down': '#p'}), *legs('#l', 12),
        box([11, 14, 13], [15, 22, 14], '#p'), box([11.5, 16, 12.5], [14.5, 21, 13], '#c'), box([1, 14, 12], [4, 16, 15], '#p')])
    m('jeweler_table', {'particle': MC + 'dark_oak_planks', 't': 'realcraft:block/jeweler_top', 'l': MC + 'dark_oak_log', 'p': MC + 'dark_oak_planks',
                        'g': MC + 'gold_block', 'a': MC + 'anvil', 'lamp': MC + 'glowstone'}, [
        box([0, 12, 0], [16, 14, 16], {'side': '#p', 'up': '#t', 'down': '#p'}), *legs('#l', 12),
        box([12, 14, 2], [15, 16, 5], '#a'), box([1, 14, 13], [2, 21, 14], '#g'), box([1, 20, 10], [2, 21, 14], '#g'), box([0.5, 18, 9], [2.5, 20, 11], '#lamp')])
    m('wood_vise', {'particle': MC + 'oak_planks', 'p': MC + 'oak_planks', 'l': MC + 'oak_log'}, [
        box([1, 0, 1], [15, 11, 15], '#p'), box([0, 11, 0], [16, 12, 16], '#l')])
    m('smith_vise', {'particle': MC + 'anvil', 'i': MC + 'anvil', 's': MC + 'smooth_stone'}, [
        box([3, 0, 3], [13, 2, 13], '#s'), box([6, 2, 6], [10, 12, 10], '#i'), box([3, 12, 3], [13, 13, 13], '#i')])
    m('crucible', {'particle': MC + 'terracotta', 't': MC + 'terracotta', 'b': MC + 'brown_terracotta'}, [
        box([3, 0, 3], [13, 2, 13], '#b'), box([2, 2, 2], [14, 11, 3], '#t'), box([2, 2, 13], [14, 11, 14], '#t'),
        box([2, 2, 3], [3, 11, 13], '#t'), box([13, 2, 3], [14, 11, 13], '#t'), box([3, 2, 3], [13, 3, 13], '#b'),
        box([1, 10, 1], [15, 11, 3], '#b'), box([1, 10, 13], [15, 11, 15], '#b'), box([1, 10, 3], [3, 11, 13], '#b'), box([13, 10, 3], [15, 11, 13], '#b')])
    m('clay_jug', {'particle': MC + 'terracotta', 't': MC + 'terracotta', 'b': MC + 'brown_terracotta'}, [
        box([5, 0, 5], [11, 1, 11], '#b'), box([4, 1, 4], [12, 8, 5], '#t'), box([4, 1, 11], [12, 8, 12], '#t'), box([4, 1, 5], [5, 8, 11], '#t'),
        box([11, 1, 5], [12, 8, 11], '#t'), box([5, 8, 5], [11, 10, 6], '#t'), box([5, 8, 10], [11, 10, 11], '#t'), box([5, 8, 6], [6, 10, 10], '#t'),
        box([10, 8, 6], [11, 10, 10], '#t'), box([12, 3, 7], [13.5, 8, 9], '#b')], render='minecraft:translucent')
    m('sharpening_wheel', {'particle': MC + 'smooth_stone', 'l': MC + 'oak_log', 'p': MC + 'oak_planks'}, [
        box([1, 0, 3], [3, 11, 5], '#l'), box([13, 0, 3], [15, 11, 5], '#l'), box([1, 0, 11], [3, 11, 13], '#l'), box([13, 0, 11], [15, 11, 13], '#l'),
        box([3, 2, 4], [13, 5, 12], '#p')])
    m('painted_planks', {'particle': 'realcraft:block/painted_planks', 'a': 'realcraft:block/painted_planks'},
      [tinted(box([0, 0, 0], [16, 16, 16], '#a'))], render='minecraft:solid')
    # painted door from vanilla door templates with tint
    for half in ('bottom', 'top'):
        for side in ('left', 'right'):
            for op in ('', '_open'):
                tmpl = json.load(open(os.path.join(V, f'assets/minecraft/models/block/door_{half}_{side}{op}.json')))
                parent = tmpl.get('parent', '').split(':')[-1]
                base = json.load(open(os.path.join(V, 'assets/minecraft/models', parent + '.json'))) if 'elements' not in tmpl else tmpl
                els = json.loads(json.dumps(base['elements']))
                for e in els:
                    tinted(e)
                write(f'models/block/painted_door_{half}_{side}{op}.json', {'parent': 'minecraft:block/block', 'render_type': 'minecraft:cutout',
                    'textures': {'particle': 'realcraft:block/painted_door_bottom', 'bottom': 'realcraft:block/painted_door_bottom', 'top': 'realcraft:block/painted_door_top'},
                    'elements': els})
    bs = json.load(open(os.path.join(V, 'assets/minecraft/blockstates/oak_door.json')))
    for v in bs['variants'].values():
        v['model'] = v['model'].replace('minecraft:block/oak_door', 'realcraft:block/painted_door')
    write('blockstates/painted_door.json', bs)
    write('models/item/painted_door.json', {'parent': 'minecraft:item/generated', 'textures': {'layer0': 'realcraft:item/painted_door'}})
    save(gray(van('item/oak_door.png'), 1.4), 'item/painted_door.png')
    # vase gets a tint index for painting
    vp = os.path.join(A, 'models/block/ceramic_vase.json')
    vm = json.load(open(vp))
    for e in vm['elements']:
        tinted(e)
    write('models/block/ceramic_vase.json', vm)
    # painted vase: bleached clay textures so the dye shows true colours; the unpainted vase keeps its terracotta look
    vm_p = json.loads(json.dumps(vm))
    vm_p['textures'] = {'particle': 'realcraft:block/ceramic_vase_painted', 'c': 'realcraft:block/ceramic_vase_painted', 't': 'realcraft:block/terracotta_painted'}
    write('models/block/ceramic_vase_painted.json', vm_p)
    save(gray(Image.open(os.path.join(A, 'textures/block/ceramic_vase.png')).convert('RGBA'), 1.6), 'block/ceramic_vase_painted.png')
    save(gray(van('block/terracotta.png'), 1.7), 'block/terracotta_painted.png')
    for e in vm['elements']:
        for f in e['faces'].values():
            f.pop('tintindex', None)
    write('models/block/ceramic_vase.json', vm)
    write('blockstates/ceramic_vase.json', {'variants': {'attached=false': {'model': 'realcraft:block/ceramic_vase'},
                                                         'attached=true': {'model': 'realcraft:block/ceramic_vase_painted'}}})
    # storage
    sm = {
        'tool_rack': [box([0, 6, 14], [16, 9, 16], '#p'), box([2, 9, 13], [3, 10, 15], '#i'), box([6, 9, 13], [7, 10, 15], '#i'), box([10, 9, 13], [11, 10, 15], '#i'), box([14, 9, 13], [15, 10, 15], '#i')],
        'shelf': [box([0, 4, 9], [16, 5, 16], '#p'), box([1, 0, 14], [2, 4, 16], '#p'), box([14, 0, 14], [15, 4, 16], '#p')],
        'sword_stand': [box([2, 0, 4], [14, 2, 12], '#p'), box([3, 2, 7], [4, 14, 9], '#p'), box([12, 2, 7], [13, 14, 9], '#p'), box([3, 12, 7], [13, 13, 9], '#i')],
        'tool_stand': [box([1, 0, 3], [15, 2, 13], '#p'), box([1, 10, 10], [15, 11, 11], '#p'), box([1, 2, 10], [2, 10, 11], '#p'), box([14, 2, 10], [15, 10, 11], '#p')],
        'parts_crate': [box([1, 0, 1], [15, 1, 15], '#p'), box([1, 1, 1], [15, 9, 2], '#p'), box([1, 1, 14], [15, 9, 15], '#p'), box([1, 1, 2], [2, 9, 14], '#p'), box([14, 1, 2], [15, 9, 14], '#p'),
                        box([5.5, 1, 2], [6, 8, 14], '#p'), box([10, 1, 2], [10.5, 8, 14], '#p')],
        'produce_basket': [box([2, 0, 2], [14, 1, 14], '#w'), box([2, 1, 2], [14, 6, 3], '#w'), box([2, 1, 13], [14, 6, 14], '#w'), box([2, 1, 3], [3, 6, 13], '#w'), box([13, 1, 3], [14, 6, 13], '#w')],
        'wood_rack': [box([0, 0, 6], [2, 14, 10], '#p'), box([14, 0, 6], [16, 14, 10], '#p'), box([0, 5, 2], [16, 6, 14], '#p')],
        'ingot_rack': [box([0, 0, 2], [16, 1, 14], '#i'), box([0, 5.5, 2], [16, 6.5, 14], '#i'), box([0, 1, 2], [1, 12, 3], '#i'), box([15, 1, 2], [16, 12, 3], '#i'),
                       box([0, 1, 13], [1, 12, 14], '#i'), box([15, 1, 13], [16, 12, 14], '#i')],
        'clothes_hook': [box([1, 10, 15], [15, 12, 16], '#p'), box([4, 8, 13], [5, 11, 15], '#i'), box([11, 8, 13], [12, 11, 15], '#i')],
    }
    for name, els in sm.items():
        for e in els:
            if any(f['texture'] == '#p' for f in e['faces'].values()):
                tinted(e)
        m(name, {'particle': MC + 'spruce_planks', 'p': MC + 'spruce_planks' if name not in ('shelf', 'tool_rack') else MC + 'oak_planks',
                 'i': MC + 'iron_block', 'w': MC + 'hay_block_side'}, els)
        rot_blockstate(name)
        write(f'models/item/{name}.json', {'parent': f'realcraft:block/{name}'})
    # kinetic: blocks are drawn by renderers, items get static shapes
    empty = lambda tex: {'textures': {'particle': tex}, 'elements': []}
    for k in KINETIC:
        tex = MC + ('iron_block' if k == 'iron_gear' else 'stripped_oak_log')
        if k == 'windmill':
            write('models/block/windmill.json', empty(MC + 'oak_planks'))
        else:
            write(f'models/block/{k}.json', empty(tex))
    for k in ('shaft', 'wooden_gear', 'iron_gear', 'brass_gear', 'pulley', 'water_wheel'):
        variants = {f'axis={a}': {'model': f'realcraft:block/{k}'} for a in ('x', 'y', 'z')}
        write(f'blockstates/{k}.json', {'variants': variants})
    for k in ('hand_crank', 'windmill'):
        write(f'blockstates/{k}.json', {'variants': {'': {'model': f'realcraft:block/{k}'}}})
    item_shapes = {
        'shaft': [box([6, 0, 6], [10, 16, 10], MC + 'stripped_oak_log')],
        'wooden_gear': [box([1, 6, 1], [15, 10, 15], MC + 'oak_planks'), box([6, 5, 6], [10, 11, 10], MC + 'stripped_oak_log')],
        'iron_gear': [box([1, 6, 1], [15, 10, 15], MC + 'iron_block'), box([6, 5, 6], [10, 11, 10], MC + 'stripped_oak_log')],
        'brass_gear': [box([1, 6, 1], [15, 10, 15], 'realcraft:block/brass_block'), box([6, 5, 6], [10, 11, 10], MC + 'stripped_oak_log')],
        'pulley': [box([2, 5, 2], [14, 11, 14], MC + 'dark_oak_planks'), box([6, 0, 6], [10, 16, 10], MC + 'stripped_oak_log')],
        'hand_crank': [box([6, 0, 6], [10, 8, 10], MC + 'stripped_oak_log'), box([6, 6, 6], [14, 8, 8], MC + 'iron_block'), box([12, 8, 6], [14, 14, 8], MC + 'oak_planks')],
        'water_wheel': [box([0, 0, 7], [16, 16, 9], MC + 'oak_planks'), box([6, 6, 5], [10, 10, 11], MC + 'stripped_oak_log')],
        'windmill': [box([2, 0, 2], [14, 10, 14], MC + 'oak_planks'), box([7, 2, 0], [9, 16, 1], MC + 'white_wool'), box([0, 9, 0], [16, 11, 1], MC + 'white_wool')],
    }
    for k, els in item_shapes.items():
        write(f'models/item/{k}.json', {'parent': 'minecraft:block/block', 'textures': {'particle': els[0]['faces']['up']['texture']}, 'elements': els,
                                        'display': g3.DISPLAY_OBJECT})
    # machines
    mm = {
        'mechanical_saw': [box([0, 0, 0], [16, 12, 16], '#s'), box([0, 12, 0], [7.5, 13, 16], '#t'), box([8.5, 12, 0], [16, 13, 16], '#t')],
        'crusher': [box([0, 0, 0], [16, 8, 16], '#s'), box([0, 8, 0], [16, 14, 2], '#i'), box([0, 8, 14], [16, 14, 16], '#i'), box([0, 8, 2], [2, 14, 14], '#i'), box([14, 8, 2], [16, 14, 14], '#i')],
        'press': [box([0, 0, 0], [16, 8, 16], '#s'), box([0, 8, 0], [2, 16, 2], '#i'), box([14, 8, 0], [16, 16, 2], '#i'), box([0, 8, 14], [2, 16, 16], '#i'), box([14, 8, 14], [16, 16, 16], '#i'),
                  box([0, 15, 0], [16, 16, 16], '#i', faces=['up', 'down'])],
        'auto_hammer': [box([1, 11, 1], [15, 16, 15], '#s'), box([1, 4, 1], [3, 11, 3], '#i'), box([13, 4, 1], [15, 11, 3], '#i'), box([1, 4, 13], [3, 11, 15], '#i'), box([13, 4, 13], [15, 11, 15], '#i')],
    }
    mm['drill_press'] = mm['auto_hammer']
    mm['mixer'] = mm['auto_hammer']
    for k, els in mm.items():
        m(k, {'particle': MC + 'iron_block', 's': MC + 'smooth_stone', 'i': MC + 'iron_block', 't': MC + 'anvil_top'}, els)
        variants = {}
        for f, r in ga.ROT.items():
            for p in ('false', 'true'):
                v = {'model': f'realcraft:block/{k}'}
                if r:
                    v['y'] = r
                variants[f'facing={f},powered={p}'] = v
        write(f'blockstates/{k}.json', {'variants': variants})
        write(f'models/item/{k}.json', {'parent': f'realcraft:block/{k}'})
    m('conveyor', {'particle': 'realcraft:block/conveyor_belt', 'b': 'realcraft:block/conveyor_belt', 'i': MC + 'iron_block', 'l': MC + 'stripped_oak_log'}, [
        box([0, 2, 0], [16, 5, 16], {'up': '#b', 'side': '#l', 'down': '#l'}), box([0, 0, 1], [16, 2, 3], '#l'), box([0, 0, 13], [16, 2, 15], '#l'),
        box([0, 5, 0], [1, 6, 16], '#i'), box([15, 5, 0], [16, 6, 16], '#i')])
    variants = {}
    for f, r in ga.ROT.items():
        for p in ('false', 'true'):
            v = {'model': 'realcraft:block/conveyor'}
            if r:
                v['y'] = r
            variants[f'facing={f},powered={p}'] = v
    write('blockstates/conveyor.json', {'variants': variants})
    write('models/item/conveyor.json', {'parent': 'realcraft:block/conveyor'})
    # simple blockstates
    write('blockstates/crucible.json', {'variants': {'': {'model': 'realcraft:block/crucible'}}})
    write('blockstates/clay_jug.json', {'variants': {'': {'model': 'realcraft:block/clay_jug'}}})
    write('blockstates/painted_planks.json', {'variants': {'': {'model': 'realcraft:block/painted_planks'}}})
    write('blockstates/construction.json', {'variants': {'': {'model': 'realcraft:block/construction'}}})
    write('models/block/construction.json', empty(MC + 'scaffolding_top'))
    rot_blockstate('sharpening_wheel')
    write('models/item/crucible.json', {'parent': 'realcraft:block/crucible'})
    write('models/item/sharpening_wheel.json', {'parent': 'realcraft:block/sharpening_wheel'})
    write('models/item/painted_planks.json', {'parent': 'realcraft:block/painted_planks'})
    for s in STATIONS_V2:
        write(f'models/item/{s}.json', {'parent': f'realcraft:block/{s}'})


def rot_blockstate(name):
    variants = {}
    for f, r in ga.ROT.items():
        v = {'model': f'realcraft:block/{name}'}
        if r:
            v['y'] = r
        variants[f'facing={f}'] = v
    write(f'blockstates/{name}.json', {'variants': variants})


def item_models(items):
    gen = lambda n, *layers: write(f'models/item/{n}.json', {'parent': 'minecraft:item/generated',
                                                             'textures': {f'layer{i}': f'realcraft:item/{l}' for i, l in enumerate(layers or (n,))}})
    hand = lambda n: write(f'models/item/{n}.json', {'parent': 'minecraft:item/handheld', 'textures': {'layer0': f'realcraft:item/{n}'}})
    for n in items:
        if n.endswith(('_liquid', '_paint', '_gem')):
            continue
        if n in ('steel_saw', 'steel_chisel', 'steel_knife', 'engraver', 'iron_rod'):
            hand(n)
        else:
            gen(n)
    for n in items:
        if n.endswith('_hot'):
            continue
        if os.path.exists(os.path.join(A, 'textures/item', n + '_hot.png')):
            mdl = {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'realcraft:item/{n}'},
                   'overrides': [{'predicate': {'realcraft:hot': 1}, 'model': f'realcraft:item/{n}_hot'}]}
            write(f'models/item/{n}.json', mdl)
    gen('paint_pot', 'paint_pot', 'paint_pot_paint')
    write('models/item/clay_jug.json', {'parent': 'minecraft:item/generated', 'textures': {'layer0': 'realcraft:item/clay_jug'},
                                        'overrides': [{'predicate': {'realcraft:fill': 0.01}, 'model': 'realcraft:item/clay_jug_full'}]})
    gen('clay_jug_full', 'clay_jug', 'clay_jug_liquid')
    write('models/item/ladle.json', {'parent': 'minecraft:item/handheld', 'textures': {'layer0': 'realcraft:item/ladle'},
                                     'overrides': [{'predicate': {'realcraft:fill': 0.01}, 'model': 'realcraft:item/ladle_full'}]})
    write('models/item/ladle_full.json', {'parent': 'minecraft:item/handheld', 'textures': {'layer0': 'realcraft:item/ladle', 'layer1': 'realcraft:item/ladle_liquid'}})
    for k in JEWELRY:
        gen(k, k, k + '_gem')
    # steel hammer in 3D like the other hammers
    g3.A = A
    g3.hammer('steel_hammer', 'steel')
    g3.save(g3.noise_tex((150, 160, 172), 10, 'h', 7, 21), 'item/3d/steel.png')
    # custom tools: rendered by code, display like the 3D tools
    disp = json.loads(json.dumps(g3.DISPLAY_TOOL))
    disp['firstperson_righthand'] = {'rotation': [0, -80, 20], 'translation': [2.5, 2.2, -1], 'scale': [0.52, 0.52, 0.52]}
    disp['firstperson_lefthand'] = {'rotation': [0, 100, -20], 'translation': [2.5, 2.2, -1], 'scale': [0.52, 0.52, 0.52]}
    for t in ('pickaxe', 'axe', 'shovel', 'hoe', 'sword'):
        write(f'models/item/custom_{t}.json', {'parent': 'minecraft:builtin/entity', 'gui_light': 'side', 'display': disp,
                                               'textures': {'particle': 'minecraft:block/iron_block'}})


# ============================================================================================ data

def ingred(spec):
    if spec.startswith('#'):
        return {'tag': spec[1:]}
    return {'item': spec if ':' in spec else 'minecraft:' + spec}


def recipes():
    w = gd.working
    res = gd.res
    sc = lambda n, p, k, c=1: gd.shaped(n, p, k, n, c)
    # stations & blocks on the assembly workbench grid
    sc('drying_rack', ['S S', 'SSS', 'S S'], {'S': 'stick'})
    sc('painter_table', ['BBB', 'PPP', 'P P'], {'B': 'realcraft:paint_brush', 'P': '#minecraft:planks'})
    sc('jeweler_table', ['GLG', 'PPP', 'P P'], {'G': 'gold_ingot', 'L': '#minecraft:wool', 'P': '#minecraft:planks'})
    sc('wood_vise', ['ISI', 'PPP', 'P P'], {'I': 'iron_ingot', 'S': 'stick', 'P': '#minecraft:planks'})
    sc('smith_vise', ['III', ' I ', 'CCC'], {'I': 'iron_ingot', 'C': '#c:cobblestones'})
    sc('sharpening_wheel', [' S ', 'LIL', 'L L'], {'S': 'smooth_stone', 'L': '#minecraft:logs', 'I': 'iron_ingot'})
    for s, pat, key in (
            ('tool_rack', ['SSS', 'N N'], {'S': '#minecraft:wooden_slabs', 'N': 'iron_nugget'}),
            ('shelf', ['PPP', 'S S'], {'P': '#minecraft:planks', 'S': 'stick'}),
            ('sword_stand', ['S S', 'PPP'], {'S': 'stick', 'P': '#minecraft:planks'}),
            ('tool_stand', ['SSS', 'P P'], {'S': 'stick', 'P': '#minecraft:planks'}),
            ('parts_crate', ['P P', 'PPP'], {'P': '#minecraft:planks'}),
            ('produce_basket', ['W W', 'WWW'], {'W': 'wheat'}),
            ('wood_rack', ['L L', 'SSS', 'L L'], {'L': '#minecraft:logs', 'S': 'stick'}),
            ('ingot_rack', ['I I', 'NNN', 'I I'], {'I': 'iron_ingot', 'N': 'iron_nugget'}),
            ('clothes_hook', ['N', 'S'], {'N': 'iron_nugget', 'S': '#minecraft:wooden_slabs'})):
        sc(s, pat, key)
    sc('pulley', [' P ', 'PSP', ' P '], {'P': '#minecraft:planks', 'S': 'realcraft:shaft'})
    sc('hand_crank', ['SI', ' P'], {'S': 'stick', 'I': 'iron_ingot', 'P': '#minecraft:planks'})
    sc('water_wheel', ['PSP', 'S S', 'PSP'], {'P': '#minecraft:planks', 'S': 'realcraft:shaft'})
    sc('windmill', ['WSW', 'SPS', 'WSW'], {'W': '#minecraft:wool', 'S': 'stick', 'P': 'realcraft:shaft'})
    sc('conveyor', ['LLL', 'GIG'], {'L': 'realcraft:leather_strip', 'G': 'realcraft:wooden_gear', 'I': 'iron_ingot'})
    sc('mechanical_saw', [' S ', 'IGI', 'PPP'], {'S': 'realcraft:iron_saw', 'I': 'iron_ingot', 'G': 'realcraft:iron_gear', 'P': '#minecraft:planks'})
    sc('crusher', ['I I', 'GCG', 'III'], {'I': 'iron_ingot', 'G': 'realcraft:iron_gear', 'C': '#c:cobblestones'})
    sc('press', ['III', 'GPG', 'CCC'], {'I': 'iron_ingot', 'G': 'realcraft:iron_gear', 'P': 'piston', 'C': '#c:cobblestones'})
    sc('auto_hammer', ['GGG', 'IHI', 'I I'], {'G': 'realcraft:brass_gear', 'I': 'iron_ingot', 'H': 'realcraft:iron_hammer'})
    sc('drill_press', ['GGG', 'IDI', 'I I'], {'G': 'realcraft:brass_gear', 'I': 'iron_ingot', 'D': 'realcraft:iron_drill'})
    sc('mixer', ['GGG', 'IRI', 'I I'], {'G': 'realcraft:brass_gear', 'I': 'iron_ingot', 'R': 'realcraft:rolling_pin'})
    sc('engraver', ['N', 'S'], {'N': 'realcraft:iron_rod', 'S': 'stick'})
    sc('steel_hammer', ['III', ' S ', ' S '], {'I': 'realcraft:steel_ingot', 'S': 'stick'})
    sc('steel_saw', ['  S', ' IS', 'II '], {'I': 'realcraft:steel_ingot', 'S': 'stick'})
    sc('steel_chisel', ['I', 'S'], {'I': 'realcraft:steel_ingot', 'S': 'stick'})
    sc('steel_knife', [' I', 'S '], {'I': 'realcraft:steel_ingot', 'S': 'stick'})
    sc('maintenance_kit', ['NCN', 'PPP'], {'N': 'iron_nugget', 'C': 'realcraft:cordage', 'P': '#minecraft:planks'})
    # pottery & firing
    w('pottery/unfired_jug', 'pottery_wheel', [('clay_ball', 4)], 'realcraft:unfired_jug', None, 'shape', 6)
    w('pottery/unfired_crucible', 'pottery_wheel', [('clay_ball', 5)], 'realcraft:unfired_crucible', None, 'shape', 7)
    w('forge/unfired_jug', 'forge', [('realcraft:unfired_jug', 1)], 'realcraft:clay_jug', None, 'heat', 0, time=80, heat=600)
    w('forge/unfired_crucible', 'forge', [('realcraft:unfired_crucible', 1)], 'realcraft:crucible', None, 'heat', 0, time=100, heat=700)
    # smithing
    a = 'smithing_anvil'
    w('anvil/ladle', a, [('iron_ingot', 2)], 'realcraft:ladle', 'hammer', 'hammer', 7, heat=650)
    w('anvil/iron_rod', a, [('iron_ingot', 1)], res('realcraft:iron_rod', 2), 'hammer', 'hammer', 4, heat=650)
    w('anvil/gold_wire', a, [('gold_ingot', 1)], res('realcraft:gold_wire', 4), 'hammer', 'hammer', 4, heat=450)
    w('anvil/bronze_fittings', a, [('realcraft:bronze_ingot', 2)], 'realcraft:bronze_fittings', 'hammer', 'join', 6)
    w('anvil/steel_fittings', a, [('realcraft:steel_ingot', 2)], 'realcraft:steel_fittings', 'hammer', 'join', 8)
    w('anvil/reinforced_copper', a, [('copper_ingot', 1), ('iron_nugget', 2)], 'realcraft:reinforced_copper_ingot', 'hammer', 'hammer', 6, heat=600)
    for m_, ing in (('bronze', 'realcraft:bronze_ingot'), ('steel', 'realcraft:steel_ingot')):
        for p, n, wk in (('pickaxe_head', 3, 10), ('axe_head', 3, 10), ('shovel_head', 1, 6), ('hoe_head', 2, 7), ('sword_blade', 2, 10)):
            w(f'anvil/{m_}_{p}', a, [(ing, n)], f'realcraft:{m_}_{p}', 'hammer', 'hammer', wk, heat=700 if m_ == 'steel' else 600, category='forging')
    # quenching hardens steel
    q = 'quench_tub'
    w('quench/hardened_steel_ingot', q, [('realcraft:steel_ingot', 1)], 'realcraft:hardened_steel_ingot', None, 'cast', 0, heat=800)
    for p in ('pickaxe_head', 'axe_head', 'shovel_head', 'hoe_head', 'sword_blade'):
        w(f'quench/hardened_steel_{p}', q, [(f'realcraft:steel_{p}', 1)], f'realcraft:hardened_steel_{p}', None, 'cast', 0, heat=800)
    # alloys, melting, casting
    def alloy(name, inputs, result):
        write(f'realcraft/recipe/alloy/{name}.json', {'type': 'realcraft:alloy', 'inputs': [{'metal': m_, 'amount': n} for m_, n in inputs],
                                                     'result': {'metal': result[0], 'amount': result[1]}}, D)
    alloy('bronze', [('copper', 30), ('iron', 10)], ('bronze', 40))
    alloy('brass', [('copper', 30), ('gold', 10)], ('brass', 40))
    alloy('steel', [('iron', 40), ('carbon', 10)], ('steel', 40))
    def melt(name, inp, metal, amount, time):
        write(f'realcraft/recipe/melting/{name}.json', {'type': 'realcraft:melting', 'input': ingred(inp), 'metal': metal, 'amount': amount, 'time': time}, D)
    def cast(name, mold, metal, amount, result, count=1, hot=True):
        write(f'realcraft/recipe/metal_casting/{name}.json', {'type': 'realcraft:casting', 'mold': {'item': mold}, 'metal': metal, 'amount': amount,
                                                             'result': res(result, count), 'time': 20 + amount // 10, 'hot': hot}, D)
    melt('carbon_coal', 'coal', 'carbon', 25, 40)
    melt('carbon_charcoal', 'charcoal', 'carbon', 25, 40)
    for al in ('bronze', 'brass', 'steel'):
        melt(f'{al}_ingot', f'realcraft:{al}_ingot', al, 100, 60)
        cast(f'{al}_ingot', 'realcraft:ingot_mold', al, 100, f'realcraft:{al}_ingot')
    melt('hardened_steel_ingot', 'realcraft:hardened_steel_ingot', 'steel', 100, 80)
    melt('reinforced_copper_ingot', 'realcraft:reinforced_copper_ingot', 'copper', 100, 60)
    for m_ in ('bronze', 'steel'):
        for p, n in (('pickaxe_head', 300), ('axe_head', 300), ('shovel_head', 100), ('hoe_head', 200), ('sword_blade', 200)):
            cast(f'{m_}_{p}', f'realcraft:{p}_mold', m_, n, f'realcraft:{m_}_{p}')
            melt(f'{m_}_{p}', f'realcraft:{m_}_{p}', m_, n, 80)
    # vises: handles, gears, shafts, rods, wire
    wv, sv = 'wood_vise', 'smith_vise'
    for wood in gd.WOODS:
        planks = f'{wood}_planks'
        w(f'vise/handle_{wood}', wv, [(planks, 1)], res('realcraft:tool_handle', 2, {'realcraft:variant': wood}), 'knife', 'carve', 4)
    w('vise/handle_seasoned', wv, [('realcraft:seasoned_timber', 1)], res('realcraft:tool_handle', 2, {'realcraft:variant': 'seasoned'}), 'knife', 'carve', 4)
    w('vise/shaft', wv, [('#minecraft:logs', 1)], res('realcraft:shaft', 2), 'plane', 'plane', 5)
    w('vise/wooden_gear', wv, [('#minecraft:planks', 2)], 'realcraft:wooden_gear', 'saw', 'saw', 6)
    w('vise/iron_gear', sv, [('realcraft:iron_plate', 1)], 'realcraft:iron_gear', 'saw', 'saw', 8)
    w('vise/brass_gear', sv, [('realcraft:brass_ingot', 2)], 'realcraft:brass_gear', 'saw', 'saw', 8)
    w('vise/iron_rod', sv, [('iron_ingot', 1)], res('realcraft:iron_rod', 2), 'drill', 'drill', 5, heat=500)
    w('vise/gold_wire', sv, [('gold_ingot', 1)], res('realcraft:gold_wire', 4), 'pincers', 'assemble', 4)
    w('vise/chain', sv, [('realcraft:iron_rod', 1)], res('chain', 2), 'pincers', 'assemble', 5, heat=500)
    # sewing: leather goods
    s = 'sewing_table'
    w('sewing/leather_strip', s, [('leather', 1)], res('realcraft:leather_strip', 3), 'knife', 'cut', 3)
    w('sewing/craftsmans_belt', s, [('realcraft:leather_strip', 3), ('iron_nugget', 1)], 'realcraft:craftsmans_belt', 'needle', 'sew', 8)
    w('sewing/leather_pouch', s, [('realcraft:leather_panel', 2), ('realcraft:thread', 1)], 'realcraft:leather_pouch', 'needle', 'sew', 6)
    w('sewing/drive_belt', s, [('realcraft:leather_strip', 4), ('realcraft:thread', 1)], 'realcraft:drive_belt', 'needle', 'sew', 6)
    # kitchen: egg tempera paint pots; carpenter: blueprint paper
    for c in COLORS:
        w(f'kitchen/paint_{c}', 'kitchen_table', [('bowl', 1), (f'{c}_dye', 2), ('#c:eggs', 1)],
          res('realcraft:paint_pot', 1, {'realcraft:variant': c, 'realcraft:charges': 16}), None, 'mix', 4, category='painting')
    w('carpenter/blank_blueprint', 'carpenter_table', [('paper', 2), ('lapis_lazuli', 1)], res('realcraft:blank_blueprint', 2), None, 'press', 3)
    # jeweller
    j = 'jeweler_table'
    w('jeweler/chain', j, [('gold_nugget', 6)], 'realcraft:chain', 'pincers', 'assemble', 5)
    w('jeweler/ring_plain', j, [('gold_nugget', 4)], 'realcraft:ring', 'pincers', 'assemble', 4)
    w('jeweler/bracelet_plain', j, [('gold_ingot', 2)], 'realcraft:bracelet', 'hammer', 'hammer', 5)
    w('jeweler/medallion', j, [('realcraft:chain', 1), ('gold_ingot', 2)], 'realcraft:medallion', 'hammer', 'join', 6)
    w('jeweler/cut_diamond', j, [('diamond', 1)], 'realcraft:cut_diamond', 'chisel', 'chisel', 7)
    w('jeweler/cut_emerald', j, [('emerald', 1)], 'realcraft:cut_emerald', 'chisel', 'chisel', 7)
    for g, gi in GEMS.items():
        comp = {'realcraft:variant': g}
        w(f'jeweler/ring_{g}', j, [('gold_nugget', 4), (gi, 1)], res('realcraft:ring', 1, comp), 'pincers', 'assemble', 6)
        w(f'jeweler/bracelet_{g}', j, [('gold_ingot', 2), (gi, 1)], res('realcraft:bracelet', 1, comp), 'hammer', 'join', 7)
        w(f'jeweler/amulet_{g}', j, [('realcraft:chain', 1), ('gold_ingot', 1), (gi, 1)], res('realcraft:amulet', 1, comp), 'pincers', 'assemble', 7)
        w(f'jeweler/crown_{g}', j, [('gold_ingot', 5), (gi, 3)], res('realcraft:crown', 1, comp), 'hammer', 'join', 12)
        w(f'jeweler/brooch_{g}', j, [('gold_nugget', 3), (gi, 1)], res('realcraft:brooch', 1, comp), 'pincers', 'assemble', 5)
    # drying rack
    d = 'drying_rack'
    w('drying/leather', d, [('rotten_flesh', 1)], 'leather', None, 'heat', 0, time=600)
    w('drying/seasoned_timber', d, [('#minecraft:planks', 1)], 'realcraft:seasoned_timber', None, 'heat', 0, time=600)
    for meat in ('beef', 'porkchop', 'mutton', 'chicken', 'rabbit', 'cod', 'salmon'):
        w(f'drying/jerky_{meat}', d, [(meat, 1)], 'realcraft:jerky', None, 'heat', 0, time=400)
    w('drying/dried_apple', d, [('apple', 1)], 'realcraft:dried_apple', None, 'heat', 0, time=300)
    w('drying/dried_herbs', d, [('#minecraft:small_flowers', 1)], 'realcraft:dried_herbs', None, 'heat', 0, time=300)
    w('drying/dried_kelp', d, [('kelp', 1)], 'dried_kelp', None, 'heat', 0, time=200)
    w('drying/sponge', d, [('wet_sponge', 1)], 'sponge', None, 'heat', 0, time=400)
    w('drying/paper', d, [('realcraft:paper_pulp', 1)], 'paper', None, 'heat', 0, time=300)
    for clay in ('unfired_brick', 'unfired_flower_pot', 'unfired_vase', 'unfired_bottle_mold', 'unfired_pane_mold', 'unfired_block_mold', 'unfired_jug', 'unfired_crucible'):
        w(f'drying/{clay}', d, [(f'realcraft:{clay}', 1)], res(f'realcraft:{clay}', 1, {'realcraft:dried': {}}), None, 'heat', 0, time=400)
    # disassembly
    def dis(name, station, item, tool, action, work, results):
        write(f'realcraft/recipe/disassembly/{name}.json', {'type': 'realcraft:disassembly', 'station': station, 'input': ingred(item),
              'tool': ingred(gd.T[tool]), 'action': action, 'work': work, 'results': [res(r, n) for r, n in results]}, D)
    for mat, part in (('iron', 'iron'), ('golden', 'gold'), ('stone', 'stone')):
        for t, sticks in (('pickaxe', 2), ('axe', 2), ('shovel', 2), ('hoe', 2), ('sword', 1)):
            head = f'realcraft:{part}_{t}_head' if t != 'sword' else f'realcraft:{part}_sword_blade'
            rs = [(head, 1)] + ([('stick', sticks - 1)] if sticks > 1 else [])
            dis(f'{mat}_{t}', 'carpenter_table', f'{mat}_{t}', 'hammer', 'split', 4, rs)
    for t, n in (('pickaxe', 3), ('axe', 3), ('shovel', 1), ('hoe', 2), ('sword', 2)):
        dis(f'diamond_{t}', 'carpenter_table', f'diamond_{t}', 'hammer', 'split', 6, [('realcraft:cut_diamond', max(1, n - 1)), ('stick', 1)])
    for mat, plate in (('iron', 'realcraft:iron_plate'), ('golden', 'realcraft:gold_plate'), ('diamond', 'realcraft:cut_diamond')):
        for piece, n in (('helmet', 5), ('chestplate', 8), ('leggings', 7), ('boots', 4)):
            dis(f'{mat}_{piece}', 'smithing_anvil', f'{mat}_{piece}', 'hammer', 'hammer', 6, [(plate, n - 1)])
    for piece, n in (('helmet', 5), ('chestplate', 8), ('leggings', 7), ('boots', 4)):
        dis(f'leather_{piece}', 'sewing_table', f'leather_{piece}', 'knife', 'cut', 5, [('realcraft:leather_panel', n - 1)])
    dis('bow', 'carpenter_table', 'bow', 'knife', 'cut', 3, [('stick', 2), ('string', 2)])
    dis('crossbow', 'carpenter_table', 'crossbow', 'hammer', 'split', 5, [('stick', 2), ('tripwire_hook', 1), ('string', 1)])
    dis('shears', 'smithing_anvil', 'shears', 'hammer', 'hammer', 3, [('realcraft:iron_shears_blade', 1)])
    dis('bucket', 'smithing_anvil', 'bucket', 'hammer', 'hammer', 4, [('iron_ingot', 2)])
    dis('minecart', 'smithing_anvil', 'minecart', 'hammer', 'hammer', 6, [('iron_ingot', 4)])
    dis('shield', 'carpenter_table', 'shield', 'hammer', 'split', 4, [('oak_planks', 5)])
    # physical repair
    def rep(name, station, target, mats, tool, action, work, amount, handle=False):
        r = {'type': 'realcraft:repair', 'station': station, 'target': ingred(target) if isinstance(target, str) else target,
             'materials': [dict(ingred(mm), count=c) for mm, c in mats], 'action': action, 'work': work, 'repair': amount}
        if tool:
            r['tool'] = ingred(gd.T[tool])
        if handle:
            r['replace_handle'] = True
        write(f'realcraft/recipe/repair/{name}.json', r, D)
    for tag in ('pickaxes', 'axes', 'shovels', 'hoes'):
        rep(f'handle_{tag}', 'carpenter_table', f'#minecraft:{tag}', [('stick', 1)], 'hammer', 'join', 3, 0.25)
    rep('custom_handle', 'carpenter_table', '#realcraft:custom_tools', [('realcraft:tool_handle', 1)], 'hammer', 'join', 4, 0.3, True)
    for mat, ing in (('iron', 'iron_ingot'), ('golden', 'gold_ingot'), ('diamond', 'realcraft:cut_diamond')):
        tgt = [{'item': f'minecraft:{mat}_{t}'} for t in ('pickaxe', 'axe', 'shovel', 'hoe', 'sword')]
        rep(f'head_{mat}', 'smithing_anvil', tgt, [(ing, 1)], 'hammer', 'hammer', 6, 0.5)
        armor = [{'item': f'minecraft:{mat}_{t}'} for t in ('helmet', 'chestplate', 'leggings', 'boots')]
        plate = {'iron': 'realcraft:iron_plate', 'golden': 'realcraft:gold_plate', 'diamond': 'realcraft:cut_diamond'}[mat]
        rep(f'plates_{mat}', 'smithing_anvil', armor, [(plate, 1)], 'hammer', 'hammer', 6, 0.4)
    rep('custom_head', 'smithing_anvil', '#realcraft:custom_tools', [('iron_ingot', 1)], 'hammer', 'hammer', 6, 0.35)
    rep('chainmail', 'smithing_anvil', [{'item': f'minecraft:chainmail_{t}'} for t in ('helmet', 'chestplate', 'leggings', 'boots')], [('chain', 1)], 'pincers', 'assemble', 5, 0.4)
    rep('bowstring', 'sewing_table', [{'item': 'minecraft:bow'}, {'item': 'minecraft:crossbow'}], [('string', 2)], None, 'bind', 3, 0.6)
    rep('leather_armor', 'sewing_table', '#minecraft:dyeable', [('realcraft:leather_panel', 1), ('realcraft:thread', 1)], 'needle', 'sew', 5, 0.4)
    rep('shield', 'carpenter_table', 'shield', [('#minecraft:planks', 2)], 'hammer', 'join', 4, 0.5)
    rep('shears', 'smithing_anvil', 'shears', [('iron_nugget', 3)], 'hammer', 'hammer', 4, 0.4)
    rep('fishing_rod', 'carpenter_table', 'fishing_rod', [('string', 1)], None, 'bind', 2, 0.6)


def tags(items):
    def add(path, values, root=None):
        p = os.path.join(root or D, path)
        cur = {'replace': False, 'values': []}
        if os.path.exists(p):
            cur = json.load(open(p))
        for v in values:
            if v not in cur['values']:
                cur['values'].append(v)
        write(path, cur, root or D)
    heads = [f'realcraft:{m}_{p}' for m in ('iron', 'gold', 'stone', 'bronze', 'steel', 'hardened_steel')
             for p in ('pickaxe_head', 'axe_head', 'shovel_head', 'hoe_head', 'sword_blade')]
    add('realcraft/tags/item/tool_heads.json', heads)
    add('realcraft/tags/item/quality_parts.json', heads + ['realcraft:iron_plate', 'realcraft:gold_plate', 'realcraft:iron_shears_blade', 'realcraft:tool_handle'])
    add('realcraft/tags/item/tools/engravers.json', ['realcraft:engraver'])
    add('realcraft/tags/item/tools/hammers.json', ['realcraft:steel_hammer'])
    add('realcraft/tags/item/tools/saws.json', ['realcraft:steel_saw'])
    add('realcraft/tags/item/tools/chisels.json', ['realcraft:steel_chisel'])
    add('realcraft/tags/item/tools/knives.json', ['realcraft:steel_knife'])
    custom = [f'realcraft:custom_{t}' for t in ('pickaxe', 'axe', 'shovel', 'hoe', 'sword')]
    add('realcraft/tags/item/custom_tools.json', custom)
    add('realcraft/tags/item/heatable.json', [f'realcraft:{a}_ingot' for a in ALLOY_PAL] + heads)
    add('c/tags/item/ingots.json', [f'realcraft:{a}_ingot' for a in ALLOY_PAL])
    add('realcraft/tags/item/ground_workable.json', [])
    for t in ('pickaxe', 'axe', 'shovel', 'hoe', 'sword'):
        add(f'minecraft/tags/item/{t}s.json', [f'realcraft:custom_{t}'])
    add('minecraft/tags/item/enchantable/durability.json', custom)
    add('minecraft/tags/item/enchantable/mining.json', custom[:4])
    add('minecraft/tags/item/enchantable/mining_loot.json', custom[:4])
    add('minecraft/tags/item/enchantable/weapon.json', [custom[4], custom[1]])
    add('minecraft/tags/item/enchantable/sharp_weapon.json', [custom[4], custom[1]])
    add('minecraft/tags/item/enchantable/sword.json', [custom[4]])
    add('minecraft/tags/item/enchantable/fire_aspect.json', [custom[4]])
    pick = STATIONS_V2[3:] + ['crucible', 'sharpening_wheel', 'ingot_rack', 'sword_stand', 'iron_gear', 'brass_gear'] + MACHINES
    axe = STATIONS_V2[:3] + [s for s in STORAGE if s not in ('ingot_rack', 'sword_stand')] + ['shaft', 'wooden_gear', 'pulley', 'hand_crank',
                                                                                                'water_wheel', 'windmill', 'conveyor', 'painted_planks', 'painted_door', 'construction']
    add('minecraft/tags/block/mineable/pickaxe.json', [f'realcraft:{x}' for x in pick])
    add('minecraft/tags/block/mineable/axe.json', [f'realcraft:{x}' for x in axe])
    add('minecraft/tags/block/wooden_doors.json', [])


def loot():
    blocks = STATIONS_V2 + STORAGE + KINETIC + MACHINES + ['conveyor', 'crucible', 'sharpening_wheel']
    for b in blocks:
        write(f'realcraft/loot_table/blocks/{b}.json', {'type': 'minecraft:block', 'pools': [{'rolls': 1, 'entries': [{'type': 'minecraft:item', 'name': f'realcraft:{b}'}],
                                                                                        'conditions': [{'condition': 'minecraft:survives_explosion'}]}]}, D)
    write('realcraft/loot_table/blocks/painted_planks.json', {'type': 'minecraft:block', 'pools': [{'rolls': 1, 'entries': [{
        'type': 'minecraft:item', 'name': 'realcraft:painted_planks',
        'functions': [{'function': 'minecraft:copy_state', 'block': 'realcraft:painted_planks', 'properties': ['color', 'coverage']}]}]}]}, D)
    write('realcraft/loot_table/blocks/painted_door.json', {'type': 'minecraft:block', 'pools': [{'rolls': 1, 'entries': [{
        'type': 'minecraft:item', 'name': 'realcraft:painted_door',
        'conditions': [{'condition': 'minecraft:block_state_property', 'block': 'realcraft:painted_door', 'properties': {'half': 'lower'}}],
        'functions': [{'function': 'minecraft:copy_state', 'block': 'realcraft:painted_door', 'properties': ['color', 'coverage']}]}]}]}, D)
    vase = os.path.join(D, 'realcraft/loot_table/blocks/ceramic_vase.json')
    v = json.load(open(vase))
    v['pools'][0]['entries'][0]['functions'] = [{'function': 'minecraft:copy_state', 'block': 'realcraft:ceramic_vase', 'properties': ['color', 'coverage', 'attached']}]
    write('realcraft/loot_table/blocks/ceramic_vase.json', v, D)


def generate(assets_root, data_root, vanilla_root):
    global A, D, V
    A = os.path.join(assets_root, 'realcraft')
    D = data_root
    V = vanilla_root
    gd.D = data_root
    items = textures()
    models()
    item_models(items)
    recipes()
    tags(items)
    loot()
    names = [n for n in items if not n.endswith(('_hot', '_liquid', '_paint', '_gem'))]
    return names


# ============================================================================================ lang

WOOD_RU = {'oak': 'дуб', 'spruce': 'ель', 'birch': 'берёза', 'jungle': 'тропическое дерево', 'acacia': 'акация', 'dark_oak': 'тёмный дуб',
           'mangrove': 'мангр', 'cherry': 'вишня', 'bamboo': 'бамбук', 'crimson': 'багровый стебель', 'warped': 'искажённый стебель',
           'seasoned': 'выдержанная древесина'}
LANG = {
    # stations & blocks
    'block.realcraft.drying_rack': ('Drying Rack', 'Сушильная стойка'),
    'block.realcraft.painter_table': ("Painter's Table", 'Стол маляра'),
    'block.realcraft.jeweler_table': ("Jeweler's Table", 'Стол ювелира'),
    'block.realcraft.wood_vise': ('Wood Vise', 'Столярные тиски'),
    'block.realcraft.smith_vise': ("Smith's Vise", 'Слесарные тиски'),
    'block.realcraft.crucible': ('Crucible', 'Тигель'),
    'block.realcraft.clay_jug': ('Clay Jug', 'Глиняный кувшин'),
    'item.realcraft.clay_jug': ('Clay Jug', 'Глиняный кувшин'),
    'block.realcraft.sharpening_wheel': ('Sharpening Wheel', 'Точильный круг'),
    'block.realcraft.painted_planks': ('Painted Planks', 'Крашеные доски'),
    'block.realcraft.painted_door': ('Painted Door', 'Крашеная дверь'),
    'block.realcraft.construction': ('Construction Site', 'Стройка'),
    'block.realcraft.tool_rack': ('Tool Wall Rack', 'Настенная стойка для инструментов'),
    'block.realcraft.shelf': ('Shelf', 'Полка'),
    'block.realcraft.sword_stand': ('Sword Stand', 'Подставка для мечей'),
    'block.realcraft.tool_stand': ('Tool Stand', 'Стойка для инструментов'),
    'block.realcraft.parts_crate': ('Parts Crate', 'Ящик для деталей'),
    'block.realcraft.produce_basket': ('Produce Basket', 'Корзина для продуктов'),
    'block.realcraft.wood_rack': ('Wood Rack', 'Дровница'),
    'block.realcraft.ingot_rack': ('Ingot Rack', 'Стеллаж для слитков'),
    'block.realcraft.clothes_hook': ('Clothes Hook', 'Вешалка-крючок'),
    'block.realcraft.shaft': ('Shaft', 'Вал'),
    'block.realcraft.wooden_gear': ('Wooden Gear', 'Деревянная шестерня'),
    'block.realcraft.iron_gear': ('Iron Gear', 'Железная шестерня'),
    'block.realcraft.brass_gear': ('Brass Gear', 'Латунная шестерня'),
    'block.realcraft.pulley': ('Belt Pulley', 'Шкив'),
    'block.realcraft.hand_crank': ('Hand Crank', 'Ручной ворот'),
    'block.realcraft.water_wheel': ('Water Wheel', 'Водяное колесо'),
    'block.realcraft.windmill': ('Windmill Sails', 'Ветряк'),
    'block.realcraft.conveyor': ('Conveyor Belt', 'Конвейер'),
    'block.realcraft.mechanical_saw': ('Mechanical Saw', 'Механическая пила'),
    'block.realcraft.crusher': ('Crusher', 'Дробилка'),
    'block.realcraft.press': ('Press', 'Пресс'),
    'block.realcraft.auto_hammer': ('Auto Hammer', 'Автомолот'),
    'block.realcraft.drill_press': ('Drill Press', 'Сверлильный станок'),
    'block.realcraft.mixer': ('Mixer', 'Мешалка'),
    # items
    'item.realcraft.bronze_ingot': ('Bronze Ingot', 'Бронзовый слиток'),
    'item.realcraft.brass_ingot': ('Brass Ingot', 'Латунный слиток'),
    'item.realcraft.steel_ingot': ('Steel Ingot', 'Стальной слиток'),
    'item.realcraft.hardened_steel_ingot': ('Hardened Steel Ingot', 'Слиток закалённой стали'),
    'item.realcraft.reinforced_copper_ingot': ('Reinforced Copper Ingot', 'Слиток укреплённой меди'),
    'item.realcraft.bronze_fittings': ('Bronze Fittings', 'Бронзовая фурнитура'),
    'item.realcraft.steel_fittings': ('Steel Fittings', 'Стальная фурнитура'),
    'item.realcraft.maintenance_kit': ('Maintenance Kit', 'Ремонтный набор'),
    'item.realcraft.steel_hammer': ('Steel Hammer', 'Стальной молоток'),
    'item.realcraft.steel_saw': ('Steel Saw', 'Стальная пила'),
    'item.realcraft.steel_chisel': ('Steel Chisel', 'Стальное зубило'),
    'item.realcraft.steel_knife': ('Steel Knife', 'Стальной нож'),
    'item.realcraft.engraver': ('Engraver', 'Гравёр'),
    'item.realcraft.ladle': ('Casting Ladle', 'Литейный ковш'),
    'item.realcraft.unfired_jug': ('Unfired Jug', 'Необожжённый кувшин'),
    'item.realcraft.unfired_crucible': ('Unfired Crucible', 'Необожжённый тигель'),
    'item.realcraft.paint_pot': ('Paint Pot', 'Горшок с краской'),
    'item.realcraft.paint_pot.colored': ('%s Paint', 'Краска: %s'),
    'item.realcraft.blank_blueprint': ('Blank Blueprint', 'Чистый чертёж'),
    'item.realcraft.blueprint': ('Blueprint', 'Чертёж'),
    'item.realcraft.craftsmans_belt': ("Craftsman's Belt", 'Пояс ремесленника'),
    'item.realcraft.leather_pouch': ('Leather Pouch', 'Кожаный подсумок'),
    'item.realcraft.tool_handle': ('Tool Handle', 'Рукоять'),
    'item.realcraft.leather_strip': ('Leather Strip', 'Кожаный ремешок'),
    'item.realcraft.gold_wire': ('Gold Wire', 'Золотая проволока'),
    'item.realcraft.iron_rod': ('Iron Rod', 'Железный пруток'),
    'item.realcraft.drive_belt': ('Drive Belt', 'Приводной ремень'),
    'item.realcraft.seasoned_timber': ('Seasoned Timber', 'Выдержанная древесина'),
    'item.realcraft.dried_herbs': ('Dried Herbs', 'Сушёные травы'),
    'item.realcraft.jerky': ('Jerky', 'Вяленое мясо'),
    'item.realcraft.dried_apple': ('Dried Apple', 'Сушёное яблоко'),
    'item.realcraft.ring': ('Ring', 'Кольцо'),
    'item.realcraft.bracelet': ('Bracelet', 'Браслет'),
    'item.realcraft.amulet': ('Amulet', 'Амулет'),
    'item.realcraft.medallion': ('Medallion', 'Медальон'),
    'item.realcraft.crown': ('Crown', 'Корона'),
    'item.realcraft.chain': ('Gold Chain', 'Золотая цепочка'),
    'item.realcraft.brooch': ('Brooch', 'Брошь'),
    'item.realcraft.jewelry.with_gem': ('%s with %s', '%s (%s)'),
    'item.realcraft.custom_tool': ('%s %s', '%2$s (%1$s)'),
    'item.realcraft.custom_pickaxe': ('Crafted Pickaxe', 'Собранная кирка'),
    'item.realcraft.custom_axe': ('Crafted Axe', 'Собранный топор'),
    'item.realcraft.custom_shovel': ('Crafted Shovel', 'Собранная лопата'),
    'item.realcraft.custom_hoe': ('Crafted Hoe', 'Собранная мотыга'),
    'item.realcraft.custom_sword': ('Crafted Sword', 'Собранный меч'),
    'tooltype.realcraft.pickaxe': ('Pickaxe', 'Кирка'), 'tooltype.realcraft.axe': ('Axe', 'Топор'), 'tooltype.realcraft.shovel': ('Shovel', 'Лопата'),
    'tooltype.realcraft.hoe': ('Hoe', 'Мотыга'), 'tooltype.realcraft.sword': ('Sword', 'Меч'),
    'shape.realcraft.0': ('classic', 'классическая'), 'shape.realcraft.1': ('pointed', 'заострённая'), 'shape.realcraft.2': ('broad', 'широкая'),
    'binding.realcraft.cordage': ('cordage', 'бечёвка'), 'binding.realcraft.leather': ('leather strip', 'кожаный ремешок'),
    'binding.realcraft.string': ('string', 'нить'), 'binding.realcraft.gold': ('gold wire', 'золотая проволока'),
    'gem.realcraft.diamond': ('Diamond', 'алмаз'), 'gem.realcraft.emerald': ('Emerald', 'изумруд'), 'gem.realcraft.amethyst': ('Amethyst', 'аметист'),
    'gem.realcraft.quartz': ('Quartz', 'кварц'), 'gem.realcraft.lapis': ('Lapis', 'лазурит'),
    'tooltip.realcraft.gem_effect.diamond': ('+%s armor toughness', '+%s к прочности брони'),
    'tooltip.realcraft.gem_effect.emerald': ('+%s luck', '+%s к удаче'),
    'tooltip.realcraft.gem_effect.amethyst': ('+%s mining speed', '+%s к скорости добычи'),
    'tooltip.realcraft.gem_effect.quartz': ('+%s attack damage', '+%s к урону'),
    'tooltip.realcraft.gem_effect.lapis': ('+%s attack speed', '+%s к скорости атаки'),
    'quality.realcraft.low': ('Low', 'Низкое'), 'quality.realcraft.normal': ('Normal', 'Обычное'),
    'quality.realcraft.good': ('Good', 'Хорошее'), 'quality.realcraft.masterwork': ('Masterwork', 'Шедевр'),
    'metal.realcraft.carbon': ('Carbon', 'Углерод'), 'metal.realcraft.bronze': ('Molten Bronze', 'Жидкая бронза'),
    'metal.realcraft.brass': ('Molten Brass', 'Жидкая латунь'), 'metal.realcraft.steel': ('Molten Steel', 'Жидкая сталь'),
    'metal.realcraft.reinforced_copper': ('Reinforced Copper', 'Укреплённая медь'),
    'liquid.realcraft.water': ('Water', 'Вода'), 'liquid.realcraft.lava': ('Lava', 'Лава'), 'liquid.realcraft.milk': ('Milk', 'Молоко'),
    'liquid.realcraft.honey': ('Honey', 'Мёд'),
    'slot.realcraft.belt': ('Belt', 'Пояс'), 'slot.realcraft.tool': ('Belt tool', 'Инструмент на поясе'), 'slot.realcraft.pouch': ('Pouch', 'Подсумок'),
    'slot.realcraft.ring': ('Ring', 'Кольцо'), 'slot.realcraft.bracelet': ('Bracelet', 'Браслет'), 'slot.realcraft.neck': ('Amulet / medallion / chain', 'Амулет / медальон / цепочка'),
    'slot.realcraft.brooch': ('Brooch', 'Брошь'), 'slot.realcraft.crown': ('Crown', 'Корона'),
    'engraving.realcraft.crown': ('Crown', 'Корона'), 'engraving.realcraft.star': ('Star', 'Звезда'), 'engraving.realcraft.anvil': ('Anvil', 'Кузня'),
    'engraving.realcraft.shield': ('Shield', 'Щит'), 'engraving.realcraft.heart': ('Heart', 'Сердце'), 'engraving.realcraft.border': ('Border', 'Рамка'),
    'engraving.realcraft.stripes': ('Stripes', 'Полосы'), 'engraving.realcraft.checker': ('Checker', 'Клетка'), 'engraving.realcraft.clear': ('Clear', 'Очистить'),
    # gui & keys
    'gui.realcraft.accessories': ('Belt & Jewelry', 'Пояс и украшения'),
    'gui.realcraft.engrave': ('Engrave', 'Гравировать'),
    'gui.realcraft.engraving': ('Engraving', 'Гравировка'),
    'gui.realcraft.jewelry': ('Jewelry', 'Украшения'),
    'gui.realcraft.radial': ('Belt tools', 'Инструменты на поясе'),
    'gui.realcraft.sign': ('Sign', 'Подписать'),
    'gui.realcraft.sign_blueprint': ('Sign the blueprint', 'Подписать чертёж'),
    'gui.realcraft.text': ('Inscription', 'Надпись'),
    'gui.realcraft.title': ('Title', 'Название'),
    'key.categories.realcraft': ('RealCraft', 'RealCraft'),
    'key.realcraft.accessories': ('Belt & jewelry', 'Пояс и украшения'),
    'key.realcraft.radial': ('Belt tool wheel', 'Колесо инструментов пояса'),
    'key.realcraft.hold': ('Hold workpiece (co-op)', 'Держать заготовку (совместно)'),
    # labels
    'label.realcraft.clamp': ('Clamped: %s', 'Зажато: %s'),
    'label.realcraft.dry_rain': ('Rain! Drying ×%s', 'Дождь! Сушка ×%s'),
    'label.realcraft.dry_speed': ('Drying ×%s', 'Сушка ×%s'),
    'label.realcraft.helper': ('Helper: %s', 'Помогает: %s'),
    'label.realcraft.tier': ('Upgrade tier %s', 'Улучшение: уровень %s'),
    'label.realcraft.worn': ('Worn: %s%% — use a Maintenance Kit', 'Износ: состояние %s%% — нужен ремонтный набор'),
    # messages
    'message.realcraft.belt_bad': ("That doesn't go on the belt", 'Это нельзя повесить на пояс'),
    'message.realcraft.belt_first': ('Wear a craftsman\'s belt first', 'Сначала наденьте пояс ремесленника'),
    'message.realcraft.belt_not_tool': ('Only tools hang on the belt', 'На пояс вешаются только инструменты'),
    'message.realcraft.blueprint_drawn': ('Blueprint drawn — sign it (RMB in the air)', 'Чертёж готов — подпишите его (ПКМ в воздух)'),
    'message.realcraft.clamp_first': ('Clamp the workpiece first (RMB with an empty hand)', 'Сначала зажмите заготовку (ПКМ пустой рукой)'),
    'message.realcraft.clamped': ('Workpiece clamped', 'Заготовка зажата'),
    'message.realcraft.condition_full': ('The station is in perfect condition', 'Станция в идеальном состоянии'),
    'message.realcraft.kinetic.overloaded': ('Overloaded! Not enough power', 'Перегрузка! Не хватает мощности'),
    'message.realcraft.kinetic.speed': ('Speed: %s RPM', 'Скорость: %s об/мин'),
    'message.realcraft.maintained': ('Station repaired', 'Станция отремонтирована'),
    'message.realcraft.need_paint': ('Hold a paint pot in the other hand', 'Держите горшок с краской во второй руке'),
    'message.realcraft.no_belt': ('No craftsman\'s belt', 'Нет пояса ремесленника'),
    'message.realcraft.painted': ('Painted', 'Покрашено'),
    'message.realcraft.sharp': ('Sharpened', 'Заточено'),
    'message.realcraft.upgraded': ('Station upgraded to tier %s', 'Станция улучшена до уровня %s'),
    # tooltips
    'tooltip.realcraft.belt': ('Holds 6 tools and a pouch. B — open, R — tool wheel', '6 инструментов и подсумок. B — открыть, R — колесо инструментов'),
    'tooltip.realcraft.blueprint.author': ('Drawn by %s', 'Автор: %s'),
    'tooltip.realcraft.blueprint.station': ('Station: %s', 'Станция: %s'),
    'tooltip.realcraft.blueprint.unsigned': ('Unsigned — RMB in the air to sign', 'Не подписан — ПКМ в воздух, чтобы подписать'),
    'tooltip.realcraft.charges': ('Uses left: %s / %s', 'Осталось: %s / %s'),
    'tooltip.realcraft.crown': ('Worn on the head over the helmet', 'Носится на голове поверх шлема'),
    'tooltip.realcraft.dried': ('Dried', 'Высушено'),
    'tooltip.realcraft.empty': ('Empty', 'Пусто'),
    'tooltip.realcraft.jug': ('RMB water — scoop; hold RMB — pour; Sneak — place', 'ПКМ по воде — набрать; удерживать ПКМ — лить; Shift — поставить'),
    'tooltip.realcraft.ladle': ('Scoop molten metal from a smelter or crucible, hold RMB to pour', 'Черпает металл из печи или тигля, удерживайте ПКМ — лить'),
    'tooltip.realcraft.medallion': ('Worn around the neck', 'Носится на шее'),
    'tooltip.realcraft.paint_pot': ('Brush in one hand, pot in the other', 'Кисть в одной руке, горшок в другой'),
    'tooltip.realcraft.parts.binding': ('Binding: %s', 'Обмотка: %s'),
    'tooltip.realcraft.parts.fitting': ('Fittings: %s', 'Оковка: %s'),
    'tooltip.realcraft.parts.handle': ('Handle: %s', 'Рукоять: %s'),
    'tooltip.realcraft.parts.head': ('Head: %s, %s', 'Головка: %s, %s'),
    'tooltip.realcraft.parts.inlay': ('Inlay: %s', 'Инкрустация: %s'),
    'tooltip.realcraft.pouch': ('Holds %s stacks', 'Вмещает %s стаков'),
    'tooltip.realcraft.quality': ('Quality: %s', 'Качество: %s'),
    'tooltip.realcraft.sharp': ('Sharp edge: %s uses', 'Заточка: %s использований'),
    'tooltip.realcraft.wear': ('Repair at a station; anvils won\'t fix it', 'Чинится на станции, наковальня не поможет'),
    'tooltip.realcraft.wet': ('Wet — dry it on a drying rack', 'Мокрое — высушите на сушильной стойке'),
    'tooltip.realcraft.tool.engraver': ('Engraves pictures and inscriptions', 'Гравирует рисунки и надписи'),
}
for a, (e, r) in {'bronze': ('Bronze', 'бронза'), 'brass': ('Brass', 'латунь'), 'steel': ('Steel', 'сталь'), 'hardened_steel': ('Hardened Steel', 'закалённая сталь'),
                  'reinforced_copper': ('Reinforced Copper', 'укреплённая медь'), 'iron': ('Iron', 'железо'), 'gold': ('Golden', 'золото'),
                  'stone': ('Stone', 'камень'), 'copper': ('Copper', 'медь')}.items():
    LANG[f'material.realcraft.{a}'] = (e, r)
for w_, r in WOOD_RU.items():
    LANG[f'wood.realcraft.{w_}'] = (w_.replace('_', ' ').title(), r)
RU_ADJ = {'bronze': {'m': 'Бронзовый', 'f': 'Бронзовая', 'n': 'Бронзовое'}, 'steel': {'m': 'Стальной', 'f': 'Стальная', 'n': 'Стальное'},
          'hardened_steel': {'m': 'Закалённый стальной', 'f': 'Закалённая стальная', 'n': 'Закалённое стальное'}}
PARTS_RU = {'pickaxe_head': ('Pickaxe Head', 'головка кирки', 'f'), 'axe_head': ('Axe Head', 'лезвие топора', 'n'),
            'shovel_head': ('Shovel Head', 'штык лопаты', 'm'), 'hoe_head': ('Hoe Head', 'лезвие мотыги', 'n'), 'sword_blade': ('Sword Blade', 'клинок меча', 'm')}
for m_, adj in RU_ADJ.items():
    for p, (en, ru, g) in PARTS_RU.items():
        LANG[f'item.realcraft.{m_}_{p}'] = (f'{m_.replace("_", " ").title()} {en}', f'{adj[g]} {ru}')
