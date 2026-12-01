"""RealCraft — Temperature & Packaging resources: textures (16×16 and 32×32), models, blockstates, recipes, tags, loot, lang."""
import json
import math
import os
import random

from PIL import Image, ImageDraw

import gen_textures as gt
import gen_data as gd
import gen_3d as g3

A = None   # assets/realcraft
D = None   # data
V = None   # vanilla root

PACKAGES = ['paper_bag', 'cloth_sack', 'leather_bag', 'cardboard_box', 'wooden_crate', 'packing_barrel', 'wicker_basket',
            'plank_bundle', 'log_bundle', 'ingot_bundle', 'cloth_roll']
HEAVY = {'wooden_crate', 'packing_barrel', 'plank_bundle', 'log_bundle', 'ingot_bundle'}
PARTICLE = {'paper_bag': 'realcraft:block/package/paper', 'cloth_sack': 'realcraft:block/package/sack', 'leather_bag': 'realcraft:block/package/leather',
            'cardboard_box': 'realcraft:block/package/cardboard', 'wooden_crate': 'realcraft:block/package/crate', 'packing_barrel': 'minecraft:block/barrel_side',
            'wicker_basket': 'realcraft:block/package/wicker', 'plank_bundle': 'minecraft:block/oak_planks', 'log_bundle': 'minecraft:block/oak_log',
            'ingot_bundle': 'minecraft:block/iron_block', 'cloth_roll': 'realcraft:block/package/cloth'}


def save(img, rel):
    p = os.path.join(A, 'textures', rel)
    os.makedirs(os.path.dirname(p), exist_ok=True)
    img.save(p)


def write(rel, obj, root=None):
    p = os.path.join(root or A, rel)
    os.makedirs(os.path.dirname(p), exist_ok=True)
    with open(p, 'w', encoding='utf-8') as f:
        json.dump(obj, f, indent=2, ensure_ascii=False)


def clamp(v):
    return max(0, min(255, int(v)))


def shade(c, k):
    return tuple(clamp(x * k) for x in c[:3]) + (255,)


# ============================================================================================ block textures

def noise_fill(size, base, var, seed):
    r = random.Random(seed)
    img = Image.new('RGBA', (size, size))
    px = img.load()
    for y in range(size):
        for x in range(size):
            n = r.uniform(-var, var)
            px[x, y] = tuple(clamp(c + n) for c in base) + (255,)
    return img


def cardboard(top=False):
    """32×32 corrugated cardboard with a printed edge band (top: flap seam)."""
    img = noise_fill(32, (178, 140, 92), 7, 11 if top else 10)
    px = img.load()
    for y in range(32):
        for x in range(32):
            if (x // 2) % 2 == 0 and not top:
                px[x, y] = shade(px[x, y], 0.96)
            if top and (x + y) % 9 == 0:
                px[x, y] = shade(px[x, y], 1.06)
    d = ImageDraw.Draw(img)
    if top:
        d.line([(0, 16), (31, 16)], fill=(120, 90, 55, 255))
    else:
        d.rectangle((0, 0, 31, 1), fill=(150, 115, 72, 255))
        d.rectangle((0, 30, 31, 31), fill=(150, 115, 72, 255))
        # "this side up" arrows and a fragile glass mark printed in dark brown ink
        ink = (82, 56, 30, 255)
        for x0 in (5, 21):
            d.line([(x0 + 3, 6), (x0 + 3, 12)], fill=ink)
            d.line([(x0, 9), (x0 + 3, 6), (x0 + 6, 9)], fill=ink)
        d.polygon([(13, 18), (19, 18), (17, 23), (15, 23)], outline=ink)
        d.line([(16, 23), (16, 26)], fill=ink)
        d.line([(14, 26), (18, 26)], fill=ink)
    return img


def kraft_paper():
    img = noise_fill(16, (196, 160, 112), 6, 20)
    px = img.load()
    for x in range(16):
        if x % 5 == 2:
            for y in range(16):
                px[x, y] = shade(px[x, y], 0.9)
    return img


def burlap():
    """32×32 woven sack cloth."""
    img = Image.new('RGBA', (32, 32))
    px = img.load()
    r = random.Random(21)
    for y in range(32):
        for x in range(32):
            warp = (x % 3 == 0)
            weft = (y % 3 == 0)
            base = 188 if (x // 3 + y // 3) % 2 else 172
            if warp and weft:
                base -= 30
            elif warp or weft:
                base -= 12
            n = r.uniform(-8, 8)
            px[x, y] = (clamp(base + n), clamp(base * 0.83 + n), clamp(base * 0.58 + n), 255)
    return img


def leather_tex():
    img = noise_fill(16, (126, 74, 40), 9, 30)
    d = ImageDraw.Draw(img)
    for x in range(1, 16, 2):   # stitching
        d.point((x, 1), fill=(220, 200, 160, 255))
        d.point((x, 14), fill=(220, 200, 160, 255))
    return img


def crate_tex(lid=False):
    """32×32 rough planks with dark nailed battens."""
    img = Image.new('RGBA', (32, 32))
    px = img.load()
    r = random.Random(40 + lid)
    for y in range(32):
        board = y // 8
        base = (164, 124, 78) if board % 2 == 0 else (150, 112, 70)
        for x in range(32):
            grain = math.sin(x * 0.6 + board * 2.1) * 6
            n = r.uniform(-7, 7) + grain
            c = tuple(clamp(b + n) for b in base) + (255,)
            if y % 8 == 0:
                c = shade(c, 0.6)
            px[x, y] = c
    d = ImageDraw.Draw(img)
    batten = (98, 68, 40, 255)
    if lid:
        d.rectangle((0, 14, 31, 17), fill=batten)
    else:
        d.line([(1, 1), (30, 30)], fill=batten, width=3)
        d.rectangle((0, 0, 2, 31), fill=batten)
        d.rectangle((29, 0, 31, 31), fill=batten)
    for (x, y) in ((1, 2), (30, 2), (1, 29), (30, 29), (15, 15)):
        d.point((x, y), fill=(60, 60, 64, 255))
    return img


def wicker():
    img = Image.new('RGBA', (32, 32))
    px = img.load()
    r = random.Random(55)
    for y in range(32):
        for x in range(32):
            band = (y // 4) % 2
            over = ((x // 4) + band) % 2 == 0
            base = 206 if over else 160
            edge = (y % 4 == 0) or (x % 4 == 0 and not over)
            if edge:
                base -= 40
            n = r.uniform(-8, 8)
            px[x, y] = (clamp(base + n), clamp(base * 0.82 + n), clamp(base * 0.46 + n), 255)
    return img


def cloth_tex():
    img = Image.new('RGBA', (16, 16))
    px = img.load()
    r = random.Random(60)
    for y in range(16):
        for x in range(16):
            v = 236 - (10 if (x + y) % 2 else 0) - (14 if y % 4 == 0 else 0) + r.uniform(-5, 5)
            px[x, y] = (clamp(v), clamp(v), clamp(v), 255)
    return img


def gift_tex():
    """Grayscale wrapping paper with a pattern of little stars (tinted by the dye colour)."""
    img = Image.new('RGBA', (16, 16), (225, 225, 225, 255))
    px = img.load()
    for (x, y) in ((3, 3), (11, 4), (6, 10), (13, 12), (1, 13)):
        for dx, dy in ((0, 0), (1, 0), (-1, 0), (0, 1), (0, -1)):
            px[(x + dx) % 16, (y + dy) % 16] = (255, 255, 255, 255)
    for x in range(16):
        for y in range(16):
            if (x + y * 3) % 11 == 0:
                px[x, y] = (196, 196, 196, 255)
    return img


def label_tex():
    img = Image.new('RGBA', (16, 16), (244, 238, 218, 255))
    d = ImageDraw.Draw(img)
    d.rectangle((0, 0, 15, 15), outline=(160, 130, 90, 255))
    d.point((1, 1), fill=(120, 100, 70, 255))
    return img


def wax_tex():
    img = Image.new('RGBA', (16, 16))
    px = img.load()
    for y in range(16):
        for x in range(16):
            r2 = (x - 7.5) ** 2 + (y - 7.5) ** 2
            c = (176, 30, 26) if r2 < 40 else (150, 22, 20)
            if 12 < r2 < 26:
                c = (120, 14, 14)
            px[x, y] = c + (255,)
    d = ImageDraw.Draw(img)
    d.line([(5, 9), (7, 5), (8, 8), (9, 5), (11, 9)], fill=(214, 70, 60, 255))   # embossed crown
    return img


def rope_tex():
    img = Image.new('RGBA', (16, 16))
    px = img.load()
    for y in range(16):
        for x in range(16):
            twist = ((x + y) // 2) % 2
            v = 220 if twist else 178
            px[x, y] = (v, v, v, 255)
    return img


def strap_tex():
    img = noise_fill(16, (150, 150, 150), 6, 70)
    d = ImageDraw.Draw(img)
    for x in range(0, 16, 3):
        d.point((x, 2), fill=(230, 230, 230, 255))
        d.point((x, 13), fill=(230, 230, 230, 255))
    return img


def tape_tex():
    img = noise_fill(16, (196, 158, 98), 4, 80)
    d = ImageDraw.Draw(img)
    d.line([(0, 0), (15, 0)], fill=(170, 135, 80, 255))
    d.line([(0, 15), (15, 15)], fill=(170, 135, 80, 255))
    return img


# ============================================================================================ item textures

def shipping_label():
    sp = gt.Sprite()
    sp.rect('paper', 2, 4, 13, 12, lambda x, y: 4 if y < 6 else 3)
    img = sp.render()
    d = ImageDraw.Draw(img)
    d.line([(4, 7), (11, 7)], fill=(90, 70, 40, 255))
    d.line([(4, 9), (9, 9)], fill=(90, 70, 40, 255))
    d.point((3, 5), fill=(60, 60, 60, 255))
    d.line([(1, 3), (3, 5)], fill=(200, 190, 160, 255))
    return img


def wax_seal_item():
    sp = gt.Sprite()
    sp.ellipse('red', 8, 9, 5.5, 5, lambda dx, dy: 3 - dy)
    img = sp.render()
    d = ImageDraw.Draw(img)
    d.line([(5, 10), (7, 7), (8, 9), (9, 7), (11, 10)], fill=(240, 120, 100, 255))
    return img


def gift_paper_item():
    """Grayscale paper roll; layer0 is tinted by the paper colour."""
    sp = gt.Sprite()
    sp.shape('cloth', lambda u, v: 2 <= u <= 14 and abs(v) <= 2.6, lambda u, v: 3.4 - v * 0.5)
    img = sp.render()
    px = img.load()
    for y in range(16):
        for x in range(16):
            r, g, b, a = px[x, y]
            if a and (x + y) % 5 == 0:
                px[x, y] = (255, 255, 255, 255)
    return img


def thermometer():
    """32×32: glass tube with a red column on a brass scale."""
    img = Image.new('RGBA', (32, 32), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    # brass backing plate, diagonal like a tool
    pts = [(6, 27), (9, 30), (29, 8), (26, 5)]
    d.polygon(pts, fill=(176, 132, 52, 255), outline=(92, 64, 20, 255))
    for i in range(6):
        x, y = 11 + i * 3, 23 - i * 3
        d.line([(x, y), (x + 1, y + 1)], fill=(92, 64, 20, 255))
    # glass tube
    d.line([(9, 25), (26, 8)], fill=(214, 236, 242, 255), width=3)
    d.line([(10, 24), (19, 15)], fill=(214, 40, 32, 255), width=1)
    d.ellipse((5, 24, 11, 30), fill=(200, 30, 26, 255), outline=(110, 14, 12, 255))
    d.point((7, 26), fill=(255, 150, 140, 255))
    d.line([(25, 8), (27, 6)], fill=(150, 170, 176, 255), width=2)
    return img


def textures():
    blocks = {'cardboard': cardboard(), 'cardboard_top': cardboard(True), 'paper': kraft_paper(), 'sack': burlap(), 'leather': leather_tex(),
              'crate': crate_tex(), 'crate_lid': crate_tex(True), 'wicker': wicker(), 'cloth': cloth_tex(), 'gift': gift_tex(), 'label': label_tex(),
              'wax': wax_tex(), 'rope': rope_tex(), 'strap': strap_tex(), 'tape': tape_tex()}
    for n, img in blocks.items():
        save(img, f'block/package/{n}.png')
    items = {'shipping_label': shipping_label(), 'wax_seal': wax_seal_item(), 'gift_paper': gift_paper_item(), 'thermometer': thermometer()}
    for n, img in items.items():
        save(img, f'item/{n}.png')
    return items


# ============================================================================================ models

DISPLAY_PACKAGE = {
    'gui': {'rotation': [30, 225, 0], 'translation': [0, 0, 0], 'scale': [0.625, 0.625, 0.625]},
    'ground': {'rotation': [0, 0, 0], 'translation': [0, 3, 0], 'scale': [0.3, 0.3, 0.3]},
    'fixed': {'rotation': [0, 0, 0], 'translation': [0, 0, 0], 'scale': [1, 1, 1]},
    'head': {'rotation': [0, 0, 0], 'translation': [0, 0, 0], 'scale': [1, 1, 1]},
    'thirdperson_righthand': {'rotation': [75, 45, 0], 'translation': [0, 2.5, 0], 'scale': [0.375, 0.375, 0.375]},
    'thirdperson_lefthand': {'rotation': [75, 45, 0], 'translation': [0, 2.5, 0], 'scale': [0.375, 0.375, 0.375]},
    'firstperson_righthand': {'rotation': [0, 45, 0], 'translation': [0, 0, 0], 'scale': [0.4, 0.4, 0.4]},
    'firstperson_lefthand': {'rotation': [0, 225, 0], 'translation': [0, 0, 0], 'scale': [0.4, 0.4, 0.4]},
}
DISPLAY_HEAVY = dict(DISPLAY_PACKAGE)
DISPLAY_HEAVY['thirdperson_righthand'] = {'rotation': [0, 0, 0], 'translation': [-4, 1, -2], 'scale': [0.6, 0.6, 0.6]}
DISPLAY_HEAVY['thirdperson_lefthand'] = {'rotation': [0, 0, 0], 'translation': [4, 1, -2], 'scale': [0.6, 0.6, 0.6]}


def models(items):
    for p in PACKAGES:
        write(f'models/block/{p}.json', {'textures': {'particle': PARTICLE[p]}})
        write(f'blockstates/{p}.json', {'variants': {'': {'model': f'realcraft:block/{p}'}}})
        write(f'models/item/{p}.json', {'parent': 'minecraft:builtin/entity', 'gui_light': 'side',
                                       'display': DISPLAY_HEAVY if p in HEAVY else DISPLAY_PACKAGE,
                                       'textures': {'particle': PARTICLE[p]}})
    for n in items:
        parent = 'minecraft:item/handheld' if n == 'thermometer' else 'minecraft:item/generated'
        write(f'models/item/{n}.json', {'parent': parent, 'textures': {'layer0': f'realcraft:item/{n}'}})


def heat_tint_indices():
    """Faces of 3D metal item models get tint index 0 so the temperature colour reaches them too."""
    names = [f'{m}_plate' for m in ('iron', 'gold')]
    for n in list(names):
        names.append(n + '_hot')
    for n in names:
        p = os.path.join(A, 'models/item', n + '.json')
        if not os.path.exists(p):
            continue
        m = json.load(open(p))
        for e in m.get('elements', []):
            for f in e['faces'].values():
                f['tintindex'] = 0
        write(f'models/item/{n}.json', m)


# ============================================================================================ data

def recipes():
    w, res = gd.working, gd.res
    c, s = 'carpenter_table', 'sewing_table'
    w('packaging/paper_bag', c, [('paper', 3)], res('realcraft:paper_bag', 2), None, 'press', 3, category='packaging')
    w('packaging/cardboard_box', c, [('paper', 4), ('realcraft:paper_pulp', 1)], 'realcraft:cardboard_box', None, 'press', 4, category='packaging')
    w('packaging/wooden_crate', c, [('#minecraft:planks', 6), ('iron_nugget', 2)], 'realcraft:wooden_crate', 'hammer', 'join', 8, category='packaging')
    w('packaging/packing_barrel', c, [('#minecraft:planks', 5), ('iron_ingot', 1)], 'realcraft:packing_barrel', 'hammer', 'join', 8, category='packaging')
    w('packaging/plank_bundle', c, [('#minecraft:wooden_slabs', 2), ('realcraft:cordage', 1)], 'realcraft:plank_bundle', None, 'bind', 3, category='packaging')
    w('packaging/log_bundle', c, [('#minecraft:logs', 1), ('realcraft:cordage', 2)], 'realcraft:log_bundle', None, 'bind', 3, category='packaging')
    w('packaging/ingot_bundle', c, [('#minecraft:planks', 2), ('realcraft:leather_strip', 2)], 'realcraft:ingot_bundle', None, 'bind', 3, category='packaging')
    w('packaging/cloth_sack', s, [('realcraft:cloth', 2), ('realcraft:thread', 1)], 'realcraft:cloth_sack', 'needle', 'sew', 5, category='packaging')
    w('packaging/leather_bag', s, [('realcraft:leather_panel', 3), ('iron_nugget', 1)], 'realcraft:leather_bag', 'needle', 'sew', 6, category='packaging')
    w('packaging/cloth_roll', s, [('stick', 1), ('realcraft:thread', 1)], 'realcraft:cloth_roll', None, 'bind', 2, category='packaging')
    w('packaging/wicker_basket', 'weaving_loom', [('stick', 4), ('wheat', 4)], 'realcraft:wicker_basket', None, 'weave', 5, category='packaging')
    w('packaging/shipping_label', c, [('paper', 1), ('string', 1)], res('realcraft:shipping_label', 4), 'knife', 'cut', 2, category='packaging')
    w('packaging/wax_seal', 'kitchen_table', [('honeycomb', 1), ('red_dye', 1)], res('realcraft:wax_seal', 4), None, 'mix', 3, category='packaging')
    for col in gd.COLORS:
        w(f'packaging/gift_paper_{col}', 'painter_table', [('paper', 2), (f'{col}_dye', 1)], res('realcraft:gift_paper', 2, {'realcraft:variant': col}),
          'brush', 'paint', 3, category='packaging')
    w('packaging/thermometer', 'mechanism_table', [('glass_pane', 1), ('copper_ingot', 1), ('redstone', 1)], 'realcraft:thermometer',
      'pincers', 'assemble', 6, category='mechanisms')


def tags():
    def add(path, values):
        p = os.path.join(D, path)
        cur = json.load(open(p)) if os.path.exists(p) else {'replace': False, 'values': []}
        for v in values:
            if v not in cur['values']:
                cur['values'].append(v)
        write(path, cur, D)
    add('minecraft/tags/block/mineable/axe.json', [f'realcraft:{p}' for p in PACKAGES if p != 'ingot_bundle'])
    add('minecraft/tags/block/mineable/pickaxe.json', ['realcraft:ingot_bundle'])


def loot():
    # drops are handled in code: a closed package drops whole, an open one spills its contents (never both)
    for p in PACKAGES:
        write(f'realcraft/loot_table/blocks/{p}.json', {'type': 'minecraft:block', 'pools': []}, D)


# ============================================================================================ lang

PKG_NAMES = {'paper_bag': ('Paper Bag', 'Бумажный пакет'), 'cloth_sack': ('Cloth Sack', 'Тканевый мешок'), 'leather_bag': ('Leather Bag', 'Кожаная сумка'),
             'cardboard_box': ('Cardboard Box', 'Картонная коробка'), 'wooden_crate': ('Wooden Crate', 'Деревянный ящик'),
             'packing_barrel': ('Packing Barrel', 'Бочка для перевозки'), 'wicker_basket': ('Wicker Basket', 'Плетёная корзина'),
             'plank_bundle': ('Plank Bundle', 'Связка досок'), 'log_bundle': ('Log Bundle', 'Связка брёвен'),
             'ingot_bundle': ('Ingot Bundle', 'Связка слитков'), 'cloth_roll': ('Cloth Roll', 'Рулон ткани')}
LANG = {
    'item.realcraft.shipping_label': ('Shipping Label', 'Транспортная бирка'),
    'item.realcraft.wax_seal': ('Wax Seal', 'Сургучная печать'),
    'item.realcraft.gift_paper': ('Gift Paper', 'Подарочная бумага'),
    'item.realcraft.gift_paper.colored': ('%s Gift Paper', 'Подарочная бумага: %s'),
    'item.realcraft.thermometer': ("Craftsman's Thermometer", 'Термометр ремесленника'),
    'item.realcraft.package.labelled': ('%s «%s»', '%s «%s»'),
    'item.realcraft.package.gift': ('Gift (%s)', 'Подарок (%s)'),
    'heat.realcraft.cold': ('cold', 'холодный'), 'heat.realcraft.warm': ('warm', 'тёплый'), 'heat.realcraft.hot': ('hot', 'горячий'),
    'heat.realcraft.glowing': ('red-hot', 'раскалённый'), 'heat.realcraft.white_hot': ('white-hot', 'очень горячий'),
    'tooltip.realcraft.heat_stage': ('Temperature: %s°C (%s)', 'Температура: %s°C (%s)'),
    'tooltip.realcraft.overheated': ('Overheated — forges into lower quality', 'Перегрет — качество изделия будет ниже'),
    'tooltip.realcraft.burn_limit': ('Overheats above %s°C', 'Перегревается выше %s°C'),
    'tooltip.realcraft.thermometer': ('Hold to read stations, smelters and fires; RMB for details', 'Держите в руке — показывает температуру станций, печей и огня; ПКМ — подробно'),
    'thermometer.realcraft.block': ('%s: %s', '%s: %s'),
    'thermometer.realcraft.piece': ('  ·  hottest piece: %s %s (%s)', '  ·  заготовка: %s %s (%s)'),
    'thermometer.realcraft.hand': ('In hand: %s %s', 'В руке: %s %s'),
    'thermometer.realcraft.air': ('Air %s, cooling ×%s', 'Воздух %s, остывание ×%s'),
    'message.realcraft.package_empty': ('Put something in first', 'Сначала положите что-нибудь внутрь'),
    'message.realcraft.package_hot': ('Too hot — it would burn the packaging', 'Слишком горячо — упаковка загорится'),
    'message.realcraft.package_nested': ("Packages and containers with something inside can't be packed", 'Нельзя упаковать упаковку или контейнер с содержимым'),
    'message.realcraft.package_refuses': ("This doesn't belong in here", 'Это сюда не подходит'),
    'message.realcraft.package_full': ('Full', 'Места нет'),
    'message.realcraft.package_need_hammer': ('Sneak + RMB with a hammer to nail the lid', 'Shift + ПКМ молотком — заколотить крышку'),
    'message.realcraft.package_need_tie': ('Sneak + RMB with string, cordage or a strap to tie it', 'Shift + ПКМ нитью, бечёвкой или ремешком — обвязать'),
    'message.realcraft.package_need_wrap': ('Sneak + RMB with paper to fold and tape it', 'Shift + ПКМ бумагой — закрыть и заклеить'),
    'message.realcraft.package_need_cover': ('Sneak + RMB with cloth to cover it', 'Shift + ПКМ тканью — накрыть'),
    'message.realcraft.package_closed': ('Packed', 'Упаковано'),
    'message.realcraft.package_open_hand': ('RMB with an empty hand to open', 'ПКМ пустой рукой — открыть'),
    'message.realcraft.package_open_cut': ('Cut it open with a knife or shears', 'Разрежьте ножом или ножницами'),
    'message.realcraft.package_open_pry': ('Pry the lid off with a hammer', 'Подденьте крышку молотком'),
    'message.realcraft.package_sealed': ('Sealed with wax', 'Опечатано сургучом'),
    'message.realcraft.package_sealed_already': ('Already sealed', 'Уже опечатано'),
    'message.realcraft.package_seal_broken': ('The seal is broken', 'Пломба сорвана'),
    'message.realcraft.package_no_gift': ("Bundles and rolls can't be gift wrapped", 'Связки и рулоны в подарочную бумагу не заворачиваются'),
    'message.realcraft.cargo_loaded': ('Cargo loaded (Sneak + RMB with an empty hand to unload)', 'Груз погружен (Shift + ПКМ пустой рукой — снять)'),
    'tooltip.realcraft.package.open': ('Open · %s slots', 'Открыта · %s ячеек'),
    'tooltip.realcraft.package.closed': ('Packed · %s slots', 'Упакована · %s ячеек'),
    'tooltip.realcraft.package.gift_hidden': ('A gift — the contents are a surprise', 'Подарок — содержимое секрет'),
    'tooltip.realcraft.package.more': ('…and %s more', '…и ещё %s'),
    'tooltip.realcraft.package.from': ('From: %s', 'От: %s'),
    'tooltip.realcraft.package.to': ('To: %s', 'Кому: %s'),
    'tooltip.realcraft.package.sealed': ('Sealed by %s', 'Опечатано: %s'),
    'tooltip.realcraft.package.seal_broken': ('Seal of %s broken!', 'Пломба (%s) сорвана!'),
    'tooltip.realcraft.package.heavy': ('Heavy when full: carried with both hands', 'Тяжёлая с грузом: несут двумя руками'),
    'tooltip.realcraft.package.hint.open': ('Place it, RMB items in, Sneak+RMB to close', 'Поставьте, ПКМ — положить, Shift+ПКМ — закрыть'),
    'tooltip.realcraft.package.hint.closed': ('Place to open in the world; Sneak+RMB a boat or minecart to load', 'Поставьте, чтобы распаковать; Shift+ПКМ по лодке/вагонетке — погрузить'),
    'gui.realcraft.package_label': ('Shipping label', 'Транспортная бирка'),
    'gui.realcraft.package_label.text': ('Contents / title', 'Содержимое / надпись'),
    'gui.realcraft.package_label.to': ('Recipient', 'Получатель'),
    'gui.realcraft.package_label.from': ('Sender: %s', 'Отправитель: %s'),
    'gui.realcraft.package_label.stick': ('Stick on', 'Наклеить'),
}
LANG.update({
    'minigame.realcraft.title': ('Craftsmanship', 'Мастерство'),
    'minigame.realcraft.aim': ('Aim at the centre and strike!', 'Наведите в центр и бейте!'),
    'minigame.realcraft.timing': ('Strike in the green zone!', 'Бейте в зелёной зоне!'),
    'minigame.realcraft.stroke': ('Follow the guide!', 'Ведите за направляющей!'),
    'minigame.realcraft.hint.aim': ('Move the mouse — the tool sways in your hand · LMB / Space — strike · Esc — stop',
                                    'Мышь — ведите инструмент (рука покачивается) · ЛКМ / Пробел — удар · Esc — выйти'),
    'minigame.realcraft.hint.timing': ('LMB / Space when the marker is in the green · Esc — stop', 'ЛКМ / Пробел, когда метка в зелёной зоне · Esc — выйти'),
    'minigame.realcraft.hint.stroke': ('Move the mouse left and right with the green guide · Esc — stop', 'Ведите мышью влево-вправо вместе с зелёной меткой · Esc — выйти'),
    'minigame.realcraft.perfect': ('Perfect!', 'Идеально!'),
    'minigame.realcraft.good': ('Good', 'Хорошо'),
    'minigame.realcraft.ok': ('Off target', 'Неточно'),
    'minigame.realcraft.miss': ('Miss', 'Мимо'),
    'minigame.realcraft.combo': ('Streak ×%s', 'Серия ×%s'),
    'minigame.realcraft.done': ('Done!', 'Готово!'),
    'minigame.realcraft.points': ('Hit the weak spots!', 'Бейте по слабым точкам!'),
    'minigame.realcraft.circle': ('Keep a steady pace!', 'Держите ровный темп!'),
    'minigame.realcraft.trace': ('Stitch the seam!', 'Прошейте шов!'),
    'minigame.realcraft.pressure': ('Press evenly!', 'Давите ровно!'),
    'minigame.realcraft.hint.points': ('LMB when the ring closes on the white circle · Esc — stop', 'ЛКМ, когда кольцо сойдётся с белым кругом · Esc — выйти'),
    'minigame.realcraft.hint.circle': ('Circle the mouse around the centre — the ring turns green at the right pace · Esc — stop',
                                       'Крутите мышью вокруг центра — кольцо зелёное, когда темп верный · Esc — выйти'),
    'minigame.realcraft.hint.trace': ('LMB on each stitch point in order · Esc — stop', 'ЛКМ по каждой точке шва по порядку · Esc — выйти'),
    'minigame.realcraft.hint.pressure': ('Hold LMB / Space to press — keep the pointer in the green, don\'t overheat · Esc — stop',
                                         'Держите ЛКМ / Пробел — давление в зелёной зоне, не перегрейте · Esc — выйти'),
    'minigame.realcraft.summary': ('Accuracy %s%% · best streak %s', 'Точность %s%% · лучшая серия %s'),
})
for k, (e, r) in PKG_NAMES.items():
    LANG[f'block.realcraft.{k}'] = (e, r)
    LANG[f'item.realcraft.{k}'] = (e, r)


def generate(assets_root, data_root, vanilla_root):
    global A, D, V
    A = os.path.join(assets_root, 'realcraft')
    D = data_root
    V = vanilla_root
    gd.D = data_root
    items = textures()
    models(items)
    heat_tint_indices()
    recipes()
    tags()
    loot()
    return list(items) + PACKAGES
