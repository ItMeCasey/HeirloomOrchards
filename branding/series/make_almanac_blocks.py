"""Direction A, Minecraft version: the almanac plate built from pixel lettering and the mod's block textures."""
import json
import random

from PIL import Image, ImageDraw, ImageEnhance

from make_directions import ACCENT, ART, BANNER, GLYPHS, HERE, ICON, INK, PAPER, font

OUT = HERE / "directions"


def tex(name):
    return Image.open(ART / f"{name}.png").convert("RGBA")


def face(layer, image, o, u, v, shade):
    """Paints one textured face, texel by texel, onto the parallelogram o + u + v."""
    t = ImageEnhance.Brightness(image).enhance(shade)
    t.putalpha(image.getchannel("A"))
    d = ImageDraw.Draw(layer)
    w, h = t.size
    for j in range(h):
        for i in range(w):
            c = t.getpixel((i, j))
            if not c[3]:
                continue
            p = lambda a, b: (o[0] + u[0] * a / w + v[0] * b / h, o[1] + u[1] * a / w + v[1] * b / h)
            d.polygon([p(i, j), p(i + 1, j), p(i + 1, j + 1), p(i, j + 1)], fill=c)


def cuboid(layer, proj, lo, hi, textures):
    (x0, y0, z0), (x1, y1, z1) = lo, hi
    up, south, east = textures
    sub = lambda a, b: (a[0] - b[0], a[1] - b[1])
    for image, o, a, b, shade in (
            (up, proj(x0, y1, z0), proj(x1, y1, z0), proj(x0, y1, z1), 1.12),
            (south, proj(x0, y1, z1), proj(x1, y1, z1), proj(x0, y0, z1), .92),
            (east, proj(x1, y1, z1), proj(x1, y1, z0), proj(x1, y0, z1), .72)):
        face(layer, image, o, sub(a, o), sub(b, o), shade)


def fruit_parts(kind, x, y, z):
    """Cuboids of the mod's own fruit model, hung under the leaf block at (x, y+1, z)."""
    model = json.load(open(ART / f"{kind}.json"))
    atlas = tex(kind)
    k = atlas.width / 16
    for e in model["elements"]:
        lo = [o - (0 if n == 1 else .5) + e["from"][n] / 16 for n, o in enumerate((x, y, z))]
        hi = [o - (0 if n == 1 else .5) + e["to"][n] / 16 for n, o in enumerate((x, y, z))]
        crops = [atlas.crop(tuple(int(v * k) for v in e["faces"][n]["uv"])) for n in ("up", "south", "east")]
        yield lo, hi, crops


def scene(blocks, fruit, unit):
    """Isometric picture of blocks and hanging fruit, cropped to what was drawn."""
    size = unit * 24
    layer = Image.new("RGBA", (size, size))
    proj = lambda x, y, z: (size / 2 + (x - z) * unit, size * .7 + (x + z) * unit / 2 - y * unit)
    leaves, bloom, side, top = tex("leaves"), tex("leaves_blossom"), tex("log_side"), tex("log_top")
    things = []
    for (x, y, z), k in blocks.items():
        t = (top, side, side) if k == "log" else (bloom,) * 3 if k == "bloom" else (leaves,) * 3
        things.append((x + y + z, [((x - .5, y, z - .5), (x + .5, y + 1, z + .5), t)]))
    for (x, y, z), kind in fruit.items():
        things.append((x + y + z + .2, list(fruit_parts(kind, x, y, z))))
    for _, parts in sorted(things, key=lambda q: q[0]):
        for lo, hi, t in parts:
            cuboid(layer, proj, lo, hi, t)
    return layer.crop(layer.getbbox())


def tree(kind, unit):
    blocks = {(0, y, 0): "log" for y in range(4)}
    for y, cells in ((3, [(x, z) for x in (-1, 0, 1) for z in (-1, 0, 1) if (x, z) != (0, 0)]),
                     (4, [(x, z) for x in (-1, 0, 1) for z in (-1, 0, 1)]),
                     (5, [(0, 0), (-1, 0), (0, -1)])):
        for x, z in cells:
            blocks[(x, y, z)] = "bloom" if (x * 3 + y + z * 5) % 4 == 0 else "leaves"
    fruit = {(x, y, z): kind for x, y, z in ((-1, 2, 1), (0, 1, 1), (1, 2, 1), (1, 1, 0), (1, 2, -1))}
    return scene(blocks, fruit, unit)


def hanging(unit):
    """One leaf block with an apple and a pear under it."""
    blocks = {(x, 1, z): "bloom" if (x, z) == (0, 1) else "leaves" for x in (0, 1) for z in (0, 1)}
    return scene(blocks, {(0, 0, 1): "apple_red_ripe", (1, 0, 1): "pear_ripe", (1, 0, 0): "apple_red_ripe"}, unit)


def paper(size, cell=8):
    rnd = random.Random(3)
    im = Image.new("RGBA", size, PAPER)
    d = ImageDraw.Draw(im)
    for y in range(0, size[1], cell):
        for x in range(0, size[0], cell):
            n = rnd.choice((0, 0, 0, -7, -13, 5))
            d.rectangle((x, y, x + cell - 1, y + cell - 1), fill=(PAPER[0] + n, PAPER[1] + n, PAPER[2] + n, 255))
    return im


def frame(im, px, accent=ACCENT):
    """Wooden plank frame with notched corners, one texel = px."""
    planks = Image.open(HERE / "art" / "planks.png").convert("RGBA")
    planks = planks.resize((32 * px, 32 * px), Image.NEAREST)
    w, h = im.size
    wood = Image.new("RGBA", im.size)
    for y in range(0, h, planks.height):
        for x in range(0, w, planks.width):
            wood.paste(planks, (x, y))
    t = 7 * px
    mask = Image.new("L", im.size, 255)
    ImageDraw.Draw(mask).rectangle((t, t, w - t - 1, h - t - 1), fill=0)
    im.paste(wood, (0, 0), mask)
    d = ImageDraw.Draw(im)
    d.rectangle((0, 0, w - 1, h - 1), outline=INK, width=px)
    d.rectangle((t - px, t - px, w - t + px - 1, h - t + px - 1), outline=INK, width=px)
    for cx in (0, w - t - px):
        for cy in (0, h - t - px):
            d.rectangle((cx, cy, cx + t + px - 1, cy + t + px - 1), fill=accent, outline=INK, width=px)
            d.rectangle((cx + 3 * px, cy + 3 * px, cx + 5 * px - 1, cy + 5 * px - 1), fill=PAPER)


def width_of(text, px):
    return (sum(len(GLYPHS[c].split()[0]) + 1 for c in text) - 1) * px


def letters(d, cx, y, text, px, fill, shadow=None):
    """Blocky lettering with a game-style drop shadow."""
    passes = []
    if shadow:
        passes.append((.6, .6, shadow))
    passes.append((0, 0, fill))
    for dx, dy, color in passes:
        x = cx - width_of(text, px) // 2
        for c in text:
            rows = GLYPHS[c].split()
            for j, row in enumerate(rows):
                for i, bit in enumerate(row):
                    if bit == "1":
                        a, b = x + i * px + dx * px, y + j * px + dy * px
                        d.rectangle((a, b, a + px - 1, b + px - 1), fill=color)
            x += (len(rows[0]) + 1) * px


def plate(d, box, px, fill):
    x0, y0, x1, y1 = box
    for inset, color in ((0, INK), (px, fill)):
        d.rectangle((x0 + px + inset, y0 + inset, x1 - px - inset, y1 - inset), fill=color)
        d.rectangle((x0 + inset, y0 + px + inset, x1 - inset, y1 - px - inset), fill=color)


def icon(art_image, word="ORCHARDS", accent=ACCENT):
    im = paper((ICON, ICON))
    frame(im, 4, accent)
    d = ImageDraw.Draw(im)
    fit = min(1, 328 / art_image.width, 300 / art_image.height)
    a = art_image.resize((round(art_image.width * fit), round(art_image.height * fit)), Image.NEAREST)
    im.alpha_composite(a, ((ICON - a.width) // 2, 112 + (300 - a.height) // 2))
    plate(d, (44, 40, ICON - 45, 110), 6, accent)
    letters(d, 256, 54, "HEIRLOOM", 6, PAPER, shadow=INK)
    plate(d, (52, 412, ICON - 53, 474), 6, PAPER)
    letters(d, 256, 422, word, 6, INK)
    return im


def banner(word="ORCHARDS", accent=ACCENT, arts=None):
    w, h = BANNER
    im = paper(BANNER)
    frame(im, 3, accent)
    d = ImageDraw.Draw(im)
    arts = arts or (tree("apple_red_ripe", 40), tree("pear_ripe", 40))
    for x, t in zip((200, w - 200), arts):
        fit = min(240 / t.height, 300 / t.width)
        t = t.resize((round(t.width * fit), round(t.height * fit)), Image.NEAREST)
        im.alpha_composite(t, (x - t.width // 2, 34 + (240 - t.height) // 2))
    plate(d, (590, 36, 1010, 102), 6, accent)
    letters(d, 800, 48, "HEIRLOOM", 6, PAPER, shadow=INK)
    letters(d, 800, 144, word, 17, accent, shadow=INK)
    return im


if __name__ == "__main__":
    a1, a2, b = icon(tree("apple_red_ripe", 48)), icon(hanging(96)), banner()
    a1.save(OUT / "A1_icon_tree.png")
    a2.save(OUT / "A2_icon_branch.png")
    b.save(OUT / "A_blocks_banner.png")
    sheet = Image.new("RGBA", (1640, 1110), (34, 34, 38, 255))
    d = ImageDraw.Draw(sheet)
    for i, (label, im) in enumerate((("1  Tree icon", a1), ("2  Hanging fruit icon", a2))):
        x = 20 + i * 800
        d.text((x, 14), label, font=font("arialbd.ttf", 34), fill="white")
        sheet.alpha_composite(im, (x, 62))
        sheet.alpha_composite(im.resize((128, 128), Image.LANCZOS), (x + 540, 62))
        sheet.alpha_composite(im.resize((64, 64), Image.LANCZOS), (x + 540, 210))
    d.text((20, 600), "Banner", font=font("arialbd.ttf", 34), fill="white")
    sheet.alpha_composite(b, (20, 650))
    sheet.crop((0, 0, 1640, 970)).save(OUT / "sheet_A_blocks.png")
