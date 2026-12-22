"""Section headers (1600x92) and gallery wallpapers (1920x1080) for the four Heirloom mods."""
from PIL import Image, ImageDraw

from make_almanac_blocks import frame, letters, paper, plate, tree, width_of
from make_directions import GLYPHS, HERE, INK, PAPER, font
from make_series import SERIES, cow, field, oven, pantry, sheep

GLYPHS.update({
    "B": "11110 10001 10001 11110 10001 10001 11110",
    "G": "01110 10001 10000 10111 10001 10001 01110",
    "Q": "01110 10001 10001 10001 10101 10010 01101",
    "Y": "10001 10001 01010 00100 00100 00100 00100",
})

# No install or testing headers: descriptions describe the mod only.
COMMON = ("FEATURES", "SETTINGS", "COMPATIBILITY", "FAQ", "MORE HEIRLOOM")
OWN = {"Orchards": "TREES", "Fields": "CROPS", "Pastures": "ANIMALS", "Kitchen": "FOOD"}
GLYPHS[" "] = "000 000 000 000 000 000 000"


def header(word, accent):
    w, h = 1600, 92
    im = paper((w, h), 4)
    frame(im, 2, accent)
    d = ImageDraw.Draw(im)
    half = width_of(word, 6) // 2 + 36
    plate(d, (w // 2 - half, 18, w // 2 + half, h - 19), 4, accent)
    letters(d, w // 2, 25, word, 6, PAPER, shadow=INK)
    for side in (-1, 1):
        a, b = sorted((w // 2 + side * (half + 24), w // 2 + side * 740))
        d.rectangle((a, 42, b, 45), fill=accent)
        d.rectangle((a, 50, b, 51), fill=INK)
    return im


SCENES = {
    "Orchards": lambda: (tree("apple_red_ripe", 56), tree("pear_ripe", 72), tree("apple_red_ripe", 56)),
    "Fields": lambda: (field("wheat", 60), field("mixed", 80), field("tomato", 60)),
    "Pastures": lambda: (sheep(60), cow(84), cow(60).transpose(Image.FLIP_LEFT_RIGHT)),
    "Kitchen": lambda: (pantry(80), oven(150)),
}


def wallpaper(name, accent):
    w, h = 1920, 1080
    im = paper((w, h), 12)
    frame(im, 6, accent)
    d = ImageDraw.Draw(im)
    plate(d, (660, 96, 1260, 204), 9, accent)
    letters(d, w // 2, 118, "HEIRLOOM", 9, PAPER, shadow=INK)
    letters(d, w // 2, 248, name.upper(), 24, accent, shadow=INK)
    arts = SCENES[name]()
    gap = 50
    fit = min(1, (w - 200 - gap * (len(arts) - 1)) / sum(a.width for a in arts), 520 / max(a.height for a in arts))
    arts = [a.resize((round(a.width * fit), round(a.height * fit)), Image.NEAREST) for a in arts]
    x = (w - sum(a.width for a in arts) - gap * (len(arts) - 1)) // 2
    for a in arts:
        im.alpha_composite(a, (x, 990 - a.height))
        x += a.width + gap
    return im


def main():
    walls = Image.new("RGBA", (1960, 1120), (34, 34, 38, 255))
    heads = Image.new("RGBA", (3240, 650), (34, 34, 38, 255))
    for n, (name, (accent, _, _)) in enumerate(SERIES.items()):
        out = HERE.parent / name.lower()
        (out / "headers").mkdir(parents=True, exist_ok=True)
        wall = wallpaper(name, accent)
        wall.save(out / "wallpaper.png")
        walls.alpha_composite(wall.resize((960, 540), Image.LANCZOS), (10 + n % 2 * 980, 10 + n // 2 * 560))
        for k, word in enumerate((OWN[name],) + COMMON):
            im = header(word, accent)
            im.save(out / "headers" / f"h_{word.lower().replace(' ', '_')}.png")
            if n == 0:
                heads.alpha_composite(im, (10, 10 + k * 104))
            elif k == 0:
                heads.alpha_composite(im, (1630, 10 + (n - 1) * 104))
    walls.save(HERE / "wallpaper_sheet.png")
    heads.crop((0, 0, 3240, 634)).save(HERE / "header_sheet.png")


if __name__ == "__main__":
    main()
