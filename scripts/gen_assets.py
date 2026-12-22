"""Builds Heirloom Orchards' resources from art/. Run after changing art: python scripts/gen_assets.py"""
import json

from assetlib import ART, Mod

m = Mod("heirloomorchards", "Heirloom Orchards")
TREES = ("apple pear plum peach apricot cherry orange lemon lime grapefruit fig pomegranate persimmon mulberry olive avocado mango "
         "banana coconut date walnut almond hazelnut pecan chestnut pistachio cacao coffee cinnamon maple rubber carob").split()
SETS = "pomewood stonefruit citrus nutwood orchardwood tropical palm maple cinnamon rubberwood".split()

for s in SETS:
    d = f"wood/{s}"
    m.pillar(f"{s}_log", f"{d}/log_side.png", f"{d}/log_top.png")
    m.pillar(f"stripped_{s}_log", f"{d}/stripped_log_side.png", f"{d}/stripped_log_top.png")
    m.pillar(f"ancient_{s}_log", f"{d}/ancient_bark.png", f"{d}/log_top.png")
    m.cube(f"{s}_planks", f"{d}/planks.png")
    m.wood_parts(s, {k: f"{d}/{k}.png" for k in ("door_top", "door_bottom", "trapdoor")}, {"door": f"items/wood/{s}_door.png"})
    for kind in ("sign", "hanging_sign", "boat", "chest_boat"):
        m.item(f"{s}_{kind}", f"items/wood/{s}_{kind}.png")

for t in TREES:
    m.cross(f"{t}_sapling", f"saplings/{t}_sapling.png")
    if t != "banana":
        m.leaves(f"{t}_leaves", f"trees/{t}/leaves.png")
        m.leaves(f"{t}_blossom_leaves", f"trees/{t}/leaves_blossom.png")


def art_model(source, name, textures):
    """Copies a hand-built model from art/models, pointing its textures at this mod's resources."""
    data = json.loads((ART / source).read_text(encoding="utf-8"))
    for key, value in data["textures"].items():
        data["textures"][key] = textures.get(value, value)
    m.write(f"models/block/{name}.json", data)
    return f"{m.id}:block/{name}"


for sheet in sorted((ART / "models/fruit").glob("*_ripe.json")):
    fruit = sheet.stem[:-len("_ripe")]
    models = []
    for stage in ("unripe", "ripe"):
        tex = m.texture(f"models/fruit/{fruit}_{stage}.png", f"block/fruit/{fruit}_{stage}")
        models.append(art_model(f"models/fruit/{fruit}_{stage}.json", f"fruit/{fruit}_{stage}", {f"{m.id}:block/fruit/{fruit}_{stage}": tex}))
    m.staged(f"hanging_{fruit}", models, has_item=False)

STATION_TEXTURES = {
    f"{m.id}:block/pomewood_planks": f"{m.id}:block/pomewood_planks",
    f"{m.id}:block/stripped_pomewood_log": f"{m.id}:block/stripped_pomewood_log",
    f"{m.id}:block/nutwood_planks": f"{m.id}:block/nutwood_planks",
}
for name in ("fruit_mash", "juice", "sap", "fruit_fresh", "fruit_dried", "banana_stem", "banana_frond", "banana_flower", "banana_fruit"):
    STATION_TEXTURES[f"{m.id}:block/{name}"] = m.texture(f"models/station/{name}.png", f"block/{name}")


def station(ident, names, sprite=None):
    models = [art_model(f"models/station/{n}.json", n, STATION_TEXTURES) for n in names]
    m.staged(ident, models, sprite=sprite)


station("fruit_press", ["press_empty", "press_loaded", "press_pressing"])
station("drying_rack", ["drying_rack_empty", "drying_rack_fresh", "drying_rack_dried"])
station("sap_tap", ["sap_tap_empty", "sap_tap_half", "sap_tap_full"], sprite="items/processed/sap_tap.png")
station("banana_plant", ["banana_plant"])

taken = {b["id"] for b in m.blocks}
for folder, prefix in (("items/harvest", ""), ("items/processed", ""), ("items/empty", "")):
    for png in sorted((ART / folder).glob("*.png")):
        if png.stem not in taken:
            m.item(png.stem, f"{folder}/{png.name}")
m.finish()
