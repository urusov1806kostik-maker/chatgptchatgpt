"""Procedural Vanilla+ pixel art for RealCraft (16x16 items, a few block textures, particles, GUI).

Tools are drawn in vanilla orientation (handle bottom-left, head top-right) by rasterising simple shapes
in a (u, v) frame along the diagonal, then shaded and outlined like vanilla sprites.
"""
import math
import os
from PIL import Image, ImageDraw

OUT = None
VANILLA = None

PAL = {
    'iron':    [(0x2e, 0x2e, 0x2e), (0x5d, 0x5d, 0x5d), (0x96, 0x96, 0x96), (0xc9, 0xc9, 0xc9), (0xf2, 0xf2, 0xf2)],
    'gold':    [(0x4a, 0x2c, 0x00), (0xa1, 0x5b, 0x0d), (0xe3, 0xa6, 0x12), (0xfb, 0xe3, 0x4f), (0xff, 0xfc, 0xb0)],
    'diamond': [(0x0b, 0x33, 0x2f), (0x14, 0x8f, 0x86), (0x2b, 0xd9, 0xbd), (0x8c, 0xf5, 0xe0), (0xd8, 0xff, 0xf7)],
    'stone':   [(0x2f, 0x2f, 0x2f), (0x55, 0x55, 0x55), (0x76, 0x76, 0x76), (0x93, 0x93, 0x93), (0xac, 0xac, 0xac)],
    'flint':   [(0x14, 0x14, 0x16), (0x2c, 0x2c, 0x30), (0x45, 0x45, 0x4a), (0x63, 0x63, 0x68), (0x84, 0x84, 0x8a)],
    'bone':    [(0x5c, 0x55, 0x47), (0xa8, 0x9f, 0x86), (0xcf, 0xc8, 0xb1), (0xe6, 0xe1, 0xcf), (0xfa, 0xf8, 0xf0)],
    'wood':    [(0x33, 0x22, 0x0e), (0x5e, 0x40, 0x1d), (0x86, 0x60, 0x2f), (0xa8, 0x82, 0x46), (0xc6, 0xa2, 0x63)],
    'darkwood':[(0x24, 0x17, 0x0a), (0x45, 0x2e, 0x15), (0x63, 0x44, 0x22), (0x7d, 0x5a, 0x30), (0x96, 0x72, 0x45)],
    'clay':    [(0x55, 0x5b, 0x6b), (0x82, 0x88, 0x99), (0x9e, 0xa4, 0xb5), (0xb5, 0xbb, 0xca), (0xcc, 0xd1, 0xdd)],
    'terracotta': [(0x4f, 0x25, 0x14), (0x8a, 0x44, 0x26), (0xb0, 0x5f, 0x37), (0xc9, 0x7a, 0x4f), (0xdd, 0x98, 0x6c)],
    'leather': [(0x3d, 0x1f, 0x10), (0x6e, 0x3a, 0x1c), (0x95, 0x55, 0x2c), (0xb3, 0x6e, 0x3e), (0xc8, 0x88, 0x55)],
    'dough':   [(0x7a, 0x62, 0x3c), (0xbf, 0xa0, 0x6e), (0xdc, 0xc3, 0x93), (0xec, 0xda, 0xb2), (0xf7, 0xec, 0xd2)],
    'flour':   [(0x8a, 0x84, 0x78), (0xc9, 0xc4, 0xb8), (0xe3, 0xdf, 0xd5), (0xf1, 0xee, 0xe7), (0xff, 0xff, 0xff)],
    'cloth':   [(0x6b, 0x6b, 0x66), (0xb0, 0xb0, 0xa8), (0xd6, 0xd6, 0xcf), (0xe9, 0xe9, 0xe3), (0xfa, 0xfa, 0xf6)],
    'fiber':   [(0x1f, 0x3d, 0x10), (0x35, 0x63, 0x1c), (0x4f, 0x8a, 0x2a), (0x6f, 0xab, 0x3c), (0x95, 0xc9, 0x57)],
    'rope':    [(0x4a, 0x36, 0x1a), (0x82, 0x66, 0x38), (0xa8, 0x8a, 0x55), (0xc4, 0xa8, 0x70), (0xdb, 0xc5, 0x8e)],
    'pumpkin': [(0x5c, 0x2a, 0x05), (0xb0, 0x5a, 0x0c), (0xe0, 0x82, 0x15), (0xf0, 0xa4, 0x2e), (0xfa, 0xc8, 0x5a)],
    'emerald': [(0x05, 0x3a, 0x14), (0x0e, 0x7a, 0x2f), (0x17, 0xb8, 0x4c), (0x5a, 0xe8, 0x82), (0xc0, 0xff, 0xd2)],
    'hot':     [(0x5a, 0x0c, 0x02), (0xb3, 0x2a, 0x05), (0xf0, 0x6a, 0x10), (0xff, 0xb0, 0x30), (0xff, 0xf0, 0x9a)],
    'glass':   [(0x4b, 0x6f, 0x7a), (0x8f, 0xc3, 0xcf), (0xb9, 0xe2, 0xea), (0xd8, 0xf3, 0xf7), (0xff, 0xff, 0xff)],
    'paper':   [(0x7d, 0x76, 0x66), (0xb8, 0xb1, 0x9e), (0xd1, 0xcb, 0xb8), (0xe2, 0xdd, 0xcd), (0xf2, 0xef, 0xe4)],
    'red':     [(0x40, 0x08, 0x08), (0x82, 0x12, 0x12), (0xb3, 0x22, 0x22), (0xd6, 0x3c, 0x3c), (0xee, 0x6e, 0x6e)],
}

O = (2, 14)  # origin of the tool frame (bottom-left)
D = (1 / math.sqrt(2), -1 / math.sqrt(2))   # along handle
P = (1 / math.sqrt(2), 1 / math.sqrt(2))    # across handle


def uv(x, y):
    px, py = x + 0.5 - O[0], y + 0.5 - O[1]
    return px * D[0] + py * D[1], px * P[0] + py * P[1]


class Sprite:
    def __init__(self, size=16):
        self.n = size
        self.px = [[None] * size for _ in range(size)]   # (palette name, shade) or rgb tuple

    def shape(self, pal, test, shade=None):
        """test(u, v) -> bool; shade(u, v) -> 1..4"""
        for y in range(self.n):
            for x in range(self.n):
                u, v = uv(x, y)
                if test(u, v):
                    s = shade(u, v) if shade else 2
                    self.px[y][x] = (pal, max(1, min(4, int(round(s)))))

    def rect(self, pal, x0, y0, x1, y1, shade=2):
        for y in range(y0, y1 + 1):
            for x in range(x0, x1 + 1):
                if 0 <= x < self.n and 0 <= y < self.n:
                    s = shade(x, y) if callable(shade) else shade
                    self.px[y][x] = (pal, s)

    def ellipse(self, pal, cx, cy, rx, ry, shade=None):
        for y in range(self.n):
            for x in range(self.n):
                dx, dy = (x + 0.5 - cx) / rx, (y + 0.5 - cy) / ry
                if dx * dx + dy * dy <= 1:
                    s = shade(dx, dy) if shade else 2
                    self.px[y][x] = (pal, max(1, min(4, int(round(s)))))

    def set(self, x, y, pal, s):
        if 0 <= x < self.n and 0 <= y < self.n:
            self.px[y][x] = (pal, s)

    def raw(self, x, y, rgb):
        if 0 <= x < self.n and 0 <= y < self.n:
            self.px[y][x] = ('raw', rgb)

    def render(self, outline=True, bevel=True):
        img = Image.new('RGBA', (self.n, self.n), (0, 0, 0, 0))
        solid = [[c is not None for c in row] for row in self.px]
        edge = [[solid[y][x] and any(not (0 <= x + dx < self.n and 0 <= y + dy < self.n and solid[y + dy][x + dx])
                      for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1))) for x in range(self.n)] for y in range(self.n)]
        if bevel and outline:
            src = [row[:] for row in self.px]
            for y in range(self.n):
                for x in range(self.n):
                    c = src[y][x]
                    if c is None or c[0] == 'raw':
                        continue
                    pal, sh = c
                    if edge[y][x]:
                        continue
                    def empty(dx, dy):
                        xx, yy = x + dx, y + dy
                        return not (0 <= xx < self.n and 0 <= yy < self.n) or edge[yy][xx] or not solid[yy][xx]
                    if empty(-1, 0) or empty(0, -1):
                        sh = min(4, sh + 1)
                    elif empty(1, 0) or empty(0, 1):
                        sh = max(1, sh - 1)
                    if pal in ('iron', 'gold', 'diamond', 'emerald', 'glass') and sh >= 3 and (x * 7 + y * 3) % 11 == 0:
                        sh = 4
                    self.px[y][x] = (pal, sh)
        for y in range(self.n):
            for x in range(self.n):
                c = self.px[y][x]
                if c is None:
                    continue
                pal, s = c
                if pal == 'raw':
                    img.putpixel((x, y), tuple(s) + (255,) if len(s) == 3 else tuple(s))
                    continue
                if outline:
                    edge = any(not (0 <= x + dx < self.n and 0 <= y + dy < self.n and solid[y + dy][x + dx])
                               for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)))
                    if edge:
                        s = 0
                img.putpixel((x, y), PAL[pal][s] + (255,))
        return img


def lit(u, v):
    # light from top-left: v < 0 side is lighter
    return 2.6 - v * 0.55


def handle(sp, length, pal='wood', width=1.0, start=0.0):
    sp.shape(pal, lambda u, v: start <= u <= length and abs(v) <= width, lambda u, v: 2.5 - v * 1.2)


def save(img, path):
    full = os.path.join(OUT, path)
    os.makedirs(os.path.dirname(full), exist_ok=True)
    img.save(full)


# ---------------------------------------------------------------------------------------- tools

def hammer(mat):
    sp = Sprite()
    handle(sp, 11.5)
    sp.shape(mat, lambda u, v: 9.6 <= u <= 13.2 and -3.9 <= v <= 3.9, lambda u, v: 3.2 - (u - 9.6) * 0.45 - v * 0.15)
    sp.shape(mat, lambda u, v: 10.3 <= u <= 12.5 and -4.6 <= v <= 4.6 and abs(v) > 3.9, lambda u, v: 2)
    return sp.render()


def saw(mat):
    sp = Sprite()
    # D-grip wooden handle
    sp.shape('wood', lambda u, v: 0 <= u <= 4.2 and -1.8 <= v <= 1.4 and not (1.2 <= u <= 3 and -0.8 <= v <= 0.4), lambda u, v: 2.6 - v * 0.6)
    edge = lambda u: 3.6 - (u - 4.2) * 0.16
    sp.shape(mat, lambda u, v: 4.2 <= u <= 15.6 and -1.1 <= v <= edge(u), lambda u, v: 3.6 - v * 0.45)
    for y in range(16):
        for x in range(16):
            u, v = uv(x, y)
            if 4.6 <= u <= 15.6 and edge(u) - 1.0 <= v <= edge(u) and (x + y) % 2 == 0:
                sp.px[y][x] = None
    return sp.render()


def chisel(mat):
    sp = Sprite()
    handle(sp, 7, 'wood', 1.25)
    sp.shape(mat, lambda u, v: 7 <= u <= 15 and abs(v) <= (0.95 if u < 12.5 else 0.95 + (u - 12.5) * 0.45), lambda u, v: 3.2 - v * 0.9)
    sp.shape('iron' if mat != 'flint' else 'rope', lambda u, v: 6.3 <= u <= 7.8 and abs(v) <= 1.6, lambda u, v: 2.5)
    return sp.render()


def knife(mat):
    sp = Sprite()
    handle(sp, 6, 'darkwood' if mat != 'flint' else 'wood', 1.15)
    sp.shape(mat, lambda u, v: 6 <= u <= 15.6 and -0.9 <= v <= 2.8 * (1 - ((u - 6) / 10.0) ** 2), lambda u, v: 3.5 - v * 0.7)
    if mat != 'flint':
        sp.shape('iron', lambda u, v: 5.6 <= u <= 6.4 and abs(v) <= 1.7, lambda u, v: 2)
    else:
        sp.shape('rope', lambda u, v: 5.2 <= u <= 6.6 and abs(v) <= 1.1, lambda u, v: 3)
    return sp.render()


def plane(mat):
    sp = Sprite()
    sp.ellipse('wood', 8.5, 8.5, 6.2, 3.2, lambda dx, dy: 2.8 - dy * 1.2)
    # front knob & rear tote
    sp.ellipse('darkwood', 12.3, 5.8, 1.5, 1.6, lambda dx, dy: 3 - dy)
    sp.rect('darkwood', 3, 4, 5, 7, lambda x, y: 2 + (1 if y < 6 else 0))
    # iron blade and cap
    sp.rect(mat, 8, 5, 9, 11, lambda x, y: 3 if x == 8 else 2)
    sp.rect(mat, 7, 4, 10, 5, 3)
    return sp.render()


def drill(mat):
    sp = Sprite()
    handle(sp, 6, 'wood', 1.4)
    sp.shape('iron', lambda u, v: 6 <= u <= 8.2 and abs(v) <= 1.7, lambda u, v: 3 - v)
    sp.shape(mat, lambda u, v: 8 <= u <= 15.6 and abs(v) <= (1.05 if u < 14 else 1.05 - (u - 14) * 0.6),
             lambda u, v: 4 if int((u + v) * 1.3) % 2 == 0 else 2)
    return sp.render()


def bow_drill():
    sp = Sprite()
    # bow
    for t in range(0, 40):
        a = math.pi * (0.15 + 0.7 * t / 40)
        x, y = 8 + 6.5 * math.cos(a), 12 - 9 * math.sin(a)
        sp.set(int(x), int(y), 'wood', 2 if t % 3 else 3)
    for y in range(3, 13):
        sp.raw(int(8 + 6.5 * math.cos(math.pi * 0.15)) - 0, y, (0xe8, 0xe4, 0xd8))
    # spindle with flint tip
    for i in range(10):
        sp.set(4 + i // 3, 14 - i, 'wood', 3)
    sp.set(4, 15, 'flint', 2)
    sp.set(3, 15, 'flint', 3)
    return sp.render()


def needle(mat):
    sp = Sprite()
    sp.shape(mat, lambda u, v: 1.5 <= u <= 15.5 and abs(v) <= (0.8 if u < 13 else 0.8 - (u - 13) * 0.3) and not (2.6 <= u <= 3.6 and abs(v) < 0.3),
             lambda u, v: 3.4 - v * 1.2)
    # thread through the eye
    for i in range(6):
        sp.raw(2 + i // 2, 13 - i // 3 + (i % 2), (0xc0, 0x30, 0x30))
    return sp.render()


def rolling_pin():
    sp = Sprite()
    sp.shape('darkwood', lambda u, v: 0.5 <= u <= 3.2 and abs(v) <= 0.7, lambda u, v: 2.6 - v)
    sp.shape('wood', lambda u, v: 3 <= u <= 13 and abs(v) <= 2.1, lambda u, v: 3.4 - v * 0.7)
    sp.shape('darkwood', lambda u, v: 12.8 <= u <= 15.5 and abs(v) <= 0.7, lambda u, v: 2.6 - v)
    return sp.render()


def pestle():
    sp = Sprite()
    sp.shape('stone', lambda u, v: 1 <= u <= 14.5 and abs(v) <= 0.7 + 1.5 * (u / 14.5) ** 1.5, lambda u, v: 3.2 - v * 0.8)
    return sp.render()


def paint_brush():
    sp = Sprite()
    handle(sp, 8.5, 'darkwood', 0.9)
    sp.shape('iron', lambda u, v: 8.5 <= u <= 10.5 and abs(v) <= 1.1, lambda u, v: 3 - v)
    sp.shape('rope', lambda u, v: 10.5 <= u <= 13.6 and abs(v) <= 1.4, lambda u, v: 3 - v * 0.6)
    sp.shape('red', lambda u, v: 13.6 <= u <= 15.4 and abs(v) <= 1.3 - (u - 13.6) * 0.3, lambda u, v: 3 - v * 0.6)
    return sp.render()


def tongs(load=None):
    sp = Sprite()
    arm1 = lambda u: 1.9 - u * 0.17 if u < 10 else 0.2 + (u - 10) * 0.25
    sp.shape('iron', lambda u, v: 0.8 <= u <= 15 and abs(v - arm1(u)) <= 0.5, lambda u, v: 3 - v * 0.3)
    sp.shape('iron', lambda u, v: 0.8 <= u <= 15 and abs(v + arm1(u)) <= 0.5, lambda u, v: 2.2 - v * 0.3)
    sp.shape('iron', lambda u, v: 9.2 <= u <= 10.8 and abs(v) <= 0.9, lambda u, v: 4)
    if load:
        sp.shape(load, lambda u, v: 12 <= u <= 15.8 and abs(v) <= 1.0, lambda u, v: 3.6 - abs(v) * 1.2 - (u - 12) * 0.1)
    return sp.render()


def pincers():
    sp = Sprite()
    arm = lambda u: 2.0 - u * 0.2 if u < 9 else 0.15 + (u - 9) * 0.12
    sp.shape('red', lambda u, v: 0.8 <= u <= 6.5 and abs(abs(v) - arm(u)) <= 0.6, lambda u, v: 3 - v * 0.3)
    sp.shape('iron', lambda u, v: 6.5 <= u <= 13.5 and abs(abs(v) - arm(u)) <= 0.55, lambda u, v: 3 - v * 0.4)
    sp.shape('iron', lambda u, v: 8.4 <= u <= 9.8 and abs(v) <= 0.9, lambda u, v: 4)
    return sp.render()


def hatchet():
    sp = Sprite()
    handle(sp, 12)
    sp.shape('flint', lambda u, v: 8 <= u <= 13.6 and 0 <= v <= 5.2 - abs(u - 10.8) * 0.45, lambda u, v: 3.3 - (v * 0.3) - (u - 8.5) * 0.15)
    sp.shape('rope', lambda u, v: 9.5 <= u <= 11 and -1.2 <= v <= 0.9, lambda u, v: 3 if int(u * 2) % 2 else 2)
    return sp.render()


def book():
    sp = Sprite()
    sp.rect('leather', 3, 1, 13, 14, lambda x, y: 2 if x > 4 else 1)
    sp.rect('paper', 12, 2, 13, 14, lambda x, y: 3)
    sp.rect('leather', 3, 1, 4, 14, 3)
    # golden anvil emblem
    for (x, y) in [(7, 5), (8, 5), (9, 5), (10, 5), (11, 5), (8, 6), (9, 6), (10, 6), (9, 7), (8, 8), (9, 8), (10, 8)]:
        sp.set(x, y, 'gold', 3)
    sp.set(6, 5, 'gold', 2)
    for x in range(7, 12):
        sp.set(x, 11, 'gold', 2)
    return sp.render()

# ---------------------------------------------------------------------------------------- parts


def part(kind, mat):
    sp = Sprite()
    if kind == 'pickaxe_head':
        for y in range(16):
            for x in range(16):
                dx, dy = x + 0.5 - 8, y + 0.5 - 13
                r = math.hypot(dx, dy)
                if 8.2 <= r <= 10.4 and dy < -1.5:
                    sp.set(x, y, mat, 3 if r > 9.6 else 2)
        sp.rect(mat, 7, 3, 8, 6, 3)
    elif kind == 'axe_head':
        sp.shape(mat, lambda u, v: 4 <= u <= 13 and -1 <= v <= 6 - abs(u - 8.5) * 0.6, lambda u, v: 3.4 - (u - 5) * 0.2 - v * 0.15)
        sp.shape(mat, lambda u, v: 4 <= u <= 13 and -2 <= v <= -0.6, lambda u, v: 2)
    elif kind == 'shovel_head':
        sp.ellipse(mat, 9, 7, 4, 5, lambda dx, dy: 3 - dx * 0.8 - dy * 0.5)
        sp.rect(mat, 8, 11, 9, 14, 2)
    elif kind == 'hoe_head':
        sp.rect(mat, 3, 4, 12, 6, lambda x, y: 3 if y == 4 else 2)
        sp.rect(mat, 3, 6, 5, 10, lambda x, y: 2 if x > 3 else 3)
        sp.rect(mat, 11, 6, 12, 8, 2)
    elif kind == 'sword_blade':
        sp.shape(mat, lambda u, v: 3 <= u <= 15.5 and abs(v) <= (1.2 if u < 14 else 1.2 - (u - 14)), lambda u, v: 3.6 - v * 1.1)
        sp.shape('iron' if mat != 'iron' else 'stone', lambda u, v: 1.5 <= u <= 3 and abs(v) <= 0.6, lambda u, v: 2)
    elif kind == 'plate':
        sp.rect(mat, 2, 3, 13, 12, lambda x, y: 4 if (x + y) < 8 else 3 if (x + y) < 16 else 2)
        sp.rect(mat, 3, 13, 14, 13, 1)
        sp.rect(mat, 14, 4, 14, 13, 1)
    elif kind == 'shears_blade':
        sp.shape(mat, lambda u, v: 5 <= u <= 15 and -0.3 <= v <= 1.4 * (1 - (u - 5) / 11), lambda u, v: 3.4 - v)
        sp.ellipse(mat, 4.5, 11.5, 2.6, 2.6, lambda dx, dy: 2)
        sp.px[11][4] = None
        sp.px[11][5] = None
        sp.px[12][4] = None
    return sp.render()


def gem(mat, cut='round'):
    sp = Sprite()
    if cut == 'round':
        pts = [(8, 3), (13, 7), (8, 14), (3, 7)]
        for y in range(16):
            for x in range(16):
                cx, cy = x + 0.5, y + 0.5
                if cy >= 3 and cy <= 14:
                    if cy <= 7:
                        w = 2 + (cy - 3) * 1.25
                    else:
                        w = 7 * (1 - (cy - 7) / 7)
                    if abs(cx - 8) <= w:
                        facet = 4 if cy < 5.5 else (3 if (cx < 8) == (cy < 9) else 2)
                        sp.set(x, y, mat, facet)
    else:
        sp.rect(mat, 4, 3, 11, 12, lambda x, y: 4 if y < 5 else 3 if x < 7 else 2)
        sp.rect(mat, 5, 2, 10, 2, 3)
        sp.rect(mat, 5, 13, 10, 13, 2)
    return sp.render()


def blob(pal, w=5.5, h=4.2, cy=9.5, dots=None, flat=False):
    sp = Sprite()
    sp.ellipse(pal, 8, cy, w, h, lambda dx, dy: 3.2 - dy * 1.2 - dx * 0.4)
    if dots:
        for (x, y) in dots:
            sp.set(x, y, 'darkwood', 2)
    return sp.render()


def mound(pal):
    sp = Sprite()
    for y in range(16):
        for x in range(16):
            cx = x + 0.5 - 8
            top = 6 + (cx * cx) / 9
            if y + 0.5 >= top and y <= 13 and abs(cx) <= 7:
                sp.set(x, y, pal, 4 if y + 0.5 < top + 1.5 and cx < 1 else 3 if cx < 2 else 2)
    return sp.render()


def cookies():
    sp = Sprite()
    for (cx, cy) in [(5, 6), (11, 6), (8, 11)]:
        sp.ellipse('dough', cx, cy, 3, 2.5, lambda dx, dy: 3.2 - dy)
        sp.set(int(cx) - 1, int(cy) - 1, 'darkwood', 1)
        sp.set(int(cx) + 1, int(cy), 'darkwood', 1)
    return sp.render()


def bowl_of(pal):
    sp = Sprite()
    sp.ellipse('wood', 8, 9, 7, 5, lambda dx, dy: 2.5 - dy)
    sp.ellipse(pal, 8, 7.6, 5.4, 2.4, lambda dx, dy: 3.5 - dy)
    for x in range(2, 14):
        for y in range(11, 15):
            if sp.px[y][x] is not None:
                sp.set(x, y, 'wood', 1 if y > 12 else 2)
    return sp.render()


def slice_wedge(pal):
    sp = Sprite()
    for y in range(16):
        for x in range(16):
            cx, cy = x + 0.5, y + 0.5
            if 3 <= cy <= 13 and abs(cx - 8) <= (cy - 3) * 0.55 + 0.5:
                s = 4 if cy > 11.5 else 3 if cx < 8 else 2
                sp.set(x, y, pal if cy <= 11.5 else 'dough', s)
    return sp.render()


def pie(raw=True):
    sp = Sprite()
    sp.ellipse('dough', 8, 9, 7, 5, lambda dx, dy: 3 - dy)
    sp.ellipse('pumpkin' if raw else 'pumpkin', 8, 8.5, 5, 3.2, lambda dx, dy: 2.6 - dy)
    return sp.render()


def spool():
    sp = Sprite()
    sp.rect('wood', 3, 2, 12, 3, lambda x, y: 3)
    sp.rect('wood', 3, 12, 12, 13, lambda x, y: 2)
    sp.rect('cloth', 4, 4, 11, 11, lambda x, y: 4 if y % 2 == 0 else 3)
    sp.rect('cloth', 11, 4, 11, 11, 2)
    return sp.render()


def cloth():
    sp = Sprite()
    sp.rect('cloth', 2, 4, 13, 12, lambda x, y: 4 if (x // 2 + y // 2) % 2 == 0 else 3)
    sp.rect('cloth', 2, 12, 13, 13, 2)
    sp.rect('cloth', 13, 4, 14, 12, 1)
    return sp.render()


def panel():
    sp = Sprite()
    sp.rect('leather', 3, 3, 12, 12, lambda x, y: 3 if (x + y) < 12 else 2)
    for i in range(4, 12, 2):
        for (x, y) in [(i, 4), (i, 11), (4, i), (11, i)]:
            sp.set(x, y, 'cloth', 3)
    return sp.render()


def fiber():
    sp = Sprite()
    for k, off in enumerate([-3, 0, 3]):
        for y in range(2, 15):
            x = int(8 + off + math.sin(y * 0.6 + k) * 1.3)
            sp.set(x, y, 'fiber', 2 + (k % 2))
    return sp.render(outline=False)


def cordage():
    sp = Sprite()
    for y in range(16):
        for x in range(16):
            r = math.hypot(x + 0.5 - 8, y + 0.5 - 8)
            if 3.0 <= r <= 6.2:
                ang = math.atan2(y - 8, x - 8)
                sp.set(x, y, 'rope', 3 if int(ang * 3 + r) % 2 == 0 else 2)
    sp.rect('rope', 12, 11, 14, 12, 3)
    return sp.render()


def flint_blade():
    sp = Sprite()
    sp.shape('flint', lambda u, v: 2 <= u <= 15 and -0.8 <= v <= 2.6 * (1 - (u - 2) / 13), lambda u, v: 3.6 - v * 0.9 - (u % 3 < 1) * 0.7)
    return sp.render()


def clay_shape(kind, pal):
    sp = Sprite()
    if kind == 'brick':
        sp.rect(pal, 2, 6, 13, 11, lambda x, y: 3 if y == 6 else 2)
        sp.rect(pal, 3, 5, 14, 5, 4)
    elif kind == 'pot':
        sp.rect(pal, 3, 4, 12, 5, 3)
        for y in range(6, 14):
            w = 4.5 - (y - 6) * 0.25
            for x in range(16):
                if abs(x + 0.5 - 8) <= w:
                    sp.set(x, y, pal, 3 if x < 7 else 2)
    elif kind == 'vase':
        prof = {2: 2, 3: 1.5, 4: 1.5, 5: 2.5, 6: 3.8, 7: 4.5, 8: 4.8, 9: 4.6, 10: 4.0, 11: 3.2, 12: 2.6, 13: 3}
        for y, w in prof.items():
            for x in range(16):
                if abs(x + 0.5 - 8) <= w:
                    sp.set(x, y, pal, 3 if x < 7 else 2)
        if pal == 'terracotta':
            for x in range(3, 13):
                sp.set(x, 8, 'gold', 2)
    elif kind in ('bottle_mold', 'pane_mold', 'block_mold'):
        sp.rect(pal, 2, 4, 13, 12, lambda x, y: 3 if y < 6 else 2)
        if kind == 'bottle_mold':
            sp.rect(pal, 7, 5, 8, 6, 1)
            sp.rect(pal, 6, 7, 9, 10, 1)
        elif kind == 'pane_mold':
            sp.rect(pal, 4, 7, 11, 8, 1)
        else:
            sp.rect(pal, 5, 6, 10, 10, 1)
    return sp.render()


def molten():
    sp = Sprite()
    sp.ellipse('hot', 8, 10, 6, 4, lambda dx, dy: 3.6 - dy * 0.8 - abs(dx) * 0.6)
    sp.ellipse('hot', 8, 6.5, 2.5, 2.5, lambda dx, dy: 4)
    return sp.render()


def hot_tint(img):
    """Glowing version of an item texture."""
    out = img.copy().convert('RGBA')
    px = out.load()
    for y in range(out.height):
        for x in range(out.width):
            r, g, b, a = px[x, y]
            if a == 0:
                continue
            lum = (r * 0.3 + g * 0.59 + b * 0.11) / 255
            nr = int(min(255, 215 + lum * 45))
            ng = int(min(255, 175 + lum * 85))
            nb = int(min(255, 95 + lum * 150))
            px[x, y] = (nr, ng, nb, a)
    return out


def particle_spark(i):
    img = Image.new('RGBA', (8, 8), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    r = [3, 2, 2, 1][i]
    d.ellipse((4 - r, 4 - r, 3 + r, 3 + r), fill=(255, 255, 255, 255))
    img.putpixel((3, 3), (255, 255, 255, 255))
    return img


def particle_steam(i):
    img = Image.new('RGBA', (8, 8), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    r = [2, 3, 3, 4][i]
    d.ellipse((4 - r, 4 - r, 3 + r, 3 + r), fill=(255, 255, 255, 200))
    if r >= 3:
        d.ellipse((2, 2, 4, 4), fill=(255, 255, 255, 255))
    return img


def vanilla(path):
    return Image.open(os.path.join(VANILLA, 'assets/minecraft/textures', path)).convert('RGBA')


def derive_grid_top(base, line=(0x4a, 0x33, 0x18), marks=None):
    """Assembly workbench top: planks with a carved 3x3 grid."""
    img = vanilla(base).copy()
    px = img.load()
    for i in range(16):
        for c in (0, 5, 10, 15):
            px[c, i] = line + (255,)
            px[i, c] = line + (255,)
    return img


def mechanism_top():
    img = vanilla('block/smooth_stone.png').copy()
    px = img.load()
    for i in range(16):
        for c in (0, 5, 10, 15):
            px[c, i] = (0x55, 0x55, 0x55, 255)
            px[i, c] = (0x55, 0x55, 0x55, 255)
    for (x, y) in [(2, 2), (3, 2), (3, 3), (3, 4), (7, 7), (8, 7), (12, 12), (12, 13), (13, 13), (7, 12), (7, 13), (12, 2), (13, 3)]:
        px[x, y] = (0xc0, 0x10, 0x10, 255)
    return img


def sewing_top():
    img = Image.new('RGBA', (16, 16))
    px = img.load()
    for y in range(16):
        for x in range(16):
            n = ((x * 7 + y * 13) % 5)
            px[x, y] = (0x2e + n * 2, 0x5c + n * 3, 0x3a + n * 2, 255)
    for i in range(1, 15, 2):
        for (x, y) in [(i, 1), (i, 14), (1, i), (14, i)]:
            px[x, y] = (0xe8, 0xd8, 0x9a, 255)
    return img


def coals(lit):
    img = Image.new('RGBA', (16, 16))
    px = img.load()
    import random
    rnd = random.Random(7)
    for y in range(16):
        for x in range(16):
            v = rnd.random()
            if lit:
                if v < 0.35:
                    c = (0xff, 0xa0 + int(v * 150), 0x20, 255)
                elif v < 0.7:
                    c = (0xd0, 0x3a, 0x08, 255)
                else:
                    c = (0x3a, 0x1a, 0x10, 255)
            else:
                g = 0x18 + int(v * 0x22)
                c = (g, g, g + 4, 255)
            px[x, y] = c
    return img


def saw_blade():
    img = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    px = img.load()
    for y in range(16):
        for x in range(16):
            dx, dy = x + 0.5 - 8, y + 0.5 - 8
            r = math.hypot(dx, dy)
            ang = math.atan2(dy, dx)
            tooth = 6.4 + 1.3 * ((ang * 12 / (2 * math.pi)) % 1)
            if r <= tooth:
                g = 0xb8 if r < 5 else 0x96
                if r < 1.3:
                    g = 0x50
                px[x, y] = (g, g, g + 6, 255)
    return img


def loom_warp():
    img = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    px = img.load()
    for y in range(16):
        for x in range(0, 16, 2):
            px[x, y] = (0xee, 0xea, 0xe0, 255)
    for x in range(16):
        px[x, 9] = (0x9a, 0x6a, 0x3a, 255)  # shuttle line
    return img


def vase_block():
    img = vanilla('block/terracotta.png').copy()
    px = img.load()
    for x in range(16):
        for y in (3, 4, 11):
            px[x, y] = (0xe0, 0xb0, 0x50, 255)
        if x % 4 == 1:
            px[x, 7] = (0x4a, 0x2a, 0x1a, 255)
            px[x, 8] = (0x4a, 0x2a, 0x1a, 255)
    return img


def book_gui():
    """512x256 sheet: a 300x190 open book in the vanilla parchment style."""
    W, H = 300, 190
    img = Image.new('RGBA', (512, 256), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    cover = (0x6b, 0x3a, 0x1c, 255)
    cover_dark = (0x45, 0x24, 0x10, 255)
    d.rounded_rectangle((0, 0, W - 1, H - 1), radius=6, fill=cover, outline=cover_dark, width=2)
    for i, (x0, x1) in enumerate([(8, 148), (152, 292)]):
        d.rectangle((x0, 6, x1, H - 7), fill=(0xf3, 0xe7, 0xc8, 255), outline=(0xc9, 0xb2, 0x83, 255))
    # page texture & shading toward the spine
    px = img.load()
    import random
    rnd = random.Random(3)
    for y in range(7, H - 7):
        for x in range(9, 292):
            if 148 < x < 152:
                continue
            r, g, b, a = px[x, y]
            n = rnd.randint(-5, 5)
            dist = min(abs(x - 150), 30)
            shade = int((30 - dist) * 1.2)
            px[x, y] = (max(0, r + n - shade), max(0, g + n - shade), max(0, b + n - shade - 2), 255)
    d.line((150, 6, 150, H - 7), fill=(0x8a, 0x6a, 0x3c, 255), width=3)
    # ruled headers
    d.line((16, 29, 142, 29), fill=(0xb8, 0x9c, 0x6a, 255))
    d.line((160, 74, 286, 74), fill=(0xb8, 0x9c, 0x6a, 255))
    # corner ornaments
    for (cx, cy) in [(4, 4), (W - 5, 4), (4, H - 5), (W - 5, H - 5)]:
        d.ellipse((cx - 3, cy - 3, cx + 3, cy + 3), fill=(0xd4, 0xa8, 0x3c, 255))
    return img


def logo():
    img = Image.new('RGBA', (128, 128), (0, 0, 0, 0))
    big = hammer('iron').resize((96, 96), Image.NEAREST)
    img.paste(big, (16, 16), big)
    return img


def generate(out_assets, vanilla_root):
    global OUT, VANILLA
    OUT = out_assets
    VANILLA = vanilla_root
    T = 'realcraft/textures/'
    tools = {
        'stone_hammer': hammer('stone'), 'iron_hammer': hammer('iron'), 'diamond_hammer': hammer('diamond'),
        'iron_saw': saw('iron'), 'diamond_saw': saw('diamond'),
        'flint_chisel': chisel('flint'), 'iron_chisel': chisel('iron'), 'diamond_chisel': chisel('diamond'),
        'flint_knife': knife('flint'), 'iron_knife': knife('iron'), 'diamond_knife': knife('diamond'),
        'iron_plane': plane('iron'), 'diamond_plane': plane('diamond'),
        'bow_drill': bow_drill(), 'iron_drill': drill('iron'), 'diamond_drill': drill('diamond'),
        'bone_needle': needle('bone'), 'iron_needle': needle('iron'),
        'rolling_pin': rolling_pin(), 'stone_pestle': pestle(), 'paint_brush': paint_brush(),
        'smithing_tongs': tongs(), 'smithing_tongs_loaded_cold': tongs('iron'), 'smithing_tongs_loaded_hot': tongs('hot'),
        'iron_pincers': pincers(), 'flint_hatchet': hatchet(), 'craftsmans_book': book(),
    }
    items = dict(tools)
    items.update({
        'plant_fiber': fiber(), 'cordage': cordage(), 'flint_blade': flint_blade(),
        'flour': mound('flour'), 'dough': blob('dough'), 'flat_dough': blob('dough', 6.8, 2.6, 10),
        'cookie_dough': blob('dough', dots=[(6, 8), (9, 10), (10, 7), (7, 11)]), 'raw_cookies': cookies(),
        'cake_batter': bowl_of('flour'), 'pumpkin_slice': slice_wedge('pumpkin'), 'raw_pumpkin_pie': pie(),
        'thread': spool(), 'cloth': cloth(), 'leather_panel': panel(), 'paper_pulp': blob('paper', 5.5, 4, 9.5),
        'cut_diamond': gem('diamond'), 'cut_emerald': gem('emerald', 'step'),
        'unfired_brick': clay_shape('brick', 'clay'), 'unfired_flower_pot': clay_shape('pot', 'clay'),
        'unfired_vase': clay_shape('vase', 'clay'), 'unfired_bottle_mold': clay_shape('bottle_mold', 'clay'),
        'unfired_pane_mold': clay_shape('pane_mold', 'clay'), 'unfired_block_mold': clay_shape('block_mold', 'clay'),
        'bottle_mold': clay_shape('bottle_mold', 'terracotta'), 'pane_mold': clay_shape('pane_mold', 'terracotta'),
        'block_mold': clay_shape('block_mold', 'terracotta'), 'molten_glass': molten(),
        'iron_plate': part('plate', 'iron'), 'gold_plate': part('plate', 'gold'), 'iron_shears_blade': part('shears_blade', 'iron'),
    })
    for m in ('iron', 'gold', 'stone'):
        for p in ('pickaxe_head', 'axe_head', 'shovel_head', 'hoe_head', 'sword_blade'):
            items[f'{m}_{p}'] = part(p, m)
    hot = {}
    for name in ['iron_plate', 'gold_plate', 'iron_shears_blade', 'molten_glass'] + \
                [f'{m}_{p}' for m in ('iron', 'gold') for p in ('pickaxe_head', 'axe_head', 'shovel_head', 'hoe_head', 'sword_blade')]:
        hot[name + '_hot'] = hot_tint(items[name])
    items.update(hot)
    for v in ('iron_ingot', 'gold_ingot', 'copper_ingot'):
        save(hot_tint(vanilla(f'item/{v}.png')), f'{T}item/hot/{v}_hot.png')
    for name, img in items.items():
        save(img, f'{T}item/{name}.png')
    blocks = {
        'assembly_top': derive_grid_top('block/oak_planks.png'),
        'mechanism_top': mechanism_top(),
        'sewing_top': sewing_top(),
        'forge_coals': coals(False), 'forge_coals_lit': coals(True),
        'saw_blade': saw_blade(), 'loom_warp': loom_warp(), 'ceramic_vase': vase_block(),
    }
    for name, img in blocks.items():
        save(img, f'{T}block/{name}.png')
    for i in range(4):
        save(particle_spark(i), f'{T}particle/spark_{i}.png')
        save(particle_steam(i), f'{T}particle/steam_{i}.png')
    save(particle_spark(1), f'{T}particle/ember.png')
    save(book_gui(), f'{T}gui/craftsmans_book.png')
    return items, logo()
