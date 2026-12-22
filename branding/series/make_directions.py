"""Draws the three Heirloom series branding directions, each on the Orchards icon and banner."""
import math
import random
from pathlib import Path

from PIL import Image, ImageDraw, ImageFont

HERE = Path(__file__).resolve().parent
ART = HERE / "art"
OUT = HERE / "directions"
FONTS = Path("C:/Windows/Fonts")

ICON = 512
BANNER = (1600, 300)


def font(name, size):
    return ImageFont.truetype(str(FONTS / name), size)


def art(name, scale=1):
    im = Image.open(ART / f"{name}.png").convert("RGBA")
    return im.resize((im.width * scale, im.height * scale), Image.NEAREST)


def grain(im, amount, seed=7):
    """Paper or cloth speckle."""
    rnd = random.Random(seed)
    px = im.load()
    for y in range(0, im.height, 2):
        for x in range(0, im.width, 2):
            d = rnd.randint(-amount, amount)
            for dx, dy in ((0, 0), (1, 0), (0, 1), (1, 1)):
                if x + dx < im.width and y + dy < im.height:
                    r, g, b, a = px[x + dx, y + dy]
                    px[x + dx, y + dy] = (r + d, g + d, b + d, a)


def spaced(draw, center, text, f, fill, gap):
    widths = [draw.textlength(c, font=f) for c in text]
    x = center[0] - (sum(widths) + gap * (len(text) - 1)) / 2
    for c, w in zip(text, widths):
        draw.text((x, center[1]), c, font=f, fill=fill, anchor="lm")
        x += w + gap


# ---------------------------------------------------------------- A: almanac
PAPER, INK, ACCENT = (240, 230, 205, 255), (48, 40, 30, 255), (150, 42, 36, 255)


def leaf(draw, x, y, angle, size, fill):
    a = math.radians(angle)
    tip = (x + math.cos(a) * size, y + math.sin(a) * size)
    pts = [(x, y)]
    for side in (1, -1):
        mid = (x + math.cos(a) * size * .5 - math.sin(a) * size * .28 * side,
               y + math.sin(a) * size * .5 + math.cos(a) * size * .28 * side)
        pts += [mid, tip] if side == 1 else [mid]
    draw.polygon(pts, fill=fill)


def almanac_frame(draw, w, h, inset):
    draw.rectangle((inset, inset, w - inset - 1, h - inset - 1), outline=INK, width=5)
    i = inset + 11
    draw.rectangle((i, i, w - i - 1, h - i - 1), outline=INK, width=2)
    for cx, cy, base in ((i, i, 45), (w - i, i, 135), (w - i, h - i, 225), (i, h - i, 315)):
        draw.ellipse((cx - 17, cy - 17, cx + 17, cy + 17), fill=PAPER, outline=INK, width=2)
        for k in range(4):
            leaf(draw, cx, cy, base + 90 * k, 15, ACCENT)


def almanac_icon():
    im = Image.new("RGBA", (ICON, ICON), PAPER)
    grain(im, 5)
    d = ImageDraw.Draw(im)
    d.ellipse((80, 92, 432, 444), outline=INK, width=3)
    d.ellipse((90, 102, 422, 434), outline=INK, width=1)
    branch = art("branch", 3)
    im.alpha_composite(branch, (64, 68))
    almanac_frame(d, ICON, ICON, 14)
    d.rectangle((56, 36, ICON - 56, 100), fill=ACCENT, outline=INK, width=3)
    spaced(d, (256, 69), "HEIRLOOM", font("GOUDOSB.TTF", 46), PAPER, 6)
    d.rectangle((96, 420, ICON - 96, 476), fill=PAPER, outline=INK, width=3)
    spaced(d, (256, 449), "ORCHARDS", font("GOUDOSB.TTF", 36), INK, 6)
    return im


def almanac_banner():
    w, h = BANNER
    im = Image.new("RGBA", BANNER, PAPER)
    grain(im, 5)
    d = ImageDraw.Draw(im)
    almanac_frame(d, w, h, 10)
    for x, mirror in ((190, False), (w - 190, True)):
        d.ellipse((x - 122, 28, x + 122, 272), outline=INK, width=2)
        b = art("branch", 2)
        if mirror:
            b = b.transpose(Image.FLIP_LEFT_RIGHT)
        im.alpha_composite(b, (x - 128, 22))
    d.rectangle((590, 38, 1010, 86), fill=ACCENT, outline=INK, width=2)
    spaced(d, (800, 63), "HEIRLOOM", font("GOUDOSB.TTF", 34), PAPER, 14)
    spaced(d, (800, 160), "ORCHARDS", font("GOUDOSB.TTF", 112), INK, 8)
    d.line((520, 224, 1080, 224), fill=INK, width=2)
    d.text((800, 252), "Fruit and nut trees, kept and grafted", font=font("GOUDOSI.TTF", 32),
           fill=INK, anchor="mm")
    return im


# ---------------------------------------------------------------- B: crate label
CREAM, RED, DARK, GOLD = (250, 236, 196, 255), (176, 40, 34, 255), (44, 22, 20, 255), (242, 170, 50, 255)


def ribbon(draw, box, fill):
    x0, y0, x1, y1 = box
    h = y1 - y0
    for x, sign in ((x0, -1), (x1, 1)):
        draw.polygon([(x, y0 + 14), (x + sign * 46, y0 + 14), (x + sign * 26, y0 + 14 + h / 2),
                      (x + sign * 46, y1 + 14), (x, y1 + 14)], fill=(120, 24, 24, 255),
                     outline=DARK, width=3)
    draw.rectangle(box, fill=fill, outline=DARK, width=4)
    draw.rectangle((x0 + 8, y0 + 8, x1 - 8, y1 - 8), outline=GOLD, width=2)


def scallop_frame(draw, w, h, t):
    """Cream die-cut edge with a dark keyline, the same on every Heirloom label."""
    draw.rectangle((0, 0, w, t), fill=CREAM)
    draw.rectangle((0, h - t, w, h), fill=CREAM)
    draw.rectangle((0, 0, t, h), fill=CREAM)
    draw.rectangle((w - t, 0, w, h), fill=CREAM)
    r = t // 2 + 2
    for x in range(t, w - t + 1, r * 2):
        for y in (t, h - t):
            draw.ellipse((x - r, y - r, x + r, y + r), fill=CREAM)
    for y in range(t, h - t + 1, r * 2):
        for x in (t, w - t):
            draw.ellipse((x - r, y - r, x + r, y + r), fill=CREAM)
    k = t + r + 4
    draw.rectangle((k, k, w - k, h - k), outline=DARK, width=3)


def outlined(draw, pos, text, f, fill, stroke, drop):
    x, y = pos
    draw.text((x + drop, y + drop), text, font=f, fill=DARK, anchor="mm", stroke_width=stroke, stroke_fill=DARK)
    draw.text((x, y), text, font=f, fill=fill, anchor="mm", stroke_width=stroke, stroke_fill=DARK)


def crate_icon():
    im = art("crate_square", 4)
    d = ImageDraw.Draw(im)
    scallop_frame(d, ICON, ICON, 18)
    ribbon(d, (74, 30, 438, 108), RED)
    outlined(d, (256, 69), "Heirloom", font("COOPBL.TTF", 62), CREAM, 2, 3)
    outlined(d, (256, 430), "ORCHARDS", font("COOPBL.TTF", 62), CREAM, 6, 5)
    return im


def crate_banner():
    im = art("crate_wide", 4).crop((0, 2, 1600, 302))
    d = ImageDraw.Draw(im)
    scallop_frame(d, *BANNER, 14)
    ribbon(d, (610, 34, 990, 106), RED)
    outlined(d, (800, 70), "Heirloom", font("COOPBL.TTF", 58), CREAM, 2, 3)
    outlined(d, (800, 188), "ORCHARDS", font("COOPBL.TTF", 142), CREAM, 8, 8)
    return im


# ---------------------------------------------------------------- C: sampler
LINEN, THREAD, GREEN = (222, 211, 188, 255), (158, 38, 46, 255), (52, 104, 62, 255)

GLYPHS = {
    "A": "01110 10001 10001 11111 10001 10001 10001",
    "C": "01110 10001 10000 10000 10000 10001 01110",
    "D": "11110 10001 10001 10001 10001 10001 11110",
    "E": "11111 10000 10000 11110 10000 10000 11111",
    "H": "10001 10001 10001 11111 10001 10001 10001",
    "I": "111 010 010 010 010 010 111",
    "L": "10000 10000 10000 10000 10000 10000 11111",
    "M": "10001 11011 10101 10101 10001 10001 10001",
    "O": "01110 10001 10001 10001 10001 10001 01110",
    "R": "11110 10001 10001 11110 10100 10010 10001",
    "S": "01111 10000 10000 01110 00001 00001 11110",
}


def stitch(draw, x, y, s, color):
    r, g, b = color[:3]
    dark = (int(r * .62), int(g * .62), int(b * .62), 255)
    light = (min(255, r + 34), min(255, g + 34), min(255, b + 34), 255)
    w = max(2, round(s * .36))
    p = s * .08
    draw.line((x + p, y + p, x + s - p, y + s - p), fill=dark, width=w)
    draw.line((x + p, y + s - p, x + s - p, y + p), fill=(r, g, b, 255), width=w)
    draw.line((x + s * .55, y + s * .45, x + s - p, y + p), fill=light, width=max(1, w // 2))


def text_cells(text):
    return sum(len(GLYPHS[c].split()[0]) + 1 for c in text) - 1


def stitched_text(draw, cx, y, text, s, color):
    x = cx - text_cells(text) * s / 2
    for c in text:
        rows = GLYPHS[c].split()
        for j, row in enumerate(rows):
            for i, bit in enumerate(row):
                if bit == "1":
                    stitch(draw, x + i * s, y + j * s, s, color)
        x += (len(rows[0]) + 1) * s


def stitched_image(draw, name, ox, oy, s):
    im = Image.open(ART / f"{name}.png").convert("RGBA")
    for y in range(im.height):
        for x in range(im.width):
            c = im.getpixel((x, y))
            if c[3] > 128:
                stitch(draw, ox + x * s, oy + y * s, s, c)


def linen(size):
    im = Image.new("RGBA", size, LINEN)
    d = ImageDraw.Draw(im)
    for x in range(0, size[0], 8):
        d.line((x, 0, x, size[1]), fill=(206, 194, 170, 255))
    for y in range(0, size[1], 8):
        d.line((0, y, size[0], y), fill=(212, 200, 176, 255))
    grain(im, 7)
    return im


def sampler_border(draw, w, h, s):
    """Running vine of hearts-and-leaves, the same on every Heirloom piece."""
    cols, rows = w // s - 2, h // s - 2
    ox, oy = (w - cols * s) / 2, (h - rows * s) / 2
    wave = (0, 1, 2, 1)
    for i in range(cols):
        for j in (wave[i % 4], rows - 1 - wave[i % 4]):
            stitch(draw, ox + i * s, oy + j * s, s, GREEN if i % 8 != 2 else THREAD)
    for j in range(3, rows - 3):
        for i in (wave[j % 4], cols - 1 - wave[j % 4]):
            stitch(draw, ox + i * s, oy + j * s, s, GREEN if j % 8 != 2 else THREAD)


def sampler_icon():
    im = linen((ICON, ICON))
    d = ImageDraw.Draw(im)
    sampler_border(d, ICON, ICON, 10)
    stitched_text(d, 256, 50, "HEIRLOOM", 9, THREAD)
    stitched_image(d, "tree_small", 256 - 24 * 6, 116, 6)
    stitched_text(d, 256, 412, "ORCHARDS", 9, GREEN)
    return im


def sampler_banner():
    im = linen(BANNER)
    d = ImageDraw.Draw(im)
    sampler_border(d, *BANNER, 10)
    stitched_image(d, "tree_small", 90, 30, 5)
    stitched_image(d, "tree_small", 1600 - 90 - 240, 30, 5)
    stitched_text(d, 800, 52, "HEIRLOOM", 9, THREAD)
    stitched_text(d, 800, 142, "ORCHARDS", 17, GREEN)
    return im


if __name__ == "__main__":
    OUT.mkdir(exist_ok=True)
    made = {}
    for key, icon, banner in (("A_almanac", almanac_icon, almanac_banner),
                              ("B_crate_label", crate_icon, crate_banner),
                              ("C_sampler", sampler_icon, sampler_banner)):
        made[key] = (icon(), banner())
        made[key][0].save(OUT / f"{key}_icon.png")
        made[key][1].save(OUT / f"{key}_banner.png")

    sheet = Image.new("RGBA", (2240, 3 * 560 + 20), (34, 34, 38, 255))
    d = ImageDraw.Draw(sheet)
    names = ("A  Almanac plate", "B  Fruit crate label", "C  Needlework sampler")
    for n, (name, (icon, banner)) in enumerate(zip(names, made.values())):
        y = 20 + n * 560
        d.text((20, y), name, font=font("arialbd.ttf", 34), fill="white")
        sheet.alpha_composite(icon, (20, y + 48))
        sheet.alpha_composite(banner, (610, y + 48))
        x = 610
        for size in (128, 64):
            sheet.alpha_composite(icon.resize((size, size), Image.LANCZOS), (x, y + 380))
            x += size + 30
        d.text((x, y + 420), "icon at small sizes", font=font("arial.ttf", 24), fill=(170, 170, 170))
    sheet.save(OUT / "sheet.png")
