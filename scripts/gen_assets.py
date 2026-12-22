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
    m.write(f"models/block/{name}.json", data)
    return f"{m.id}:block/{name}"


for sheet in sorted((ART / "models/fruit").glob("*_ripe.json")):
    fruit = sheet.stem[:-len("_ripe")]
    models = []
    for stage in ("unripe", "ripe"):
        tex = m.texture(f"models/fruit/{fruit}_{stage}.png", f"block/fruit/{fruit}_{stage}")
        models.append(art_model(f"models/fruit/{fruit}_{stage}.json", f"fruit/{fruit}_{stage}", {f"{m.id}:block/fruit/{fruit}_{stage}": tex}))
    m.staged(f"hanging_{fruit}", models, has_item=False)
    m.blocks[-1]["type"] = "fruit"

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
m.blocks[-1]["type"] = "press"
station("drying_rack", ["drying_rack_empty", "drying_rack_fresh", "drying_rack_dried"])
m.blocks[-1]["type"] = "rack"
station("sap_tap", ["sap_tap_empty", "sap_tap_half", "sap_tap_full"], sprite="items/processed/sap_tap.png")
m.blocks[-1]["type"] = "sap_tap"
m.variants("sap_tap", {f"facing={facing},stage={i}": {"model": f"{m.id}:block/{n}", **({"y": y} if y else {})}
                       for y, facing in zip((0, 90, 180, 270), ("north", "east", "south", "west"))
                       for i, n in enumerate(("sap_tap_empty", "sap_tap_half", "sap_tap_full"))})
# the unripe banana plant is the same model without its bunch
plant = json.loads((ART / "models/station/banana_plant.json").read_text(encoding="utf-8"))
plant["elements"] = [e for e in plant["elements"] if not any(f.get("texture") == "#fruit" for f in e["faces"].values())]
plant["textures"] = {k: STATION_TEXTURES.get(v, v) for k, v in plant["textures"].items()}
m.write("models/block/banana_plant_unripe.json", plant)
full = art_model("models/station/banana_plant.json", "banana_plant", STATION_TEXTURES)
m.staged("banana_plant", [f"{m.id}:block/banana_plant_unripe", full])
m.blocks[-1]["type"] = "fruit"

taken = {b["id"] for b in m.blocks}
for folder, prefix in (("items/empty", ""), ("items/harvest", ""), ("items/processed", "")):
    for png in sorted((ART / folder).glob("*.png")):
        if png.stem not in taken:
            m.item(png.stem, f"{folder}/{png.name}")
exec((ART.parent / "scripts/gen_data.py").read_text(encoding="utf-8"))
m.finish()
