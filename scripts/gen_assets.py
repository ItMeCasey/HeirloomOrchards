"""Builds Heirloom Orchards' resources from art/. Run after changing art: python scripts/gen_assets.py"""
import json

from assetlib import ART, Mod

m = Mod("heirloomorchards", "Heirloom Orchards")
TREES = ("apple pear plum peach apricot cherry orange lemon lime grapefruit fig pomegranate persimmon mulberry olive avocado mango "
         "banana coconut date walnut almond hazelnut pecan chestnut pistachio cacao coffee cinnamon maple rubber carob").split()
SETS = "pomewood stonefruit citrus nutwood orchardwood tropical palm maple cinnamon rubberwood".split()
# dark and light of each wood, as art/scripts/vanilla_shapes.py has them
COLORS = dict(zip(SETS, (("4a302c", "d8a491"), ("321410", "c06c50"), ("5a4820", "ead58a"), ("1c120c", "8a684a"), ("32300f", "bfa95c"),
                         ("4a220c", "e8a860"), ("4a3a1e", "d8c48c"), ("6a5034", "f0dcb4"), ("2a0a04", "a84430"), ("34302a", "c0b29c"))))

for s in SETS:
    d = f"wood/{s}"
    m.pillar(f"{s}_log", f"{d}/log_side.png", f"{d}/log_top.png")
    m.pillar(f"stripped_{s}_log", f"{d}/stripped_log_side.png", f"{d}/stripped_log_top.png")
    m.pillar(f"ancient_{s}_log", f"{d}/ancient_bark.png", f"{d}/log_top.png")
    m.cube(f"{s}_planks", f"{d}/planks.png")
    m.wood_parts(s, {k: f"{d}/{k}.png" for k in ("door_top", "door_bottom", "trapdoor")}, {"door": f"items/wood/{s}_door.png"})
    m.signs(s, COLORS[s], {k: f"items/wood/{s}_{k}.png" for k in ("sign", "hanging_sign")})
    for kind in ("boat", "chest_boat"):
        m.item(f"{s}_{kind}", f"items/wood/{s}_{kind}.png")
        m.texture(f"entity/{s}_{kind}.png", f"entity/{kind}/{s}")
        m.lang[f"entity.{m.id}.{s}_{kind}"] = f"{s.title()} {'Boat with Chest' if kind == 'chest_boat' else 'Boat'}"
    for kind in ("sign", "hanging_sign"):
        m.texture(f"entity/{s}_{kind}_gui.png", f"gui/{kind}s/{s}")

for t in TREES:
    m.cross(f"{t}_sapling", f"saplings/{t}_sapling.png")
    m.blocks[-1]["type"] = "sapling"
    if t != "banana":
        m.leaves(f"{t}_leaves", f"trees/{t}/leaves.png")
        m.leaves(f"{t}_blossom_leaves", f"trees/{t}/leaves_blossom.png")


def art_model(source, name, textures):
    """Copies a hand-built model from art/models, pointing its textures at this mod's resources."""
    data = json.loads((ART / source).read_text(encoding="utf-8"))
    for key, value in data["textures"].items():
        data["textures"][key] = textures.get(value, value)
    data["parent"] = "minecraft:block/block"
    m.write(f"models/block/{name}.json", data)
    return f"{m.id}:block/{name}"


# hanging fruit at each growth stage, against its full size; the last is the ripe fruit
SIZES = (0.4, 0.6, 0.8, 1.0)
BUNCH_HANGS_AT = (8, 19, 13.5)


def scale(element, size, about):
    """Shrinks a model element toward a point, so it grows out of where it hangs."""
    move = lambda p: [round(a + (v - a) * size, 4) for v, a in zip(p, about)]
    element["from"], element["to"] = move(element["from"]), move(element["to"])
    if "rotation" in element:
        element["rotation"]["origin"] = move(element["rotation"]["origin"])


for sheet in sorted((ART / "models/fruit").glob("*_ripe.json")):
    fruit = sheet.stem[:-len("_ripe")]
    tex = {s: m.texture(f"models/fruit/{fruit}_{s}.png", f"block/fruit/{fruit}_{s}") for s in ("unripe", "ripe")}
    models = []
    for stage, size in enumerate(SIZES):
        look = "ripe" if size == 1.0 else "unripe"
        data = json.loads((ART / f"models/fruit/{fruit}_{look}.json").read_text(encoding="utf-8"))
        data["textures"] = {k: tex[look] if v == f"{m.id}:block/fruit/{fruit}_{look}" else v for k, v in data["textures"].items()}
        top = max(e["to"][1] for e in data["elements"])
        for element in data["elements"]:
            scale(element, size, (8, top, 8))
        m.write(f"models/block/fruit/{fruit}_{stage}.json", data)
        models.append(f"{m.id}:block/fruit/{fruit}_{stage}")
    m.staged(f"hanging_{fruit}", models, has_item=False)
    m.blocks[-1]["type"] = "fruit"

STATION_TEXTURES = {
    f"{m.id}:block/pomewood_planks": f"{m.id}:block/pomewood_planks",
    f"{m.id}:block/stripped_pomewood_log": f"{m.id}:block/stripped_pomewood_log",
    f"{m.id}:block/nutwood_planks": f"{m.id}:block/nutwood_planks",
}
for name in ("sap", "banana_stem", "banana_frond", "banana_flower", "banana_fruit"):
    STATION_TEXTURES[f"{m.id}:block/{name}"] = m.texture(f"models/station/{name}.png", f"block/{name}")


def station(ident, names, sprite=None):
    models = [art_model(f"models/station/{n}.json", n, STATION_TEXTURES) for n in names]
    m.staged(ident, models, sprite=sprite)


# What the press, rack and tap hold is drawn from the real items by their block entity renderers, so no model has any of it.
# The stage still moves the press's lid down while it presses.
station("fruit_press", ["press_empty", "press_empty", "press_pressing"])
m.blocks[-1]["type"] = "press"
station("drying_rack", ["drying_rack_empty"] * 3)
m.blocks[-1]["type"] = "rack"
station("sap_tap", ["sap_tap_empty"] * 3)
m.blocks[-1]["type"] = "sap_tap"
m.variants("sap_tap", {f"facing={facing},stage={i}": {"model": f"{m.id}:block/{n}", **({"y": y} if y else {})}
                       for y, facing in zip((0, 90, 180, 270), ("north", "east", "south", "west"))
                       for i, n in enumerate(["sap_tap_empty"] * 3)})
# the banana bunch grows like the hanging fruit: the same plant, with its bunch and bud scaled about where they hang
STATION_TEXTURES[f"{m.id}:block/banana_fruit_unripe"] = m.texture("models/station/banana_fruit_unripe.png", "block/banana_fruit_unripe")
full = art_model("models/station/banana_plant.json", "banana_plant", STATION_TEXTURES)
models = []
for stage, size in enumerate(SIZES[:-1]):
    plant = json.loads((ART / "models/station/banana_plant.json").read_text(encoding="utf-8"))
    plant["textures"] = {k: STATION_TEXTURES.get(v, v) for k, v in plant["textures"].items()}
    plant["textures"]["fruit"] = f"{m.id}:block/banana_fruit_unripe"
    for element in plant["elements"]:
        if any(f.get("texture") in ("#fruit", "#flower") for f in element["faces"].values()):
            scale(element, size, BUNCH_HANGS_AT)
    m.write(f"models/block/banana_plant_{stage}.json", plant)
    models.append(f"{m.id}:block/banana_plant_{stage}")
m.staged("banana_plant", models + [full])
m.blocks[-1]["type"] = "fruit"
# the item shows the whole crown, shrunk to fit its slot
icon = json.loads((m.out / "models/block/banana_plant.json").read_text(encoding="utf-8"))
icon["display"] = {"gui": {"rotation": [30, 225, 0], "translation": [0, -1.5, 0], "scale": [0.34, 0.34, 0.34]}}
m.item_model("banana_plant", m.id + ":block/banana_plant_item")
m.write("models/block/banana_plant_item.json", icon)
stem = m.model("banana_stem", "minecraft:block/block", {"particle": f"{m.id}:block/banana_stem", "stem": f"{m.id}:block/banana_stem"})
side = {"uv": [0, 0, 8, 16], "texture": "#stem"}
end = {"uv": [0, 0, 8, 8], "texture": "#stem"}
m.write("models/block/banana_stem.json", {"parent": "minecraft:block/block",
        "textures": {"particle": f"{m.id}:block/banana_stem", "stem": f"{m.id}:block/banana_stem"},
        "elements": [{"from": [4, 0, 4], "to": [12, 16, 12], "faces": {
            "north": side, "south": side, "east": side, "west": side, "up": end, "down": end}}]})
m.variants("banana_stem", {"": {"model": stem}})
m.block("banana_stem", "banana_stem", has_item=False, label="Banana Plant")

taken = {b["id"] for b in m.blocks}
for folder, prefix in (("items/empty", ""), ("items/harvest", ""), ("items/processed", "")):
    for png in sorted((ART / folder).glob("*.png")):
        if png.stem not in taken:
            m.item(png.stem, f"{folder}/{png.name}")
# the mod's sounds are vanilla ones at another pitch: subtitle, then (vanilla event, pitch, volume) picked from at random
SOUNDS = {
    "press_working": ("Press squeezes", [("block.piston.extend", 0.6, 0.4), ("block.honey_block.slide", 0.7, 0.8),
                                         ("block.honey_block.break", 0.6, 0.6)]),
    "take_cutting": ("Cutting snipped", [("entity.sheep.shear", 1.5, 0.7)]),
    "graft_branch": ("Branch grafted", [("item.axe.strip", 1.4, 0.7), ("item.axe.strip", 1.25, 0.7)]),
    "prune": ("Tree pruned", [("entity.sheep.shear", 0.75, 0.9), ("block.growing_plant.crop", 0.8, 0.9)]),
    "shake_tree": ("Tree shakes", [("block.azalea_leaves.break", 0.7, 1.0)]),
    "sap_drip": ("Sap drips", [("block.beehive.drip", 0.7, 0.8), ("block.pointed_dripstone.drip_water", 0.6, 0.6)]),
    "collect_sap": ("Sap collected", [("item.bucket.fill", 0.7, 0.9)]),
    "collect_resin": ("Resin collected", [("block.resin.break", 0.9, 1.0)]),
}
for sound, (subtitle, picks) in SOUNDS.items():
    m.lang[f"subtitles.{m.id}.{sound}"] = subtitle
m.write("sounds.json", {sound: {"subtitle": f"subtitles.{m.id}.{sound}",
                                "sounds": [{"name": f"minecraft:{name}", "type": "event", "pitch": pitch, "volume": volume}
                                           for name, pitch, volume in picks]}
                        for sound, (subtitle, picks) in SOUNDS.items()})

exec((ART.parent / "scripts/gen_data.py").read_text(encoding="utf-8"))
m.finish()
