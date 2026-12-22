"""Draws the icon and banner of all four Heirloom mods (direction A, block version, tree-style icon).

Run from anywhere: python make_series.py. Orchards uses the mod's own textures (copies in art/);
the other three are drawn here, so no game textures from anyone else are used.
"""
import random

from PIL import Image, ImageDraw

from make_almanac_blocks import banner, cuboid, face, icon, tree
from make_directions import GLYPHS, HERE, ICON, font

GLYPHS.update({
    "F": "11111 10000 10000 11110 10000 10000 10000",
    "K": "10001 10010 10100 11000 10100 10010 10001",
    "N": "10001 11001 11001 10101 10011 10011 10001",
    "P": "11110 10001 10001 11110 10000 10000 10000",
    "T": "11111 00100 00100 00100 00100 00100 00100",
    "U": "10001 10001 10001 10001 10001 10001 01110",
})


def noise(base, spread=10, seed=1, size=(16, 16)):
    rnd = random.Random(seed)
    im = Image.new("RGBA", size)
    for y in range(size[1]):
        for x in range(size[0]):
            n = rnd.randint(-spread, spread)
            im.putpixel((x, y), tuple(max(0, min(255, c + n)) for c in base) + (255,))
    return im


def paint(base, rects, **kw):
    """A speckled texture with flat rectangles (box, color) painted on it."""
    im = noise(base, **kw)
    d = ImageDraw.Draw(im)
    for box, color in rects:
        d.rectangle(box, fill=color)
    return im


class World:
    """Boxes and crossed plant sprites, drawn back to front in isometric view."""

    def __init__(self):
        self.things = []

    def box(self, lo, size, up, south=None, east=None, order=None):
        hi = tuple(a + b for a, b in zip(lo, size))
        depth = sum((a + b) / 2 for a, b in zip(lo, hi)) if order is None else order
        self.things.append((depth, "box", lo, hi, (up, south or up, east or south or up)))

    def plant(self, x, y, z, sprite, height):
        self.things.append((x + y + z + height / 2, "plant", (x, y, z), height, sprite))

    def render(self, unit):
        size = unit * 24
        layer = Image.new("RGBA", (size, size))
        proj = lambda x, y, z: (size / 2 + (x - z) * unit, size * .6 + (x + z) * unit / 2 - y * unit)
        for item in sorted(self.things, key=lambda t: t[0]):
            if item[1] == "box":
                cuboid(layer, proj, *item[2:])
                continue
            (x, y, z), height, sprite = item[2:]
            for a, b in (((x - .45, z), (x + .45, z)), ((x, z + .45), (x, z - .45))):
                o = proj(a[0], y + height, a[1])
                top = proj(b[0], y + height, b[1])
                low = proj(a[0], y, a[1])
                face(layer, sprite, o, (top[0] - o[0], top[1] - o[1]), (low[0] - o[0], low[1] - o[1]), 1.0)
        return layer.crop(layer.getbbox())


DIRT = noise((122, 86, 56), 14, 4)
GRASS_TOP = noise((104, 160, 60), 14, 2)
GRASS_SIDE = paint((122, 86, 56), [((0, 0, 15, 3), (96, 148, 56)), ((1, 4, 2, 5), (96, 148, 56)),
                                    ((7, 4, 9, 4), (96, 148, 56)), ((12, 4, 12, 6), (96, 148, 56))], seed=5)
FARM_TOP = paint((96, 64, 40), [((x, 0, x + 1, 15), (66, 42, 26)) for x in (2, 7, 12)], seed=3)


def sprite(draw_on):
    im = Image.new("RGBA", (16, 16))
    draw_on(ImageDraw.Draw(im))
    return im


def wheat(d):
    for x, top in ((1, 4), (4, 1), (7, 3), (10, 0), (13, 2)):
        d.line((x + 1, 15, x + 1, top + 5), fill=(166, 138, 48))
        d.rectangle((x, top, x + 2, top + 5), fill=(232, 190, 66))
        for y in range(top + 1, top + 6, 2):
            d.point((x, y), fill=(176, 130, 38))
            d.point((x + 2, y - 1), fill=(252, 222, 112))


def tomato(d):
    d.line((8, 15, 8, 1), fill=(122, 92, 50))
    for x, y in ((3, 3), (9, 2), (2, 8), (10, 7), (5, 11), (9, 12), (5, 5)):
        d.rectangle((x, y, x + 4, y + 2), fill=(62, 132, 46))
        d.point((x + 1, y), fill=(112, 180, 66))
    for x, y in ((3, 5), (10, 4), (4, 10), (10, 10)):
        d.rectangle((x, y, x + 2, y + 2), fill=(206, 46, 36))
        d.point((x, y), fill=(250, 126, 96))


def field(kind, unit):
    """A 3x3 bed of tilled soil with one crop, or wheat and tomatoes by rows."""
    w = World()
    crops = {"wheat": sprite(wheat), "tomato": sprite(tomato)}
    for x in range(3):
        for z in range(3):
            w.box((x - .5, 0, z - .5), (1, 1, 1), FARM_TOP, DIRT, order=-20 + x + z)
            crop = kind if kind != "mixed" else ("tomato" if x == 2 else "wheat")
            w.plant(x, 1, z, crops[crop], 1.15)
    return w.render(unit)


def pasture(w, cells):
    for x in range(cells):
        for z in range(cells):
            w.box((x, 0, z), (1, 1, 1), GRASS_TOP, GRASS_SIDE, order=-40 + x + z)


def legs(w, spots, width, height, tex):
    for x, z in spots:
        w.box((x, 1, z), (width, height, width), tex)


def cow(unit):
    """A shaggy highland cow, facing front right."""
    coat, hair = (176, 94, 40), (204, 120, 52)
    fur, shag = noise(coat, 16, 8), noise(hair, 20, 9)
    front = paint(hair, [((2, 6, 4, 8), (38, 24, 18)), ((11, 6, 13, 8), (38, 24, 18)),
                         ((3, 10, 12, 15), (226, 190, 156)), ((5, 12, 6, 13), (80, 48, 36)),
                         ((9, 12, 10, 13), (80, 48, 36)), ((0, 0, 15, 4), (222, 142, 66))], seed=10)
    horn, hoof = noise((236, 224, 190), 8, 11), noise((66, 44, 30), 8, 12)
    w = World()
    pasture(w, 3)
    spots = ((.55, .75), (.55, 1.95), (1.85, .75), (1.85, 1.95))
    legs(w, spots, .36, .22, hoof)
    for x, z in spots:
        w.box((x, 1.22, z), (.36, .4, .36), fur)
    w.box((.4, 1.6, .7), (1.95, 1.15, 1.6), fur, shag, fur, order=5)
    w.box((2.3, 2.05, .85), (.8, 1.05, 1.3), shag, shag, front, order=8)
    for z, out in ((.45, -1), (2.15, 1)):
        w.box((2.5, 2.85, z), (.22, .2, .4), horn, order=7 if out < 0 else 9)
        w.box((2.5, 3.05, z + (0 if out < 0 else .2)), (.22, .34, .2), horn, order=7.1 if out < 0 else 9.1)
    return w.render(unit)


def sheep(unit):
    wool = noise((232, 226, 212), 12, 14)
    skin = noise((92, 74, 66), 8, 15)
    front = paint((92, 74, 66), [((2, 5, 4, 7), (250, 248, 240)), ((3, 6, 4, 7), (24, 18, 18)),
                                 ((11, 5, 13, 7), (250, 248, 240)), ((11, 6, 12, 7), (24, 18, 18)),
                                 ((6, 10, 9, 12), (190, 130, 124))], seed=16)
    w = World()
    pasture(w, 3)
    legs(w, ((.65, .9), (.65, 1.85), (1.8, .9), (1.8, 1.85)), .3, .65, skin)
    w.box((.45, 1.6, .75), (1.8, 1.3, 1.5), wool, order=5)
    w.box((2.2, 2.1, 1.05), (.75, .9, .9), skin, skin, front, order=8)
    w.box((2.15, 3.0, 1.0), (.65, .22, 1.0), wool, order=9)
    return w.render(unit)


def oven(unit):
    """A brick oven with a lit firebox, a pot on top and a pie on the counter beside it."""
    brick = paint((164, 78, 58), [((0, y, 15, y), (206, 190, 170)) for y in (3, 7, 11, 15)]
                  + [((x, y, x, y + 2), (206, 190, 170)) for y, xs in ((0, (7,)), (4, (3, 11)),
                     (8, (7,)), (12, (3, 11))) for x in xs], seed=20)
    mouth = brick.copy()
    d = ImageDraw.Draw(mouth)
    d.rectangle((3, 6, 12, 14), fill=(42, 26, 22))
    d.rectangle((4, 5, 11, 5), fill=(42, 26, 22))
    for x, top in ((5, 11), (7, 9), (9, 10)):
        d.rectangle((x, top, x + 1, 13), fill=(240, 130, 34))
        d.rectangle((x, 12, x + 1, 13), fill=(255, 214, 80))
    stone = noise((142, 140, 136), 14, 21)
    iron = noise((72, 74, 80), 8, 22)
    soup = paint((72, 74, 80), [((2, 2, 13, 13), (206, 112, 38)), ((4, 5, 5, 6), (240, 186, 80)),
                                ((9, 9, 10, 10), (104, 152, 60))], seed=23)
    wood = Image.open(HERE / "art" / "planks.png").convert("RGBA")
    crust = noise((214, 156, 78), 12, 24)
    lattice = paint((150, 34, 44), [((x, 0, x + 1, 15), (226, 170, 88)) for x in (1, 6, 11)]
                    + [((0, y, 15, y + 1), (236, 184, 100)) for y in (2, 7, 12)]
                    + [((0, 0, 15, 1), (214, 156, 78)), ((0, 14, 15, 15), (214, 156, 78)),
                       ((0, 0, 1, 15), (214, 156, 78)), ((14, 0, 15, 15), (214, 156, 78))], seed=25)
    w = World()
    w.box((0, 0, 0), (1.6, 1.6, 1.6), stone, mouth, brick, order=0)
    w.box((.25, 1.6, .25), (1.1, .75, 1.1), soup, iron, iron, order=2)
    w.box((1.72, 0, .05), (1.55, .95, 1.55), wood, order=4)
    w.box((1.92, .95, .25), (1.15, .34, 1.15), lattice, crust, crust, order=6)
    return w.render(unit)


def pantry(unit):
    """Loaves and cheese on a counter."""
    wood = Image.open(HERE / "art" / "planks.png").convert("RGBA")
    bread = noise((196, 130, 58), 14, 30)
    scored = paint((196, 130, 58), [((x, 2, x + 1, 13), (240, 204, 136)) for x in (3, 8, 12)], seed=31)
    cheese = paint((236, 190, 62), [((3, 3, 4, 4), (184, 136, 34)), ((10, 8, 12, 10), (184, 136, 34)),
                                    ((5, 11, 6, 12), (184, 136, 34))], seed=32)
    w = World()
    w.box((0, 0, 0), (2.6, 1.0, 1.8), wood, order=0)
    w.box((.2, 1.0, .25), (1.35, .65, .7), scored, bread, bread, order=2)
    w.box((1.55, 1.0, .7), (.85, .8, .85), cheese, order=3)
    w.box((.35, 1.0, 1.05), (.65, .45, .6), scored, bread, bread, order=4)
    return w.render(unit)


# name: (accent, icon art, banner art left and right)
SERIES = {
    "Orchards": ((150, 42, 36, 255), lambda: tree("apple_red_ripe", 48),
                 lambda: (tree("apple_red_ripe", 40), tree("pear_ripe", 40))),
    "Fields": ((170, 112, 20, 255), lambda: field("mixed", 56), lambda: (field("wheat", 48), field("tomato", 48))),
    "Pastures": ((54, 104, 48, 255), lambda: cow(64), lambda: (cow(48), sheep(48))),
    "Kitchen": ((42, 84, 128, 255), lambda: oven(96), lambda: (oven(64), pantry(64))),
}


def main():
    sheet = Image.new("RGBA", (2180, 4 * 360 + 20), (34, 34, 38, 255))
    d = ImageDraw.Draw(sheet)
    for n, (name, (accent, main_art, sides)) in enumerate(SERIES.items()):
        out = HERE.parent / name.lower()
        out.mkdir(exist_ok=True)
        i = icon(main_art(), name.upper(), accent)
        b = banner(name.upper(), accent, sides())
        i.save(out / "icon.png")
        b.save(out / "banner.png")
        y = 20 + n * 360
        sheet.alpha_composite(i.resize((340, 340), Image.LANCZOS), (20, y))
        sheet.alpha_composite(i.resize((128, 128), Image.LANCZOS), (380, y))
        sheet.alpha_composite(i.resize((64, 64), Image.LANCZOS), (412, y + 150))
        sheet.alpha_composite(b, (560, y + 20))
    sheet.save(HERE / "series_sheet.png")


if __name__ == "__main__":
    main()
